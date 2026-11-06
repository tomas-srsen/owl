/*
 * Copyright (C) 2020, 2022  (Salomon Sickert)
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

package owl.logic.propositional;

import com.google.common.base.Preconditions;
import com.google.common.collect.Comparators;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.BiFunction;
import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * A propositional formula over an arbitrary type of variables.
 *
 * <p>The formula is a tree whose leaves are {@link Variable}s and whose inner nodes are the
 * operators {@link Negation}, {@link Conjunction}, {@link Disjunction} and {@link Biconditional};
 * a formula is not necessarily in negation normal form, see {@link #nnf()}. The operator records
 * implement {@code equals} and {@code hashCode} manually instead of relying on the generated
 * implementations, which work around an incompatibility of method handles with the native-image
 * configuration of Owl.
 *
 * <p>Build formulas with the {@code of} factories of the operator records, which simplify the
 * result as far as possible without increasing the size of the syntax tree:
 *
 * <pre>{@code
 * PropositionalFormula<String> formula = Disjunction.of(
 *     Variable.of("a"),
 *     Conjunction.of(Variable.of("b"), Negation.of(Variable.of("c"))));
 *
 * formula.evaluate(Set.of("a"));  // true
 * formula.evaluate(Set.of("c"));  // false
 * }</pre>
 *
 * @param <T>
 *     the type of the variables of this formula
 */
public sealed interface PropositionalFormula<T> {

  /**
   * Tests whether this formula is satisfied by the given assignment.
   *
   * @param assignment
   *     the variables that are true; every variable that is not contained is false
   * @return true if this formula evaluates to true under the given assignment
   */
  boolean evaluate(Set<? extends T> assignment);

  /**
   * Constructs a formula in negation normal form that is equivalent to this one.
   *
   * @return an equivalent formula in negation normal form
   */
  default PropositionalFormula<T> nnf() {
    return nnf(false);
  }

  /**
   * Substitutes every occurrence of the given variable by an arbitrary formula.
   *
   * @param variable
   *     the variable to replace
   * @param substitution
   *     the formula replacing every occurrence of the variable
   * @return the resulting formula, which is this instance if the substitution does not change the
   *     formula
   */
  PropositionalFormula<T> substitute(T variable, PropositionalFormula<T> substitution);

  /**
   * Substitutes every variable by the formula that the given function returns for it, which may
   * change the variable type.
   *
   * @param <S>
   *     the variable type of the result
   * @param substitution
   *     the function applied to every variable of this formula
   * @return the resulting formula over the new variable type
   */
  <S> PropositionalFormula<S> substitute(
      Function<? super T, ? extends PropositionalFormula<S>> substitution);

  /**
   * Rewrites this formula into negation normal form, in which negations appear only in front of
   * variables.
   *
   * <p>Unlike {@link #not()}, which places the negation in front of the formula, this method
   * pushes the negation onto the operands.
   *
   * @param negated
   *     if set, the negation normal form of the negation of this formula is computed
   * @return a formula in negation normal form that is equivalent to this formula, or to its
   *     negation
   */
  PropositionalFormula<T> nnf(boolean negated);

  /**
   * Creates the constant formula with the given truth value.
   *
   * @param constant
   *     the truth value the formula shall evaluate to
   * @return the constant formula that evaluates to the given truth value under every assignment
   */
  static <V> PropositionalFormula<V> constant(boolean constant) {
    return constant ? trueConstant() : falseConstant();
  }

  /**
   * Returns the formula that is satisfied by every assignment.
   *
   * <p>A single instance is shared and merely cast to the requested variable type; it is
   * represented by a conjunction without conjuncts, see {@link #isTrue()}.
   *
   * @return the constant true formula over an arbitrary variable type
   */
  @SuppressWarnings("unchecked")
  static <V> PropositionalFormula<V> trueConstant() {
    return (PropositionalFormula<V>) Conjunction.TRUE;
  }

  /**
   * Returns the formula that is refuted by every assignment.
   *
   * <p>A single instance is shared and merely cast to the requested variable type; it is
   * represented by a disjunction without disjuncts, see {@link #isFalse()}.
   *
   * @return the constant false formula over an arbitrary variable type
   */
  @SuppressWarnings("unchecked")
  static <V> PropositionalFormula<V> falseConstant() {
    return (PropositionalFormula<V>) Disjunction.FALSE;
  }

  /**
   * Returns the height of the syntax tree of this formula.
   *
   * @return {@code 1} for a variable, {@code 0} for a constant, and one plus the maximum height of
   *     the operands for a compound formula
   */
  int height();

  /**
   * Tests whether this formula is the constant false.
   *
   * @return true if this formula is represented by a disjunction without disjuncts
   */
  default boolean isFalse() {
    return this instanceof Disjunction<T> disjunction && disjunction.disjuncts.isEmpty();
  }

