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

package owl.ltl.visitors;

import owl.ltl.FOperator;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.Literal;
import owl.ltl.MOperator;
import owl.ltl.ROperator;
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;

/**
 * A visitor that reads a formula as a propositional formula whose atoms are the literals and the
 * maximal temporal subformulas.
 *
 * <p>The {@code visit} methods of the seven temporal operators are final and only forward to {@link
 * #visit(Formula.TemporalOperator)}, so an implementation treats them uniformly and never descends
 * into their operands. The Boolean connectives and the constants are left to the implementation.
 */
public abstract class PropositionalIntVisitor implements IntVisitor {

  /**
   * Handles every temporal operator uniformly, treating it as an atom of the propositional
   * skeleton.
   *
   * @param formula
   *     the temporal operator to visit
   * @return the value computed for the operator
   */
  protected abstract int visit(Formula.TemporalOperator formula);

  /**
   * Computes the value of a literal, one of the atoms of the propositional skeleton.
   *
   * @param literal
   *     the literal to visit
   * @return the value computed for {@code literal}
   */
  @Override
  public abstract int visit(Literal literal);

  /**
   * Visits an {@code F} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param fOperator
   *     the operator to visit
   * @return the value computed for {@code F}
   */
  @Override
  public final int visit(FOperator fOperator) {
    return this.visit((Formula.TemporalOperator) fOperator);
  }

  /**
   * Visits an {@code G} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param gOperator
   *     the operator to visit
   * @return the value computed for {@code G}
   */
  @Override
  public final int visit(GOperator gOperator) {
    return this.visit((Formula.TemporalOperator) gOperator);
  }

  /**
   * Visits an {@code M} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param mOperator
   *     the operator to visit
   * @return the value computed for {@code M}
   */
  @Override
  public final int visit(MOperator mOperator) {
    return this.visit((Formula.TemporalOperator) mOperator);
  }

  /**
   * Visits an {@code R} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param rOperator
   *     the operator to visit
   * @return the value computed for {@code R}
   */
  @Override
  public final int visit(ROperator rOperator) {
    return this.visit((Formula.TemporalOperator) rOperator);
  }

  /**
   * Visits an {@code U} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param uOperator
   *     the operator to visit
   * @return the value computed for {@code U}
   */
  @Override
  public final int visit(UOperator uOperator) {
    return this.visit((Formula.TemporalOperator) uOperator);
  }

  /**
   * Visits an {@code W} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param wOperator
   *     the operator to visit
   * @return the value computed for {@code W}
   */
  @Override
  public final int visit(WOperator wOperator) {
    return this.visit((Formula.TemporalOperator) wOperator);
  }

  /**
   * Visits an {@code X} operator as an atom, handing it to {@link #visit(Formula.TemporalOperator)}
   * without visiting its operand.
   *
   * @param xOperator
   *     the operator to visit
   * @return the value computed for {@code X}
   */
  @Override
  public final int visit(XOperator xOperator) {
    return this.visit((Formula.TemporalOperator) xOperator);
  }

}
