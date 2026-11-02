/*
 * Copyright (C) 2021, 2022  (Salomon Sickert)
 *
 * This file is part of Owl.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package owl.automaton.acceptance.transformer;

import static owl.automaton.acceptance.ParityAcceptance.Parity.MIN_EVEN;
import static owl.logic.propositional.PropositionalFormula.trueConstant;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
import com.google.common.collect.Table;
import com.google.common.primitives.ImmutableIntArray;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.AnnotatedState;
import owl.automaton.Automaton;
import owl.automaton.SuccessorFunction;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.algorithm.SccDecomposition;
import owl.automaton.edge.Edge;
import owl.bdd.BddSetFactory;
import owl.bdd.MtBdd;
import owl.collections.Collections3;
import owl.collections.ImmutableBitSet;
import owl.collections.Pair;
import owl.logic.propositional.PropositionalFormula;
import owl.logic.propositional.PropositionalFormula.Conjunction;
import owl.logic.propositional.sat.Solver;

/**
 * Transforms an automaton with an arbitrary Emerson-Lei acceptance condition into a min-even parity
 * automaton by means of the Zielonka tree of the condition.
 *
 * <p>For every strongly connected component the construction uses the alternating cycle
 * decomposition of the component with respect to the condition, and falls back to a conditional
 * Zielonka tree whenever the exploration budget does not suffice to identify a complete component.
 * A state of the resulting automaton annotates the original state with the path to the current node
 * of the tree, and a transition follows the path as long as the colors of the edge are contained in
 * the next level and otherwise descends to the sibling accepting those colors, marking the level it
 * reached. The result uses a min-even parity condition over two more acceptance sets than the
 * condition of the given automaton.
 */
public final class ZielonkaTreeTransformations {

  private ZielonkaTreeTransformations() {
  }

  /**
   * Transforms the given automaton into a min-even parity automaton by means of the alternating
   * cycle decomposition of its strongly connected components.
   *
   * <p>The automaton is wrapped into a memoizing implementation and its strongly connected
   * components are computed up front, and the result is generated on the fly; both assume that the
   * given automaton is not modified afterwards.
   *
   * @param automaton
   *     the automaton to transform
   * @param <S>
   *     the state type
   * @return a parity automaton over the states of the given automaton annotated with a path in the
   *     Zielonka tree
   */
  public static <S> Automaton<ZielonkaState<S>, ParityAcceptance>
  transform(Automaton<S, ?> automaton) {

    var cachedAutomaton = AbstractMemoizingAutomaton.memoizingAutomaton(automaton);
    var sccDecomposition = SccDecomposition.of(cachedAutomaton);

    return transform(
        cachedAutomaton,
        OptionalInt.empty(),
        (x, y) -> sccDecomposition.index(x) != sccDecomposition.index(y),
        x -> cachedAutomaton.acceptance().booleanExpression()
    );
  }

