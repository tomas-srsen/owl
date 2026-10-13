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

import java.util.Set;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.edge.Edge;
import owl.game.Game;

/**
 * The description of a simulation game between Spoiler and Duplicator as a two-player parity game.
 *
 * <p>An implementation fixes how the two players move over a pair of automata, and {@link
 * SimulationGame} turns such a description into a game whose even winning region yields the
 * simulation relation.
 */
public interface SimulationType<S, T extends SimulationType.SimulationState> {
  /**
   * Returns the successor edges of the given game state, labelled by the parity of the move.
   *
   * @param state
   *     the game state to expand
   * @return the edges leading from the given state
   */
  Set<Edge<T>> edges(T state);

  /**
   * Returns the parity condition that decides the plays of the game.
   */
  ParityAcceptance acceptance();

  /**
   * Returns the initial game state, which corresponds to the pair of automaton states the game was
   * started from.
   */
  Set<T> initialStates();

  /**
   * A state of a simulation game, labelled by the player that moves in it.
   */
  abstract class SimulationState {
    /**
     * Returns the player that moves in this game state.
     *
     * @return the owner of this state, {@code PLAYER_1} for Spoiler and {@code PLAYER_2} for
     *     Duplicator
     */
    public abstract Game.Owner owner();
  }
}
