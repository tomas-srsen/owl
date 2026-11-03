/*
 * Copyright (C) 2016 - 2021  (See AUTHORS)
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

package owl.automaton.algorithm;

import static com.google.common.base.Preconditions.checkArgument;
import static java.util.Collections.disjoint;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.base.Preconditions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.google.common.graph.GraphBuilder;
import com.google.common.graph.Graphs;
import com.google.common.graph.ImmutableGraph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import owl.automaton.Automaton;
import owl.automaton.SuccessorFunction;
import owl.automaton.Views;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.collections.ImmutableBitSet;

/**
 * The decomposition into strongly connected components of a directed graph given by either an
 * {@link Automaton} or a {@link SuccessorFunction}.
 *
 * <p>The components are computed by Tarjan's algorithm, in time linear in the number of the visited
 * states and transitions. The methods inspecting the transitions and the acceptance condition, such
 * as {@link #deterministicSccs()}, are only available for a decomposition that was created from an
 * automaton.
 */
@AutoValue
public abstract class SccDecomposition<S> {

  /**
   * Returns the initial states the decomposition was computed from.
   */
  protected abstract Set<S> initialStates();

  /**
   * Returns the function giving the successors of a state, which the decomposition was computed
   * from.
   */
  protected abstract SuccessorFunction<S> successorFunction();

  /**
   * Returns the automaton this decomposition was created from, or {@code null} if it was created
   * from a successor function alone.
   */
  @Nullable
  protected abstract Automaton<S, ?> automaton();

  /**
   * Creates the decomposition of the states reachable from the initial states of the given
   * automaton.
   *
   * <p>The automaton is retained, which enables the properties that inspect the transitions and the
   * acceptance condition, such as {@link #deterministicSccs()}.
   *
   * @param automaton
   *     the automaton to decompose
   * @return the decomposition of the given automaton
   */
  public static <S> SccDecomposition<S> of(Automaton<S, ?> automaton) {
    return new AutoValue_SccDecomposition<>(
      Set.copyOf(automaton.initialStates()), automaton::successors, automaton);
  }

  /**
   * Creates the decomposition of the graph induced by the given initial states and successor
   * function.
   *
   * <p>No automaton is available to such a decomposition, so {@link #deterministicSccs()}, {@link
   * #acceptingSccs()}, and {@link #rejectingSccs()} throw on the result.
   *
   * @param initialStates
   *     the states the traversal starts from
   * @param successorFunction
   *     the function returning the successors of a state
   * @return the decomposition of the given graph
   */
  public static <S> SccDecomposition<S> of(
    Set<? extends S> initialStates, SuccessorFunction<S> successorFunction) {
    return new AutoValue_SccDecomposition<>(Set.copyOf(initialStates), successorFunction, null);
  }

  /**
   * Returns whether any strongly connected component matches the provided predicate. The predicate
   * is evaluated on each component as soon as the decomposition finds it, and the search stops at
   * the first match, so the components after it are not explored. If the initial states are empty
   * then {@code false} is returned and the predicate is not evaluated.
   *
   * <p>This method evaluates the <em>existential quantification</em> of the predicate over the
   * strongly connected components (for some x P(x)).
   *
   * @param predicate
   *     the predicate to apply to the strongly connected components of the graph
   * @return {@code true} if any strongly connected component of the graph matches the provided
   *     predicate, otherwise {@code false}
   */
  public boolean anyMatch(Predicate<? super Set<S>> predicate) {
    var tarjan = new Tarjan<>(successorFunction(), predicate);
    return initialStates().stream().anyMatch(tarjan::run);
  }

  /**
   * Returns whether all strongly connected components match the provided predicate. The predicate
   * is evaluated on each component as soon as the decomposition finds it, and the search stops at
   * the first component that does not match, so the components after it are not explored. If the
   * initial states are empty then {@code true} is returned and the predicate is not evaluated.
   *
   * <p>This method evaluates the <em>universal quantification</em> of the predicate over the
   * strongly connected components (for all x P(x)).
   *
   * @param predicate
   *     the predicate to apply to the strongly connected components of the graph
   * @return {@code true} if all strongly connected components of the graph match the provided
   *     predicate, otherwise {@code false}
   */
  public boolean allMatch(Predicate<? super Set<S>> predicate) {
    // Early termination of tarjan::run does not allow second entry.
    return !anyMatch(predicate.negate());
  }