  // TODO: it might be the case that depending on the iteration order the sizes are different.
  /**
   * Transforms the given automaton into a min-even parity automaton, giving access to the Zielonka
   * tree that was selected for every state.
   *
   * <p>A component that is explored within the given budget is analyzed by its alternating cycle
   * decomposition, all other states fall back to a conditional Zielonka tree of the local
   * acceptance expression; the selection therefore depends on the order in which the states are
   * visited.
   *
   * @param automaton
   *     the automaton to transform
   * @param lookahead
   *     the budget of states shared by the component searches triggered while computing the
   *     successors of one state, or {@link java.util.OptionalInt#empty()} to explore without a
   *     bound
   * @param sccChange
   *     predicate that has to hold for two states of different components, since the exploration
   *     stops at an edge it accepts
   * @param localAlpha
   *     supplies the acceptance expression a state is analyzed with
   * @param <S>
   *     the state type
   * @return a parity automaton together with the lookup of the tree selected for each state
   */
  public static <S> AutomatonWithZielonkaTreeLookup<ZielonkaState<S>, ParityAcceptance>
  transform(
      AbstractMemoizingAutomaton<S, ?> automaton,
      OptionalInt lookahead,
      BiPredicate<S, S> sccChange,
      Function<S, ? extends PropositionalFormula<Integer>> localAlpha) {

    // Fixed configuration flag.
    boolean stutter = true;

    class ZielonkaForest {

      // The forest maps a state to an AlternatingCycleDecomposition, if a complete SCC has been
      // identified within the state exploration budget, and to an ConditionalZielonkaTree,
      // otherwise.
      private final Map<S, ZielonkaTree> zielonkaTrees = new HashMap<>();
      private final Set<S> acceptingZielonkaTreeRoots = new HashSet<>();
      private final AcdCache<S> acdCache = new AcdCache<>(
          automaton.acceptance());

      // Alternating Cycle Decomposition
      private final List<AlternatingCycleDecomposition<S>>
          alternatingCycleDecompositions = new ArrayList<>();

      // Conditional Zielonka Trees
      private final Table<
          PropositionalFormula<Integer>, PropositionalFormula<Integer>, ConditionalZielonkaTree>
          cachedConditionalZielonkaTrees = HashBasedTable.create();

      private ZielonkaTree zielonkaTree(S state, Set<S> exploredStates) {
        ZielonkaTree zielonkaTree = zielonkaTrees.get(state);

        // We have seen this state before and selected a Zielonka Tree variant.
        if (zielonkaTree != null) {
          return zielonkaTree;
        }

        Set<S> boundedSccExploration = boundedSccExploration(state, exploredStates);
        assert Collections.disjoint(zielonkaTrees.keySet(), boundedSccExploration);

        // The bounded search failed to identify a complete SCC. The forest falls back to a
        // conditional Zielonka tree for state.
        if (boundedSccExploration.isEmpty()) {
          var alpha = localAlpha.apply(state);
          var conditionalZielonkaTree = cachedConditionalZielonkaTrees.get(alpha, trueConstant());

          if (conditionalZielonkaTree == null) {
            conditionalZielonkaTree = ConditionalZielonkaTree.of(alpha, trueConstant());
            cachedConditionalZielonkaTrees.put(alpha, trueConstant(), conditionalZielonkaTree);
          }

          zielonkaTrees.put(state, conditionalZielonkaTree);

          // Is the root of the tree accepting?
          if (alpha.evaluate(conditionalZielonkaTree.colours())) {
            acceptingZielonkaTreeRoots.add(state);
          }

          return conditionalZielonkaTree;
        }

        // A complete over-approximation of an SCC detected. The forest now uses ACD.
        alternatingCycleDecompositions.addAll(
            AlternatingCycleDecomposition.of(automaton, boundedSccExploration, acdCache));

        for (S exploredState : boundedSccExploration) {
          int index = AlternatingCycleDecomposition
              .find(alternatingCycleDecompositions, exploredState);

          // The state is transient, we fake an alternating cycle decomposition.
          if (index == -1) {
            zielonkaTrees.put(exploredState, AlternatingCycleDecomposition.of(
                AllAcceptance.INSTANCE,
                ImmutableBitSet.of(),
                Map.of(exploredState, Set.of()),
                acdCache));
          } else {
            var alternatingCycleDecomposition
                = alternatingCycleDecompositions.get(index);
            zielonkaTrees.put(exploredState, alternatingCycleDecomposition);

            // Is the root of the tree accepting?
            if (automaton.acceptance().booleanExpression()
                .evaluate(alternatingCycleDecomposition.colours())) {
              acceptingZielonkaTreeRoots.add(exploredState);
            }
          }
        }

        return zielonkaTrees.get(state);
      }

      // Returns an empty set if budget was exceeded and the search failed.
      private Set<S> boundedSccExploration(S initialState, Set<S> exploredStates) {
        Deque<S> workList = new ArrayDeque<>();
        workList.add(initialState);
        Set<S> visitedStates = new HashSet<>();
        visitedStates.add(initialState);
        exploredStates.add(initialState);

        int budget = lookahead.orElse(Integer.MAX_VALUE);

        while (!workList.isEmpty()) {
          // We looked at too many states and exceeded our budget.
          if (exploredStates.size() > budget) {
            return Set.of();
          }

          S state = workList.remove();

          // The status of the current state is unknown.
          assert !zielonkaTrees.containsKey(state);

          for (S successor : automaton.successors(state)) {
            // We are guaranteed that the successor is in a different SCC.
            if (sccChange.test(state, successor)) {
              continue;
            }

            ZielonkaTree zielonkaTree = zielonkaTrees.get(successor);

            // We only select ACD if the SCC is fully explored and thus there can be no edge back
            // to state.
            if (zielonkaTree instanceof AlternatingCycleDecomposition) {
              continue;
            }

            // The successor is in an SCC in which the given exploration budget did not suffice.
            // thus trying again is futile.
            if (zielonkaTree instanceof ConditionalZielonkaTree) {
              return Set.of();
            }

            assert zielonkaTree == null;

            if (visitedStates.add(successor)) {
              exploredStates.add(successor);
              workList.add(successor);
            }
          }
        }

        // We fully explored an over-approximation of the SCC. We now can hand-over
        // to a fine-grained analysis.
        assert !visitedStates.isEmpty();
        return visitedStates;
      }

      private ZielonkaState<S> initialState(S initialState) {
        var stateTree = zielonkaTree(initialState, new HashSet<>());

        @SuppressWarnings("unchecked")
        var initialPath = stateTree instanceof AlternatingCycleDecomposition
            ? ((AlternatingCycleDecomposition<S>) stateTree).leftMostLeaf(initialState)
            : ((ConditionalZielonkaTree) stateTree).leftMostLeaf();

        return ZielonkaState.of(initialState, initialPath);
      }

      private Edge<ZielonkaState<S>> edge(
          ZielonkaState<S> state, Edge<S> edge, Set<S> exploredStates) {

        var stateTree = zielonkaTree(state.state(), exploredStates);
        var successorTree = zielonkaTree(edge.successor(), exploredStates);

        // We switched SCC, re-initialise path.
        if (!stateTree.equals(successorTree)) {
          return Edge.of(initialState(edge.successor()));
        }

        @SuppressWarnings("unchecked")
        var pathEdge = successorTree instanceof AlternatingCycleDecomposition
            ? edge(edge, state.path(), (AlternatingCycleDecomposition<S>) successorTree)
            : edge(edge, state.path(), (ConditionalZielonkaTree) successorTree);

        assert successorTree instanceof AlternatingCycleDecomposition
            || ((ConditionalZielonkaTree) successorTree).subtree(pathEdge.successor()) != null
            : "dangling path";

        return pathEdge.mapSuccessor(x -> ZielonkaState.of(edge.successor(), x));
      }

      private Edge<ImmutableIntArray> edge(
          Edge<S> edge, ImmutableIntArray path, AlternatingCycleDecomposition<S> acd) {

        S successor = edge.successor();
        assert acd.edges().containsKey(successor);

        // State and successor are in the same SCC, let's find the anchor.
        var anchor = acd;
        int anchorLevel = 0;
        var successorPathBuilder = ImmutableIntArray.builder(acd.height() + 2);

        for (int i = 0, s = path.length(); i < s; i++) {
          int nextAnchorIndex = path.get(i);
          var nextAnchor = anchor.children().get(nextAnchorIndex);

          if (!nextAnchor.edges().containsKey(successor)
              || !nextAnchor.colours().containsAll(edge.colours())) {
            break;
          }

          anchor = nextAnchor;
          anchorLevel += 1;
          successorPathBuilder.add(nextAnchorIndex);
        }

        // Find the next-node, but only if there are states left.
        boolean stateInChildPresent = false;
        var children = anchor.children();

        for (int i = 0, s = children.size(); i < s; i++) {
          AlternatingCycleDecomposition<S> x = children.get(i);
          if (x.edges().containsKey(successor)) {
            stateInChildPresent = true;
            break;
          }
        }

        if (stateInChildPresent) {
          int nextNodeId = path.length() == anchorLevel
              ? -1
              : path.get(anchorLevel);

          AlternatingCycleDecomposition<S> nextNode;

          do {
            nextNodeId = (nextNodeId + 1) % children.size();
            nextNode = children.get(nextNodeId);
          } while (!nextNode.edges().containsKey(successor));

          successorPathBuilder.add(nextNodeId);
          // extend successor path to left most leaf.
          nextNode.leftMostLeaf(successorPathBuilder, successor);
        }

        // min-even parity.
        return Edge.of(
            successorPathBuilder.build().trimmed(),
            anchorLevel + (acceptingZielonkaTreeRoots.contains(successor) ? 0 : 1));
      }

      private Edge<ImmutableIntArray> edge(
          Edge<S> edge, ImmutableIntArray path, ConditionalZielonkaTree root) {

        ImmutableBitSet colours = edge.colours().intersection(root.colours());

        int anchorLevel = 0;
        var node = root;
        var successorPathBuilder = ImmutableIntArray.builder(root.height() + 1);
        ImmutableIntArray successorPath = null;

        for (int i = 0, s = path.length(); i < s; i++) {
          int edgeIndex = path.get(i);
          assert !node.children().isEmpty() : String.format("root: %s, path: %s", root, path);
          var child = node.children().get(edgeIndex);

          if (child.colours().containsAll(colours)) {
            // follow current path
            node = child;
            successorPathBuilder.add(edgeIndex);
            anchorLevel += 1;
          } else {
            // found anchor node, select next child
            int nextEdge = edgeIndex;
            do {
              nextEdge = (nextEdge + 1) % node.children().size();
              child = node.children().get(nextEdge);
            } while (
                stutter && nextEdge != edgeIndex
                    && !child.colours().containsAll(colours)
            );

            // We did a full turn around, reset to a default value.
            if (stutter && nextEdge == edgeIndex) {
              child = node.children().get(0);
              nextEdge = 0;
            }

            successorPathBuilder.add(nextEdge);
            // extend path to left most leaf.
            child.leftMostLeaf(successorPathBuilder);
            successorPath = successorPathBuilder.build().trimmed();

            // We did not fully cycle around.
            if (child.colours().containsAll(colours)) {
              int colour = acceptingZielonkaTreeRoots.contains(edge.successor())
                  ? anchorLevel
                  : anchorLevel + 1;

              // Recursively descend, but override acceptance mark.
              return edge(edge.withAcceptance(colours), successorPath, root)
                  .withAcceptance(colour);
            }

            break;
          }
        }

        if (successorPath == null) {
          successorPath = successorPathBuilder.build().trimmed();
          var successorNode = root.subtree(successorPath);

          // We have not yet reached a leaf.
          if (!successorNode.children().isEmpty()) {
            successorPathBuilder = ImmutableIntArray.builder().addAll(successorPath);
            successorNode.leftMostLeaf(successorPathBuilder);
            successorPath = successorPathBuilder.build().trimmed();
          }
        }

        // min-even parity
        return Edge.of(
            successorPath,
            acceptingZielonkaTreeRoots.contains(edge.successor()) ? anchorLevel : anchorLevel + 1);
      }
    }

    var forest = new ZielonkaForest();

    var initialStates = Collections3.transformSet(automaton.initialStates(), forest::initialState);

    // Each level of a Zielonka tree removes at least one acceptance set. We add +1 to allow for
    // shifting the colours depending on acceptance of the Zielonka root.
    var acceptance = new ParityAcceptance(automaton.acceptance().acceptanceSets() + 2, MIN_EVEN);

    class AutomatonWithZielonkaTreeLookupImpl
        extends
        AbstractMemoizingAutomaton.EdgeTreeImplementation<ZielonkaState<S>, ParityAcceptance>
        implements AutomatonWithZielonkaTreeLookup<ZielonkaState<S>, ParityAcceptance> {

      private AutomatonWithZielonkaTreeLookupImpl(
          List<String> atomicPropositions,
          BddSetFactory factory,
          Set<ZielonkaState<S>> initialStates,
          ParityAcceptance acceptance) {

        super(atomicPropositions, factory, initialStates, acceptance);
      }

      @Override
      protected MtBdd<Edge<ZielonkaState<S>>> edgeTreeImpl(ZielonkaState<S> state) {
        Set<S> exploredStates = new HashSet<>();

        return automaton
            .edgeTree(state.state())
            .map(edges -> Collections3.transformSet(edges,
                edge -> forest.edge(state, edge, exploredStates)));
      }

      @Override
      public ZielonkaTree lookup(ZielonkaState<S> state) {
        return forest.zielonkaTrees.get(state.state());
      }
    }

    return new AutomatonWithZielonkaTreeLookupImpl(
        automaton.atomicPropositions(), automaton.factory(), initialStates, acceptance);
  }