  /**
   * Tests whether this formula is the constant true.
   *
   * @return true if this formula is represented by a conjunction without conjuncts
   */
  default boolean isTrue() {
    return this instanceof Conjunction<T> conjunction && conjunction.conjuncts.isEmpty();
  }

  /**
   * Returns the variables occurring in this formula.
   *
   * <p>The set is collected from scratch on every call, so two calls do not return the same
   * instance.
   *
   * @return the set of all variables occurring in this formula
   */
  default Set<T> variables() {
    return countVariables().keySet();
  }

  /**
   * Creates the conjunction of this formula and the given one.
   *
   * <p>The method examines the operands and might choose to construct a simpler formula: a conjunct
   * that is false makes the whole conjunction false, the constant true is absorbed, and nested
   * conjunctions are flattened. However, the size of the syntax tree is not increased. In order to
   * syntactically construct a conjunction of the two operands, use the {@link Conjunction}
   * constructor.
   *
   * @param that
   *     the second conjunct
   * @return the conjunction of both formulas
   */
  default PropositionalFormula<T> and(PropositionalFormula<T> that) {
    return Conjunction.of(this, that);
  }

  /**
   * Creates the disjunction of this formula and the given one.
   *
   * <p>The method examines the operands and might choose to construct a simpler formula: a disjunct
   * that is true makes the whole disjunction true, the constant false is absorbed, and nested
   * disjunctions are flattened. However, the size of the syntax tree is not increased. In order to
   * syntactically construct a disjunction of the two operands, use the {@link Disjunction}
   * constructor.
   *
   * @param that
   *     the second disjunct
   * @return the disjunction of both formulas
   */
  default PropositionalFormula<T> or(PropositionalFormula<T> that) {
    return Disjunction.of(this, that);
  }

  /**
   * Creates the negation of this formula.
   *
   * <p>Negating a constant yields the opposite constant and a double negation is removed, but the
   * negation is not pushed into the operands; use {@link #nnf()} for that.
   *
   * @return the negation of this formula
   */
  default PropositionalFormula<T> not() {
    return Negation.of(this);
  }

  /**
   * Tests whether the given variable occurs in this formula.
   *
   * @param variable
   *     the variable to look for
   * @return true if the variable occurs at least once
   */
  boolean containsVariable(T variable);

  /**
   * Returns the smallest variable occurring in this formula according to the given comparator.
   *
   * @param comparator
   *     the order in which the variables are compared
   * @return the smallest occurring variable, or {@code null} if the formula contains no variable
   */
  @Nullable
  T minVariable(Comparator<T> comparator);

  /**
   * Counts the occurrences of every variable of this formula.
   *
   * @return a fresh map from each occurring variable to its number of occurrences
   */
  default Map<T, Integer> countVariables() {
    Map<T, Integer> occurrences = new HashMap<>();
    countVariables(occurrences);
    return occurrences;
  }

  /**
   * Computes for every variable of this formula how it occurs with respect to negation.
   *
   * <p>All occurrences of a variable inside a {@link Biconditional} are reported as {@link
   * Polarity#MIXED}, even when the variable occurs unnegated only.
   *
   * @return a fresh and mutable map from each occurring variable to its polarity
   */
  Map<T, Polarity> polarities();

  /**
   * Applies the given function to every variable of this formula and rebuilds the formula over the
   * resulting variables.
   *
   * <p>The result is created by the factory methods of the operator classes and may therefore be
   * structurally simpler than the input, for example when two operands become equal.
   *
   * @param <R>
   *     the variable type of the result
   * @param mapper
   *     the function applied to every variable
   * @return the formula obtained from the mapped variables
   */
  <R> PropositionalFormula<R> map(Function<? super T, R> mapper);

  /**
   * Adds the number of occurrences of each variable of this formula to the given map.
   *
   * @param occurrences
   *     the map to be updated; variables that do not occur in it are inserted
   */
  void countVariables(Map<T, Integer> occurrences);

  /**
   * Renders this formula as a string, using the Unicode symbols for the operators and the
   * constants.
   *
   * <p>This is {@link #toString(boolean)} with {@code utf8} set.
   *
   * @return a string representation of this formula
   */
  @Override
  String toString();

  /**
   * Renders this formula as a string, using ASCII operators if {@code utf8} is not set.
   *
   * <p>Calling {@link #toString()} is the same as calling this method with {@code utf8} set.
   *
   * @param utf8
   *     if set, use the Unicode symbols for the operators and the constants
   * @return a string representation of this formula
   */
  default String toString(boolean utf8) {
    return toString(utf8, null);
  }