  /**
   * Computes the list of strongly connected components. The returned list of SCCs is ordered
   * according to the topological ordering in the condensation graph, i.e., a graph where the SCCs
   * are vertices, ordered such that for each transition {@code a->b} in the condensation graph,
   * a is in the list before b.
   *
   * @return the list of strongly connected components
   */
  @Memoized
  public List<Set<S>> sccs() {
    // TODO: also compute condensation graph in the same processing step.
    var successorFunction = successorFunction();

    var topologicalSortedSccs = new ArrayDeque<Set<S>>();
    var localTopologicalSortedSccs = new ArrayList<Set<S>>();

    var seenStates = new HashSet<S>();
    var insertBefore = new AtomicBoolean(false);

    var tarjan = new Tarjan<S>(x -> {
      var successors = successorFunction.apply(x);

      if (!seenStates.isEmpty() && !disjoint(seenStates, successors)) {
        // We can reach previously seen states, thus we need to insert this before the other sccs.
        insertBefore.set(true);
      }

      return successorFunction.apply(x);
    }, x -> {
      localTopologicalSortedSccs.add(Set.copyOf(x));
      // We never want to terminate early.
      return false;
    });

    for (S initialState : initialStates()) {
      localTopologicalSortedSccs.forEach(seenStates::addAll);
      localTopologicalSortedSccs.clear();

      tarjan.run(initialState);

      if (insertBefore.get()) {
        localTopologicalSortedSccs.forEach(topologicalSortedSccs::addFirst);
        insertBefore.set(false);
      } else {
        topologicalSortedSccs.addAll(Lists.reverse(localTopologicalSortedSccs));
      }
    }

    return List.copyOf(topologicalSortedSccs);
  }

  /**
   * Computes the list of strongly connected components, skipping transient components.
   *
   * @return the list of strongly connected components that are not transient
   */
  @Memoized
  public List<Set<S>> sccsWithoutTransient() {
    var sccs = sccs();
    var nonTransientSccs = new ArrayList<Set<S>>(sccs.size());

    for (var scc : sccs) {
      if (!isTransientScc(scc)) {
        nonTransientSccs.add(scc);
      }
    }

    return List.copyOf(nonTransientSccs);
  }

  /**
   * Finds the index of the strongly connected component this state belongs to.
   *
   * @param state
   *     the state
   * @return the index {@code i} such that {@code sccs().get(i).contains(state)} is {@code true},
   *     or {@code -1} if no such {@code i} exists, i.e., if the state occurs in no component of
   *     this decomposition — for example because it is unreachable from the initial states
   */
  public int index(S state) {
    return indexMap().getOrDefault(state, -1);
  }

  /**
   * Finds the strongly connected component this state belongs to.
   *
   * @param state
   *     the state
   * @return the component that contains the state
   * @throws NullPointerException
   *     if the state occurs in no component of this decomposition, which can happen when it is
   *     unreachable from the initial states
   */
  public Set<S> scc(S state) {
    int index = indexMap().get(state);
    checkArgument(index >= 0);
    return sccs().get(index);
  }

  /**
   * Returns a map from every state appearing in some strongly connected component to the index of
   * that component.
   *
   * @return an immutable map that assigns to every state of a component the index {@code i} such
   *     that {@code sccs().get(i)} is its component
   */
  @Memoized
  public Map<S, Integer> indexMap() {
    var indexMap = new HashMap<S, Integer>();
    var sccs = sccs();

    for (int i = 0, s = sccs.size(); i < s; i++) {
      // Share a single value instance for all mappings.
      Integer iObject = i;

      for (S state : sccs.get(i)) {
        indexMap.put(state, iObject);
      }
    }

    return Map.copyOf(indexMap);
  }

