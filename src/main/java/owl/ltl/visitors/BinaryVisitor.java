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

import java.util.function.BiFunction;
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

/**
 * A visitor that computes a value of type {@code R} from a formula while additionally passing a
 * parameter of type {@code P} to every visit method.
 *
 * <p>Like {@link Visitor}, every {@code visit} method has a default implementation throwing an
 * {@link UnsupportedOperationException}, so an implementation only overrides the operator classes
 * it supports; {@link #apply} may therefore fail on an unsupported operator.
 */
@SuppressWarnings({"checkstyle:LeftCurly", "checkstyle:RightCurly",
                    "checkstyle:EmptyLineSeparator"})
public interface BinaryVisitor<P, R> extends BiFunction<Formula, P, R> {

  /**
   * Applies this visitor to the given formula together with the given parameter.
   *
   * @param formula
   *     the formula to visit
   * @param p
   *     the additional parameter
   * @return the computed value
   */
  @Override
  default R apply(Formula formula, P p)                         { return formula.accept(this, p); }

  /**
   * Computes the value of this visitor for the given {@link Biconditional} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param biconditional
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code biconditional} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Biconditional biconditional, P parameter)     { throw uoe(biconditional);   }

  /**
   * Computes the value of this visitor for the given {@link BooleanConstant} and the given
   * parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param booleanConstant
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code booleanConstant} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(BooleanConstant booleanConstant, P parameter) { throw uoe(booleanConstant); }

  /**
   * Computes the value of this visitor for the given {@link Conjunction} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param conjunction
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code conjunction} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Conjunction conjunction, P parameter)         { throw uoe(conjunction);     }

  /**
   * Computes the value of this visitor for the given {@link Disjunction} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param disjunction
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code disjunction} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Disjunction disjunction, P parameter)         { throw uoe(disjunction);     }

  /**
   * Computes the value of this visitor for the given {@link Literal} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param literal
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code literal} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Literal literal, P parameter)                 { throw uoe(literal);         }

  /**
   * Computes the value of this visitor for the given {@link Negation} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param negation
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code negation} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Negation negation, P parameter)               { throw uoe(negation);        }

  /**
   * Computes the value of this visitor for the given {@link FOperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param fOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code fOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(FOperator fOperator, P parameter)             { throw uoe(fOperator);       }

  /**
   * Computes the value of this visitor for the given {@link GOperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param gOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code gOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(GOperator gOperator, P parameter)             { throw uoe(gOperator);       }

  /**
   * Computes the value of this visitor for the given {@link MOperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param mOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code mOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(MOperator mOperator, P parameter)             { throw uoe(mOperator);       }

  /**
   * Computes the value of this visitor for the given {@link UOperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param uOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code uOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(UOperator uOperator, P parameter)             { throw uoe(uOperator);       }

  /**
   * Computes the value of this visitor for the given {@link ROperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param rOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code rOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(ROperator rOperator, P parameter)             { throw uoe(rOperator);       }

  /**
   * Computes the value of this visitor for the given {@link WOperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param wOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code wOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(WOperator wOperator, P parameter)             { throw uoe(wOperator);       }

  /**
   * Computes the value of this visitor for the given {@link XOperator} and the given parameter.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param xOperator
   *     the formula to visit
   * @param parameter
   *     the parameter to carry along
   * @return the value computed for {@code xOperator} under {@code parameter}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(XOperator xOperator, P parameter)             { throw uoe(xOperator);       }

  private static UnsupportedOperationException uoe(Formula formula) {
    return new UnsupportedOperationException("No action defined for " + formula.getClass());
  }
}