  /**
   * Provides access to the Zielonka tree that the transformation selected for a state of the
   * transformed automaton.
   *
   * <p>The trees of the forest are not part of the automaton interface and are only needed to
   * interpret the path a state encodes.
   */
  public interface ZielonkaTreeLookup<S> {

    /**
     * Returns the tree the transformation selected for the given state of the transformed
     * automaton.
     *
     * @param state
     *     the state whose tree is sought
     * @return the tree whose path the state encodes
     */
    ZielonkaTree lookup(S state);

  }

  /**
   * An automaton that additionally gives access to the {@link ZielonkaTree} the transformation
   * associated with each of its states.
   */
  public interface AutomatonWithZielonkaTreeLookup<S, A extends EmersonLeiAcceptance>
      extends Automaton<S, A>, ZielonkaTreeLookup<S> {

  }

  /**
   * A node of a Zielonka tree of an acceptance condition.
   *
   * <p>A node is identified by the set of colors it represents, its children are the strictly
   * smaller color sets on the next, alternating level, and its height bounds the number of levels
   * below it.
   */
  public interface ZielonkaTree {

    /**
     * Returns the set of colors this node stands for.
     *
     * <p>A child stands for a strictly smaller set of colors than its parent does, and the levels
     * alternate between the maximal models of the acceptance condition and of its negation.
     *
     * @return the colors of this node
     */
    ImmutableBitSet colours();