  /**
   * Renders this formula as a string and prints variables by means of the given function.
   *
   * <p>The function is applied to every variable together with a flag that tells whether the
   * variable is directly negated; for a directly negated variable its result replaces the whole
   * rendering, negation symbol included. The function may be {@code null}, in which case {@link
   * Object#toString} of the variable is used.
   *
   * @param utf8
   *     if set, use the Unicode symbols for the operators and the constants
   * @param variableToString
   *     the function printing a variable, or {@code null}
   * @return a string representation of this formula
   */
  String toString(boolean utf8, @Nullable BiFunction<? super T, Boolean, String> variableToString);

  /**
   * Describes how a variable occurs in a formula with respect to negation.
   *
   * <p>A variable that occurs exclusively unnegated is {@link #POSITIVE}, one that occurs
   * exclusively under a negation is {@link #NEGATIVE}, and {@link #MIXED} denotes a variable that
   * occurs in both ways. A {@link Biconditional} reports all of its variables as {@link #MIXED}
   * since an equivalence may depend on a variable in both ways at once.
   */
  enum Polarity {

    /**
     * The variable occurs in the formula unnegated only.
     */
    POSITIVE,

    /**
     * The variable occurs in the formula negated only.
     */
    NEGATIVE,

    /**
     * The variable occurs in the formula both negated and unnegated.
     */
    MIXED
  }

  /**
   * Returns the freshly constructed formula unless it is equal to this one, in which case this
   * instance is returned.
   *
   * <p>All rewriting methods of this interface funnel their result through this method, which keeps
   * equal formulas sharing a single instance whenever a substitution or a rewriting step yields the
   * formula it was applied to.
   *
   * @param <S>
   *     the variable type of the given formula
   * @param newObject
   *     the freshly constructed formula
   * @return this instance if both formulas are equal, and {@code newObject} otherwise
   */
  @SuppressWarnings("unchecked")
  default <S> PropositionalFormula<S> deduplicate(PropositionalFormula<S> newObject) {
    if (this.equals(newObject)) {
      return (PropositionalFormula<S>) this;
    }

    return newObject;
  }

  /**
   * A formula that is satisfied exactly if both operands evaluate to the same value.
   *
   * <p>Instances should be created by {@link #of}, which resolves a constant operand, collapses two
   * equal operands to the constant true and rewrites a pair of negated operands into an equivalence
   * of their operands. In contrast to {@link Conjunction} and {@link Disjunction}, {@link #of} does
   * not flatten nested biconditionals.
   */
  record Biconditional<T>(PropositionalFormula<T> leftOperand,
                          PropositionalFormula<T> rightOperand)
      implements PropositionalFormula<T> {

    /**
     * Creates a formula satisfied exactly when both operands evaluate to the same value, resolving
     * constants and equal operands.
     *
     * @param leftOperand
     *     the left operand of the equivalence
     * @param rightOperand
     *     the right operand of the equivalence
     * @return the other operand if one of them is the constant true, the negation of the other one
     *     if one of them is the constant false, the constant true for two equal operands, and an
     *     equivalence over them otherwise
     */
    public static <T> PropositionalFormula<T> of(
        PropositionalFormula<T> leftOperand, PropositionalFormula<T> rightOperand) {

      if (leftOperand.isTrue()) {
        return rightOperand;
      }

      if (leftOperand.isFalse()) {
        return Negation.of(rightOperand);
      }

      if (rightOperand.isTrue()) {
        return leftOperand;
      }

      if (rightOperand.isFalse()) {
        return Negation.of(leftOperand);
      }

      if (leftOperand.equals(rightOperand)) {
        return trueConstant();
      }

      if (leftOperand instanceof Negation && rightOperand instanceof Negation) {
        return of(((Negation<T>) leftOperand).operand, ((Negation<T>) rightOperand).operand);
      }

      return new Biconditional<>(leftOperand, rightOperand);
    }

    @Override
    public boolean evaluate(Set<? extends T> assignment) {
      return leftOperand.evaluate(assignment) == rightOperand.evaluate(assignment);
    }

    @Override
    public PropositionalFormula<T> substitute(
        T variable, PropositionalFormula<T> substitution) {

      return deduplicate(Biconditional.of(
          leftOperand.substitute(variable, substitution),
          rightOperand.substitute(variable, substitution)));
    }

    @Override
    public <S> PropositionalFormula<S> substitute(
        Function<? super T, ? extends PropositionalFormula<S>> substitution) {

      return deduplicate(Biconditional.of(
          leftOperand.substitute(substitution), rightOperand.substitute(substitution)));
    }

    @Override
    public PropositionalFormula<T> nnf(boolean negated) {
      return Disjunction.of(
          Conjunction.of(leftOperand.nnf(false), rightOperand.nnf(false)),
          Conjunction.of(leftOperand.nnf(true), rightOperand.nnf(true))).nnf(negated);
    }

    @Override
    public Map<T, Polarity> polarities() {
      Map<T, Polarity> polarity = rightOperand.polarities();
      polarity.putAll(leftOperand.polarities());
      polarity.replaceAll((x, y) -> Polarity.MIXED);
      return polarity;
    }

    @Override
    public <R> PropositionalFormula<R> map(Function<? super T, R> mapper) {
      return deduplicate(Biconditional.of(leftOperand.map(mapper), rightOperand.map(mapper)));
    }

    @Override
    public void countVariables(Map<T, Integer> occurrences) {
      leftOperand.countVariables(occurrences);
      rightOperand.countVariables(occurrences);
    }

    @Override
    public int height() {
      return Math.max(leftOperand.height(), rightOperand.height()) + 1;
    }

    @Override
    public boolean containsVariable(T variable) {
      return leftOperand.containsVariable(variable) || rightOperand.containsVariable(variable);
    }

    @Override
    @Nullable
    public T minVariable(Comparator<T> comparator) {
      return Comparators.min(
          leftOperand.minVariable(comparator),
          rightOperand.minVariable(comparator),
          comparator);
    }

    @Override
    public String toString() {
      return toString(true);
    }

    @Override
    public String toString(boolean utf8,
        @Nullable BiFunction<? super T, Boolean, String> variableToString) {
      return leftOperand.toString(utf8, variableToString)
          + (utf8 ? "↔" : "<->")
          + rightOperand.toString(utf8, variableToString);
    }

    @Override
    public boolean equals(Object o) {
      return this == o || o instanceof Biconditional<?> that
          && leftOperand.equals(that.leftOperand)
          && rightOperand.equals(that.rightOperand);
    }

    @Override
    public int hashCode() {
      return Biconditional.class.hashCode() + leftOperand.hashCode() + rightOperand.hashCode();
    }
  }

