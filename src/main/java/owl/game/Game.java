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

package owl.game;

import com.google.common.collect.Iterables;
import com.google.common.collect.Sets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import owl.automaton.Automaton;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.collections.Collections3;
import owl.game.output.AigConsumer;
import owl.game.output.AigFactory;
import owl.game.output.AigPrintable;
import owl.game.output.LabelledAig;

/**
 * A two-player game of infinite duration played on the graph of an automaton.
 *
 * <p>Every state belongs to exactly one of the two players, who alternate in moving a token along
 * the edges. {@link Owner#PLAYER_1} moves first and tries to violate the acceptance condition,
 * {@link Owner#PLAYER_2} tries to satisfy it; consequently a game is winning for player 2 exactly
 * when the corresponding specification is realizable. Games are complete: every state has a
 * successor for every move of its owner.
 *
 * <p>Besides the automaton interface a game exposes the owner of a state, the variables each player
 * controls, and the moves available at a state. Use {@link
 * owl.game.GameViews#split(owl.automaton.Automaton, java.util.Collection)} to turn an automaton
 * into a game by partitioning its atomic propositions.
 */
public interface Game<S, A extends EmersonLeiAcceptance> extends Automaton<S, A>, AigPrintable {

  /**
   * Returns the one-step attractor of the given set for the given player.
   *
   * <p>Contains the predecessors of the set that the player either controls or over which the
   * opponent has no move leaving the set; the given states themselves are excluded.
   *
   * @param states
   *     the target set
   * @param owner
   *     the player attracting to it
   *
   * @return the newly attracted states
   */
  default Set<S> getAttractor(Collection<S> states, Owner owner) {
    // Does not contain the states itself.
    Set<S> attractor = new HashSet<>();

    // Add states that owner controls;
    for (S predecessor : predecessors(states)) {
      if (owner == owner(predecessor) || states.containsAll(successors(predecessor))) {
        attractor.add(predecessor);
      }
    }

    return attractor;
  }

  /**
   * Returns the attractor of the given set for the given player, iterated to a fixpoint.
   *
   * @param states
   *     the target set
   * @param owner
   *     the player attracting to it
   *
   * @return the target set together with all states the player can force into it
   */
  default Set<S> getAttractorFixpoint(Collection<S> states, Owner owner) {
    Set<S> attractor = new HashSet<>(states);
    boolean continueIteration = true;

    while (continueIteration) {
      continueIteration = attractor.addAll(getAttractor(attractor, owner));
    }

    return attractor;
  }

  /**
   * Returns the player that decides about the successor of the given state.
   */
  Owner owner(S state);

  /**
   * Returns the states owned by the given player.
   */
  default Set<S> states(Owner owner) {
    return Sets.filter(states(), x -> owner(x) == owner);
  }

  /**
   * Returns the valuation of the variables of the given owner that is associated with this state,
   * as the set of indices into {@link #variables(Owner)} that are set.
   *
   * @param state
   *     the state to inspect
   * @param owner
   *     the player whose variables are of interest
   */
  BitSet choice(S state, Owner owner);

  /**
   * Encodes the game as a sequential circuit and hands it to the given consumer.
   *
   * <p>States and inputs of the owner are represented by latches and inputs respectively, while the
   * latch and output functions are the disjunctions of the valuations enabling a transition. Only
   * defined for complete games with a single initial state.
   */
  @Override
  default void feedTo(AigConsumer consumer) {
    List<String> inputNames = variables(Owner.PLAYER_1);
    List<String> outputNames = variables(Owner.PLAYER_2);

    AigFactory factory = new AigFactory();
    inputNames.forEach(consumer::addInput);

    // how many latches will we need?
    int nStates = states(Owner.PLAYER_2).size();
    int nLatches = (int) Math.ceil(Math.log(nStates) / Math.log(2));

    // create mapping from states to bitsets of latches + inputs
    // where the input bits are always set to 0
    Map<S, BitSet> encoding = new HashMap<>();
    int iState = inputNames.size() + 1;

    for (S state : states(Owner.PLAYER_2)) {
      int value = iState;
      int index = inputNames.size();
      BitSet b = new BitSet(inputNames.size() + nLatches);
      while (value != 0) {
        if (value % 2 != 0) {
          b.set(index);
        }
        index++;
        value >>>= 1;
      }
      encoding.put(state, b);
      iState += 1;
    }

    // create a list of LabelledAig for the latches and outputs
    List<LabelledAig> latches = new ArrayList<>(
      Collections.nCopies(nLatches, factory.getFalse()));
    List<LabelledAig> outputs = new ArrayList<>(
      Collections.nCopies(outputNames.size(), factory.getFalse()));

    // iterate through labelled edges to create latch and output formulas
    for (S player2State : states(Owner.PLAYER_2)) {
      BitSet stateAndInput = owl.collections.BitSet2.copyOf(encoding.get(player2State));
      stateAndInput.or(choice(player2State, Owner.PLAYER_1));
      LabelledAig stateAndInputAig = factory.cube(stateAndInput);

      // for all set indices in the output valuation
      // we update their transition function
      choice(player2State, Owner.PLAYER_2).stream().forEach(
        i -> outputs.set(i, factory.disjunction(outputs.get(i), stateAndInputAig)));

      // we do the same for all set indices in the representation
      // of the successor state
      encoding.get(Iterables.getOnlyElement(successors(player2State))).stream().forEach(
        i -> latches.set(i, factory.disjunction(latches.get(i), stateAndInputAig)));
    }

    // we finish adding the information to the consumer
    for (LabelledAig a : latches) {
      consumer.addLatch("", a);
    }

    Collections3.forEachPair(outputNames, outputs, consumer::addOutput);
  }

