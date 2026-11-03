/*
 * Copyright (C) 2016, 2022  (Salomon Sickert, Tobias Meggendorfer, and Max Prokop)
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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import owl.ltl.visitors.BinaryVisitor;
import owl.ltl.visitors.IntVisitor;
import owl.ltl.visitors.Visitor;

/**
 * The abstract syntax tree of a linear temporal logic formula.
 *
 * <p>A formula is an immutable tree over the Boolean operators and the temporal operators {@code
 * X}, {@code F}, {@code G}, {@code U}, {@code W}, {@code M}, and {@code R}; the operator classes
 * are nested in this class. Formulas are value objects: equality and hash code are structural, and
 * only the two {@link BooleanConstant}s and the {@link Literal}s over the first 128 atomic
 * propositions are shared between calls.
 *
 * <p>Formulas are compared by height, by operator class, by the value an operator carries besides
 * its operands, and finally by the operands from left to right, so that the order is total and
 * consistent with {@link #equals}.
 *
 * <p>Parse a formula and inspect it:
 * <pre>{@code
 * LabelledFormula input = LtlParser.parse("F a & G !b");
 * Formula formula = input.formula();
 * formula.atomicPropositions(true);      // {0, 1}
 * formula.subformulas(FOperator.class);  // {F a}
 * }</pre>
 */
public abstract sealed class Formula implements Comparable<Formula> {

  /**
   * The direct subformulas of this formula, in the order in which the operator reads them.
   */
  public final List<Formula> operands;

  private final int hashCode;
  private final int height;

  Formula(Class<? extends Formula> clazz, List<? extends Formula> operands) {
    this(clazz, operands, 42);
  }

  Formula(Class<? extends Formula> clazz, List<? extends Formula> operands, int valueHashCode) {
    this.operands = List.copyOf(operands);
    this.hashCode = Objects.hash(clazz, this.operands, valueHashCode);
    this.height = this.operands.isEmpty() ? 0 : Formulas.height(this.operands) + 1;
  }

  /**
   * Applies the given visitor to this formula.
   *
   * @return an integer measure of this formula as computed by the visitor
   */
  public abstract int accept(IntVisitor visitor);

  /**
   * Applies the given visitor to this formula, dispatching on its operator.
   *
   * @param <R>
   *     the return type of the visitor
   * @param visitor
   *     the visitor to apply
   * @return the value the visitor computes for this formula
   */
  public abstract <R> R accept(Visitor<R> visitor);

  /**
   * Applies the given visitor to this formula, passing an additional parameter along the recursion.
   *
   * @param <R>
   *     the return type of the visitor
   * @param <P>
   *     the type of the parameter
   * @param visitor
   *     the visitor to apply
   * @param parameter
   *     the parameter to pass to the visitor
   * @return the value the visitor computes for this formula
   */
  public abstract <R, P> R accept(BinaryVisitor<P, R> visitor, P parameter);

  /**
   * Collects the atomic propositions appearing in this formula.
   *
   * @param includeNested
   *     if true, also collect propositions that occur below an {@code X}, {@code F}, {@code G},
   *     {@code U}, {@code W}, {@code M}, or {@code R} operator
   * @return a bit set containing the index of every appearing atomic proposition
   */
  public final BitSet atomicPropositions(boolean includeNested) {
    BitSet atomicPropositions = new BitSet();
    Deque<Formula> workQueue = new ArrayDeque<>(List.of(this));

    while (!workQueue.isEmpty()) {
      var formula = workQueue.removeLast();

      if (formula instanceof Literal) {
        atomicPropositions.set(((Literal) formula).getAtom());
      } else if (formula instanceof PropositionalOperator
          || (includeNested && formula instanceof TemporalOperator)) {
        workQueue.addAll(formula.operands);
      }
    }

    return atomicPropositions;
  }

  /**
   * Tests whether this formula and all of its subformulas satisfy the given predicate.
   *
   * @param predicate
   *     the predicate to test
   * @return true if the predicate holds for this formula and for every subformula
   */
  public final boolean allMatch(Predicate<Formula> predicate) {
    if (!predicate.test(this)) {
      return false;
    }

    for (Formula child : operands) {
      if (!child.allMatch(predicate)) {
        return false;
      }
    }

    return true;
  }