  /**
   * A conjunction of propositional formulas, stored as a flat list of conjuncts.
   *
   * <p>An empty list denotes the constant true. Use {@link #of} for construction: it flattens
   * nested conjunctions, absorbs the constant true and returns the sole remaining operand if
   * nothing but one conjunct is left, so that a conjunction created by {@link #of} always has at
   * least two conjuncts. The canonical constructor instead only guarantees that no conjunct is
   * itself a conjunction, and so it is possible to construct a conjunction over a single operand.
   *
   * <p>The list returned by {@code conjuncts()} is immutable.
   */
  record Conjunction<T>(List<PropositionalFormula<T>> conjuncts)
      implements PropositionalFormula<T> {

    private static final Conjunction<?> TRUE = new Conjunction<>(List.of());

    public Conjunction {
      conjuncts = List.copyOf(conjuncts);

      for (PropositionalFormula<T> conjunct : conjuncts) {
        Preconditions.checkArgument(!(conjunct instanceof Conjunction));
      }
    }

    /**
     * Creates the conjunction of the two given operands, flattening nested conjunctions and
     * yielding the constant false for a false operand.
     *
     * @param operand1
     *     the first operand of the conjunction
     * @param operand2
     *     the second operand of the conjunction
     * @return the constant false if an operand is the constant false, and a conjunction over the
     *     operands otherwise
     */
    public static <T> PropositionalFormula<T> of(
        PropositionalFormula<T> operand1,
        PropositionalFormula<T> operand2) {

      return ofTrusted(new ArrayList<>(List.of(operand1, operand2)));
    }

    /**
     * Creates the conjunction of the three given operands, flattening nested conjunctions and
     * yielding the constant false for a false operand.
     *
     * @param operand1
     *     the first operand of the conjunction
     * @param operand2
     *     the second operand of the conjunction
     * @param operand3
     *     the third operand of the conjunction
     * @return the constant false if an operand is the constant false, and a conjunction over the
     *     operands otherwise
     */
    public static <T> PropositionalFormula<T> of(
        PropositionalFormula<T> operand1,
        PropositionalFormula<T> operand2,
        PropositionalFormula<T> operand3) {

      return ofTrusted(new ArrayList<>(List.of(operand1, operand2, operand3)));
    }

    /**
     * Creates the conjunction of the given operands, flattening nested conjunctions.
     *
     * @param conjuncts
     *     the formulas to conjoin
     * @return the constant false if an operand is the constant false, the constant true if no
     *     operand is left, the single remaining operand if only one is left, and a conjunction over
     *     the operands otherwise
     */
    public static <T> PropositionalFormula<T>
    of(List<? extends PropositionalFormula<T>> conjuncts) {

      return ofTrusted(new ArrayList<>(conjuncts));
    }

    private static <T> PropositionalFormula<T>
    ofTrusted(ArrayList<PropositionalFormula<T>> conjuncts) {

      for (int i = 0; i < conjuncts.size(); i++) {
        var conjunct = conjuncts.get(i);

        if (conjunct.isFalse()) {
          return falseConstant();
        }

        if (conjunct instanceof Conjunction<T> conjunction) {
          var oldElement = conjuncts.remove(i);
          assert conjunction == oldElement;
          conjuncts.addAll(i, conjunction.conjuncts);
          i--;
        }
      }

      return switch (conjuncts.size()) {
        case 0 -> trueConstant();
        case 1 -> conjuncts.get(0);
        default -> new Conjunction<>(conjuncts);
      };
    }

    @Override
    public boolean evaluate(Set<? extends T> assignment) {
      for (PropositionalFormula<T> x : conjuncts) {
        if (!x.evaluate(assignment)) {
          return false;
        }
      }

      return true;
    }

    @Override
    public PropositionalFormula<T> nnf(boolean negated) {
      return negated
          ? Disjunction.ofTrusted(mapOperands(x -> x.nnf(negated)))
          : deduplicate(Conjunction.ofTrusted(mapOperands(x -> x.nnf(negated))));
    }

    @Override
    public Map<T, Polarity> polarities() {
      Map<T, Polarity> polarityMap = new HashMap<>();

      for (PropositionalFormula<T> conjunct : conjuncts) {
        conjunct.polarities().forEach((variable, polarity) -> {
          polarityMap.compute(variable, (oldKey, oldPolarity) -> {
            if (polarity == oldPolarity || oldPolarity == null) {
              return polarity;
            }

            return Polarity.MIXED;
          });
        });
      }

      return polarityMap;
    }

    @Override
    public void countVariables(Map<T, Integer> occurrences) {
      conjuncts.forEach(x -> x.countVariables(occurrences));
    }

    @Override
    public <R> PropositionalFormula<R> map(Function<? super T, R> mapper) {
      return deduplicate(Conjunction.ofTrusted(mapOperands(x -> x.map(mapper))));
    }

    @Override
    public int height() {
      int height = 0;

      for (var conjunct : conjuncts) {
        height = Math.max(height, conjunct.height() + 1);
      }

      return height;
    }

    @Override
    public String toString() {
      return toString(true);
    }

    @Override
    public String toString(boolean utf8,
        @Nullable BiFunction<? super T, Boolean, String> variableToString) {
      return switch (conjuncts.size()) {
        case 0 -> utf8 ? "⊤" : "t";
        case 1 -> conjuncts.get(0).toString(utf8, variableToString);
        default -> {
          StringJoiner joiner = new StringJoiner(utf8 ? " ∧ " : " & ", "(", ")");

          for (PropositionalFormula<T> conjunct : conjuncts) {
            joiner.add(conjunct.toString(utf8, variableToString));
          }

          yield joiner.toString();
        }
      };
    }

    @Override
    public PropositionalFormula<T> substitute(T variable,
        PropositionalFormula<T> substitution) {

      return deduplicate(
          Conjunction.ofTrusted(mapOperands(x -> x.substitute(variable, substitution))));
    }

    @Override
    public <S> PropositionalFormula<S> substitute(
        Function<? super T, ? extends PropositionalFormula<S>> substitution) {
      return deduplicate(Conjunction.ofTrusted(mapOperands(x -> x.substitute(substitution))));
    }

    @Override
    public boolean containsVariable(T variable) {
      for (int i = 0, s = conjuncts.size(); i < s; i++) {
        if (conjuncts.get(i).containsVariable(variable)) {
          return true;
        }
      }

      return false;
    }

    private <S> ArrayList<PropositionalFormula<S>> mapOperands(
        Function<PropositionalFormula<T>, PropositionalFormula<S>> mapper) {
      var operands = new ArrayList<PropositionalFormula<S>>(this.conjuncts.size());
      for (var conjunct : this.conjuncts) {
        operands.add(mapper.apply(conjunct));
      }
      return operands;
    }

    @Override
    @Nullable
    public T minVariable(Comparator<T> comparator) {
      if (conjuncts.isEmpty()) {
        return null;
      }

      T min = Objects.requireNonNull(conjuncts.get(0).minVariable(comparator));

      for (int i = 1, s = conjuncts.size(); i < s; i++) {
        min = Comparators.min(
            min,
            Objects.requireNonNull(conjuncts.get(i).minVariable(comparator)),
            comparator);
      }

      return min;
    }

    @Override
    public boolean equals(Object o) {
      return this == o
          || o instanceof Conjunction<?> that && conjuncts.equals(that.conjuncts);
    }

    @Override
    public int hashCode() {
      return Conjunction.class.hashCode() + conjuncts.hashCode();
    }
  }

