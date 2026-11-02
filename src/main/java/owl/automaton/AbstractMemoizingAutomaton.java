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

package owl.automaton;

import static owl.automaton.Automaton.Property.COMPLETE;
import static owl.automaton.Automaton.Property.DETERMINISTIC;
import static owl.automaton.Automaton.Property.SEMI_DETERMINISTIC;

import com.google.common.base.Preconditions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Sets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.edge.Edge;
import owl.automaton.edge.Edges;
import owl.bdd.BddSet;
import owl.bdd.BddSetFactory;
import owl.bdd.FactorySupplier;
import owl.bdd.MtBdd;
import owl.bdd.MtBddOperations;
import owl.collections.Collections3;
import owl.collections.Either;
import owl.collections.Pair;

/**
 * This class provides a skeletal implementation of the {@code Automaton} interface to minimize the
 * effort required to implement this interface.
 *
 * <p>It assumes that the automaton is immutable, i.e., the set of initial states, the
 * transition relation, and the acceptance condition is fixed. It makes use of this assumption by
 * caching the set of states and by memoizing the transition relation as {@link MtBdd}.
 *
 * <p>Depending on the computation of the transition relation different sub-classes are
 * available: {@link owl.automaton.AbstractMemoizingAutomaton.EdgeImplementation},
 * {@link owl.automaton.AbstractMemoizingAutomaton.EdgesImplementation},
 * {@link owl.automaton.AbstractMemoizingAutomaton.EdgeTreeImplementation},
 * {@link owl.automaton.AbstractMemoizingAutomaton.EdgeMapImplementation}, and
 * {@link owl.automaton.AbstractMemoizingAutomaton.PartitionedEdgeTreeImplementation} for automata
 * split into two components. It is recommended to extend
 * {@link owl.automaton.AbstractMemoizingAutomaton.EdgeTreeImplementation}.
 *
 * @param <S> the state type
 * @param <A> the acceptance condition type
 **/