    /**
     * Returns the nodes directly below this one.
     *
     * @return the children of this node
     */
    List<? extends ZielonkaTree> children();

    /**
     * Returns the number of levels below this node.
     *
     * <p>A leaf therefore stands at height {@code 0}.
     *
     * @return the height of this node
     */
    int height();

  }

  @AutoValue
  abstract static class AcdCacheEntry<S> {

    abstract ImmutableBitSet colours();

    abstract Map<S, Set<Edge<S>>> edges();

    static <S> AcdCacheEntry<S> of(
        ImmutableBitSet colours,
        Map<S, Set<Edge<S>>> edges) {

      return new AutoValue_ZielonkaTreeTransformations_AcdCacheEntry<>(colours, Map.copyOf(edges));
    }
  }

  private static class AcdCache<S> {

    private final PropositionalFormula<Integer> alpha;

    private final ZielonkaDag dag;

    private final Map<AcdCacheEntry<S>, AlternatingCycleDecomposition<S>> cache = new HashMap<>();

    public AcdCache(EmersonLeiAcceptance acceptance) {
      this.alpha = acceptance.booleanExpression();
      this.dag = new ZielonkaDag(this.alpha);
    }

    List<ImmutableBitSet> children(ImmutableBitSet node) {
      return dag.children(node);
    }

