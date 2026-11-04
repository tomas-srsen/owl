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

package owl.ltl.parser;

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
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;
import owl.ltl.visitors.Visitor;

/**
 * Rewrites a formula over finite words into a formula that {@link LtlfToLtlTranslator} translates
 * well.
 *
 * <p>The visitor eliminates the biconditional, so that the translation never sees one, and it
 * contracts adjacent occurrences of the {@code F} and {@code G} operators. Towers of {@code X}
 * operators are passed on unchanged, since the translation optimizes them itself.
 */
public class PreprocessorVisitor implements Visitor<Formula> {

  /**
   * Rewrites the biconditional into the conjunction of the two implications in both directions, so
   * that the translation never sees a biconditional.
   *
   * @return the formula {@code (!left || right) && (left || !right)} over the preprocessed
   *     operands
   */
  @Override
  public Formula visit(Biconditional biconditional) {
    return new Conjunction(
      new Disjunction(
        new Negation(biconditional.leftOperand()).accept(this),
        biconditional.rightOperand().accept(this)),
      new Disjunction(
        biconditional.leftOperand().accept(this),
        new Negation(biconditional.rightOperand()).accept(this)));
  }

  @Override
  public Formula visit(BooleanConstant booleanConstant) {
    return booleanConstant;
  }

  @Override
  public Formula visit(Conjunction conjunction) {
    return new Conjunction(conjunction.map(x -> x.accept(this)));
  }

  @Override
  public Formula visit(Disjunction disjunction) {
    return new Disjunction(disjunction.map(x -> x.accept(this)));
  }

  @Override
  public Formula visit(Literal literal) {
    return literal;
  }

  @Override
  public Formula visit(Negation negation) {
    return new Negation(negation.operand().accept(this));
  }


  /**
   * Contracts a tower of {@code F} operators to its innermost one and preprocesses its operand.
   *
   * @return the preprocessed formula
   */
  @Override
  public Formula visit(FOperator fOperator) {
    if (fOperator.operand() instanceof FOperator) {
      return fOperator.operand().accept(this);
    }

    return new FOperator(fOperator.operand().accept(this));
  }

  /**
   * Contracts a tower of {@code G} operators to its innermost one and preprocesses its operand.
   *
   * @return the preprocessed formula
   */
  @Override
  public Formula visit(GOperator gOperator) {
    if (gOperator.operand() instanceof GOperator) {
      return gOperator.operand().accept(this);
    }

    return new GOperator(gOperator.operand().accept(this));
  }

  @Override
  public Formula visit(MOperator mOperator) {
    return new MOperator(mOperator.leftOperand().accept(this),
      mOperator.rightOperand().accept(this));
  }

  @Override
  public Formula visit(ROperator rOperator) {
    return new ROperator(rOperator.leftOperand().accept(this),
      rOperator.rightOperand().accept(this));
  }

  @Override
  public Formula visit(UOperator uOperator) {
    return new UOperator(uOperator.leftOperand().accept(this),
      uOperator.rightOperand().accept(this));
  }

  @Override
  public Formula visit(WOperator wOperator) {
    return new WOperator(wOperator.leftOperand().accept(this),
      wOperator.rightOperand().accept(this));
  }

  /**
   * Rebuilds the {@code X} operator around the preprocessed operand; in contrast to {@code F} and
   * {@code G}, towers of {@code X} operators are not contracted.
   *
   * @return {@code X phi} for the preprocessed operand {@code phi}
   */
  @Override
  public Formula visit(XOperator xOperator) {
    return new XOperator(xOperator.operand().accept(this));
  }
}