public abstract class AbstractMemoizingAutomaton<S, A extends EmersonLeiAcceptance>
    implements Automaton<S, A> {

  /**
   * The acceptance condition of this automaton, which never changes after construction.
   */
  protected final A acceptance;
  /**
   * The ordered list of atomic propositions of this automaton, without duplicates.
   */
  protected final List<String> atomicPropositions;
  /**
   * The factory constructing the symbolic valuation sets of this automaton. Only sets obtained from
   * this factory may be used to query the transitions of this automaton.
   */
  protected final BddSetFactory factory;
  /**
   * The immutable set of initial states this automaton was created with.
   */
  protected final Set<S> initialStates;

  // Memoization.
  private boolean explorationCompleted = false;
  private final Map<S, Pair<MtBdd<Edge<S>>, Set<Edge<S>>>> memoizedEdgeTrees;
  private final EnumMap<Property, Boolean> memoizedProperties = new EnumMap<>(Property.class);

  private AbstractMemoizingAutomaton(
      List<String> atomicPropositions, Set<S> initialStates, A acceptance) {

    this(atomicPropositions,
        FactorySupplier.defaultSupplier().getBddSetFactory(),
        initialStates,
        acceptance);
  }

  private AbstractMemoizingAutomaton(
      List<String> atomicPropositions, BddSetFactory factory, Set<S> initialStates, A acceptance) {

    this.acceptance = acceptance;
    this.atomicPropositions = List.copyOf(atomicPropositions);
    this.factory = factory;
    this.initialStates = Set.copyOf(initialStates);
    Preconditions.checkArgument(Collections3.isDistinct(this.atomicPropositions));

    if (this.initialStates.isEmpty()) {
      memoizedEdgeTrees = Map.of();
    } else {
      memoizedEdgeTrees = new HashMap<>(Math.max(this.initialStates.size(), 64));

      // Mark initialStates as unexplored.
      for (S initialState : this.initialStates) {
        memoizedEdgeTrees.put(initialState, null);
      }
    }
  }

  /**
   * Wraps an automaton so that its transition relation is memoized and its state set cached,
   * returning the automaton itself when it memoizes on its own already.
   *
   * @param automaton
   *     the automaton to wrap
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return a memoizing automaton accepting the language of {@code automaton}
   */
  public static <S, A extends EmersonLeiAcceptance> AbstractMemoizingAutomaton<S, A>
  memoizingAutomaton(Automaton<S, A> automaton) {

    if (automaton instanceof AbstractMemoizingAutomaton) {
      return (AbstractMemoizingAutomaton<S, A>) automaton;
    }

    return new AutomaticMemoizingAutomaton<>(automaton);
  }

  private static final class AutomaticMemoizingAutomaton<S, A extends EmersonLeiAcceptance>
      extends AbstractMemoizingAutomaton.EdgeTreeImplementation<S, A> {

    @Nullable
    private Automaton<S, A> backingAutomaton;

    public AutomaticMemoizingAutomaton(Automaton<S, A> automaton) {
      super(
          automaton.atomicPropositions(),
          automaton.factory(),
          automaton.initialStates(),
          automaton.acceptance());
      this.backingAutomaton = automaton;
    }

    @Override
    protected MtBdd<Edge<S>> edgeTreeImpl(S state) {
      return Objects.requireNonNull(backingAutomaton).edgeTree(state);
    }

    @Override
    protected void explorationCompleted() {
      backingAutomaton = null;
    }
  }

  /**
   * Returns the transition tree of the given state, computing it by {@link #edgeTreeImpl(Object)}
   * on the first call and storing it together with the flattened set of outgoing edges afterwards.
   *
   * <p>The successors discovered in the newly computed tree are registered as states of this
   * automaton, which is how the state set of an on-the-fly constructed automaton grows.
   *
   * @param state
   *     the state whose transition tree is requested
   * @return the memoized transition tree of the state
   */
  @Override
  public final MtBdd<Edge<S>> edgeTree(S state) {
    var memoizedPair = memoizedEdgeTrees.get(state);

    if (memoizedPair != null) {
      return memoizedPair.fst();
    }

    var edgeTree = edgeTreeImpl(state);
    @SuppressWarnings("unchecked")
    Edge<S>[] edges = edgeTree.flatValues().toArray(Edge[]::new);
    memoizedEdgeTrees.put(state, Pair.of(edgeTree, Set.of(edges)));

    // Update the set of unexplored states.
    for (Edge<S> edge : edges) {
      memoizedEdgeTrees.putIfAbsent(edge.successor(), null);
    }

    return edgeTree;
  }

  /**
   * Returns the transition relation of the given state grouped by edges, obtained by inverting the
   * memoized transition tree over {@link #factory()}.
   *
   * @param state
   *     the state whose transition relation is requested
   * @return a map from every outgoing edge to the set of valuations labelling it
   */
  @Override
  public final Map<Edge<S>, BddSet> edgeMap(S state) {
    return edgeTree(state).inverse(factory);
  }

  /**
   * Returns the unique outgoing edge of the given state for the given valuation, if the transition
   * relation is deterministic there.
   *
   * @param state
   *     the source state of the transition
   * @param valuation
   *     the valuation labelling the transition, obtained from {@link #factory()}
   * @return the outgoing edge, or {@code null} if the state has no successor under {@code
   *     valuation}
   */
  @Nullable
  @Override
  public final Edge<S> edge(S state, BitSet valuation) {
    return Iterables.getFirst(edges(state, valuation), null);
  }

  /**
   * Returns all outgoing edges of the given state that are labelled by the given valuation,
   * evaluating the memoized transition tree.
   *
   * @param state
   *     the source state of the transition
   * @param valuation
   *     the valuation labelling the transitions, obtained from {@link #factory()}
   * @return the set of outgoing edges, which is empty if the state has no successor under {@code
   *     valuation}
   */
  @Override
  public final Set<Edge<S>> edges(S state, BitSet valuation) {
    return edgeTree(state).get(valuation);
  }

  /**
   * Returns all outgoing edges of the given state, independently of the valuation.
   *
   * <p>The set is memoized together with the transition tree, so no traversal of the tree is
   * necessary after the state has been explored once.
   *
   * @param state
   *     the state whose outgoing edges are requested
   * @return the set of all outgoing edges of the state
   */
  @Override
  public final Set<Edge<S>> edges(S state) {
    // Call edgeTree to ensure that the result is cached.
    edgeTree(state);
    return Objects.requireNonNull(memoizedEdgeTrees.get(state)).snd();
  }

  /**
   * Returns the unique successor of the given state under the given valuation.
   *
   * @param state
   *     the source state of the transition
   * @param valuation
   *     the valuation labelling the transition, obtained from {@link #factory()}
   * @return the successor state, or {@code null} if the state has no successor under {@code
   *     valuation}
   */
  @Nullable
  @Override
  public final S successor(S state, BitSet valuation) {
    return Iterables.getFirst(successors(state, valuation), null);
  }

  /**
   * Returns all successors of the given state under the given valuation.
   *
   * @param state
   *     the source state of the transitions
   * @param valuation
   *     the valuation labelling the transitions, obtained from {@link #factory()}
   * @return the set of successors, which is empty if the state has no successor under {@code
   *     valuation}
   */
  @Override
  public final Set<S> successors(S state, BitSet valuation) {
    return Edges.successors(edgeTree(state).get(valuation));
  }

  /**
   * Returns all successors of the given state, independently of the valuation.
   *
   * @param state
   *     the state whose successors are requested
   * @return the set of all successors of the state
   */
  @Override
  public final Set<S> successors(S state) {
    return Edges.successors(edges(state));
  }

  @Override
  public final A acceptance() {
    return acceptance;
  }

  @Override
  public final List<String> atomicPropositions() {
    return atomicPropositions;
  }

  @Override
  public final BddSetFactory factory() {
    return factory;
  }

  @Override
  public final S initialState() {
    return Automaton.super.initialState();
  }

  @Override
  public final Set<S> initialStates() {
    return initialStates;
  }

  /**
   * Returns all states reachable from the initial states, exploring the automaton breadth-first
   * over the memoized transition trees until no unexplored state is left.
   *
   * <p>The exploration is only performed once; later calls return the cached state set.
   *
   * @return the set of all reachable states of this automaton
   */
  @Override
  public final Set<S> states() {
    // Explore missing part of the state space.
    if (!explorationCompleted) {
      do {
        List<S> unexploredStates = new ArrayList<>();

        // Copy to avoid concurrent modification exception.
        memoizedEdgeTrees.forEach((state, pair) -> {
          if (pair == null) {
            unexploredStates.add(state);
          }
        });

        int s = unexploredStates.size();

        for (int i = 0; i < s; i++) {
          edgeTree(unexploredStates.get(i));
        }

        explorationCompleted = (s == 0);
      } while (!explorationCompleted);

      explorationCompleted();
    }

    return memoizedEdgeTrees.isEmpty()
        ? Set.of()
        : Collections.unmodifiableSet(memoizedEdgeTrees.keySet());
  }

  /**
   * Checks a structural property of this automaton and memoizes the answers for {@code COMPLETE},
   * {@code DETERMINISTIC} and {@code SEMI_DETERMINISTIC} in one pass over the memoized transition
   * trees, which requires the whole automaton to be explored first.
   *
   * <p>All other properties are answered by the interface default method.
   *
   * @param property
   *     the property to check
   * @return true if this automaton satisfies the given property
   */
  @Override
  public boolean is(Property property) {

    // Compute value if not memoized.
    if (!memoizedProperties.containsKey(property)) {
      if (property == COMPLETE
          || property == SEMI_DETERMINISTIC
          || property == DETERMINISTIC) {

        // force full exploration.
        states();

        boolean complete = !initialStates.isEmpty();
        boolean semiDeterministic = true;

        outer:
        for (var pairs : memoizedEdgeTrees.values()) {
          for (var edges : pairs.fst().values()) {
            complete = complete && !edges.isEmpty();
            semiDeterministic = semiDeterministic && edges.size() <= 1;

            // Early termination.
            if (!complete && !semiDeterministic) {
              break outer;
            }
          }
        }

        memoizedProperties.put(COMPLETE, complete);
        memoizedProperties.put(DETERMINISTIC, initialStates.size() <= 1 && semiDeterministic);
        memoizedProperties.put(SEMI_DETERMINISTIC, semiDeterministic);
      } else {
        memoizedProperties.put(property, Automaton.super.is(property));
      }
    }

    return memoizedProperties.get(property);
  }

  /**
   * Tests whether the transition tree of the given state has already been computed and memoized.
   *
   * @param state
   *     the state to test
   * @return true if the transition relation of the state is known
   */
  boolean edgeTreePrecomputed(S state) {
    return memoizedEdgeTrees.get(state) != null;
  }

  /**
   * Computes the transition tree of a single state. This is the only transition query a subclass
   * extending {@link AbstractMemoizingAutomaton.EdgeTreeImplementation} has to implement, and it is
   * called at most once per state.
   *
   * <p>Once every state has been explored, {@link #explorationCompleted()} is invoked once so that
   * subclasses can release the references to their backing automaton.
   *
   * @param state
   *     the state whose transition tree is requested
   * @return the transition tree of the state
   */
  protected abstract MtBdd<Edge<S>> edgeTreeImpl(S state);

  /**
   * Notifies a subclass that every reachable state has been explored and that the memoized
   * transition relation is therefore frozen.
   *
   * <p>The hook is invoked at most once, by the call to {@link #states()} that completes the
   * exploration, and does nothing by default. Subclasses override it to release the references to
   * the automata their states were derived from.
   */
  @SuppressWarnings("PMD.EmptyMethodInAbstractClassShouldBeAbstract")
  protected void explorationCompleted() {
    // do nothing. Subclasses can be notified that the transition relation is frozen.
  }

  /**
   * The recommended skeletal implementation of the {@code Automaton} interface: subclasses
   * directly compute the transition tree of every state, and the trees are memoized as {@link
   * MtBdd}s.
   *
   * <p>As the outer class, it assumes that the automaton is immutable and caches the set of
   * states.
   *
   * @param <S> the state type
   * @param <A> the acceptance condition type
   **/
  public abstract static class EdgeTreeImplementation<S, A extends EmersonLeiAcceptance>
      extends AbstractMemoizingAutomaton<S, A> {

    /**
     * Creates, on top of the default {@link BddSetFactory}, an automaton that memoizes the
     * transition trees its subclass computes.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgeTreeImplementation(
        List<String> atomicPropositions, Set<S> initialStates, A acceptance) {

      super(atomicPropositions, initialStates, acceptance);
    }

    /**
     * Creates, on top of a given {@link BddSetFactory}, an automaton that memoizes the transition
     * trees its subclass computes.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param factory
     *     the factory the sets of valuations of the automaton belong to
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgeTreeImplementation(
        List<String> atomicPropositions, BddSetFactory factory, Set<S> initialStates,
        A acceptance) {

      super(atomicPropositions, factory, initialStates, acceptance);
    }
  }

  /**
   * A skeletal implementation of the {@code Automaton} interface for subclasses that compute the
   * transition relation of every state as a map from edges to valuation sets, which is turned
   * into a memoized transition tree by {@link BddSetFactory#toMtBdd}.
   *
   * <p>As the outer class, it assumes that the automaton is immutable and caches the set of
   * states.
   *
   * @param <S> the state type
   * @param <A> the acceptance condition type
   **/
  public abstract static class EdgeMapImplementation<S, A extends EmersonLeiAcceptance>
      extends AbstractMemoizingAutomaton<S, A> {

    /**
     * Creates, on top of the default {@link BddSetFactory}, an automaton that turns the edge maps
     * its subclass computes into transition trees.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgeMapImplementation(
        List<String> atomicPropositions, Set<S> initialStates, A acceptance) {

      super(atomicPropositions, initialStates, acceptance);
    }

    /**
     * Creates, on top of a given {@link BddSetFactory}, an automaton that turns the edge maps its
     * subclass computes into transition trees.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param factory
     *     the factory the sets of valuations of the automaton belong to
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgeMapImplementation(
        List<String> atomicPropositions, BddSetFactory factory, Set<S> initialStates,
        A acceptance) {

      super(atomicPropositions, factory, initialStates, acceptance);
    }

    /**
     * Computes the transition relation of a single state, grouped by edges. Subclasses extending
     * {@link AbstractMemoizingAutomaton.EdgeMapImplementation} implement this method, and it is
     * turned into a transition tree by {@link BddSetFactory#toMtBdd} exactly once per state.
     *
     * @param state
     *     the state whose transition relation is requested
     * @return a map from every outgoing edge to the set of valuations labelling it
     */
    protected abstract Map<Edge<S>, BddSet> edgeMapImpl(S state);

    @Override
    protected final MtBdd<Edge<S>> edgeTreeImpl(S state) {
      return factory.toMtBdd(edgeMapImpl(state));
    }
  }

  /**
   * A skeletal implementation of the {@code Automaton} interface for subclasses that compute the
   * set of outgoing edges of a state under a single valuation: the transition tree is built by
   * recursively splitting on the atomic propositions of the state and querying the subclass for
   * every valuation, see {@link #edgesImpl(Object, java.util.BitSet)}.
   *
   * <p>As the outer class, it assumes that the automaton is immutable and caches the set of
   * states.
   *
   * @param <S> the state type
   * @param <A> the acceptance condition type
   **/
  public abstract static class EdgesImplementation<S, A extends EmersonLeiAcceptance>
      extends AbstractMemoizingAutomaton<S, A> {

    /**
     * Creates, on top of the default {@link BddSetFactory}, an automaton that builds the transition
     * tree of a state from the outgoing edges its subclass computes.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgesImplementation(
        List<String> atomicPropositions, Set<S> initialStates, A acceptance) {

      super(atomicPropositions, initialStates, acceptance);
    }

    /**
     * Creates, on top of a given {@link BddSetFactory}, an automaton that builds the transition
     * tree of a state from the outgoing edges its subclass computes.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param factory
     *     the factory the sets of valuations of the automaton belong to
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgesImplementation(
        List<String> atomicPropositions, BddSetFactory factory, Set<S> initialStates,
        A acceptance) {

      super(atomicPropositions, factory, initialStates, acceptance);
    }

    /**
     * Computes the outgoing edges of a single state under a given valuation. Subclasses extending
     * {@link AbstractMemoizingAutomaton.EdgesImplementation} implement this method, which is called
     * once for every valuation over the atomic propositions of the state while the transition
     * tree is built; the tree itself is memoized.
     *
     * @param state
     *     the source state of the transitions
     * @param valuation
     *     the valuation labelling the transitions, obtained from {@link #factory()}
     * @return the set of outgoing edges, which is empty if the state has no successor
     */
    protected abstract Set<Edge<S>> edgesImpl(S state, BitSet valuation);

    /**
     * Returns the atomic propositions whose truth values are distinguished when the transition tree
     * of a state is built from {@link #edgesImpl(Object, java.util.BitSet)}. The default
     * implementation returns every atomic proposition of the automaton.
     *
     * <p>Subclasses override this method to restrict the branching to the propositions that can
     * actually influence the outgoing edges of the given state.
     *
     * @param state
     *     the state being evaluated
     * @return a bit set over {@link #atomicPropositions()} holding the considered propositions
     */
    protected BitSet stateAtomicPropositions(S state) {
      int atomicPropositionsSize = atomicPropositions().size();
      BitSet stateAtomicPropositions = new BitSet(atomicPropositionsSize);
      stateAtomicPropositions.set(0, atomicPropositionsSize);
      return stateAtomicPropositions;
    }

    @Override
    protected final MtBdd<Edge<S>> edgeTreeImpl(S state) {
      var stateAtomicPropositions = stateAtomicPropositions(state);
      return edgeTreeImplRecursive(state,
          new BitSet(),
          stateAtomicPropositions,
          stateAtomicPropositions.nextSetBit(0));
    }

    private MtBdd<Edge<S>> edgeTreeImplRecursive(
        S state, BitSet partialValuation, BitSet stateAtomicPropositions, int currentVariable) {

      int nextVariable = stateAtomicPropositions.nextSetBit(currentVariable + 1);

      if (currentVariable >= 0) {
        partialValuation.set(currentVariable);
        partialValuation.clear(currentVariable + 1, atomicPropositions().size());
        var trueChild
            = edgeTreeImplRecursive(state, partialValuation, stateAtomicPropositions, nextVariable);
        partialValuation.clear(currentVariable, atomicPropositions().size());
        var falseChild
            = edgeTreeImplRecursive(state, partialValuation, stateAtomicPropositions, nextVariable);
        return MtBdd.of(currentVariable, trueChild, falseChild);
      }

      return MtBdd.copyOf(edgesImpl(state, (BitSet) partialValuation.clone()));
    }
  }

  /**
   * A skeletal implementation of the {@code Automaton} interface for subclasses that compute a
   * single outgoing edge of a state under a valuation, which makes the transition relation of
   * the automaton deterministic, see {@link #edgeImpl(Object, java.util.BitSet)}.
   *
   * <p>As the outer class, it assumes that the automaton is immutable and caches the set of
   * states.
   *
   * @param <S> the state type
   * @param <A> the acceptance condition type
   **/
  public abstract static class EdgeImplementation<S, A extends EmersonLeiAcceptance>
      extends EdgesImplementation<S, A> {

    /**
     * Creates, on top of the default {@link BddSetFactory}, an automaton whose subclass computes a
     * single outgoing edge per state and valuation, which makes the transition relation
     * deterministic.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgeImplementation(
        List<String> atomicPropositions, Set<S> initialStates, A acceptance) {

      super(atomicPropositions, initialStates, acceptance);
    }

    /**
     * Creates, on top of a given {@link BddSetFactory}, an automaton whose subclass computes a
     * single outgoing edge per state and valuation, which makes the transition relation
     * deterministic.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param factory
     *     the factory the sets of valuations of the automaton belong to
     * @param initialStates
     *     the initial states of the automaton
     * @param acceptance
     *     the acceptance condition of the automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public EdgeImplementation(
        List<String> atomicPropositions, BddSetFactory factory, Set<S> initialStates,
        A acceptance) {

      super(atomicPropositions, factory, initialStates, acceptance);
    }

    /**
     * Computes the unique outgoing edge of a single state under a given valuation. Subclasses
     * extending {@link AbstractMemoizingAutomaton.EdgeImplementation} implement this method, which
     * makes the transition relation of the automaton deterministic.
     *
     * @param state
     *     the source state of the transition
     * @param valuation
     *     the valuation labelling the transition, obtained from {@link #factory()}
     * @return the outgoing edge, or {@code null} if the state has no successor under {@code
     *     valuation}
     */
    @Nullable
    protected abstract Edge<S> edgeImpl(S state, BitSet valuation);

    @Override
    protected final Set<Edge<S>> edgesImpl(S state, BitSet valuation) {
      var edge = edgeImpl(state, valuation);
      return edge == null ? Set.of() : Set.of(edge);
    }

    /**
     * Checks a structural property of an automaton with a deterministic transition relation.
     *
     * <p>{@code SEMI_DETERMINISTIC} is answered by {@code true} without an inspection of the
     * automaton, all other properties are memoized as in the superclass.
     *
     * @param property
     *     the property to check
     * @return true if this automaton satisfies the given property
     */
    @Override
    public final boolean is(Property property) {
      return property == SEMI_DETERMINISTIC
          || super.is(property);
    }
  }

  /**
   * A skeletal implementation of the {@code Automaton} interface for automata with two separate
   * parts, a first component over states of type {@code A} and a second one over states of type
   * {@code B}. Runs can move from the first component to the second one, but not back.
   *
   * <p>As the outer class, it assumes that the automaton is immutable and caches the set of
   * states.
   *
   * @param <A> the first state type
   * @param <B> the second state type
   * @param <C> the acceptance condition type
   **/
  public abstract static class
  PartitionedEdgeTreeImplementation<A, B, C extends EmersonLeiAcceptance>
      extends AbstractMemoizingAutomaton<Either<A, B>, C> {

    @Nullable
    // We only memoize edges for state-type B, since only they can be visited several times via
    // edgeTreeImpl.
    private Map<B, MtBdd<Edge<Either<A, B>>>> memoizedEdgesB = new HashMap<>();

    /**
     * Creates, on top of the default {@link BddSetFactory}, an automaton over the disjoint union of
     * two state types. The initial states of both components become initial states of the combined
     * automaton.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param initialStatesA
     *     the initial states of the first component
     * @param initialStatesB
     *     the initial states of the second component
     * @param acceptance
     *     the acceptance condition of the combined automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public PartitionedEdgeTreeImplementation(
        List<String> atomicPropositions,
        Set<? extends A> initialStatesA,
        Set<? extends B> initialStatesB,
        C acceptance) {

      super(
          atomicPropositions,
          Sets.union(
              Collections3.transformSet(initialStatesA, Either::left),
              Collections3.transformSet(initialStatesB, Either::right)),
          acceptance);
    }

    /**
     * Creates, on top of a given {@link BddSetFactory}, an automaton over the disjoint union of two
     * state types. The initial states of both components become initial states of the combined
     * automaton.
     *
     * @param atomicPropositions
     *     the atomic propositions the valuations of the transitions are over
     * @param factory
     *     the factory the sets of valuations of the automaton belong to
     * @param initialStatesA
     *     the initial states of the first component
     * @param initialStatesB
     *     the initial states of the second component
     * @param acceptance
     *     the acceptance condition of the combined automaton
     * @throws IllegalArgumentException
     *     if {@code atomicPropositions} contains a duplicate
     */
    public PartitionedEdgeTreeImplementation(
        List<String> atomicPropositions,
        BddSetFactory factory,
        Set<? extends A> initialStatesA,
        Set<? extends B> initialStatesB,
        C acceptance) {

      super(
          atomicPropositions,
          factory,
          Sets.union(
              Collections3.transformSet(initialStatesA, Either::left),
              Collections3.transformSet(initialStatesB, Either::right)),
          acceptance);
    }

    @Override
    protected final MtBdd<Edge<Either<A, B>>> edgeTreeImpl(Either<A, B> state) {
      assert memoizedEdgesB != null : "edgeTreeImpl is never called after releasing the map.";

      switch (state.type()) {
        case LEFT:
          var aState = state.left();

          List<MtBdd<Edge<Either<A, B>>>> trees = new ArrayList<>();
          trees.add(edgeTreeImplA(aState).map(this::liftA));

          for (B bState : moveAtoB(aState)) {
            trees.add(memoizedEdgesB.computeIfAbsent(
                bState, x -> edgeTreeImplB(x).map(this::liftB)));
          }

          return MtBddOperations.union(trees).map(this::deduplicate);

        case RIGHT:
          var b = state.right();
          return memoizedEdgesB
              .computeIfAbsent(b, x -> edgeTreeImplB(x).map(this::liftB))
              .map(this::deduplicate);

        default:
          throw new AssertionError("unreachable");
      }
    }

    /**
     * Computes the transition tree of a state of the first component, whose edges only use
     * acceptance markings of the first acceptance condition.
     *
     * @param state
     *     the state of the first component
     * @return the transition tree of the state
     */
    protected abstract MtBdd<Edge<A>> edgeTreeImplA(A state);

    /**
     * Computes the transition tree of a state of the second component, whose edges only use
     * acceptance markings of the second acceptance condition.
     *
     * @param state
     *     the state of the second component
     * @return the transition tree of the state
     */
    protected abstract MtBdd<Edge<B>> edgeTreeImplB(B state);

    /**
     * Computes the states of the second component that a run can jump to from the given state of
     * the first component.
     *
     * <p>The edges of the jump targets are unioned with the edges computed by {@link
     * #edgeTreeImplA(Object)} for every valuation, so a run may take the jump whenever it is in
     * the first component; for the valuations on which the first component has no edges, the jump
     * is the only way to continue.
     *
     * @param state
     *     the state of the first component
     * @return the possible target states in the second component
     */
    protected abstract Set<B> moveAtoB(A state);

    /**
     * Combines the edges coming from the two acceptance conditions of a state into the set of edges
     * of the combined automaton. The implementation returns the given set unchanged and is meant to
     * be overridden by subclasses whose two components mark the same acceptance sets.
     *
     * @param edges
     *     the edges obtained from the two components
     * @return the set of edges of the combined automaton
     */
    protected Set<Edge<Either<A, B>>> deduplicate(Set<Edge<Either<A, B>>> edges) {
      return edges;
    }

    private Set<Edge<Either<A, B>>> liftA(Set<Edge<A>> aEdges) {
      return Collections3.transformSet(aEdges, edge -> edge.mapSuccessor(Either::left));
    }

    private Set<Edge<Either<A, B>>> liftB(Set<Edge<B>> bEdges) {
      return Collections3.transformSet(bEdges, edge -> edge.mapSuccessor(Either::right));
    }

    /**
     * Releases the transition trees this class memoized for the states of the second component.
     *
     * <p>The superclass caches the tree of every state anyway, so the map merely avoids recomputing
     * the trees of the states that are entered both by a jump from the first component and from
     * within the second one, and it is of no use once the exploration has finished.
     */
    @Override
    protected void explorationCompleted() {
      memoizedEdgesB = null;
    }
  }
}