  /**
   * Computes the condensation graph corresponding to the SCC decomposition. The {@code Integer}
   * vertices correspond to the index in the list returned by {@link SccDecomposition#sccs}. Since
   * {@link #sccs()} lists the components in topological order, the index of the target component
   * of every edge is at least the index of its source.
   *
   * @return the condensation graph
   */
  @Memoized
  public ImmutableGraph<Integer> condensation() {
    // TODO: let Tarjan compute this.
    var builder = GraphBuilder.directed().allowsSelfLoops(true).<Integer>immutable();

    int i = 0;

    for (Set<S> scc : sccs()) {
      builder.addNode(i);

      for (S state : scc) {
        for (S successor : successorFunction().apply(state)) {
          builder.putEdge(i, index(successor));
        }
      }

      i++;
    }

    return builder.build();
  }

  /**
   * Returns the indices of all strongly connected components that are bottom. A component is
   * considered bottom if it has no edge to a different component; a dead-end state, which forms a
   * transient component of its own, is thus bottom as well.
   *
   * @return the indices of the bottom strongly connected components
   */
  @Memoized
  public ImmutableBitSet bottomSccs() {
    var graph = condensation();
    var bottomSccs = new BitSet();

    for (Integer scc : graph.nodes()) {
      if (Set.of(scc).containsAll(graph.successors(scc))) {
        bottomSccs.set(scc);
      }
    }

    return ImmutableBitSet.copyOf(bottomSccs);
  }

  /**
   * Determines if a given strongly connected component is bottom. A component is considered
   * bottom if it has no edge to a different component.
   *
   * @param scc
   *     a strongly connected component
   * @return {@code true} if {@code scc} is bottom, {@code false} otherwise
   */
  public boolean isBottomScc(Set<S> scc) {
    int index = sccs().indexOf(scc);
    return Set.of(index).containsAll(condensation().successors(index));
  }

  /**
   * Returns the indices of all strongly connected components that are transient. An SCC is
   * considered transient if it contains no edge from one of its states back into the component,
   * which is the case exactly for a singleton state without a self-loop.
   *
   * @return the indices of the transient strongly connected components
   */
  @Memoized
  public ImmutableBitSet transientSccs() {
    var graph = condensation();
    var transientSccs = new BitSet();

    for (Integer scc : graph.nodes()) {
      if (!graph.hasEdgeConnecting(scc, scc)) {
        transientSccs.set(scc);
      }
    }

    return ImmutableBitSet.copyOf(transientSccs);
  }

  /**
   * Determines if a given strongly connected component is transient. An SCC is considered
   * transient if it contains no edge from one of its states back into the component.
   *
   * @param scc
   *     a strongly connected component
   * @return {@code true} if {@code scc} is transient, {@code false} otherwise
   */
  public boolean isTransientScc(Set<? extends S> scc) {
    if (scc.size() > 1) {
      return false;
    }

    int index = index(Iterables.getOnlyElement(scc));
    return !condensation().hasEdgeConnecting(index, index);
  }

  /**
   * Tests whether the target state is reachable from the source state.
   *
   * <p>The test compares the positions of the two components in the topological order and searches
   * the condensation only if the states lie in different components.
   *
   * @param source
   *     the state the path starts in
   * @param target
   *     the state the path ends in
   * @return true if there is a path from the source state to the target state — two states of the
   *     same component reach each other exactly if it is non-transient, so a state of a transient
   *     component does not reach itself
   */
  public boolean pathExists(S source, S target) {
    int sourceIndex = index(source);
    int targetIndex = index(target);

    if (sourceIndex < 0 || targetIndex < 0 || targetIndex < sourceIndex) {
      return false;
    }

    // Both states are in the same SCC.
    if (sourceIndex == targetIndex) {
      // SCC is not transient.
      return !transientSccs().contains(sourceIndex);
    }

    return Graphs.reachableNodes(condensation(), sourceIndex).contains(targetIndex);
  }

  private String sccToString(int i) {
    return sccs().get(i).toString() + ':'
      + (transientSccs().contains(i) ? "T" : "")
      + (bottomSccs().contains(i) ? "B" : "")
      + (deterministicSccs().contains(i) ? "D" : "")
      + (rejectingSccs().contains(i) ? "R" : "")
      + (acceptingSccs().contains(i) ? "A" : "");
  }