    @Nullable
    AlternatingCycleDecomposition<S> get(
        ImmutableBitSet colours,
        Map<S, Set<Edge<S>>> edges) {

      return cache.get(AcdCacheEntry.of(colours, edges));
    }

    @Nullable
    AlternatingCycleDecomposition<S> put(
        ImmutableBitSet colours,
        Map<S, Set<Edge<S>>> edges,
        AlternatingCycleDecomposition<S> acd) {

      return cache.put(AcdCacheEntry.of(colours, edges), acd);
    }
  }

  /**
   * A node of the alternating cycle decomposition of an automaton with respect to an acceptance
   * condition, i.e., a node of the Zielonka tree of the condition together with the states and
   * edges of the analyzed component that it collects.
   *
   * <p>A node collects the edges whose colors are contained in its color set, and its children
   * refine that set to the non-transient strongly connected components of the collected edges.
   * Nodes are immutable value types and are shared through a cache.
   */
  @SuppressWarnings("PMD.OverrideBothEqualsAndHashcode")
  @AutoValue
  public abstract static class AlternatingCycleDecomposition<S> implements ZielonkaTree {

    /**
     * Returns the union of the colors of the edges this node collects.
     *
     * @return the colors of the collected edges
     */
    @Override
    public abstract ImmutableBitSet colours();

    /**
     * Returns the edges collected at the states of the analyzed component, by source state.
     *
     * <p>A node collects the edges of one non-transient strongly connected component, its color set
     * is the union of the colors of the collected edges, and the edges of a child are contained in
     * the edges of its parent. Neither the map nor the edge sets are modified afterwards.
     *
     * @return the edges leaving each state of the collected component
     */
    public abstract Map<S, Set<Edge<S>>> edges();

    /**
     * Returns the nodes directly below this one, one per non-transient strongly connected component
     * that the collected edges induce under a set of colors below that of this node.
     *
     * <p>A component whose edges are all collected by another one is dropped, and a component whose
     * own colors do not evaluate like the color set it came from is refined further.
     *
     * @return the decompositions refining this one
     */
    @Override
    public abstract List<AlternatingCycleDecomposition<S>> children();

    /**
     * Returns the number of levels below this node.
     *
     * <p>A node without children therefore stands at height {@code 0}.
     *
     * @return the height of this node
     */
    @Override
    public abstract int height();

    /**
     * Returns the decomposition of the given automaton with respect to its own acceptance
     * condition.
     *
     * @param automaton
     *     the automaton to decompose
     * @return the roots of the decomposition, one per non-transient strongly connected component of
     *     the automaton
     */
    public static <S> List<AlternatingCycleDecomposition<S>> of(
        Automaton<S, ?> automaton) {
      return of(automaton, automaton.states(), new AcdCache<>(automaton.acceptance()));
    }

    /**
     * Returns the decomposition of the given automaton with respect to its own acceptance
     * condition, considering only some of its states and reusing already created nodes.
     *
     * @param automaton
     *     the automaton to decompose
     * @param restrictedStates
     *     the states to analyze; edges leaving them are ignored
     * @param cache
     *     the cache sharing nodes between the decompositions of one acceptance condition
     * @return the roots of the decomposition, one per non-transient strongly connected component of
     *     the restricted automaton
     */
    public static <S> List<AlternatingCycleDecomposition<S>> of(
        Automaton<S, ?> automaton, Set<S> restrictedStates, AcdCache<S> cache) {

      List<AlternatingCycleDecomposition<S>> acd = new ArrayList<>();
      SccDecomposition<S> sccDecomposition = SccDecomposition.of(
          restrictedStates, SuccessorFunction.filter(automaton, restrictedStates));

      for (Set<S> scc : sccDecomposition.sccsWithoutTransient()) {
        Map<S, Set<Edge<S>>> sccEdges = new HashMap<>(scc.size());

        for (S state : scc) {
          sccEdges.put(state, automaton.edges(state).stream()
              .filter(edge -> scc.contains(edge.successor()))
              .collect(Collectors.toUnmodifiableSet()));
        }

        sccEdges = Map.copyOf(sccEdges);

        var coloursOfChildScc = sccEdges.values().stream()
            .flatMap(x -> x.stream().map(Edge::colours))
            .reduce(ImmutableBitSet::union)
            .orElse(ImmutableBitSet.of());

        acd.add(of(automaton.acceptance(), coloursOfChildScc, sccEdges, cache));
      }

      return acd;
    }

