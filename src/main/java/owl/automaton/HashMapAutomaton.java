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

package owl.automaton;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkState;
import static com.google.common.base.Verify.verify;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.annotation.Nullable;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.edge.Edge;
import owl.automaton.edge.Edges;
import owl.bdd.BddSet;
import owl.bdd.BddSetFactory;
import owl.bdd.FactorySupplier;
import owl.bdd.MtBdd;
import owl.collections.Collections3;

/**
 * An explicit automaton backed by hash maps, implementing the mutation contract of {@link
 * MutableAutomaton}.
 *
 * <p>The transitions of every state are stored as a map from edges to symbolic sets of valuations,
 * and states are identified by object identity: equivalent copies of a state are replaced by the
 * first occurrence registered in the automaton.
 *
 * <p>All read operations are only permitted in the read mode, i.e., after {@link #trim()} was
 * called following the last operation that changes the reachable part of the automaton (the
 * operations listed in {@link MutableAutomaton} as requiring a trim), and throw an {@link
 * IllegalStateException} otherwise.
 *
 * <p>Build a Büchi automaton over the atomic proposition {@code p} that accepts the words with
 * infinitely many positions where {@code p} holds:
 * <pre>{@code
 * HashMapAutomaton<Integer, BuchiAcceptance> automaton
 *   = HashMapAutomaton.create(List.of("p"), BuchiAcceptance.INSTANCE);
 * automaton.addInitialState(0);
 * BitSet p = new BitSet();
 * p.set(0); // p holds
 * automaton.addEdge(0, new BitSet(), Edge.of(0)); // !p
 * automaton.addEdge(0, p, Edge.of(1, 0)); // p, marked
 * automaton.addEdge(1, new BitSet(), Edge.of(0)); // !p
 * automaton.addEdge(1, p, Edge.of(1, 0)); // p, marked
 * }</pre>
 */