  /**
   * Tests whether this formula or one of its subformulas satisfies the given predicate.
   *
   * @param predicate
   *     the predicate to test
   * @return true if the predicate holds for this formula or for some subformula
   */
  public final boolean anyMatch(Predicate<Formula> predicate) {
    if (predicate.test(this)) {
      return true;
    }

    for (Formula child : operands) {
      if (child.anyMatch(predicate)) {
        return true;
      }
    }

    return false;
  }

  /**
   * Compares this formula to the given one. Formulas are ordered by height first, then by the
   * operator class, then by the operands from left to right.
   *
   * <p>The order is total and consistent with {@link #equals}, which allows formulas to be stored
   * in sorted collections and gives the operands of a commutative operator a canonical order.
   *
   * @param that
   *     the formula to compare to
   * @return a negative integer, zero, or a positive integer as this formula is smaller than, equal
   *     to, or greater than the given formula
   */
  @Override
  public final int compareTo(Formula that) {
    int heightComparison = Integer.compare(height, that.height);

    if (heightComparison != 0) {
      return heightComparison;
    }

    int classComparison = Integer.compare(classIndex(this), classIndex(that));

    if (classComparison != 0) {
      return classComparison;
    }

    assert getClass().equals(that.getClass());

    int valueComparison = compareValue(that);

    if (valueComparison != 0) {
      return valueComparison;
    }

    int lengthComparison = Integer.compare(operands.size(), that.operands.size());

    if (lengthComparison != 0) {
      return lengthComparison;
    }

    for (int i = 0, s = operands.size(); i < s; i++) {
      int operandComparison = operands.get(i).compareTo(that.operands.get(i));

      if (operandComparison != 0) {
        return operandComparison;
      }
    }

    return 0;
  }

  /**
   * Compares the value this formula carries besides its class and its operands.
   *
   * <p>Two formulas of the same class are ordered by their operands unless they carry a value of
   * their own, which is what a subclass compares here. The method is reached by {@link
   * #compareTo(Formula)} only once both formulas were found to share a class.
   *
   * @param o
   *     the formula to compare this one to
   * @return a negative value, zero or a positive value as this formula is smaller than, equal to or
   *     greater than {@code o}
   */
  protected int compareValue(Formula o) {
    return 0;
  }

  /**
   * Tests whether the given object is a formula of the same class that carries the same value and
   * is built from equal operands in the same order.
   *
   * <p>The stored hash code and the height of both formulas are compared first, so a difference in
   * either one decides the result before {@link #equalsValue(Formula)} and the operands are
   * examined.
   *
   * @param o
   *     the object to compare this formula to
   * @return true if {@code o} is a formula equal to this one
   */
  @Override
  public final boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (!(o instanceof Formula that)) {
      return false;
    }

