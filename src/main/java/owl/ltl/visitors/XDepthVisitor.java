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

import javax.annotation.Nonnegative;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.FOperator;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.Literal;
import owl.ltl.XOperator;

/**
 * Computes the next-time depth of a formula, i.e., the largest number of {@code X} operators on a
 * path from the root of the syntax tree to one of its leaves.
 *
 * <p>The visitor is defined for the literals, the constants, conjunction, disjunction, {@code F},
 * {@code G} and {@code X}. An {@code F} or a {@code G} passes the depth of its operand through, a
 * conjunction or a disjunction takes the greatest depth of its operands, and every other
 * operator, in particular {@code U}, {@code W}, {@code M}, {@code R}, the negation and the
 * biconditional, throws an {@link UnsupportedOperationException}.
 */
public class XDepthVisitor implements IntVisitor {

  private static final XDepthVisitor INSTANCE = new XDepthVisitor();

  /**
   * Computes the next-time depth of the given formula.
   *
   * @param formula
   *     the formula to measure
   * @return the number of stacked {@code X} operators
   */
  @Nonnegative
  public static int getDepth(Formula formula) {
    return formula.accept(INSTANCE);
  }

  /**
   * Returns the next-time depth of the operand: an {@code F} does not add to it.
   *
   * @param fOperator
   *     the operator to measure
   * @return the depth of the operand of {@code fOperator}
   */
  @Nonnegative
  @Override
  public int visit(FOperator fOperator) {
    return fOperator.operand().accept(this);
  }

  /**
   * Returns the next-time depth of the operand: an {@code G} does not add to it.
   *
   * @param gOperator
   *     the operator to measure
   * @return the depth of the operand of {@code gOperator}
   */
  @Nonnegative
  @Override
  public int visit(GOperator gOperator) {
    return gOperator.operand().accept(this);
  }

  /**
   * Returns the next-time depth of a constant.
   *
   * @param booleanConstant
   *     the constant to measure
   * @return zero
   */
  @Nonnegative
  @Override
  public int visit(BooleanConstant booleanConstant) {
    return 0;
  }

  /**
   * Returns the greatest next-time depth of the operands of a conjunction.
   *
   * @param conjunction
   *     the conjunction to measure
   * @return the largest depth of an operand of {@code conjunction}
   */
  @Nonnegative
  @Override
  public int visit(Conjunction conjunction) {
    return visit((Formula.NaryPropositionalOperator) conjunction);
  }

  /**
   * Returns the greatest next-time depth of the operands of a disjunction.
   *
   * @param disjunction
   *     the disjunction to measure
   * @return the largest depth of an operand of {@code disjunction}
   */
  @Nonnegative
  @Override
  public int visit(Disjunction disjunction) {
    return visit((Formula.NaryPropositionalOperator) disjunction);
  }

  /**
   * Returns the next-time depth of a literal.
   *
   * @param literal
   *     the literal to measure
   * @return zero
   */
  @Nonnegative
  @Override
  public int visit(Literal literal) {
    return 0;
  }

  /**
   * Returns the next-time depth of the operand of an {@code X} operator, plus one.
   *
   * @param xOperator
   *     the operator to measure
   * @return one more than the depth of the operand of {@code xOperator}
   */
  @Nonnegative
  @Override
  public int visit(XOperator xOperator) {
    return xOperator.operand().accept(this) + 1;
  }

  @Nonnegative
  private int visit(Formula.NaryPropositionalOperator formula) {
    int max = 0;

    for (Formula child : formula.operands) {
      max = Math.max(max, child.accept(this));
    }

    return max;
  }
}