  /**
   * A disjunction of propositional formulas, stored as a flat list of disjuncts.
   *
   * <p>An empty list denotes the constant false. Use {@link #of} for construction: it flattens
   * nested disjunctions, absorbs the constant false and returns the sole remaining operand if
   * nothing but one disjunct is left, so that a disjunction created by {@link #of} always has at
   * least two disjuncts. The canonical constructor instead only guarantees that no disjunct is
   * itself a disjunction, and so it is possible to construct a disjunction over a single operand.
   *
   * <p>The list returned by {@code disjuncts()} is immutable.
   */
  record Disjunction<T>(List<PropositionalFormula<T>> disjuncts)
      implements PropositionalFormula<T> {

    private static final Disjunction<?> FALSE = new Disjunction<>(List.of());

    public Disjunction {
      disjuncts = List.copyOf(disjuncts);

      for (PropositionalFormula<T> disjunct : disjuncts) {
        Preconditions.checkArgument(!(disjunct instanceof Disjunction));
      }
    }

    /**
     * Creates the disjunction of the two given operands, flattening nested disjunctions and
     * yielding the constant true for a true operand.
     *
     * @param operand1
     *     the first operand of the disjunction
     * @param operand2
     *     the second operand of the disjunction
     * @return the constant true if an operand is the constant true, and a disjunction over the
     *     operands otherwise
     */
    public static <T> PropositionalFormula<T> of(
        PropositionalFormula<T> operand1,
        PropositionalFormula<T> operand2) {

      return ofTrusted(new ArrayList<>(List.of(operand1, operand2)));
    }

    /**
     * Creates the disjunction of the three given operands, flattening nested disjunctions and
     * yielding the constant true for a true operand.
     *
     * @param operand1
     *     the first operand of the disjunction
     * @param operand2
     *     the second operand of the disjunction
     * @param operand3
     *     the third operand of the disjunction
     * @return the constant true if an operand is the constant true, and a disjunction over the
     *     operands otherwise
     */
    public static <T> PropositionalFormula<T> of(
        PropositionalFormula<T> operand1,
        PropositionalFormula<T> operand2,
        PropositionalFormula<T> operand3) {

      return ofTrusted(new ArrayList<>(List.of(operand1, operand2, operand3)));
    }

    /**
     * Creates the disjunction of the given operands, flattening nested disjunctions.
     *
     * @param disjuncts
     *     the formulas to disjoin
     * @return the constant true if an operand is the constant true, the constant false if no
     *     operand is left, the single remaining operand if only one is left, and a disjunction over
     *     the operands otherwise
     */
    public static <T> PropositionalFormula<T>
    of(List<? extends PropositionalFormula<T>> disjuncts) {

      return ofTrusted(new ArrayList<>(disjuncts));
    }

    private static <T> PropositionalFormula<T>
    ofTrusted(ArrayList<PropositionalFormula<T>> disjuncts) {

      for (int i = 0; i < disjuncts.size(); i++) {
        var disjunct = disjuncts.get(i);

        if (disjunct.isTrue()) {
          return trueConstant();
        }

        if (disjunct instanceof Disjunction<T> disjunction) {
          var oldElement = disjuncts.remove(i);
          assert disjunction == oldElement;
          disjuncts.addAll(i, disjunction.disjuncts);
          i--;
        }
      }

      return switch (disjuncts.size()) {
        case 0 -> falseConstant();
        case 1 -> disjuncts.iterator().next();
        default -> new Disjunction<>(disjuncts);
      };
    }

    @Override
    public boolean evaluate(Set<? extends T> assignment) {
      for (PropositionalFormula<T> x : disjuncts) {
        if (x.evaluate(assignment)) {
          return true;
        }
      }

      return false;
    }

    @Override
    public PropositionalFormula<T> nnf(boolean negated) {
      return negated
          ? Conjunction.ofTrusted(mapOperands(x -> x.nnf(negated)))
          : deduplicate(Disjunction.ofTrusted(mapOperands(x -> x.nnf(negated))));
    }

    @Override
    public Map<T, Polarity> polarities() {
      Map<T, Polarity> polarityMap = new HashMap<>();

      for (PropositionalFormula<T> disjunct : disjuncts) {
        disjunct.polarities().forEach((variable, polarity) -> {
          polarityMap.compute(variable, (oldKey, oldPolarity) -> {
            if (polarity == oldPolarity || oldPolarity == null) {
              return polarity;
            }

            return Polarity.MIXED;
          });
        });
      }

      return polarityMap;
    }

    @Override
    public void countVariables(Map<T, Integer> occurrences) {
      disjuncts.forEach(x -> x.countVariables(occurrences));
    }

    @Override
    public <R> PropositionalFormula<R> map(Function<? super T, R> mapper) {
      return deduplicate(Disjunction.ofTrusted(mapOperands(x -> x.map(mapper))));
    }

    @Override
    public int height() {
      int height = 0;

      for (var disjunct : disjuncts) {
        height = Math.max(height, disjunct.height() + 1);
      }

      return height;
    }

    @Override
    public String toString() {
      return toString(true);
    }

    @Override
    public String toString(boolean utf8,
        @Nullable BiFunction<? super T, Boolean, String> variableToString) {
      return switch (disjuncts.size()) {
        case 0 -> utf8 ? "⊥" : "f";
        case 1 -> disjuncts.get(0).toString(utf8, variableToString);
        default -> {
          StringJoiner joiner = new StringJoiner(utf8 ? " ∨ " : " | ", "(", ")");

          for (PropositionalFormula<T> disjunct : disjuncts) {
            joiner.add(disjunct.toString(utf8, variableToString));
          }

          yield joiner.toString();
        }
      };
    }

    @Override
    public PropositionalFormula<T> substitute(T variable,
        PropositionalFormula<T> substitution) {

      return deduplicate(
          Disjunction.ofTrusted(mapOperands(x -> x.substitute(variable, substitution))));
    }

    @Override
    public <S> PropositionalFormula<S> substitute(
        Function<? super T, ? extends PropositionalFormula<S>> substitution) {
      return deduplicate(Disjunction.ofTrusted(mapOperands(x -> x.substitute(substitution))));
    }

    @Override
    public boolean containsVariable(T variable) {
      for (int i = 0, s = disjuncts.size(); i < s; i++) {
        if (disjuncts.get(i).containsVariable(variable)) {
          return true;
        }
      }

      return false;
    }

    @Override
    @Nullable
    public T minVariable(Comparator<T> comparator) {
      if (disjuncts.isEmpty()) {
        return null;
      }

      T min = Objects.requireNonNull(disjuncts.get(0).minVariable(comparator));

      for (int i = 1, s = disjuncts.size(); i < s; i++) {
        min = Comparators.min(
            min,
            Objects.requireNonNull(disjuncts.get(i).minVariable(comparator)),
            comparator);
      }

      return min;
    }

    private <S> ArrayList<PropositionalFormula<S>> mapOperands(
        Function<PropositionalFormula<T>, PropositionalFormula<S>> mapper) {
      var operands = new ArrayList<PropositionalFormula<S>>(this.disjuncts.size());
      for (var conjunct : this.disjuncts) {
        operands.add(mapper.apply(conjunct));
      }
      return operands;
    }

    @Override
    public boolean equals(Object o) {
      return this == o
          || o instanceof Disjunction<?> that && disjuncts.equals(that.disjuncts);
    }

    @Override
    public int hashCode() {
      return Disjunction.class.hashCode() + disjuncts.hashCode();
    }
  }