    /**
     * Creates the node for the given colors and edges, building its children recursively and
     * reusing an already created node from the cache whenever possible.
     *
     * @param alpha
     *     the acceptance condition the decomposition is computed with respect to
     * @param colours
     *     the colors of the node
     * @param edges
     *     the edges of the analyzed component belonging to this node, by source state
     * @param cache
     *     the cache sharing nodes between the decompositions of one acceptance condition
     * @return the node for the given colors and edges
     */
    public static <S> AlternatingCycleDecomposition<S> of(
        EmersonLeiAcceptance alpha,
        ImmutableBitSet colours,
        Map<S, Set<Edge<S>>> edges,
        AcdCache<S> cache) {

      if (!alpha.booleanExpression().isTrue()) {
        assert cache.alpha.equals(alpha.booleanExpression());
        var acd = cache.get(colours, edges);

        if (acd != null) {
          return acd;
        }
      }

      List<AlternatingCycleDecomposition<S>> childrenBuilder = new ArrayList<>();

      for (Pair<ImmutableBitSet, Map<S, Set<Edge<S>>>> x
          : childrenOf(alpha, colours, edges, cache)) {

        childrenBuilder.add(of(alpha, x.fst(), x.snd(), cache));
      }

      var children = List.copyOf(childrenBuilder);

      AlternatingCycleDecomposition<S> acd
          = new AutoValue_ZielonkaTreeTransformations_AlternatingCycleDecomposition<>(
          colours, edges, children, height(children));

      if (!alpha.booleanExpression().isTrue()) {
        assert cache.alpha.equals(alpha.booleanExpression());
        cache.put(colours, edges, acd);
      }

      return acd;
    }

    private static <S> int height(List<AlternatingCycleDecomposition<S>> children) {
      int height = 0;

      for (var child : children) {
        height = Math.max(height, child.height() + 1);
      }

      return height;
    }

    private static <S> List<Pair<ImmutableBitSet, Map<S, Set<Edge<S>>>>> childrenOf(
        EmersonLeiAcceptance alpha,
        ImmutableBitSet colours,
        Map<S, Set<Edge<S>>> edges,
        AcdCache<S> cache) {

      assert isClosed(edges);

      List<ImmutableBitSet> maximalModels;

      if (alpha.booleanExpression().isTrue()) {
        maximalModels = List.of();
      } else {
        assert alpha.booleanExpression().equals(cache.alpha);
        maximalModels = cache.children(colours);
      }

      var children = new ArrayList<Pair<ImmutableBitSet, Map<S, Set<Edge<S>>>>>();

      for (ImmutableBitSet childColours : maximalModels) {
        SuccessorFunction<S> successorFunction = state -> {
          Set<S> successors = new HashSet<>();
          for (var edge : edges.get(state)) {
            if (childColours.containsAll(edge.colours())) {
              successors.add(edge.successor());
            }
          }
          return successors;
        };

        for (Set<S> childScc
            : SccDecomposition.of(edges.keySet(), successorFunction).sccsWithoutTransient()) {
          Map<S, Set<Edge<S>>> childEdges = new HashMap<>(edges.size());

          for (S childSccState : childScc) {
            var newFilteredEdges = new ArrayList<>(edges.get(childSccState).size());

            for (Edge<S> edge : edges.get(childSccState)) {
              if (childScc.contains(edge.successor()) && childColours.containsAll(edge.colours())) {
                newFilteredEdges.add(edge);
              }
            }

            assert !newFilteredEdges.isEmpty();
            @SuppressWarnings({"unchecked", "unused"})
            var unused
                = childEdges.put(childSccState, Set.of(newFilteredEdges.toArray(Edge[]::new)));
          }

          childEdges = Map.copyOf(childEdges);
          assert isClosed(childEdges);

          var coloursOfChildScc = ImmutableBitSet.of();

          for (Set<Edge<S>> sccEdges : childEdges.values()) {
            for (Edge<S> sccEdge : sccEdges) {
              coloursOfChildScc = coloursOfChildScc.union(sccEdge.colours());
            }
          }

          if (alpha.booleanExpression().evaluate(coloursOfChildScc)
              == alpha.booleanExpression().evaluate(childColours)) {
            children.add(Pair.of(coloursOfChildScc, Map.copyOf(childEdges)));
          } else {
            children.addAll(childrenOf(alpha, coloursOfChildScc, childEdges, cache));
          }
        }
      }

      return Collections3.maximalElements(children,
          (pair1, pair2) -> isSubsetEq(pair1.snd(), pair2.snd()));
    }

    private static <S> boolean isSubsetEq(
        Map<S, Set<Edge<S>>> edge1, Map<S, Set<Edge<S>>> edge2) {

      for (Map.Entry<S, Set<Edge<S>>> entry : edge1.entrySet()) {
        var value2 = edge2.get(entry.getKey());

        if (value2 == null || !value2.containsAll(entry.getValue())) {
          return false;
        }
      }

      return true;
    }

