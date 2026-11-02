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

import java.util.BitSet;
import java.util.Collection;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.edge.Edge;
import owl.bdd.BddSet;

/**
 * A mutable automaton, extending the read-only {@link Automaton} interface with operations that
 * change the initial states, the state set, and the transition relation.
 *
 * <p>The {@link Automaton} interface guarantees that its methods only see the states reachable
 * from the initial states. Some operations of this interface can invalidate that guarantee by
 * making states unreachable; after any operation from the first list below, {@link #trim()} has
 * to be called before the automaton is used as an {@link Automaton} again. The operations of the
 * second list cannot shrink the reachable part, so calling {@link #trim()} afterwards has no
 * effect and is not required.
 *
 * <p>Methods that <em>do</em> require calling {@link #trim()} afterwards:
 *
 * <ul>
 * <li>{@link MutableAutomaton#initialStates(Collection)}
 * <li>{@link MutableAutomaton#removeInitialState(Object)}
 * <li>{@link MutableAutomaton#addState(Object)}
 * <li>{@link MutableAutomaton#removeState(Object)}
 * <li>{@link MutableAutomaton#removeStateIf(Predicate)}
 * <li>{@link MutableAutomaton#removeEdge(Object, BitSet, Object)}
 * <li>{@link MutableAutomaton#removeEdge(Object, BddSet, Object)}
 * <li>{@link MutableAutomaton#updateEdges(BiFunction)}
 * <li>{@link MutableAutomaton#updateEdges(Set, BiFunction)}
 * </ul>
 *
 * <p>Methods that <em>do not</em> require calling {@link #trim()} afterwards:
 *
 * <ul>
 * <li>{@link MutableAutomaton#acceptance(EmersonLeiAcceptance)}
 * <li>{@link MutableAutomaton#updateAcceptance(Function)}
 * <li>{@link MutableAutomaton#addInitialState(Object)}
 * <li>{@link MutableAutomaton#addEdge(Object, BitSet, Edge)}
 * <li>{@link MutableAutomaton#addEdge(Object, BddSet, Edge)}
 * <li>{@link MutableAutomaton#trim()}
 * </ul>
 *
 * @param <S> the type of the states of the automaton
 * @param <A> the type of the omega-acceptance condition of the automaton
 */
public interface MutableAutomaton<S, A extends EmersonLeiAcceptance> extends Automaton<S, A> {

  // Acceptance

  /**
   * Replaces the acceptance condition of this automaton.
   *
   * <p>The transition relation is not adjusted, so the caller has to ensure that the colours
   * occurring on the edges are meaningful for the new condition. Calling {@link #trim()} afterwards
   * is not required.
   *
   * @param acceptance
   *     the new acceptance condition of the automaton
   */
  void acceptance(A acceptance);

  /**
   * Replaces the acceptance condition by the result of applying the given function to the current
   * acceptance condition, i.e., by {@code acceptance(updater.apply(acceptance()))}.
   *
   * @param updater
   *     the function computing the new acceptance condition from the current one
   */
  default void updateAcceptance(Function<? super A, ? extends A> updater) {
    acceptance(updater.apply(acceptance()));
  }


  // Initial states

  /**
   * Sets the set of initial states of the automaton.
   *
   * @param initialStates
   *     The new set of initial states (potentially empty)
   */
  void initialStates(Collection<? extends S> initialStates);

  /**
   * Adds an initial state to the automaton.
   *
   * @param initialState
   *     The added initial state.
   */
  void addInitialState(S initialState);

  /**
   * Removes the given state from the set of initial states, if it is present.
   *
   * <p>Removing an initial state can make states unreachable, so {@link #trim()} must be called
   * before this automaton is used as an {@link Automaton}.
   *
   * @param state
   *     the state that stops being initial
   */
  void removeInitialState(S state);


  // States

  /**
   * Adds a {@code state} without outgoing edges to the set of states. If the state is already
   * present, nothing is changed.
   *
   * @param state The state to be added.
   *
   */
  void addState(S state);

  /**
   * Removes a state and all transitions involving it from the automaton. If the automaton does not
   * contain the specified state, nothing is changed.
   *
   * @param state The state to be removed.
   */
  default void removeState(S state) {
    removeStateIf(state::equals);
  }

  /**
   * Removes every state satisfying the given predicate, together with all transitions involving
   * a removed state.
   *
   * @param states The predicate selecting the states to be removed.
   *
   */
  void removeStateIf(Predicate<? super S> states);


  // Transition function

  /**
   * Adds a transition from the {@code source} state under {@code valuation}.
   *
   * @param source
   *     The source state. If it is not present yet, it gets added to the automaton.
   * @param valuation
   *     The valuation under which this transition is possible.
   * @param edge
   *     The respective edge, containing destination and acceptance information. If the successor
   *     is not already present, it gets added to the transition table.
   */
  default void addEdge(S source, BitSet valuation, Edge<? extends S> edge) {
    addEdge(source, factory().of(valuation, atomicPropositions().size()), edge);
  }

  /**
   * Adds transitions from the {@code source} state under {@code valuations}.
   *
   * @param source
   *     The source state. If it is not present yet, it gets added to the automaton.
   * @param valuations
   *     The valuations under which this transition is possible.
   * @param edge
   *     The respective edge, containing destination and acceptance information.
   */
  void addEdge(S source, BddSet valuations, Edge<? extends S> edge);

  /**
   * Removes all transitions from {@code source} under {@code valuation} to {@code destination}.
   *
   * @param source
   *     The source state.
   * @param valuation
   *     The valuation.
   * @param destination
   *     The destination state, which does not have to be present in the automaton.
   *
   * @throws IllegalArgumentException
   *     If {@code source} is not present in the automaton.
   *
   * @see #removeEdge(Object, BddSet, Object)
   */
  default void removeEdge(S source, BitSet valuation, S destination) {
    removeEdge(source, factory().of(valuation, atomicPropositions().size()), destination);
  }

  /**
   * Removes all transitions from {@code source} under {@code valuations} to {@code destination}.
   *
   * @param source
   *     The source state.
   * @param valuations
   *     The valuations.
   * @param destination
   *     The destination state, which does not have to be present in the automaton.
   *
   * @throws IllegalArgumentException
   *     If {@code source} is not present in the automaton.
   */
  void removeEdge(S source, BddSet valuations, S destination);

  /**
   * Remaps each outgoing edge of the specified {@code states} according to {@code updater}.
   *
   * <p> The function is allowed to return {@code null} which indicates that the edge should be
   * removed. Requires all {@code states} to be present in the automaton.</p>
   *
   * @param states
   *     The states whose outgoing edges are to be remapped.
   * @param updater
   *     The remapping function. The updater needs to be stateless, since it might be called with
   *     unreachable states.
   *
   * @throws IllegalArgumentException
   *     If any state of {@code states} is not present in the automaton.
   */
  void updateEdges(Set<? extends S> states, BiFunction<? super S, Edge<S>, Edge<S>> updater);

  /**
   * Remaps each edge of the automaton according to {@code updater}.
   *
   * <p>The function is allowed to return {@code null} which indicates that the edge should be
   * removed.</p>
   *
   * @param updater
   *     The remapping function. The updater needs to be stateless, since it might be called with
   *     unreachable states.
   *
   * @see #updateEdges(Set, BiFunction)
   */
  void updateEdges(BiFunction<S, Edge<S>, Edge<S>> updater);

  /**
   * Removes unreachable states and adjust internal data structures after mutation.
   */
  void trim();
}
