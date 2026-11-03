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

package owl.automaton.algorithm.simulations;

import com.google.auto.value.AutoValue;
import java.util.BitSet;
import java.util.List;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.collections.BitSet2;
import owl.game.Game;

/**
 * The state representations shared by the simulation games of this package.
 */
public class SimulationStates {
  private SimulationStates() {}

  /**
   * A state of the lookahead direct simulation game, holding the current state of both players and,
   * in a state of Duplicator, the sequence of moves Spoiler has committed to.
   */
  @AutoValue
  public abstract static class LookaheadSimulationState<S>
    extends SimulationType.SimulationState {
    /**
     * Returns the automaton state Spoiler, the player controlling the odd states, currently sits
     * on.
     */
    public abstract S odd();

    /**
     * Returns the automaton state Duplicator, the player controlling the even states, currently
     * sits on.
     */
    public abstract S even();

    /**
     * Returns the sequence of transitions Spoiler committed to in the current round, which is empty
     * in a state of Spoiler.
     */
    public abstract List<Transition<S>> moves();

    static <S> LookaheadSimulationState<S> of(S odd, S even) {
      return new AutoValue_SimulationStates_LookaheadSimulationState<>(
        Game.Owner.PLAYER_1, odd, even, List.of()
      );
    }

    static <S> LookaheadSimulationState<S> of(S odd, S even, List<Transition<S>> buf) {
      return new AutoValue_SimulationStates_LookaheadSimulationState<>(
        Game.Owner.PLAYER_2, odd, even, buf
      );
    }

    /**
     * Prints whose turn it is, the states of the two players and, where any were made, the recorded
     * moves.
     *
     * @return this game state as a string
     */
    @Override
    public String toString() {
      return (owner().isOdd() ? "O: " : "E: ")
        + odd()
        + '|'
        + even()
        + (moves().isEmpty() ? "" : moves().toString());
    }

    /**
     * Tests whether the recorded moves form a run of the given automaton starting in the state of
     * Spoiler, where each move is classified by {@link Transition#isValid}.
     *
     * @param aut
     *     the automaton to check the moves against
     * @return true if every recorded move is a transition of the automaton following the previous
     *     one
     */
    public boolean isValid(Automaton<S, BuchiAcceptance> aut) {
      boolean out = true;
      S current = odd();
      // tests for each move whether it conforms to the given automaton's transition relation
      for (var move : moves()) {
        out &= move.isValid(current, aut);
        current = move.target();
      }
      return out;
    }

    /**
     * Returns true if one of the recorded moves of Spoiler traverses an accepting edge.
     */
    public boolean flag() {
      return moves()
        .stream()
        .anyMatch(Transition::flag);
    }
  }

  /**
   * Holds all information necessary to implement forward multipebble simulations.
   * It contains a pebble controlled by Spoiler, a multipebble (i.e. a collection of pebbles)
   * controlled by Duplicator as well as a valuation chosen by Spoiler.
   *
   * @param <S>
   *     the type of state of the underlying automaton
   */
  @AutoValue
  public abstract static class MultipebbleSimulationState<S>
    extends SimulationType.SimulationState {
    /**
     * Returns the pebble of Spoiler.
     */
    public abstract Pebble<S> odd();

    /**
     * Returns the pebbles of Duplicator.
     */
    public abstract MultiPebble<S> even();

    // using an integer instead of a BitSet here is a hacky solution designed to bypass some
    // limitations that AutoValue has with storing BitSets.
    /**
     * Returns the valuation Spoiler chose, encoded as an integer, which is negative in a state of
     * Spoiler.
     *
     * <p>The value is stored as an integer because AutoValue does not accept {@link
     * java.util.BitSet} as a property.
     */
    public abstract int valuation();

    static <S> MultipebbleSimulationState<S> of(Pebble<S> odd, MultiPebble<S> even) {
      return new AutoValue_SimulationStates_MultipebbleSimulationState<>(
        Game.Owner.PLAYER_1, odd, even, -1
      );
    }

    static <S> MultipebbleSimulationState<S> of(Pebble<S> odd, MultiPebble<S> even,
                                                BitSet val) {
      return new AutoValue_SimulationStates_MultipebbleSimulationState<>(
        Game.Owner.PLAYER_2, odd, even, BitSet2.toInt(val)
      );
    }

    /**
     * Prints whose turn it is, the pebbles of the two players and the valuation.
     *
     * @return this game state as a string
     */
    @Override
    public String toString() {
      return (owner().isOdd() ? "O: " : "E: ")
        + odd()
        + '|'
        + even()
        + ' '
        + valuation();
    }
  }
}
