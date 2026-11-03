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

package owl.automaton.symbolic;

import com.google.auto.value.AutoValue;
import owl.automaton.acceptance.ParityAcceptance;
import owl.bdd.BddSet;
import owl.collections.ImmutableBitSet;

/**
 * A solver for the two-player game represented by a symbolic deterministic parity automaton.
 *
 * <p>The bundled implementation is {@link DFISymbolicDPASolver}.
 */
@FunctionalInterface
public interface SymbolicDPASolver {
  /**
   * Solves the game in which the controller resolves the given atomic propositions and the
   * environment resolves all others.
   *
   * @param dpa
   *     the deterministic parity automaton representing the game
   * @param controlledAps
   *     the indices of the atomic propositions controlled by the controller
   * @return the winner of the game, its winning region, and the corresponding strategy or
   *     counter-strategy
   */
  Solution solve(SymbolicAutomaton<? extends ParityAcceptance> dpa, ImmutableBitSet controlledAps);

  @AutoValue
  abstract class Solution {
    /**
     * Returns the player that wins the game from the initial states.
     */
    public abstract Winner winner();

    /**
     * Returns the set of states from which the winner can maintain its winning condition.
     */
    public abstract BddSet winningRegion();

    /**
     * Returns the winning region of the winner restricted to the moves its strategy prescribes.
     */
    public abstract BddSet strategy();

    static Solution of(Winner winner, BddSet winningRegion, BddSet strategy) {
      return new AutoValue_SymbolicDPASolver_Solution(winner, winningRegion, strategy);
    }

    /**
     * The player that wins the game.
     */
    public enum Winner {
      /**
       * The player resolving the controlled atomic propositions.
       */
      CONTROLLER,
      /**
       * The player resolving the remaining atomic propositions.
       */
      ENVIRONMENT
    }
  }

}