    return this.hashCode == that.hashCode
        && this.height == that.height
        && this.getClass().equals(that.getClass())
        && this.equalsValue(that)
        && this.operands.equals(that.operands);
  }

  /**
   * Tests whether this formula carries the same value as the given one, disregarding the class, the
   * height and the operands that {@link #equals(Object)} has compared already.
   *
   * @param o
   *     the formula to compare this one to
   * @return true if both formulas carry the same value
   */
  protected boolean equalsValue(Formula o) {
    return true;
  }

  /**
   * Returns the hash code of this formula, which was derived from its class, its operands and a
   * value specific component when the formula was created.
   *
   * @return the hash code of this formula
   */
  @Override
  public final int hashCode() {
    return hashCode;
  }

  /**
   * Returns the height of this formula, i.e., the length of the longest path to a leaf. A literal
   * has height zero.
   */
  public final int height() {
    return height;
  }

  // Temporal Properties of an LTL Formula
  /**
   * Returns true if this formula is purely eventual.
   *
   * <p>The property is defined inductively over the structure of the formula: an {@code F} operator
   * is purely eventual, an {@code X} operator is if its operand is, a conjunction or a disjunction
   * is if all of its operands are, and a Boolean constant always is. A literal, a negation, a
   * biconditional, and a binary temporal operator never are. The syntactic simplifier uses the
   * property, for example, to collapse an {@code F} operator whose operand is purely eventual to
   * the operand.
   */
  public abstract boolean isPureEventual();

  /**
   * Returns true if this formula is purely universal.
   *
   * <p>The property is defined inductively over the structure of the formula: a {@code G} operator
   * is purely universal, an {@code X} operator is if its operand is, a conjunction or a disjunction
   * is if all of its operands are, and a Boolean constant always is. A literal, a negation, a
   * biconditional, and a binary temporal operator never are. The syntactic simplifier uses the
   * property, for example, to collapse a {@code G} operator whose operand is purely universal to
   * the operand.
   */
  public abstract boolean isPureUniversal();

  /**
   * Returns true if this formula is purely eventual and purely universal at the same time.
   *
   * @return true if both {@link #isPureEventual()} and {@link #isPureUniversal()} hold
   */
  public final boolean isSuspendable() {
    return isPureEventual() && isPureUniversal();
  }

  /**
   * Rewrites this formula into the equivalent negation normal form, in which negations appear only
   * in front of literals.
   */
  public abstract Formula nnf();

  /**
   * Syntactically negates this formula.
   *
   * <p>If this formula is in negation normal form, so is the returned negation.
   *
   * @return the negation of this formula
   */
  public abstract Formula not();

  /**
   * Collects all subformulas of the given operator class, including this formula itself if it
   * belongs to that class.
   *
   * @param <E>
   *     the operator class to collect
   * @param clazz
   *     the operator class to collect
   * @return the set of all appearing subformulas of the given class
   */
  public final <E extends Formula> Set<E> subformulas(Class<? extends E> clazz) {
    return subformulas(clazz::isInstance, clazz::cast);
  }

  /**
   * Collects all subformulas satisfying the given predicate, including this formula itself if it
   * satisfies the predicate.
   *
   * @param predicate
   *     the predicate selecting the subformulas
   * @return the set of all appearing subformulas satisfying the predicate
   */
  public final Set<Formula> subformulas(Predicate<? super Formula> predicate) {
    return subformulas(predicate, x -> x);
  }

  /**
   * Collects all subformulas satisfying the given predicate and casts them to the given type.
   *
   * @param <E>
   *     the type to cast the collected subformulas to
   * @param predicate
   *     the predicate selecting the subformulas
   * @param cast
   *     the function applying the cast
   * @return the set of all appearing subformulas satisfying the predicate, cast to the given type
   */
  public final <E> Set<E> subformulas(
      Predicate<? super Formula> predicate, Function<? super Formula, E> cast) {

    if (operands.isEmpty()) {
      return predicate.test(this) ? Set.of(cast.apply(this)) : Set.of();
    }

    Set<E> subformulas = new HashSet<>();
    Deque<Formula> workQueue = new ArrayDeque<>(List.of(this));

    while (!workQueue.isEmpty()) {
      var formula = workQueue.removeLast();

      if (predicate.test(formula)) {
        subformulas.add(cast.apply(formula));
      }

      workQueue.addAll(formula.operands);
    }

    return subformulas.isEmpty() ? Set.of() : subformulas;
  }

  /**
   * Replaces every temporal subformula of this formula by the result of the given function and
   * rebuilds the propositional skeleton around the replacements.
   *
   * @param substitution
   *     the function applied to every temporal operator
   * @return the formula obtained by applying the substitution
   */
  public abstract Formula substitute(
      Function<? super TemporalOperator, ? extends Formula> substitution);

  /**
   * Advances this formula by a single temporal step.
   *
   * <p>Every literal is replaced by the truth value that the given valuation assigns to its atomic
   * proposition and every {@code X} operator by its operand; every other temporal operator, and
   * with it the part of the formula below, is left unchanged. For example, stepping {@code (X p0
   * & p1)} with the valuation containing {@code p1} yields {@code p0}.
   */
  public abstract Formula temporalStep(BitSet valuation);

  /**
   * Expands the temporal operators of this formula by one step of their fixpoint equation, keeping
   * the operator itself as an operand.
   *
   * <p>For example, {@code F phi} unfolds to {@code phi || F phi}, {@code G phi} to {@code phi
   * && G phi}, and {@code (phi U psi)} to {@code psi || (phi && (phi U psi))}.
   * The next-time operator does not expand; {@code X phi} unfolds to itself. The result is
   * equivalent to this formula.
   */
  public abstract Formula unfold();

  /**
   * A formula whose top-most operator is a Boolean operator, i.e., a constant, a literal, a
   * negation, a conjunction, a disjunction, or a biconditional.
   */
  public abstract static sealed class PropositionalOperator extends Formula
      permits Biconditional, BooleanConstant, NaryPropositionalOperator, Literal, Negation {

    PropositionalOperator(Class<? extends PropositionalOperator> clazz, List<Formula> children) {
      super(clazz, children);
    }

    PropositionalOperator(
        Class<? extends PropositionalOperator> clazz, List<Formula> children, int valueHashCode) {
      super(clazz, children, valueHashCode);
    }

    @Override
    public final Formula unfold() {
      return substitute(Formula::unfold);
    }
  }

  /**
   * A formula whose top-most operator is a temporal operator. Such a formula is the unit of a
   * substitution in {@link Formula#substitute} and of the translation into an automaton.
   */
  public abstract static sealed class TemporalOperator extends Formula {

    TemporalOperator(Class<? extends TemporalOperator> clazz, List<Formula> children) {
      super(clazz, children);
    }

    /**
     * Returns the symbol this operator is printed with.
     *
     * @return the symbol of this operator
     */
    public abstract String operatorSymbol();

    @Override
    public final Formula substitute(
        Function<? super TemporalOperator, ? extends Formula> substitution) {
      return substitution.apply(this);
    }

    @Override
    public final Formula temporalStep(BitSet valuation) {
      if (this instanceof XOperator) {
        return ((XOperator) this).operand();
      }

      return this;
    }

    // @Override
    // public abstract TemporalOperator not();

    /**
     * Returns zero, since a temporal operator carries no value beyond its class and its operands.
     *
     * @param o
     *     the formula to compare this one to
     * @return zero
     */
    @SuppressWarnings("PMD")
    @Override
    protected final int compareValue(Formula o) {
      return 0;
    }

    /**
     * Returns true, since a temporal operator carries no value beyond its class and its operands,
     * which {@link #equals(Object)} compares itself.
     *
     * @param o
     *     the formula to compare this one to
     * @return true
     */
    @Override
    protected final boolean equalsValue(Formula o) {
      return true;
    }
  }

  /**
   * A temporal operator that takes a single operand, i.e., {@code X}, {@code F}, or {@code G}.
   */
  public abstract static sealed class UnaryTemporalOperator extends TemporalOperator
      permits FOperator, GOperator, XOperator {

    UnaryTemporalOperator(Class<? extends UnaryTemporalOperator> clazz, Formula operand) {
      super(clazz, List.of(operand));
    }

    /**
     * Prints the symbol of the operator directly in front of its operand, e.g., {@code Gp0}.
     *
     * @return this formula as a string
     */
    @Override
    public String toString() {
      return operatorSymbol() + operand();
    }

    /**
     * Returns the single operand of this operator.
     *
     * @return the operand
     * @throws AssertionError
     *     if this operator does not have exactly one operand
     */
    public Formula operand() {
      assert operands.size() == 1;
      return operands.get(0);
    }
  }

  /**
   * A temporal operator that takes two operands, i.e., {@code U}, {@code W}, {@code M}, or {@code
   * R}. Such an operator is never purely eventual or purely universal.
   */
  public abstract static sealed class BinaryTemporalOperator extends TemporalOperator
      permits MOperator, ROperator, UOperator, WOperator {

    BinaryTemporalOperator(Class<? extends BinaryTemporalOperator> clazz,
        Formula leftOperand, Formula rightOperand) {
      super(clazz, List.of(leftOperand, rightOperand));
    }

    @Override
    public final boolean isPureEventual() {
      return false;
    }

    @Override
    public final boolean isPureUniversal() {
      return false;
    }

    /**
     * Prints the two operands separated by the symbol of the operator and puts the result in
     * parentheses, e.g., {@code (p0Up1)}.
     *
     * @return this formula as a string
     */
    @Override
    public final String toString() {
      return String.format("(%s%s%s)", leftOperand(), operatorSymbol(), rightOperand());
    }

    /**
     * Returns the left operand of this operator.
     *
     * @return the left operand
     * @throws AssertionError
     *     if this operator does not have exactly two operands
     */
    public Formula leftOperand() {
      assert operands.size() == 2;
      return operands.get(0);
    }

    /**
     * Returns the right operand of this operator.
     *
     * @return the right operand
     * @throws AssertionError
     *     if this operator does not have exactly two operands
     */
    public Formula rightOperand() {
      assert operands.size() == 2;
      return operands.get(1);
    }
  }

  /**
   * A propositional operator that takes an arbitrary number of operands, i.e., a conjunction or a
   * disjunction. The operands are kept in the order induced by {@link Formula#compareTo}.
   */
  public abstract static sealed class NaryPropositionalOperator extends PropositionalOperator
      permits Conjunction, Disjunction {

    NaryPropositionalOperator(
        Class<? extends NaryPropositionalOperator> clazz, List<Formula> children) {
      super(clazz, children);
    }

    @Override
    public final boolean isPureEventual() {
      return operands.stream().allMatch(Formula::isPureEventual);
    }

    @Override
    public final boolean isPureUniversal() {
      return operands.stream().allMatch(Formula::isPureUniversal);
    }

    /**
     * Applies the given function to every operand of this operator.
     *
     * @param mapper
     *     the function to apply to the operands
     * @return the list of mapped operands
     */
    public final List<Formula> map(UnaryOperator<Formula> mapper) {
      return mapInternal(mapper);
    }

    /**
     * Prints the operands separated by the symbol of the operator, in their stored order, and puts
     * the result in parentheses, e.g., {@code (p0&p1)}.
     *
     * @return this formula as a string
     */
    @Override
    public final String toString() {
      return operands.stream()
          .map(Formula::toString)
          .collect(Collectors.joining(operatorSymbol(), "(", ")"));
    }

    /**
     * Returns the given formulas as a list ordered by {@link #compareTo(Formula)}.
     *
     * @param children
     *     the children of an operator
     * @return an immutable list of {@code children} in the canonical order
     */
    protected static List<? extends Formula> sortedList(Set<? extends Formula> children) {
      var arrayChildren = children.toArray(Formula[]::new);
      Arrays.sort(arrayChildren);
      return List.of(arrayChildren);
    }

    /**
     * Returns a fresh mutable list containing the result of applying the given function to every
     * operand, in the order of the operands.
     *
     * @param mapper
     *     the function to apply to every operand
     * @return the mapped operands
     */
    @SuppressWarnings("PMD.LooseCoupling")
    protected final ArrayList<Formula> mapInternal(UnaryOperator<Formula> mapper) {
      var mappedChildren = new ArrayList<>(operands);
      mappedChildren.replaceAll(mapper);
      return mappedChildren;
    }

    /**
     * Returns the symbol separating the operands of this operator.
     *
     * @return the symbol of this operator
     */
    protected abstract String operatorSymbol();
  }

  private static int classIndex(Formula formula) {
    if (formula instanceof BooleanConstant) {
      return 0;
    }

    if (formula instanceof Literal) {
      return 1;
    }

    if (formula instanceof Negation) {
      return 2;
    }

    if (formula instanceof Conjunction) {
      return 3;
    }

    if (formula instanceof Disjunction) {
      return 4;
    }

    if (formula instanceof Biconditional) {
      return 5;
    }

    if (formula instanceof FOperator) {
      return 6;
    }

    if (formula instanceof GOperator) {
      return 7;
    }

    if (formula instanceof XOperator) {
      return 8;
    }

    if (formula instanceof MOperator) {
      return 9;
    }

    if (formula instanceof ROperator) {
      return 10;
    }

    if (formula instanceof UOperator) {
      return 11;
    }

    if (formula instanceof WOperator) {
      return 12;
    }

    throw new AssertionError();
  }
}
