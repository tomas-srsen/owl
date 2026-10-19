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

package owl.ltl;

/**
 * The marker interface distinguishing the temporal operators that are defined as a least fixpoint
 * from the ones that are defined as a greatest fixpoint.
 *
 * <p>The operators {@code F}, {@code U}, and {@code M} are least fixpoints and the operators {@code
 * G}, {@code R}, and {@code W} are the greatest fixpoints dual to them.
 */
public sealed interface Fixpoint {

  /**
   * Returns this operator viewed as a {@link Formula.TemporalOperator}.
   *
   * <p>The fixpoint interfaces are implemented by the temporal operator classes themselves, so this
   * is a plain upcast of {@code this}.
   */
  default Formula.TemporalOperator widen() {
    return (Formula.TemporalOperator) this;
  }

  /**
   * A temporal operator that is defined as a least fixpoint, i.e., {@code F}, {@code U}, or {@code
   * M}.
   */
  sealed interface LeastFixpoint extends Fixpoint permits FOperator, MOperator, UOperator {}
  /**
   * A temporal operator that is defined as a greatest fixpoint, i.e., {@code G}, {@code R}, or
   * {@code W}.
   */
  sealed interface GreatestFixpoint extends Fixpoint permits GOperator, ROperator, WOperator {}
}
