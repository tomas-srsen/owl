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

import com.google.common.collect.Iterables;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.acceptance.OmegaAcceptanceCast;
import owl.automaton.edge.Edge;
import owl.automaton.edge.Edges;
import owl.bdd.BddSet;
import owl.bdd.BddSetFactory;
import owl.bdd.MtBdd;

/**
 * An automaton over infinite words.
 *
 * <p>This is the base interface for reading an automaton: it represents the transition relation
 * with an optional symbolic encoding of the valuations (see {@link #edgeTree(Object)}), and
 * implementations may compute the transitions on demand. If mutation is required, either the
 * {@link MutableAutomaton} interface or an on-the-fly view from {@link Views} can be used.
 *
 * <p>The methods of this interface always refer to the set of states reachable from the initial
 * states, i.e., {@link #states()} and {@link #predecessors(Object)} only see the states reachable
 * from the initial ones.
 *
 * <p>All methods throw an {@link IllegalArgumentException} on a best-effort basis if they detect
 * that a state given as an argument is not reachable from the initial states. Note that this
 * behavior cannot be guaranteed, as it is, generally speaking, expensive to check this for
 * on-the-fly constructed automata. Therefore, it would be wrong to write a program that depends on
 * this exception for its correctness: it should only be used to detect bugs.
 *
 * @param <S> the type of the states of the automaton
 * @param <A> the type of the omega-acceptance condition of the automaton
 */
public interface Automaton<S, A extends EmersonLeiAcceptance> {

  // Parameters

  /**
   * Returns the acceptance condition of this automaton.
   *
   * @return the acceptance condition of this automaton
   */
  A acceptance();

  /**
   * Returns the atomic propositions that are interpreted on the valuations labelling the
   * transitions of this automaton.
   *
   * <p>The order of the list fixes how a {@link java.util.BitSet} valuation is read: its {@code
   * i}-th bit stands for the {@code i}-th atomic proposition, and only sets produced by {@link
   * #factory()} may be used to query transitions. The list contains no duplicates.
   *
   * @return the ordered list of atomic propositions of this automaton
   */
  List<String> atomicPropositions();

  /**
   * Returns the factory of the symbolic representation of the edge valuations. Only valuation
   * sets created by this factory may be used to query the transitions of this automaton.
   *
   * @return the factory the valuation sets of this automaton belong to
   */
  BddSetFactory factory();

  // States

  /**
   * Returns the unique initial state of this automaton.
   *
   * <p>The default implementation pulls the first element of {@link #initialStates()} and
   * therefore throws a {@link java.util.NoSuchElementException} if there is no initial state at
   * all.
   *
   * @return the unique initial state
   *
   * @throws java.util.NoSuchElementException
   *     If there is no initial state.
   *
   * @throws IllegalStateException
   *     If there are multiple initial states.
   *
   * @see #initialStates()
   */
  default S initialState() {
    Iterator<S> iterator = initialStates().iterator();
    S first = iterator.next();

    if (!iterator.hasNext()) {
      return first;
    }

    throw new IllegalStateException("Multiple initial states: " + initialStates());
  }

  /**
   * Returns the set of initial states, which can potentially be empty.
   *
   * @return the set of initial states
   */
  Set<S> initialStates();

  /**
   * Returns the set of all states reachable from the initial states.
   *
   * @return the set of all reachable states
   */
  Set<S> states();

  // Transition function - Single

  /**
   * Returns the successor edges of the specified {@code state} under the given {@code valuation}.
   *
   * @param state
   *     The starting state of the transition.
   * @param valuation
   *     The valuation.
   *
   * @return The successor edges, possibly empty.
   */
  Set<Edge<S>> edges(S state, BitSet valuation);

  /**
   * Returns a successor edge of the specified {@code state} under the given {@code valuation}.
   *
   * <p>If the state has several successor edges under the valuation, an arbitrary one of them is
   * returned; use {@link #edges(Object, BitSet)} to obtain all of them.
   *
   * @param state
   *     The starting state of the transition.
   * @param valuation
   *     The valuation.
   *
   * @return A successor edge or {@code null} if none.
   *
   * @see #edgeMap(Object)
   */
  @Nullable
  default Edge<S> edge(S state, BitSet valuation) {
    return Iterables.getFirst(edges(state, valuation), null);
  }

  /**
   * Returns all successor edges of the specified {@code state} under any valuation.
   *
   * @param state
   *     The starting state of the edges.
   *
   * @return The set of edges originating from {@code state}
   */
  default Set<Edge<S>> edges(S state) {
    return edgeTree(state).flatValues();
  }

  // Transition function - Symbolic versions