  /**
   * Returns the components separated by commas and enclosed in brackets, each rendered as its
   * states followed by a colon and by the letters of the properties it has.
   *
   * @return the components with their flags, where {@code T}, {@code B}, {@code D}, {@code R} and
   *     {@code A} stand for a transient, bottom, deterministic, rejecting and accepting component
   */
  @Override
  public String toString() {
    return IntStream.range(0, sccs().size())
      .mapToObj(this::sccToString)
      .collect(Collectors.joining(", ","[","]"));
  }

  /**
   * Returns the indices of all strongly connected components whose induced sub-automaton is
   * semi-deterministic.
   *
   * @return the indices of the components in which every state has, within the component, at most
   *     one successor per letter of the alphabet
   * @throws IllegalStateException
   *     if this decomposition was created from a successor function and has no automaton
   */
  @Memoized
  public ImmutableBitSet deterministicSccs() {
    Preconditions.checkState(automaton() != null,
      "This decomposition only has access to a graph and not an automaton.");

    var deterministicSccs = new BitSet();

    for (int i = 0, s = sccs().size(); i < s; i++) {
      Set<S> scc = sccs().get(i);

      //restrict automaton to just the SCC and check for non-det states
      Views.Filter<S> sccFilter = Views.Filter.of(scc, scc::contains);

      if (Views.filtered(automaton(), sccFilter).is(Automaton.Property.SEMI_DETERMINISTIC)) {
        deterministicSccs.set(i);
      }
    }

    return ImmutableBitSet.copyOf(deterministicSccs);
  }

  /**
   * Returns the indices of all weakly accepting components, i.e., the non-transient components in
   * which every cycle is accepting.
   *
   * @return the indices of the weakly accepting components
   * @throws IllegalStateException
   *     if this decomposition has no automaton, or its acceptance condition is not a Büchi
   *     condition
   */
  @Memoized
  public ImmutableBitSet acceptingSccs() {
    Preconditions.checkState(automaton() != null,
      "This decomposition only has access to a graph and not an automaton.");

    var acceptingSccs = new BitSet();

    Preconditions.checkState(automaton().acceptance() instanceof BuchiAcceptance);

    for (int i = 0, s = sccs().size(); i < s; i++) {
      if (transientSccs().contains(i) || rejectingSccs().contains(i)) {
        continue;
      }

      Set<S> scc = sccs().get(i);

      //if all SCCs in SCC sub-aut. with only rejecting edges are trivial, there is no rej. loop
      Views.Filter<S> justRej = Views.Filter.<S>builder()
        .initialStates(scc)
        .stateFilter(scc::contains)
        .edgeFilter((state, e) -> !automaton().acceptance().isAcceptingEdge(e)).build();
      var rejSubAut = Views.filtered(automaton(), justRej);

      var sccScci = SccDecomposition.of(rejSubAut);
      var noRejLoops = sccScci.sccs().stream().allMatch(sccScci::isTransientScc);

      //no bad lasso and not trivial (i.e. has some good + has only good cycles) -> weak accepting
      if (noRejLoops && !transientSccs().contains(i)) {
        acceptingSccs.set(i);
      }
    }

    return ImmutableBitSet.copyOf(acceptingSccs);
  }

  /**
   * Returns the indices of all components that accept no infinite word once the automaton is
   * restricted to them.
   *
   * @return the indices of the components with an empty language
   * @throws IllegalStateException
   *     if this decomposition was created from a successor function and has no automaton
   */
  @Memoized
  public ImmutableBitSet rejectingSccs() {
    Preconditions.checkState(automaton() != null,
      "This decomposition only has access to a graph and not an automaton.");

    var rejectingSccs = new BitSet();

    for (int i = 0, s = sccs().size(); i < s; i++) {
      Set<S> scc = sccs().get(i);

      Views.Filter<S> sccFilter = Views.Filter.of(Set.of(scc.iterator().next()), scc::contains);

      if (LanguageEmptiness.isEmpty(Views.filtered(automaton(), sccFilter))) {
        rejectingSccs.set(i);
      }
    }

    return ImmutableBitSet.copyOf(rejectingSccs);
  }
}