@SuppressWarnings("ObjectEquality") // We use identity hash maps
public final class HashMapAutomaton<S, A extends EmersonLeiAcceptance>
  implements MutableAutomaton<S, A> {

  private static final Logger logger = Logger.getLogger(HashMapAutomaton.class.getName());

  private final List<String> atomicPropositions;
  private A acceptance;
  private final Set<S> initialStates;
  private IdentityHashMap<S, Map<Edge<S>, BddSet>> transitions;
  private final IdentityHashMap<S, MtBdd<Edge<S>>> cachedTrees;
  private Map<S, S> uniqueStates;
  private final BddSetFactory valuationSetFactory;
  private State state = State.READ;

  private HashMapAutomaton(
    List<String> atomicPropositions,
    BddSetFactory valuationSetFactory,
    A acceptance) {

    this.valuationSetFactory = valuationSetFactory;
    this.acceptance = acceptance;
    this.atomicPropositions = List.copyOf(atomicPropositions);
    checkArgument(Collections3.isDistinct(this.atomicPropositions));

    // Warning: Before doing ANY operation on transitions one needs to make the key unique!
    transitions = new IdentityHashMap<>();
    cachedTrees = new IdentityHashMap<>();
    uniqueStates = new HashMap<>();
    initialStates = new HashSet<>();
  }


  // Acceptance

  @Override
  public A acceptance() {
    return acceptance;
  }

  @Override
  public List<String> atomicPropositions() {
    return atomicPropositions;
  }

  @Override
  public void acceptance(A acceptance) {
    this.acceptance = acceptance;
  }


  // Initial States

  /**
   * Returns an unmodifiable view on the current set of initial states.
   *
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   */
  @Override
  public Set<S> initialStates() {
    readMode();
    return Collections.unmodifiableSet(initialStates);
  }

  /**
   * Replaces the set of initial states. Removing an initial state requires a rebuild, in which case
   * the transitions have to be re-explored by {@link #trim()}.
   *
   * @param initialStates
   *     the new set of initial states
   */
  @Override
  public void initialStates(Collection<? extends S> initialStates) {
    writeMode();

    // If we have to remove an initial state, we need to clear and rebuild.
    if (!initialStates.containsAll(this.initialStates)) {
      state = State.WRITE_REBUILD;
      this.initialStates.clear();
    }

    initialStates.forEach(this::addInitialState);
  }

  /**
   * Adds the state to the automaton if it is not present yet and marks it as initial, which does
   * not invalidate the reachable state set.
   *
   * @param initialState
   *     the state that becomes initial
   */
  @Override
  public void addInitialState(S initialState) {
    // Insert into state set and mark as initial.
    initialStates.add(makeUnique(initialState));
  }

  /**
   * Removes the state from the set of initial states and marks the automaton for a rebuild, since
   * states might become unreachable.
   *
   * @param initialState
   *     the state that stops being initial
   */
  @Override
  public void removeInitialState(S initialState) {
    state = State.WRITE_REBUILD;
    initialStates.remove(initialState);
  }


  // States

  /**
   * Returns an unmodifiable view on all states registered in the automaton, including states that
   * are currently unreachable.
   *
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   */
  @Override
  public Set<S> states() {
    readMode();
    return Collections.unmodifiableSet(uniqueStates.keySet());
  }

  /**
   * Registers a state in the automaton, without any incoming or outgoing transition, and marks the
   * automaton for a rebuild.
   *
   * @param state
   *     the state to add
   * @throws NullPointerException
   *     if the state is {@code null}
   */
  @Override
  public void addState(S state) {
    writeMode();

    if (!uniqueStates.containsKey(state)) {
      this.state = State.WRITE_REBUILD;
      makeUnique(state);
    }
  }

  /**
   * Removes every state satisfying the predicate, together with its transitions, all initial
   * occurrences and all edges pointing to a removed state, and marks the automaton for a rebuild.
   *
   * @param stateFilter
   *     the predicate selecting the states to remove
   */
  @Override
  public void removeStateIf(Predicate<? super S> stateFilter) {
    writeMode();

    if (!uniqueStates.keySet().removeIf(stateFilter)) {
      // There is no matching state. We can leave all data structures as they are.
      return;
    }

    state = State.WRITE_REBUILD;
    initialStates.removeIf(stateFilter);
    Predicate<Edge<S>> edgeFilter = edge -> stateFilter.test(edge.successor());
    transitions.entrySet().removeIf(entry -> {
      boolean removeState = stateFilter.test(entry.getKey());

      if (!removeState) {
        entry.getValue().keySet().removeIf(edgeFilter);
      }

      return removeState;
    });
  }


  // Edges

  /**
   * Returns the first outgoing edge of the given state whose valuation set contains the given
   * valuation.
   *
   * @param state
   *     the source state of the transition
   * @param valuation
   *     the valuation labelling the transition
   * @return the outgoing edge, or {@code null} if the state has no successor under {@code
   *     valuation}
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   * @throws IllegalArgumentException
   *     if the state is not present in the automaton
   */
  @Nullable
  @Override
  public Edge<S> edge(S state, BitSet valuation) {
    readMode();

    for (Map.Entry<Edge<S>, BddSet> entry : edgeMapInternal(state).entrySet()) {
      if (entry.getValue().contains(valuation)) {
        return entry.getKey();
      }
    }

    return null;
  }

  /**
   * Returns an unmodifiable view on the outgoing edges of the given state, independently of the
   * valuation.
   *
   * @param state
   *     the state whose outgoing edges are requested
   * @return the set of all outgoing edges of the state
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   * @throws IllegalArgumentException
   *     if the state is not present in the automaton
   */
  @Override
  public Set<Edge<S>> edges(S state) {
    readMode();
    return Collections.unmodifiableSet(edgeMapInternal(state).keySet());
  }

  /**
   * Returns an unmodifiable view on the transition relation of the given state, grouped by edges.
   *
   * @param state
   *     the state whose transition relation is requested
   * @return a map from every outgoing edge to the set of valuations labelling it
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   * @throws IllegalArgumentException
   *     if the state is not present in the automaton
   */
  @Override
  public Map<Edge<S>, BddSet> edgeMap(S state) {
    readMode();
    return Collections.unmodifiableMap(edgeMapInternal(state));
  }

  /**
   * Returns the transition tree of the given state, which is built from the edge map on demand and
   * cached until the next mutation or {@link #trim()} call.
   *
   * @param state
   *     the state whose transition tree is requested
   * @return the transition tree of the state
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   * @throws IllegalArgumentException
   *     if the state is not present in the automaton
   */
  @Override
  public MtBdd<Edge<S>> edgeTree(S state) {
    readMode();
    S uniqueState = uniqueStates.get(Objects.requireNonNull(state));
    checkArgument(uniqueState != null, "state (%s) is not present in the automaton.", state);
    return cachedTrees.computeIfAbsent(uniqueState, x -> factory().toMtBdd(edgeMap(x)));
  }

  /**
   * Returns the successors of the given state over all valuations.
   *
   * @param state
   *     the state whose successors are requested
   * @return the set of all successors of the state
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   * @throws IllegalArgumentException
   *     if the state is not present in the automaton
   */
  @Override
  public Set<S> successors(S state) {
    readMode();
    return Edges.successors(edgeMapInternal(state).keySet());
  }

  /**
   * Adds the given edge to the transitions of the source state, unioning the valuations if the same
   * edge is already present. Unknown states are registered implicitly, which cannot make states
   * unreachable, so no rebuild is required.
   *
   * @param source
   *     the source state of the edge
   * @param valuations
   *     the set of valuations labelling the edge
   * @param edge
   *     the edge to add
   * @throws NullPointerException
   *     if the source state or the edge is {@code null}
   */
  @Override
  public void addEdge(S source, BddSet valuations, Edge<? extends S> edge) {
    cachedTrees.remove(makeUnique(source));
    edgeMapInternal(source).merge(makeUnique(edge), valuations, BddSet::union);
  }

  /**
   * Restricts the valuations of all edges leading to the given destination state to the complement
   * of the given valuations, and removes the edges whose valuations became empty. Removing an edge
   * to a different state marks the automaton for a rebuild.
   *
   * @param source
   *     the source state of the edges
   * @param valuations
   *     the valuations on which the edges should be removed
   * @param destination
   *     the destination state of the edges
   * @throws IllegalArgumentException
   *     if the source state is not present in the automaton
   */
  @Override
  public void removeEdge(S source, BddSet valuations, S destination) {
    writeMode();

    BddSet complement = valuations.complement();
    boolean edgeRemoved = edgeMapInternal(source).entrySet().removeIf(entry -> {
      if (!destination.equals(entry.getKey().successor())) {
        return false;
      }

      BddSet edgeValuation = entry.getValue().intersection(complement);
      entry.setValue(edgeValuation);
      return edgeValuation.isEmpty();
    });

    // Rebuild transition table only if the removed edge is not a self-loop and something was
    // removed.
    if (!source.equals(destination) && edgeRemoved) {
      state = State.WRITE_REBUILD;
    }
  }

  /**
   * Applies the given function to every edge of the given states. A {@code null} result removes the
   * edge, and any edge that is replaced by an edge to a new successor marks the automaton for a
   * rebuild.
   *
   * @param states
   *     the states whose outgoing edges are updated
   * @param f
   *     the function computing the replacement of an edge from its source and the old edge
   */
  @Override
  public void updateEdges(Set<? extends S> states, BiFunction<? super S, Edge<S>, Edge<S>> f) {
    writeMode();

    for (S state : states) {
      Map<Edge<S>, BddSet> map = edgeMapInternal(state);
      Map<Edge<S>, BddSet> secondMap = new HashMap<>();

      map.entrySet().removeIf(entry -> {
        Edge<S> oldEdge = entry.getKey();
        Edge<S> newEdge = f.apply(state, oldEdge);

        if (newEdge == null) {
          if (!state.equals(oldEdge.successor())) {
            // Rebuild transition table only if the removed edge is not a self-loop.
            this.state = State.WRITE_REBUILD;
          }

          return true;
        }

        if (oldEdge.equals(newEdge)) {
          return false;
        }

        if (!oldEdge.successor().equals(newEdge.successor())) {
          // There is a new successor, thus the reachable state set might have changed.
          this.state = State.WRITE_REBUILD;
        }

        newEdge = makeUnique(newEdge);
        secondMap.merge(newEdge, entry.getValue(), BddSet::union);
        return true;
      });

      secondMap.forEach((edge, valuations) -> map.merge(edge, valuations, BddSet::union));
    }
  }

  /**
   * Applies the given function to every edge of the automaton, with the same semantics as {@link
   * #updateEdges(java.util.Set, java.util.function.BiFunction)}.
   *
   * @param updater
   *     the function computing the replacement of an edge from its source and the old edge
   */
  @Override
  public void updateEdges(BiFunction<S, Edge<S>, Edge<S>> updater) {
    updateEdges(transitions.keySet(), updater);
  }

  // Misc.

  @Override
  public BddSetFactory factory() {
    return valuationSetFactory;
  }

  /**
   * Brings the automaton back into the read mode, discarding the cached transition trees and, after
   * a mutation that could have made states unreachable, rebuilding the transition table from the
   * states reachable from the initial states.
   *
   * <p>The states that are not reachable anymore are dropped from the automaton.
   */
  @Override
  public void trim() {
    cachedTrees.clear();

    if (state != State.WRITE_REBUILD) {
      state = State.READ;
      return;
    }

    state = State.READ;
    Set<S> exploredStates = new HashSet<>(initialStates());
    Deque<S> workQueue = new ArrayDeque<>(exploredStates);

    Map<S, Map<Edge<S>, BddSet>> oldTransitions = transitions;
    transitions = new IdentityHashMap<>(oldTransitions.size());
    uniqueStates = new HashMap<>(uniqueStates.size());

    // Ensure that the initial states are in the unique map.
    initialStates.forEach(this::makeUnique);

    while (!workQueue.isEmpty()) {
      S state = workQueue.remove();
      oldTransitions.get(state).forEach((edge, valuationSet) -> {
        addEdge(state, valuationSet, edge);

        if (exploredStates.add(edge.successor())) {
          workQueue.add(edge.successor());
        }
      });
    }

    logger.log(Level.FINEST, "Cleared {0} states", oldTransitions.size() - transitions.size());
    verify(state == State.READ, "Concurrent modification.");
  }

  @VisibleForTesting
  boolean checkConsistency() {
    checkState(transitions.keySet().containsAll(initialStates));
    checkState(transitions.keySet().equals(uniqueStates.keySet()));

    Multimap<S, S> successors = HashMultimap.create();
    Multimap<S, S> predecessors = HashMultimap.create();

    // No "outgoing" edges
    transitions.forEach((state, edges) -> {
      Set<S> successorStates = Edges.successors(edges.keySet());
      checkState(transitions.keySet().containsAll(successorStates));
      successors.putAll(state, successorStates);
      for (S successor : successorStates) {
        predecessors.put(successor, state);
      }
    });

    return true;
  }

  private void readMode() {
    checkState(state == State.READ, "trim() must be called.");
  }

  private void writeMode() {
    if (state == State.READ) {
      state = State.WRITE;
    }
  }

  private Map<Edge<S>, BddSet> edgeMapInternal(S state) {
    S uniqueState = uniqueStates.get(Objects.requireNonNull(state));
    checkArgument(uniqueState != null, "State %s not in automaton", state);
    Map<Edge<S>, BddSet> successors = transitions.get(uniqueState);
    assert successors.values().stream().noneMatch(BddSet::isEmpty);
    return successors;
  }

  private S makeUnique(S state) {
    Objects.requireNonNull(state);

    S uniqueState = uniqueStates.putIfAbsent(state, state);
    if (uniqueState == null) {
      transitions.put(state, new LinkedHashMap<>());
      return state;
    }

    assert transitions.containsKey(uniqueState) :
      String.format("Inconsistent mapping for %s", uniqueState);
    return uniqueState;
  }

  @SuppressWarnings("unchecked")
  private Edge<S> makeUnique(Edge<? extends S> edge) {
    S successor = edge.successor();
    S uniqueSuccessor = makeUnique(successor);

    Edge<S> castedEdge = (Edge<S>) edge;
    return successor == uniqueSuccessor // NOPMD
      ? castedEdge
      : castedEdge.withSuccessor(uniqueSuccessor);
  }

  /**
   * Creates an empty automaton over the given atomic propositions with the given acceptance
   * condition, on top of the default {@link BddSetFactory}.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param <S> The states of the automaton.
   * @param <A> The acceptance condition of the automaton.
   *
   * @return an empty automaton with the specified parameters
   */
  public static <S, A extends EmersonLeiAcceptance> HashMapAutomaton<S, A> create(
    List<String> atomicPropositions,
    A acceptance) {

    return new HashMapAutomaton<>(
      atomicPropositions,
      FactorySupplier.defaultSupplier().getBddSetFactory(),
      acceptance);
  }

  /**
   * Creates an empty automaton over the given atomic propositions with the given acceptance
   * condition, on top of the given {@link BddSetFactory}.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param vsFactory
   *     the factory the sets of valuations of the automaton belong to
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param <S> The states of the automaton.
   * @param <A> The acceptance condition of the automaton.
   *
   * @return an empty automaton with the specified parameters
   */
  public static <S, A extends EmersonLeiAcceptance> HashMapAutomaton<S, A> create(
    List<String> atomicPropositions,
    BddSetFactory vsFactory,
    A acceptance) {

    return new HashMapAutomaton<>(atomicPropositions, vsFactory, acceptance);
  }

  /**
   * Copies the given automaton into a fresh {@link HashMapAutomaton}, traversing it with a
   * work-list so that on-the-fly generated automata are explored only once, and trims the result.
   *
   * @param source
   *     the automaton to copy
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return a mutable copy of the given automaton
   */
  public static <S, A extends EmersonLeiAcceptance> HashMapAutomaton<S, A> copyOf(
    Automaton<S, A> source) {
    HashMapAutomaton<S, A> target = new HashMapAutomaton<>(
      source.atomicPropositions(), source.factory(), source.acceptance());

    source.initialStates().forEach(target::addInitialState);
    // Use a work-list algorithm in case source is an on-the-fly generated automaton.
    Deque<S> workList = new ArrayDeque<>(source.initialStates());
    Set<S> visited = new HashSet<>(workList);

    while (!workList.isEmpty()) {
      S state1 = workList.remove();
      target.addState(state1);
      source.edgeMap(state1).forEach((x, y) -> {
        target.addEdge(state1, y, x);
        if (visited.add(x.successor())) {
          workList.add(x.successor());
        }
      });
    }

    target.trim();
    assert source.states().equals(target.states());
    return target;
  }

  /**
   * Returns the outgoing edges of the given state whose valuation set contains the given valuation,
   * as a filtered view on the edge map.
   *
   * @param state
   *     the source state of the transitions
   * @param valuation
   *     the valuation labelling the transitions
   * @return the set of outgoing edges, which is empty if the state has no successor under {@code
   *     valuation}
   * @throws IllegalStateException
   *     if the automaton was modified since the last call to {@link #trim()}
   * @throws IllegalArgumentException
   *     if the state is not present in the automaton
   */
  @Override
  public Set<Edge<S>> edges(S state, BitSet valuation) {
    return Maps.filterValues(edgeMap(state), x -> x.contains(valuation)).keySet();
  }

  private enum State {
    READ, // Read operations are allowed.
    WRITE, // Write operation happened, but no rebuild is required.
    WRITE_REBUILD // Write operation happened and a rebuild is required.
  }
}

