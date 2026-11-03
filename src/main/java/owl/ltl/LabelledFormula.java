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

import static com.google.common.base.Preconditions.checkArgument;

import com.google.auto.value.AutoValue;
import java.util.List;
import owl.collections.Collections3;
import owl.ltl.visitors.PrintVisitor;

/**
 * A formula together with the names of its atomic propositions. The index of a proposition inside a
 * {@link Formula} is a position in the list returned by {@link #atomicPropositions()}, so the pair
 * is the complete description of an input to a translation.
 *
 * <p>Parse an input and negate it:
 * <pre>{@code
 * LabelledFormula input = LtlParser.parse("G (a | F b)");
 * input.atomicPropositions(); // [a, b]
 * LabelledFormula negation = input.not();
 * }</pre>
 */
@AutoValue
public abstract class LabelledFormula {
  /**
   * Returns the names of the atomic propositions, ordered by the index under which they appear in
   * the formula.
   *
   * @return the names of the atomic propositions
   */
  public abstract List<String> atomicPropositions();

  /**
   * Returns the underlying formula.
   *
   * @return the formula
   */
  public abstract Formula formula();

  /**
   * Combines a formula with the names of its atomic propositions. Trailing names that the formula
   * does not use are dropped.
   *
   * @param formula
   *     the formula to label
   * @param atomicPropositions
   *     the distinct names of the atomic propositions, ordered by index
   * @return the labelled formula
   * @throws IllegalArgumentException
   *     if the names are not distinct or do not cover every atomic proposition of the formula
   */
  public static LabelledFormula of(Formula formula, List<String> atomicPropositions) {
    int atomicPropositionsSize = formula.atomicPropositions(true).length();
    checkArgument(Collections3.isDistinct(atomicPropositions));
    checkArgument(atomicPropositionsSize <= atomicPropositions.size());

    // Avoid creating a subList.
    if (atomicPropositionsSize == atomicPropositions.size()) {
      return new AutoValue_LabelledFormula(List.copyOf(atomicPropositions), formula);
    }

    return new AutoValue_LabelledFormula(
      List.copyOf(atomicPropositions.subList(0, atomicPropositionsSize)), formula);
  }

  /**
   * Combines the atomic propositions of this input with the given formula.
   *
   * @param formula
   *     the formula to label with the atomic propositions of this input
   * @return the labelled formula
   */
  public LabelledFormula wrap(Formula formula) {
    return of(formula, atomicPropositions());
  }

  /**
   * Returns a labelled formula for the negation of the underlying formula.
   *
   * @return the negation of this input
   */
  public LabelledFormula not() {
    return wrap(formula().not());
  }

  /**
   * Returns a labelled formula for the negation normal form of the underlying formula.
   *
   * @return the negation normal form of this input
   */
  public LabelledFormula nnf() {
    return wrap(formula().nnf());
  }

  /**
   * Prints the formula with its atomic propositions named and with every operand parenthesized, in
   * the form described by {@link owl.ltl.visitors.PrintVisitor}.
   *
   * @return this input as a string
   */
  @Override
  public String toString() {
    return PrintVisitor.toString(this, true);
  }
}