    /**
     * Returns the decomposition restricted to the subtrees that contain the given state.
     *
     * <p>Colors and edges of this node are kept, so that the result has the shape of the subtree of
     * the given state.
     *
     * @param state
     *     the state to restrict the decomposition to
     * @return the decomposition containing only the children reaching the state
     */
    public AlternatingCycleDecomposition<S> restriction(S state) {
      var qChildren = new ArrayList<>(children());
      qChildren.removeIf(x -> !x.edges().containsKey(state));
      qChildren.replaceAll(x -> x.restriction(state));
      return new AutoValue_ZielonkaTreeTransformations_AlternatingCycleDecomposition<>(
          colours(), edges(), List.copyOf(qChildren), height(qChildren));
    }

    /**
     * Reinterprets the given path in the restriction of this decomposition to the given state.
     *
     * <p>The restriction drops the children that do not reach the state, and the path is renumbered
     * accordingly.
     *
     * @param state
     *     the state the decomposition is restricted to
     * @param unrestrictedPath
     *     a path in this decomposition
     * @return the path addressing the same nodes in {@link #restriction(S)}
     */
    public ImmutableIntArray restrictPathToSubtree(S state, ImmutableIntArray unrestrictedPath) {
      var builder = ImmutableIntArray.builder(unrestrictedPath.length());
      restrictPathToSubtree(state, unrestrictedPath, 0, builder);
      return builder.build().trimmed();
    }

    private void restrictPathToSubtree(
        S state, ImmutableIntArray unrestrictedPath, int index, ImmutableIntArray.Builder builder) {

      if (index == unrestrictedPath.length()) {
        return;
      }

      int childIndex = unrestrictedPath.get(index);
      var children = children();
      assert children.get(childIndex).edges().containsKey(state) : children;

      int newChildIndex = 0;

      for (int i = 0; i < childIndex; i++) {
        if (children.get(i).edges().containsKey(state)) {
          newChildIndex++;
        }
      }

      builder.add(newChildIndex);
      children.get(childIndex).restrictPathToSubtree(state, unrestrictedPath, index + 1, builder);
    }

    private static <S> boolean isClosed(Map<S, ? extends Collection<Edge<S>>> edges) {
      return edges.values().stream()
          .flatMap(x -> x.stream().map(Edge::successor))
          .allMatch(edges::containsKey);
    }

    private static <S> int find(List<AlternatingCycleDecomposition<S>> acd, S state) {
      for (int i = 0, s = acd.size(); i < s; i++) {
        if (acd.get(i).edges().containsKey(state)) {
          return i;
        }
      }

      return -1;
    }

    /**
     * Returns the path to the leftmost leaf descending through nodes that contain the given state.
     *
     * <p>That the state is contained in this node is checked by an {@code assert} and therefore
     * disabled in production.
     *
     * @param state
     *     the state the path must reach
     * @return the indices of the children to descend
     */
    public ImmutableIntArray leftMostLeaf(S state) {
      assert edges().containsKey(state);
      var pathBuilder = ImmutableIntArray.builder(height());
      leftMostLeaf(pathBuilder, state);
      return pathBuilder.build().trimmed();
    }

    private void leftMostLeaf(ImmutableIntArray.Builder builder, S state) {
      for (int i = 0, s = children().size(); i < s; i++) {
        var child = children().get(i);

        if (child.edges().containsKey(state)) {
          builder.add(i);
          child.leftMostLeaf(builder, state);
          break;
        }
      }
    }

    /**
     * Returns the hash code AutoValue derives from the components of this node, computed on the
     * first call and stored afterwards.
     *
     * @return the hash code of this node
     */
    @Memoized
    @Override
    public abstract int hashCode();
  }

  /**
   * The Zielonka tree of an acceptance condition together with a second condition that prunes its
   * children, used whenever the component of a state could not be explored completely.
   *
   * <p>Since the tree is built from the expressions alone, it does not depend on the automaton and
   * its nodes are interned and shared between all transformations of the same condition.
   */
  @SuppressWarnings("PMD.OverrideBothEqualsAndHashcode")
  @AutoValue
  public abstract static class ConditionalZielonkaTree implements ZielonkaTree {

    private static final Interner<ConditionalZielonkaTree> INTERNER = Interners.newWeakInterner();

    /**
     * Returns the set of colors this node stands for; at the root of a tree this is every color
     * occurring in the acceptance condition.
     *
     * @return the colors of this node
     */
    @Override
    public abstract ImmutableBitSet colours();

    /**
     * Returns the nodes directly below this one, in the order of their color sets.
     *
     * @return the children of this node
     */
    @Override
    public abstract List<ConditionalZielonkaTree> children();

