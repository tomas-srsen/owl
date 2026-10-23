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

import java.util.function.Function;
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
 * A visitor that computes a value of type {@code R} from a formula, dispatching on the operator
 * class at its root.
 *
 * <p>Every {@code visit} method has a default implementation throwing an {@link
 * UnsupportedOperationException}, so an implementation only overrides the operator classes it
 * supports; {@link #apply(Formula)} may therefore fail on an unsupported operator.
 */
@SuppressWarnings({"checkstyle:LeftCurly", "checkstyle:RightCurly",
                    "checkstyle:EmptyLineSeparator"})
public interface Visitor<R> extends Function<Formula, R> {

  /**
   * Applies this visitor to the given formula by dispatching on its operator.
   *
   * @param formula
   *     the formula to visit
   * @return the computed value
   */
  @Override
  default R apply(Formula formula)                 { return formula.accept(this); }

  /**
   * Computes the value of this visitor for the given {@link Biconditional}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param biconditional
   *     the formula to visit
   * @return the value computed for {@code biconditional}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Biconditional biconditional)     { throw uoe(biconditional);   }

  /**
   * Computes the value of this visitor for the given {@link BooleanConstant}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param booleanConstant
   *     the formula to visit
   * @return the value computed for {@code booleanConstant}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(BooleanConstant booleanConstant) { throw uoe(booleanConstant); }

  /**
   * Computes the value of this visitor for the given {@link Conjunction}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param conjunction
   *     the formula to visit
   * @return the value computed for {@code conjunction}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Conjunction conjunction)         { throw uoe(conjunction);     }

  /**
   * Computes the value of this visitor for the given {@link Disjunction}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param disjunction
   *     the formula to visit
   * @return the value computed for {@code disjunction}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Disjunction disjunction)         { throw uoe(disjunction);     }

  /**
   * Computes the value of this visitor for the given {@link Literal}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param literal
   *     the formula to visit
   * @return the value computed for {@code literal}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Literal literal)                 { throw uoe(literal);         }

  /**
   * Computes the value of this visitor for the given {@link Negation}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param negation
   *     the formula to visit
   * @return the value computed for {@code negation}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(Negation negation)               { throw uoe(negation);        }

  /**
   * Computes the value of this visitor for the given {@link FOperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param fOperator
   *     the formula to visit
   * @return the value computed for {@code fOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(FOperator fOperator)             { throw uoe(fOperator);       }

  /**
   * Computes the value of this visitor for the given {@link GOperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param gOperator
   *     the formula to visit
   * @return the value computed for {@code gOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(GOperator gOperator)             { throw uoe(gOperator);       }

  /**
   * Computes the value of this visitor for the given {@link MOperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param mOperator
   *     the formula to visit
   * @return the value computed for {@code mOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(MOperator mOperator)             { throw uoe(mOperator);       }

  /**
   * Computes the value of this visitor for the given {@link ROperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param rOperator
   *     the formula to visit
   * @return the value computed for {@code rOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(ROperator rOperator)             { throw uoe(rOperator);       }

  /**
   * Computes the value of this visitor for the given {@link UOperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param uOperator
   *     the formula to visit
   * @return the value computed for {@code uOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(UOperator uOperator)             { throw uoe(uOperator);       }

  /**
   * Computes the value of this visitor for the given {@link WOperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param wOperator
   *     the formula to visit
   * @return the value computed for {@code wOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(WOperator wOperator)             { throw uoe(wOperator);       }

  /**
   * Computes the value of this visitor for the given {@link XOperator}.
   *
   * <p>The default implementation rejects the operator, so only implementations overriding this
   * method support it.
   *
   * @param xOperator
   *     the formula to visit
   * @return the value computed for {@code xOperator}
   * @throws UnsupportedOperationException
   *     if this visitor does not support the operator
   */
  default R visit(XOperator xOperator)             { throw uoe(xOperator);       }

  private static UnsupportedOperationException uoe(Formula formula) {
    return new UnsupportedOperationException("No action defined for " + formula.getClass());
  }
}
