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
 * The global operator {@code G}: a word satisfies {@code G phi} if every suffix of the word
 * satisfies {@code phi}. It is the dual of the future operator {@code F}.
 */
public final class GOperator extends Formula.UnaryTemporalOperator
  implements Fixpoint.GreatestFixpoint {

  /**
   * Creates the formula {@code G operand} as a syntactic operator application.
   *
   * <p>Unlike {@link #of(Formula)}, which may return a simpler equivalent formula, this constructor
   * always yields the operator itself.
   *
   * @param operand
   *     the operand of the operator
   * @throws NullPointerException
   *     if {@code operand} is null
   */
  public GOperator(Formula operand) {
    super(GOperator.class, operand);
  }

  /**
   * Constructs a formula equivalent to {@code G operand}. The method examines the operand and might
   * choose to construct a simpler formula. However, the size of the syntax tree is not increased.
   * In order to syntactically construct {@code G operand} use the constructor.
   *
   * @param operand
   *     the operand of the global operator
   * @return a formula equivalent to {@code G operand}
   */
  public static Formula of(Formula operand) {
    if (operand instanceof BooleanConstant
      || operand instanceof GOperator
      || (operand instanceof FOperator fOperator && fOperator.operand() instanceof GOperator)) {
      return operand;
    }

    if (operand instanceof Conjunction conjunction) {
      return Conjunction.of(conjunction.map(GOperator::of));
    }

    if (operand instanceof MOperator mOperator) {
      return Conjunction
        .of(of(mOperator.rightOperand()), of(FOperator.of(mOperator.leftOperand())));
    }

    if (operand instanceof ROperator rOperator) {
      return of(rOperator.rightOperand());
    }

    if (operand instanceof WOperator wOperator) {
      return of(Disjunction.of(wOperator.leftOperand(), wOperator.rightOperand()));
    }

    return new GOperator(operand);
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
    return "G";
  }

  @Override
  public boolean isPureEventual() {
    return operand().isPureEventual();
  }

  @Override
  public boolean isPureUniversal() {
    return true;
  }

  @Override
  public Formula nnf() {
    if (operand() instanceof Biconditional) {
      var left = ((Biconditional) operand()).leftOperand().nnf();
      var right = ((Biconditional) operand()).rightOperand().nnf();

      return Conjunction.of(
        GOperator.of(Disjunction.of(left.not(), right)),
        GOperator.of(Disjunction.of(left, right.not())));
    }

    return GOperator.of(operand().nnf());
  }

  @Override
  public Formula not() {
    return FOperator.of(operand().not());
  }

  @Override
  public Formula unfold() {
    return Conjunction.of(operand().unfold(), this);
  }
}