    /**
     * Returns the number of levels below this node.
     *
     * <p>A leaf therefore stands at height {@code 0}.
     *
     * @return the height of this node
     */
    @Override
    public abstract int height();

    /**
     * Creates the conditional Zielonka tree for the given expressions.
     *
     * <p>The colors of the root are the variables of {@code alpha}; the children of a node are the
     * maximal models of {@code alpha} or of its negation, according to whether the node satisfies
     * {@code alpha}, that additionally satisfy {@code beta}.
     *
     * @param alpha
     *     the acceptance condition the tree is built for
     * @param beta
     *     the condition restricting the children of a node
     * @return the root of the tree, shared with all earlier calls for the same pair of expressions
     */
    public static ConditionalZielonkaTree of(
        PropositionalFormula<Integer> alpha,
        PropositionalFormula<Integer> beta) {

      return of(ImmutableBitSet.copyOf(alpha.variables()), alpha, beta, new HashMap<>());
    }

    private static ConditionalZielonkaTree of(
        ImmutableBitSet colours,
        PropositionalFormula<Integer> alpha,
        PropositionalFormula<Integer> beta,
        Map<ImmutableBitSet, ConditionalZielonkaTree> cache) {

      var zielonkaTree = cache.get(colours);

      if (zielonkaTree != null) {
        return zielonkaTree;
      }

      // Invert acceptance condition (alpha) in order to obtain alternation in tree.
      // Sort colour sets lexicographically. This ensures that we always compute
      // the same Zielonka tree for a given acceptance condition.
      var maximalModels = Solver.DEFAULT_MAXIMAL_MODELS.maximalModels(
              Conjunction.of(
                  alpha.evaluate(colours) ? PropositionalFormula.Negation.of(alpha) : alpha, beta),
              colours)
          .stream()
          .map(ImmutableBitSet::copyOf)
          .sorted()
          .toArray(ImmutableBitSet[]::new);

      var children = new ArrayList<ConditionalZielonkaTree>();
      int height = 0;

      for (ImmutableBitSet childColours : maximalModels) {
        var child = of(childColours, alpha, beta, cache);
        height = Math.max(height, child.height() + 1);
        children.add(child);
      }

      zielonkaTree = INTERNER.intern(
          new AutoValue_ZielonkaTreeTransformations_ConditionalZielonkaTree(
              colours, List.copyOf(children), height));

      cache.put(colours, zielonkaTree);
      return zielonkaTree;
    }

    /**
     * Returns the node of this tree addressed by the given path of child indices.
     *
     * @param path
     *     the indices of the children to descend
     * @return the node reached from this tree
     * @throws IndexOutOfBoundsException
     *     if an index of the path is out of range
     */
    public ConditionalZielonkaTree subtree(ImmutableIntArray path) {
      return subtree(path.asList());
    }

    /**
     * Returns the node of this tree addressed by the given path of child indices.
     *
     * @param path
     *     the indices of the children to descend
     * @return the node reached from this tree
     * @throws IndexOutOfBoundsException
     *     if an index of the path is out of range for the children reached so far
     */
    public ConditionalZielonkaTree subtree(List<Integer> path) {
      var subtree = this;

      for (Integer i : path) {
        subtree = subtree.children().get(i);
      }

      return subtree;
    }

    private ImmutableIntArray leftMostLeaf() {
      var pathBuilder = ImmutableIntArray.builder(height());
      leftMostLeaf(pathBuilder);
      return pathBuilder.build().trimmed();
    }

    private void leftMostLeaf(ImmutableIntArray.Builder builder) {
      if (!children().isEmpty()) {
        builder.add(0);
        children().get(0).leftMostLeaf(builder);
      }
    }

    /**
     * Returns the hash code AutoValue derives from the components of this node, computed on the
     * first call and stored afterwards.
     *
     * @return the hash code of this node
     */
    @Memoized
    @Override
    public abstract int hashCode();
  }

  /**
   * A state of the transformed automaton, consisting of a state of the original automaton and the
   * path from the root of the selected Zielonka tree to the node the run currently annotates.
   *
   * <p>Instances are immutable value types.
   */
  @AutoValue
  public abstract static class ZielonkaState<S> implements AnnotatedState<S> {

    @Override
    public abstract S state();

    /**
     * Returns the path from the root of the Zielonka tree to the node this state annotates.
     *
     * @return the indices of the children to descend, in order
     */
    public abstract ImmutableIntArray path();

    /**
     * Creates the annotated state.
     *
     * @param state
     *     the state of the backing automaton
     * @param path
     *     the path within the selected Zielonka tree
     * @return a state pairing the two
     */
    public static <S> ZielonkaState<S> of(S state, ImmutableIntArray path) {
      return new AutoValue_ZielonkaTreeTransformations_ZielonkaState<>(state, path);
    }
  }
}