  /**
   * An explicit negation of a single formula.
   *
   * <p>Use {@link #of} for construction: it returns the opposite constant for a constant operand
   * and the operand itself for a negated negation. The canonical constructor rejects both cases
   * with an {@link IllegalArgumentException}, which keeps negations applied to non-constant,
   * non-negated formulas only.
   */
  record Negation<T>(PropositionalFormula<T> operand) implements PropositionalFormula<T> {

    public Negation {
      Preconditions.checkArgument(!operand.isTrue());
      Preconditions.checkArgument(!operand.isFalse());
      Preconditions.checkArgument(!(operand instanceof Negation));
    }

    /**
     * Creates the negation of the given formula, resolving constants and collapsing a negation of a
     * negation.
     *
     * @param operand
     *     the formula to negate
     * @return the opposite constant for a constant operand, the operand itself for a negation, and
     *     a negation of {@code operand} otherwise
     */
    public static <T> PropositionalFormula<T> of(PropositionalFormula<T> operand) {
      if (operand.isTrue()) {
        return falseConstant();
      }

      if (operand.isFalse()) {
        return trueConstant();
      }

      if (operand instanceof Negation) {
        return ((Negation<T>) operand).operand;
      }

      return new Negation<>(operand);
    }

    @Override
    public PropositionalFormula<T> nnf(boolean negated) {
      return operand.nnf(!negated);
    }

