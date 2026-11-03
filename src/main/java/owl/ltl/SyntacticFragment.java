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

import java.util.Set;

// Deliberately go against the advice from
// https://github.com/google/error-prone/blob/master/docs/bugpattern/ImmutableEnumChecker.md
// Field clazzes is immutable
/**
 * A syntactic fragment of LTL, described by the set of operator classes its formulas may use.
 *
 * <p>The fragments are {@code ALL}, {@code NNF}, {@code FGMU}, {@code FGX}, and {@code
 * SINGLE_STEP}. Whether a given formula lies in a fragment is decided by {@link #contains}, which
 * inspects the operator classes appearing in the formula.
 */
@SuppressWarnings("ImmutableEnumChecker")
public enum SyntacticFragment {

  /**
   * The fragment of all formulas, including those using {@link Negation} and {@link Biconditional}.
   */
  ALL(Set.of(
    // Boolean Operators
    Biconditional.class,
    BooleanConstant.class,
    Conjunction.class,
    Disjunction.class,
    Negation.class,

    // Temporal Operators
    Literal.class, XOperator.class,
    FOperator.class, UOperator.class, MOperator.class,
    GOperator.class, WOperator.class, ROperator.class)),

  /**
   * The negation normal form, i.e., every operator class except {@link Negation} and {@link
   * Biconditional}.
   */
  NNF(Set.of(
    // Boolean Operators
    BooleanConstant.class, Conjunction.class, Disjunction.class,

    // Temporal Operators
    Literal.class, XOperator.class,
    FOperator.class, UOperator.class, MOperator.class,
    GOperator.class, WOperator.class, ROperator.class)),

  /**
   * The fragment of the negation normal form restricted to the temporal operators {@code X}, {@code
   * F}, {@code G}, {@code U}, and {@code M}: the weak until operator {@code W} and the weak release
   * operator {@code R} are excluded, while the strong release operator {@code M} is allowed.
   */
  @SuppressWarnings("SpellCheckingInspection")
  FGMU(Set.of(
    // Boolean Operators
    BooleanConstant.class, Conjunction.class, Disjunction.class,

    // Temporal Operators
    Literal.class, XOperator.class,
    FOperator.class, UOperator.class, MOperator.class,
    GOperator.class)),

  /**
   * The fragment of the negation normal form restricted to the temporal operators {@code X}, {@code
   * F}, and {@code G}.
   */
  FGX(Set.of(
    // Boolean Operators
    BooleanConstant.class, Conjunction.class, Disjunction.class,

    // Temporal Operators
    Literal.class, XOperator.class, FOperator.class, GOperator.class)),

  /**
   * The fragment of propositional formulas, i.e., the Boolean combinations of literals without any
   * temporal operator.
   */
  SINGLE_STEP(Set.of(
    // Boolean Operators
    BooleanConstant.class, Conjunction.class, Disjunction.class,

    // Temporal Operators
    Literal.class));

  private final Set<Class<? extends Formula>> clazzes;

  SyntacticFragment(Set<Class<? extends Formula>> clazzes) {
    this.clazzes = Set.copyOf(clazzes);
  }

  /**
   * Returns the operator classes a formula of this fragment is allowed to use.
   *
   * @return the permitted operator classes
   */
  public Set<Class<? extends Formula>> classes() {
    return clazzes;
  }

  /**
   * Tests whether the given formula only uses operator classes permitted by this fragment.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula lies in this fragment
   */
  public boolean contains(Formula formula) {
    return formula.allMatch(x -> clazzes.contains(x.getClass()));
  }

  /**
   * Tests whether the formula of the given input only uses operator classes permitted by this
   * fragment.
   *
   * @param formula
   *     the input to test
   * @return true if the formula lies in this fragment
   */
  public boolean contains(LabelledFormula formula) {
    return contains(formula.formula());
  }
}
