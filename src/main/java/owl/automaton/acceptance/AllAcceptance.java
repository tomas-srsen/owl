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
 * <p>See {@link owl.automaton.acceptance.EmersonLeiAcceptance} for the hierarchy of the normal
 * forms and {@link owl.automaton.acceptance.OmegaAcceptanceCast} for the casts between them.
 *
 * <p>Since the condition accepts every set of indices, {@link
 * owl.automaton.acceptance.EmersonLeiAcceptance#rejectingSet()} returns {@link
 * java.util.Optional#empty()}; code that requires a rejecting set of indices has to cast the
 * automaton to another condition first.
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
