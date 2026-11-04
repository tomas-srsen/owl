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

package owl.ltl.rewriter;

import java.util.function.UnaryOperator;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;

/**
 * The formula simplifications that owl can apply before a translation.
 *
 * <p>Each constant names one simplification pipeline; {@link #apply} runs it on a formula. The
 * simplifications are sound, i.e., they return an equivalent formula, but they may change the
 * syntactic fragment of the input.
 */
public enum SimplifierRepository {

  /**
   * The pipeline that rewrites every temporal subformula into its negation normal form and then
   * applies the propositional and the syntactic simplification.
   */
  SYNTACTIC,

  /**
   * The pipeline that rewrites every temporal subformula into its negation normal form, normalizes
   * the next operators inside the fairness ({@code FG} and {@code GF}) subformulas, and then
   * simplifies those subformulas by pushing the fairness prefix inwards.
   */
  SYNTACTIC_FAIRNESS,

  /**
   * The pipeline that rewrites every temporal subformula into its negation normal form and then
   * repeats the propositional simplification, the syntactic simplification and the pull-up of the
   * next operators until an iteration leaves the formula unchanged, for at most 100 iterations.
   */
  SYNTACTIC_FIXPOINT,

  /**
   * The rewriting that pulls the next operators of the operands out in front of the operator
   * sharing them.
   */
  PULL_UP_X,

  /**
   * The rewriting that moves every next operator down to the literals it applies to, through the
   * Boolean and the temporal operators, dropping the ones in front of a Boolean constant.
   */
  PUSH_DOWN_X,

  /**
   * The transformation into negation normal form.
   */
  NNF;

  /**
   * Simplifies the given formula with the pipeline this constant names.
   *
   * @param formula
   *     the formula to simplify
   * @return a formula equivalent to {@code formula}
   */
  public Formula apply(Formula formula) {
    switch (this) {
      case SYNTACTIC:
        return ((UnaryOperator<Formula>) x -> x.substitute(Formula::nnf))
          .andThen(PropositionalSimplifier.INSTANCE)
          .andThen(SyntacticSimplifier.INSTANCE)
          .apply(formula);

      case SYNTACTIC_FAIRNESS:
        return ((UnaryOperator<Formula>) x -> x.substitute(Formula::nnf))
          .andThen(SyntacticFairnessSimplifier.NormaliseX.INSTANCE)
          .andThen(SyntacticFairnessSimplifier.INSTANCE)
          .apply(formula);

      case SYNTACTIC_FIXPOINT:
        Formula before = null;
        Formula after = formula.substitute(Formula::nnf);

        for (int i = 0; i < 100 && !after.equals(before); i++) {
          before = after.accept(PropositionalSimplifier.INSTANCE);
          after = SyntacticSimplifier.INSTANCE.apply(before)
            .accept(PullUpXVisitor.INSTANCE).toFormula();
        }

        return after;

      case PULL_UP_X:
        return formula.accept(PullUpXVisitor.INSTANCE).toFormula();

      case PUSH_DOWN_X:
        return formula.accept(PushDownXVisitor.INSTANCE, 0);

      case NNF:
        return formula.nnf();

      default:
        throw new AssertionError("unreachable");
    }
  }

  /**
   * Simplifies the formula of the given labelled formula.
   *
   * @param formula
   *     the labelled formula to simplify
   * @return the simplified formula labelled with the atomic propositions of {@code formula},
   *     minus the trailing ones the simplified formula does not use
   */
  public LabelledFormula apply(LabelledFormula formula) {
    return formula.wrap(apply(formula.formula()));
  }
}
