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

package owl.automaton.acceptance;

import java.util.List;
import java.util.Optional;
import owl.logic.propositional.PropositionalFormula;

/**
 * The acceptance condition that accepts every run, the generalized Büchi condition over zero
 * acceptance sets.
 *
 * <p>An automaton parametrized by a condition type is guaranteed that condition, and a subclass
 * guarantees a weaker one, so an automaton can be handed to code requiring any of the conditions
 * that its own one implies, and a construction declares its guarantee through the bound of its type
 * parameter. The normal forms do not line up by inheritance alone: a generalized Rabin condition
 * and a parity condition are siblings in the hierarchy and no subclass relation between them
 * exists, so {@link owl.automaton.acceptance.OmegaAcceptanceCast} rewrites both the condition and
 * the colors of an automaton when another view is requested.
 *
 * <p>Since no run is rejecting, {@link
 * owl.automaton.acceptance.EmersonLeiAcceptance#rejectingSet()} is empty; code that requires a
 * rejecting set of indices has to cast the condition first, see {@link
 * owl.automaton.acceptance.OmegaAcceptanceCast#cast(owl.automaton.Automaton, java.lang.Class)}.
 */
public final class AllAcceptance extends GeneralizedBuchiAcceptance {
  /**
   * The only instance of this condition.
   */
  public static final AllAcceptance INSTANCE = new AllAcceptance();

  private AllAcceptance() {
    super(0);
  }

  /**
   * Recognizes the trivial acceptance condition in the given formula.
   *
   * @param formula
   *     a Boolean expression over the acceptance set indices
   * @return {@link #INSTANCE} if the formula is a tautology, and {@link java.util.Optional#empty()}
   *     otherwise
   */
  public static Optional<AllAcceptance> ofPartial(PropositionalFormula<Integer> formula) {
    return formula.isTrue() ? Optional.of(INSTANCE) : Optional.empty();
  }

  @Override
  public String name() {
    return "all";
  }

  @Override
  public List<Object> nameExtra() {
    return List.of();
  }
}
