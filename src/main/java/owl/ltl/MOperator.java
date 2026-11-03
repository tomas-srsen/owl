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
 * The strong release operator {@code M}, given by the fixpoint equation {@code (phi M psi) = psi &&
 * (phi || X (phi M psi))}. It is the dual of the weak until operator {@code W}. Compared to the
 * weak release operator {@link ROperator}, which shares the same recursion, the strong release
 * additionally requires the left operand to hold at some position.
 */
public final class MOperator extends Formula.BinaryTemporalOperator
  implements Fixpoint.LeastFixpoint {

  /**
   * Creates the formula {@code (phi M psi)} as a syntactic operator application.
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
  public MOperator(Formula leftOperand, Formula rightOperand) {
    super(MOperator.class, leftOperand, rightOperand);
  }

  /**
   * Constructs a formula equivalent to {@code (leftOperand M rightOperand)}. The method examines
   * the operands and might choose to construct a simpler formula. However, the size of the syntax
   * tree is not increased. In order to syntactically construct the formula use the constructor.
   *
   * @param leftOperand
   *     the formula releasing the obligation
   * @param rightOperand
   *     the formula that has to hold
   * @return a formula equivalent to {@code (leftOperand M rightOperand)}
   */
  @SuppressWarnings({"PMD.CompareObjectsWithEquals", "ReferenceEquality", "ObjectEquality"})
  public static Formula of(Formula leftOperand, Formula rightOperand) {
    if (leftOperand instanceof BooleanConstant
      || leftOperand instanceof FOperator
      || leftOperand.equals(rightOperand)
      || rightOperand.equals(BooleanConstant.FALSE)) {
      return Conjunction.of(leftOperand, rightOperand);
    }

    if (rightOperand == BooleanConstant.TRUE) {
      return FOperator.of(leftOperand);
    }

    if (leftOperand instanceof MOperator && rightOperand.equals(
      ((MOperator) leftOperand).rightOperand())) {
      return leftOperand;
    }

    return new MOperator(leftOperand, rightOperand);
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
    return "M";
  }

  @Override
  public Formula nnf() {
    return MOperator.of(leftOperand().nnf(), rightOperand().nnf());
  }

  @Override
  public Formula not() {
    return WOperator.of(leftOperand().not(), rightOperand().not());
  }

  @Override
  public Formula unfold() {
    return Conjunction.of(rightOperand().unfold(), Disjunction.of(leftOperand().unfold(), this));
  }
}
