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

import java.util.Set;
import java.util.function.UnaryOperator;
import owl.ltl.Biconditional;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.FOperator;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.Literal;
import owl.ltl.MOperator;
import owl.ltl.Negation;
import owl.ltl.ROperator;
import owl.ltl.SyntacticFragment;
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;

/**
 * Rewrites a formula into an equivalent formula by rewriting every operand bottom-up.
 *
 * <p>The class implements a visit method for every operator that recurses into the operands and
 * rebuilds the operator over the rewritten operands — through the {@code of} factories, which may
 * return a simpler formula, and the negation through its constructor. Subclasses override single
 * cases in order to rewrite specific shapes and choose the supported operator classes through the
 * constructor; a visit method called for an unsupported operator throws an {@link
 * UnsupportedOperationException}.
 */
public abstract class Converter implements Visitor<Formula>, UnaryOperator<Formula> {

  private final Set<Class<? extends Formula>> supportedCases;

  /**
   * Creates a converter that expects the operators of the given fragment.
   *
   * @param fragment
   *     the syntactic fragment the input formula lies in
   */
  protected Converter(SyntacticFragment fragment) {
    this(fragment.classes());
  }

  /**
   * Creates a converter supporting exactly the given operator classes.
   *
   * @param supportedCases
   *     the supported operator classes
   */
  protected Converter(Set<Class<? extends Formula>> supportedCases) {
    this.supportedCases = Set.copyOf(supportedCases);
  }

  /**
   * Rewrites both operands and builds their biconditional.
   *
   * @param biconditional
   *     the biconditional to rewrite
   * @return the biconditional over the rewritten operands, or the simpler formula {@link
   *     Biconditional#of(Formula, Formula)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for the biconditional
   */
  @Override
  public Formula visit(Biconditional biconditional) {
    checkSupportedCase(Biconditional.class);
    return Biconditional.of(
      biconditional.leftOperand().accept(this),
      biconditional.rightOperand().accept(this));
  }

  /**
   * Returns a constant unchanged.
   *
   * @param booleanConstant
   *     the constant to rewrite
   * @return {@code booleanConstant}
   * @throws UnsupportedOperationException
   *     if this converter was not built for the constant
   */
  @Override
  public Formula visit(BooleanConstant booleanConstant) {
    checkSupportedCase(BooleanConstant.class);
    return booleanConstant;
  }

  /**
   * Rewrites every operand and builds their conjunction.
   *
   * @param conjunction
   *     the conjunction to rewrite
   * @return a conjunction over the rewritten operands, or the simpler formula {@link
   *     Conjunction#of(java.util.Collection)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for the conjunction
   */
  @Override
  public Formula visit(Conjunction conjunction) {
    checkSupportedCase(Conjunction.class);
    return Conjunction.of(conjunction.map(c -> c.accept(this)));
  }

  /**
   * Rewrites every operand and builds their disjunction.
   *
   * @param disjunction
   *     the disjunction to rewrite
   * @return a disjunction over the rewritten operands, or the simpler formula {@link
   *     Disjunction#of(java.util.Collection)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for the disjunction
   */
  @Override
  public Formula visit(Disjunction disjunction) {
    checkSupportedCase(Disjunction.class);
    return Disjunction.of(disjunction.map(c -> c.accept(this)));
  }

  /**
   * Rewrites the operand and builds the {@code F} operator over it.
   *
   * @param fOperator
   *     the operator to rewrite
   * @return the {@code F} operator over the rewritten operand, or the simpler formula {@link
   *     FOperator#of(Formula)} returns for it
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code F}
   */
  @Override
  public Formula visit(FOperator fOperator) {
    checkSupportedCase(FOperator.class);
    return FOperator.of(fOperator.operand().accept(this));
  }

  /**
   * Rewrites the operand and builds the {@code G} operator over it.
   *
   * @param gOperator
   *     the operator to rewrite
   * @return the {@code G} operator over the rewritten operand, or the simpler formula {@link
   *     GOperator#of(Formula)} returns for it
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code G}
   */
  @Override
  public Formula visit(GOperator gOperator) {
    checkSupportedCase(GOperator.class);
    return GOperator.of(gOperator.operand().accept(this));
  }

  /**
   * Returns a literal unchanged.
   *
   * @param literal
   *     the literal to rewrite
   * @return {@code literal}
   * @throws UnsupportedOperationException
   *     if this converter was not built for the literal
   */
  @Override
  public Formula visit(Literal literal) {
    checkSupportedCase(Literal.class);
    return literal;
  }

  /**
   * Rewrites both operands and builds their {@code M} operator.
   *
   * @param mOperator
   *     the operator to rewrite
   * @return the {@code M} operator over the rewritten operands, or the simpler formula {@link
   *     MOperator#of(Formula, Formula)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code M}
   */
  @Override
  public Formula visit(MOperator mOperator) {
    checkSupportedCase(MOperator.class);
    return MOperator
      .of(mOperator.leftOperand().accept(this), mOperator.rightOperand().accept(this));
  }

  /**
   * Rewrites both operands and builds their {@code R} operator.
   *
   * @param rOperator
   *     the operator to rewrite
   * @return the {@code R} operator over the rewritten operands, or the simpler formula {@link
   *     ROperator#of(Formula, Formula)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code R}
   */
  @Override
  public Formula visit(ROperator rOperator) {
    checkSupportedCase(ROperator.class);
    return ROperator
      .of(rOperator.leftOperand().accept(this), rOperator.rightOperand().accept(this));
  }

  /**
   * Rewrites both operands and builds their {@code U} operator.
   *
   * @param uOperator
   *     the operator to rewrite
   * @return the {@code U} operator over the rewritten operands, or the simpler formula {@link
   *     UOperator#of(Formula, Formula)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code U}
   */
  @Override
  public Formula visit(UOperator uOperator) {
    checkSupportedCase(UOperator.class);
    return UOperator
      .of(uOperator.leftOperand().accept(this), uOperator.rightOperand().accept(this));
  }

  /**
   * Rewrites both operands and builds their {@code W} operator.
   *
   * @param wOperator
   *     the operator to rewrite
   * @return the {@code W} operator over the rewritten operands, or the simpler formula {@link
   *     WOperator#of(Formula, Formula)} returns for them
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code W}
   */
  @Override
  public Formula visit(WOperator wOperator) {
    checkSupportedCase(WOperator.class);
    return WOperator
      .of(wOperator.leftOperand().accept(this), wOperator.rightOperand().accept(this));
  }

  /**
   * Rewrites the operand and builds the {@code X} operator over it.
   *
   * @param xOperator
   *     the operator to rewrite
   * @return the {@code X} operator over the rewritten operand, or the simpler formula {@link
   *     XOperator#of(Formula)} returns for it
   * @throws UnsupportedOperationException
   *     if this converter was not built for {@code X}
   */
  @Override
  public Formula visit(XOperator xOperator) {
    checkSupportedCase(XOperator.class);
    return XOperator.of(xOperator.operand().accept(this));
  }

  /**
   * Rewrites the operand and builds its negation.
   *
   * @param negation
   *     the negation to rewrite
   * @return the negation of the rewritten operand
   * @throws UnsupportedOperationException
   *     if this converter was not built for the negation
   */
  @Override
  public Formula visit(Negation negation) {
    checkSupportedCase(Negation.class);
    return new Negation(negation.operand().accept(this));
  }

  private void checkSupportedCase(Class<? extends Formula> clazz) {
    if (!supportedCases.contains(clazz)) {
      throw new UnsupportedOperationException("Unsupported case: " + clazz);
    }
  }
}