    @Override
    public boolean evaluate(Set<? extends T> assignment) {
      return !operand.evaluate(assignment);
    }

    @Override
    public Map<T, Polarity> polarities() {
      var polarity = operand.polarities();
      polarity.replaceAll((x, y) -> switch (y) {
        case POSITIVE -> Polarity.NEGATIVE;
        case NEGATIVE -> Polarity.POSITIVE;
        case MIXED -> Polarity.MIXED;
      });

      return polarity;
    }

    @Override
    public void countVariables(Map<T, Integer> occurrences) {
      operand.countVariables(occurrences);
    }

    @Override
    public <R> PropositionalFormula<R> map(Function<? super T, R> mapper) {
      return deduplicate(Negation.of(operand.map(mapper)));
    }

    @Override
    public int height() {
      return operand.height() + 1;
    }

    @Override
    public PropositionalFormula<T> substitute(T variable,
        PropositionalFormula<T> substitution) {
      return deduplicate(Negation.of(operand.substitute(variable, substitution)));
    }

    @Override
    public <S> PropositionalFormula<S> substitute(
        Function<? super T, ? extends PropositionalFormula<S>> substitution) {
      return deduplicate(Negation.of(operand.substitute(substitution)));
    }

    @Override
    public boolean containsVariable(T variable) {
      return operand.containsVariable(variable);
    }