  /**
   * Returns a map from every outgoing edge of the specified {@code state} to the set of valuations
   * labelling it.
   *
   * @param state
   *     The state.
   *
   * @return All labelled edges of the state.
   */
  Map<Edge<S>, BddSet> edgeMap(S state);

  /**
   * Returns the transition relation of the specified {@code state} as a decision tree that
   * branches on the atomic propositions, with sets of edges as leaves.
   *
   * @param state
   *    The state.
   * @return A tree.
   */
  MtBdd<Edge<S>> edgeTree(S state);

  // Derived state functions

  /**
   * Returns the successors of the specified {@code state} under the given {@code valuation}.
   *
   * @param state
   *     The starting state of the transition.
   * @param valuation
   *     The valuation.
   *
   * @return The successor set.
   */
  default Set<S> successors(S state, BitSet valuation) {
    return Edges.successors(edges(state, valuation));
  }

  /**
   * Returns a successor of the specified {@code state} under the given {@code valuation}.
   *
   * <p>If the state has several successors under the valuation, an arbitrary one of them is
   * returned; use {@link #successors(Object, BitSet)} to obtain all of them.
   *
   * @param state
   *     The starting state of the transition.
   * @param valuation
   *     The valuation.
   *
   * @return A successor or {@code null} if none.
   */
  @Nullable
  default S successor(S state, BitSet valuation) {
    return Iterables.getFirst(successors(state, valuation), null);
  }

  /**
   * Returns all successors of the specified {@code state}.
   *
   * @param state
   *     The starting state of the transition.
   *
   * @return The successor set.
   */
  default Set<S> successors(S state) {
    return Edges.successors(edges(state));
  }

  /**
   * Returns the predecessors of the specified {@code successor}.
   *
   * @param successor
   *     The successor for which the predecessor set needs to be computed.
   *
   * @return The predecessor set.
   */
  default Set<S> predecessors(S successor) {
    Set<S> predecessors = new HashSet<>();

    for (S state : states()) {
      if (successors(state).contains(successor)) {
        predecessors.add(state);
      }
    }

    return predecessors;
  }

  // Properties

  /**
   * Checks a structural property of this automaton, as defined by the constants of {@link
   * Property}.
   *
   * <p>The default implementation explores the whole automaton: completeness and determinism are
   * derived from the state sets computed by {@link AutomatonUtil}, and {@code LIMIT_DETERMINISTIC}
   * is answered by attempting a split of the automaton with {@link AutomatonUtil#ldbaSplit} —
   * which is only possible for a generalized Büchi acceptance condition, so every other condition
   * is answered with {@code false}. Implementations that cache their transition relation, such as
   * {@link AbstractMemoizingAutomaton}, override this method and memoize the computed answers.
   *
   * @param property
   *     the property to check
   * @return true if this automaton satisfies the given property
   */
  default boolean is(Property property) {
    switch (property) {
      case COMPLETE:
        return !initialStates().isEmpty() && AutomatonUtil.getIncompleteStates(this).isEmpty();

      case DETERMINISTIC:
        return initialStates().size() <= 1 && is(Property.SEMI_DETERMINISTIC);

      case SEMI_DETERMINISTIC:
        return AutomatonUtil.getNondeterministicStates(this).isEmpty();

      case LIMIT_DETERMINISTIC:
        if (acceptance() instanceof GeneralizedBuchiAcceptance) {
          return AutomatonUtil.ldbaSplit(
            OmegaAcceptanceCast.cast(this, GeneralizedBuchiAcceptance.class)).isPresent();
        }

        return false;

      default:
        throw new UnsupportedOperationException("Property detection for " + property
          + " is not implemented");
    }
  }

  /**
   * The structural properties of an automaton that can be queried by {@link
   * Automaton#is(Property)}.
   *
   * <p>Each constant defines its own notion in its documentation.
   */
  enum Property {

    /**
     * An automaton is complete if there is at least one initial state and every state has at least
     * one successor for each letter of the alphabet.
     */
    COMPLETE,

    /**
     * An automaton is deterministic if there is at most one initial state and every state has at
     * most one outgoing edge for each letter of the alphabet.
     */
    DETERMINISTIC,

    /**
     * An automaton is semi-deterministic if every state has at most one outgoing edge for each
     * letter of the alphabet.
     */
    SEMI_DETERMINISTIC,

    /**
     * An automaton is limit-deterministic if it has a generalized Büchi acceptance condition and
     * the part reachable from its accepting components — the strongly connected components with
     * an accepting cycle — is deterministic. Thus all accepting runs are eventually trapped
     * within a subset of the states that have a deterministic transition relation.
     *
     * <p>The property is checked by {@link AutomatonUtil#ldbaSplit}, which is only attempted for
     * generalized Büchi conditions; for every other acceptance condition the answer is {@code
     * false}.
     */
    LIMIT_DETERMINISTIC
  }
}