  /**
   * Returns the predecessors of the given state that belong to the given player.
   *
   * @param state
   *     the state to take the predecessors of
   * @param owner
   *     the player the predecessors have to belong to
   * @return the predecessors of {@code state} owned by {@code owner}
   */
  default Set<S> predecessors(S state, Owner owner) {
    return predecessors(Set.of(state), owner);
  }

  /**
   * Returns the union of the predecessors of all given states.
   */
  default Set<S> predecessors(Iterable<S> states) {
    Set<S> predecessors = new HashSet<>();
    states.forEach(x -> predecessors.addAll(predecessors(x)));
    return predecessors;
  }

  /**
   * Returns the predecessors of all given states that belong to the given player.
   *
   * @param state
   *     the states to take the predecessors of
   * @param owner
   *     the player the predecessors have to belong to
   * @return the predecessors of {@code state} owned by {@code owner}
   */
  default Set<S> predecessors(Iterable<S> state, Owner owner) {
    return Sets.filter(predecessors(state), x -> owner == owner(x));
  }

  /**
   * Returns the successors of the given state that belong to the given player.
   *
   * @param state
   *     the state to take the successors of
   * @param owner
   *     the player the successors have to belong to
   * @return the successors of {@code state} owned by {@code owner}
   */
  default Set<S> successors(S state, Owner owner) {
    return successors(Set.of(state), owner);
  }

  /**
   * Returns the union of the successors of all given states.
   */
  default Set<S> successors(Iterable<S> states) {
    Set<S> successors = new HashSet<>();
    states.forEach(x -> successors.addAll(successors(x)));
    return successors;
  }

  /**
   * Returns the successors of all given states that belong to the given player.
   *
   * @param states
   *     the states to take the successors of
   * @param owner
   *     the player the successors have to belong to
   * @return the successors of {@code states} owned by {@code owner}
   */
  default Set<S> successors(Iterable<S> states, Owner owner) {
    return Sets.filter(successors(states), x -> owner == owner(x));
  }

  /**
   * Returns the variables controlled by the given player, ordered by their index.
   */
  List<String> variables(Owner owner);

  /**
   * The two players of a game. {@link #PLAYER_1} tries to refute the acceptance condition and
   * {@link #PLAYER_2} to satisfy it; {@code PLAYER_2} is the even player of a parity game and the
   * system in the circuit encoding of {@link Game#feedTo}.
   */
  enum Owner {
    /**
     * This player wants to dissatisfy the acceptance condition.
     */
    PLAYER_1,
    /**
     * This player wants to satisfy the acceptance condition.
     */
    PLAYER_2;

    /**
     * Returns the other player.
     */
    public Owner opponent() {
      return this == PLAYER_1 ? PLAYER_2 : PLAYER_1;
    }

    /**
     * Returns true if this is {@link Owner#PLAYER_2}, the player that owns the even priorities.
     */
    public boolean isEven() {
      return PLAYER_2 == this;
    }

    /**
     * Returns true if this is {@link Owner#PLAYER_1}, the player that owns the odd priorities.
     */
    public boolean isOdd() {
      return PLAYER_1 == this;
    }
  }
}
