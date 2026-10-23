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

import owl.ltl.visitors.BinaryVisitor;
import owl.ltl.visitors.IntVisitor;
import owl.ltl.visitors.Visitor;

/**
 * The weak release operator {@code R}, given by the fixpoint equation {@code (phi R psi) = psi &&
 * (phi || X (phi R psi))}: a word satisfies it if {@code psi} holds at every position up to and
 * including the first position at which {@code phi} holds, and at every position if {@code phi}
 * never holds. It is the dual of the strong until operator {@code U}, and it is implied by the
 * strong release {@link MOperator}, which additionally requires {@code phi} to hold at some
 * position.
 */
public final class ROperator extends Formula.BinaryTemporalOperator
  implements Fixpoint.GreatestFixpoint {

  /**
   * Creates the formula {@code (phi R psi)} as a syntactic operator application.
   *
   * <p>Unlike {@link #of(Formula, Formula)}, which may return a simpler equivalent formula, this
   * constructor always yields the operator itself.
   *
   * @param leftOperand
   *     the left operand of the operator
   * @param rightOperand
   *     the right operand of the operator
   * @throws NullPointerException
   *     if either operand is null
   */
  public ROperator(Formula leftOperand, Formula rightOperand) {
    super(ROperator.class, leftOperand, rightOperand);
  }

  /**
   * Constructs a formula equivalent to {@code (leftOperand R rightOperand)}. The method examines
   * the operands and might choose to construct a simpler formula. However, the size of the syntax
   * tree is not increased. In order to syntactically construct the formula use the constructor.
   *
   * @param leftOperand
   *     the formula releasing the obligation
   * @param rightOperand
   *     the formula that has to hold
   * @return a formula equivalent to {@code (leftOperand R rightOperand)}
   */
  public static Formula of(Formula leftOperand, Formula rightOperand) {
    if (rightOperand instanceof BooleanConstant
      || rightOperand instanceof GOperator
      || leftOperand.equals(rightOperand)
      || leftOperand.equals(BooleanConstant.TRUE)) {
      return rightOperand;
    }

    if (leftOperand.equals(BooleanConstant.FALSE)) {
      return GOperator.of(rightOperand);
    }

    if (leftOperand instanceof ROperator && rightOperand.equals(
      ((ROperator) leftOperand).rightOperand())) {
      return leftOperand;
    }

    return new ROperator(leftOperand, rightOperand);
  }

  @Override
  public int accept(IntVisitor v) {
    return v.visit(this);
  }

  @Override
  public <R> R accept(Visitor<R> v) {
    return v.visit(this);
  }

  @Override
  public <A, B> A accept(BinaryVisitor<B, A> v, B parameter) {
    return v.visit(this, parameter);
  }

  @Override
  public String operatorSymbol() {
    return "R";
  }

  @Override
  public Formula nnf() {
    return ROperator.of(leftOperand().nnf(), rightOperand().nnf());
  }

  @Override
  public Formula not() {
    return UOperator.of(leftOperand().not(), rightOperand().not());
  }

  @Override
  public Formula unfold() {
    return Conjunction.of(rightOperand().unfold(), Disjunction.of(leftOperand().unfold(), this));
  }
}