    @Override
    public T minVariable(Comparator<T> comparator) {
      return operand.minVariable(comparator);
    }

    @Override
    public String toString() {
      return toString(true);
    }

    @Override
    public String toString(boolean utf8,
        @Nullable BiFunction<? super T, Boolean, String> variableToString) {
      if (variableToString != null
          && operand instanceof PropositionalFormula.Variable<T> variable) {

        return variableToString.apply(variable.variable, true);
      }

      return (utf8 ? "¬" : "!") + operand.toString(utf8, variableToString);
    }

    @Override
    public boolean equals(Object o) {
      return this == o
          || o instanceof Negation<?> that && operand.equals(that.operand);
    }

    @Override
    public int hashCode() {
      return Negation.class.hashCode() + operand.hashCode();
    }
  }

  /**
   * A formula consisting of a single variable, satisfied exactly if the assignment contains that
   * variable.
   *
   * <p>The variable is required to be non-null and the height of the formula is {@code 1}.
   */
  record Variable<T>(T variable) implements PropositionalFormula<T> {

    public Variable {
      Objects.requireNonNull(variable);
    }

    /**
     * Creates the formula consisting of the single given variable.
     *
     * @param variable
     *     the variable the formula consists of
     * @return a formula satisfied exactly if an assignment contains {@code variable}
     * @throws NullPointerException
     *     if {@code variable} is {@code null}
     */
    public static <T> Variable<T> of(T variable) {
      return new Variable<>(variable);
    }

    @Override
    public Map<T, Polarity> polarities() {
      var polarity = new HashMap<T, Polarity>();
      polarity.put(variable, Polarity.POSITIVE);
      return polarity;
    }

    @Override
    public void countVariables(Map<T, Integer> occurrences) {
      occurrences.compute(variable, (x, y) -> y == null ? 1 : y + 1);
    }

    @Override
    public <R> PropositionalFormula<R> map(Function<? super T, R> mapper) {
      return deduplicate(Variable.of(mapper.apply(variable)));
    }

    @Override
    public int height() {
      return 1;
    }

    @Override
    public PropositionalFormula<T> substitute(T variable,
        PropositionalFormula<T> substitution) {
      return this.variable.equals(variable) ? deduplicate(substitution) : this;
    }

    @Override
    public <S> PropositionalFormula<S> substitute(
        Function<? super T, ? extends PropositionalFormula<S>> substitution) {
      return deduplicate(substitution.apply(variable));
    }

    @Override
    public PropositionalFormula<T> nnf(boolean negated) {
      return negated ? new Negation<>(this) : this;
    }

    @Override
    public boolean evaluate(Set<? extends T> assignment) {
      return assignment.contains(variable);
    }

    @Override
    public boolean containsVariable(T variable) {
      return this.variable.equals(variable);
    }

    @Override
    public T minVariable(Comparator<T> comparator) {
      return variable;
    }

    @Override
    public String toString() {
      return toString(true);
    }

    @Override
    public String toString(boolean utf8,
        @Nullable BiFunction<? super T, Boolean, String> variableToString) {
      return variableToString == null
          ? variable.toString()
          : variableToString.apply(variable, false);
    }

    @Override
    public boolean equals(Object o) {
      return this == o
          || o instanceof Variable<?> that && variable.equals(that.variable);
    }

    @Override
    public int hashCode() {
      return Variable.class.hashCode() + variable.hashCode();
    }
  }

  /**
   * Returns the conjuncts of the given formula.
   *
   * @param formula
   *     the formula to decompose
   * @return the conjuncts if the formula is a conjunction, and an immutable list holding just the
   *     formula otherwise
   */
  static <T> List<PropositionalFormula<T>> conjuncts(PropositionalFormula<T> formula) {
    return formula instanceof Conjunction<T> conjunction ? conjunction.conjuncts : List.of(formula);
  }

  /**
   * Returns the disjuncts of the given formula.
   *
   * @param formula
   *     the formula to decompose
   * @return the disjuncts if the formula is a disjunction, and an immutable list holding just the
   *     formula otherwise
   */
  static <T> List<PropositionalFormula<T>> disjuncts(PropositionalFormula<T> formula) {
    return formula instanceof Disjunction<T> disjunction ? disjunction.disjuncts : List.of(formula);
  }
}
