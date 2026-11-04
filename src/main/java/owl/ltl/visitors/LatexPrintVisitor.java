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

import com.google.common.collect.Comparators;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import owl.ltl.Biconditional;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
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
 * Prints a formula as a LaTeX string, using LaTeX commands such as {@code \wedge} and {@code \U}
 * for the operators and printing the atomic propositions under the names of a given alphabet.
 *
 * <p>The negation and the biconditional are not supported and throw an {@link
 * UnsupportedOperationException}.
 */
public class LatexPrintVisitor implements Visitor<String> {

  private final List<String> alphabet;

  /**
   * Creates a visitor that prints literals under the names of the given alphabet.
   *
   * @param alphabet
   *     the names of the atomic propositions; the entry at an index names the proposition of that
   *     index
   */
  public LatexPrintVisitor(List<String> alphabet) {
    this.alphabet = List.copyOf(alphabet);
  }

  /**
   * Prints a constant as the LaTeX command naming its value.
   *
   * @param booleanConstant
   *     the constant to print
   * @return {@code \true} or {@code \false}, each surrounded by a space
   */
  @Override
  public String visit(BooleanConstant booleanConstant) {
    return booleanConstant.value ? " \\true " : " \\false ";
  }

  /**
   * Joins the printed operands of a conjunction with {@code \wedge}.
   *
   * <p>An operand that is itself an n-ary connective or a biconditional is parenthesized.
   *
   * @param conjunction
   *     the conjunction to print
   * @return the printed conjunction
   */
  @Override
  public String visit(Conjunction conjunction) {
    return visit(conjunction, " \\wedge ");
  }

  /**
   * Joins the printed operands of a disjunction with {@code \vee}.
   *
   * <p>An operand that is itself an n-ary connective or a biconditional is parenthesized.
   *
   * @param disjunction
   *     the disjunction to print
   * @return the printed disjunction
   */
  @Override
  public String visit(Disjunction disjunction) {
    return visit(disjunction, " \\vee ");
  }

  /**
   * Prints the operator as a command in front of its operand, which is parenthesized unless it is a
   * literal or another unary temporal operator.
   *
   * @param fOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(FOperator fOperator) {
    return visit((Formula.UnaryTemporalOperator) fOperator);
  }

  /**
   * Prints the operator as a command in front of its operand, which is parenthesized unless it is a
   * literal or another unary temporal operator.
   *
   * @param gOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(GOperator gOperator) {
    return visit((Formula.UnaryTemporalOperator) gOperator);
  }

  /**
   * Prints the name the alphabet gives the proposition, inside an {@code \overline} command if the
   * literal is negated.
   *
   * @param literal
   *     the literal to print
   * @return the name of the proposition of {@code literal} in the alphabet of this visitor
   * @throws IndexOutOfBoundsException
   *     if the alphabet does not reach the index of the proposition
   */
  @Override
  public String visit(Literal literal) {
    String name = alphabet.get(literal.getAtom());
    return literal.isNegated() ? "\\overline{" + name + '}' : name;
  }

  /**
   * Prints the two operands separated by the operator as a command, parenthesizing every operand
   * that is not a literal.
   *
   * @param mOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(MOperator mOperator) {
    return visit((Formula.BinaryTemporalOperator) mOperator);
  }

  /**
   * Prints the two operands separated by the operator as a command, parenthesizing every operand
   * that is not a literal.
   *
   * @param rOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(ROperator rOperator) {
    return visit((Formula.BinaryTemporalOperator) rOperator);
  }

  /**
   * Prints the two operands separated by the operator as a command, parenthesizing every operand
   * that is not a literal.
   *
   * @param uOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(UOperator uOperator) {
    return visit((Formula.BinaryTemporalOperator) uOperator);
  }

  /**
   * Prints the two operands separated by the operator as a command, parenthesizing every operand
   * that is not a literal.
   *
   * @param wOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(WOperator wOperator) {
    return visit((Formula.BinaryTemporalOperator) wOperator);
  }

  /**
   * Prints the operator as a command in front of its operand, which is parenthesized unless it is a
   * literal or another unary temporal operator.
   *
   * @param xOperator
   *     the operator to print
   * @return the printed operator
   */
  @Override
  public String visit(XOperator xOperator) {
    return visit((Formula.UnaryTemporalOperator) xOperator);
  }

  private String visit(Formula.UnaryTemporalOperator operator) {
    if (operator.operand() instanceof Formula.UnaryTemporalOperator
      || operator.operand() instanceof Literal) {
      return '\\' + operator.operatorSymbol() + ' ' + operator.operand().accept(this);
    }

    return '\\' + operator.operatorSymbol() + " (" + operator.operand().accept(this) + ')';
  }

  private String visit(Formula.BinaryTemporalOperator operator) {
    return Stream.of(operator.leftOperand(), operator.rightOperand())
      .map(x -> {
        if (x instanceof Literal) {
          return x.accept(this);
        } else {
          return '(' + x.accept(this) + ')';
        }
      })
      .collect(Collectors.joining(" \\" + operator.operatorSymbol() + ' '));
  }

  private String visit(Formula.NaryPropositionalOperator propositionalFormula, String latexString) {
    // NOPMD
    assert Comparators.isInStrictOrder(propositionalFormula.operands, Comparator.naturalOrder());
    return propositionalFormula.operands.stream()
      .map(x -> {
        if (x instanceof Formula.NaryPropositionalOperator || x instanceof Biconditional) {
          return '(' + x.accept(this) + ')';
        } else {
          return x.accept(this);
        }
      })
      .collect(Collectors.joining(latexString));
  }
}
