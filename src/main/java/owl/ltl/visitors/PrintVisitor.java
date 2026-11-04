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
import javax.annotation.Nullable;
import owl.ltl.Biconditional;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.FOperator;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.LabelledFormula;
import owl.ltl.Literal;
import owl.ltl.MOperator;
import owl.ltl.Negation;
import owl.ltl.ROperator;
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;

/**
 * Prints a formula as a string in the syntax that the parser accepts.
 *
 * <p>The biconditional, the conjunction and the disjunction are always printed in parentheses, the
 * negation and the unary temporal operators put their symbol in front of a parenthesized operand,
 * and a binary temporal operator separates its parenthesized operands by its symbol. An atomic
 * proposition is printed under its name if the formula carries a list of names and as {@code p}
 * followed by its index otherwise. The flag {@code parenthesize} additionally parenthesizes the
 * operand of every operator but the binary temporal ones, whose operands are parenthesized
 * anyway.
 */
public final class PrintVisitor implements Visitor<String> {
  private final boolean parenthesize;
  @Nullable
  private final List<String> atomicPropositions;

  private PrintVisitor(boolean parenthesize, @Nullable List<String> atomicPropositions) {
    this.atomicPropositions = atomicPropositions == null
      ? atomicPropositions
      : List.copyOf(atomicPropositions);
    this.parenthesize = parenthesize;
  }

  /**
   * Prints the formula of the given input, naming its atomic propositions.
   *
   * @param formula
   *     the input to print
   * @param parenthesize
   *     if true, parenthesize every operand
   * @return the printed formula
   */
  public static String toString(LabelledFormula formula, boolean parenthesize) {
    PrintVisitor visitor = new PrintVisitor(parenthesize, formula.atomicPropositions());
    return formula.formula().accept(visitor);
  }

  /**
   * Prints the two operands separated by {@code <->}, in parentheses.
   *
   * @param biconditional
   *     the biconditional to print
   * @return the printed biconditional
   */
  @Override
  public String visit(Biconditional biconditional) {
    return '(' + visitParenthesized(biconditional.leftOperand())
      + " <-> " + visitParenthesized(biconditional.rightOperand()) + ')';
  }

  /**
   * Prints a constant as its own string.
   *
   * @param booleanConstant
   *     the constant to print
   * @return {@code true} or {@code false}
   */
  @Override
  public String visit(BooleanConstant booleanConstant) {
    return booleanConstant.toString();
  }

  /**
   * Prints the operands separated by {@code &}, in their order, in parentheses.
   *
   * @param conjunction
   *     the conjunction to print
   * @return the printed conjunction
   */
  @Override
  public String visit(Conjunction conjunction) {
    assert Comparators.isInStrictOrder(conjunction.operands, Comparator.naturalOrder());
    return '(' + conjunction.operands.stream()
      .map(this::visitParenthesized)
      .collect(Collectors.joining(" & ")) + ')';
  }

  /**
   * Prints the operands separated by {@code |}, in their order, in parentheses.
   *
   * @param disjunction
   *     the disjunction to print
   * @return the printed disjunction
   */
  @Override
  public String visit(Disjunction disjunction) {
    assert Comparators.isInStrictOrder(disjunction.operands, Comparator.naturalOrder());
    return '(' + disjunction.operands.stream()
      .map(this::visitParenthesized)
      .collect(Collectors.joining(" | ")) + ')';
  }

  /**
   * Prints the operator symbol followed by its operand in parentheses.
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
   * Prints the operator symbol followed by its operand in parentheses.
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
   * Prints an exclamation mark, a space, and the operand in parentheses.
   *
   * @param negation
   *     the negation to print
   * @return the printed negation
   */
  @Override
  public String visit(Negation negation) {
    return "! " + visitParenthesized(negation.operand());
  }

  /**
   * Prints the name of the proposition, preceded by an exclamation mark if the literal is negated.
   *
   * @param literal
   *     the literal to print
   * @return the name of the proposition of {@code literal}, or {@code p} followed by its index when
   *     no list of names is available
   * @throws IndexOutOfBoundsException
   *     if the list of names does not reach the index of the proposition
   */
  @Override
  public String visit(Literal literal) {
    String name = atomicPropositions == null
      ? "p" + literal.getAtom()
      : atomicPropositions.get(literal.getAtom());
    return literal.isNegated() ? '!' + name : name;
  }

  /**
   * Prints both operands in parentheses, separated by the operator symbol, and wraps the result in
   * parentheses.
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
   * Prints both operands in parentheses, separated by the operator symbol, and wraps the result in
   * parentheses.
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
   * Prints both operands in parentheses, separated by the operator symbol, and wraps the result in
   * parentheses.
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
   * Prints both operands in parentheses, separated by the operator symbol, and wraps the result in
   * parentheses.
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
   * Prints the operator symbol followed by its operand in parentheses.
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
    return operator.operatorSymbol() + visitParenthesized(operator.operand());
  }

  private String visit(Formula.BinaryTemporalOperator operator) {
    return "((" + operator.leftOperand().accept(this) + ") "
      + operator.operatorSymbol()
      + " (" + operator.rightOperand().accept(this) + "))";
  }

  private String visitParenthesized(Formula formula) {
    return parenthesize ? '(' + formula.accept(this) + ')' : formula.accept(this);
  }
}