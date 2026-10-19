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

package owl.automaton.acceptance;

import com.google.common.base.Preconditions;
import java.util.BitSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nonnegative;
import javax.annotation.Nullable;
import owl.automaton.Automaton;
import owl.automaton.edge.Edge;
import owl.collections.BitSet2;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;
import owl.logic.propositional.PropositionalFormula.Negation;
import owl.logic.propositional.sat.Solver;

/**
 * Represents an Emerson-Lei acceptance condition, i.e., a positive Boolean combination of {@code
 * Fin} and {@code Inf} constraints over the color indices of an {@link owl.automaton.edge.Edge}.
 *
 * <p>The combination is stored canonically as a {@link
 * owl.logic.propositional.PropositionalFormula} over the indices, one variable per acceptance set,
 * where a positive occurrence of a variable stands for {@code Inf} and a negated occurrence for
 * {@code Fin}. Conditions are immutable and may be shared between automata.
 *
 * <p>An automaton parametrized by a condition type is guaranteed that condition, and a subclass
 * guarantees a weaker one, so an automaton can be handed to code requiring any of the conditions
 * that its own one implies, and a construction declares its guarantee through the bound of its type
 * parameter. The normal forms do not line up by inheritance alone: a generalized Rabin condition
 * and a parity condition are siblings in the hierarchy and no subclass relation between them
 * exists, so {@link owl.automaton.acceptance.OmegaAcceptanceCast} rewrites both the condition and
 * the colors of an automaton when another view is requested.
 *
 * <p>The class is sealed and cannot be implemented outside this package; the constructor of a
 * subclass declares how many acceptance sets it uses.
 */
public sealed class EmersonLeiAcceptance permits
  GeneralizedBuchiAcceptance,
  GeneralizedCoBuchiAcceptance,
  GeneralizedRabinAcceptance,
  ParityAcceptance {

  @Nullable
  private PropositionalFormula<Integer> expression;

  @Nonnegative
  private final int sets;

  // package-private constructor for sub-classes.
  EmersonLeiAcceptance(int sets) {
    Preconditions.checkArgument(sets >= 0);
    this.sets = sets;
  }

  private EmersonLeiAcceptance(int sets, PropositionalFormula<Integer> expression) {
    this(sets);
    this.expression = Objects.requireNonNull(expression);
  }

  /**
   * Find heuristically the weakest acceptance condition for the given expression and construct it.
   * Only simple syntactic checks on the boolean expression of the acceptance conditions are
   * performed. For advanced (and complete) techniques use the typeness implementations.
   *
   * @return the acceptance condition.
   */
  public static EmersonLeiAcceptance of(PropositionalFormula<Integer> expression) {
    var normalisedExpression = expression.nnf();

    if (Solver.DPLL.model(normalisedExpression).isEmpty()) {
      return new EmersonLeiAcceptance(0, PropositionalFormula.falseConstant());
    }

    if (Solver.DPLL.model(Negation.of(normalisedExpression)).isEmpty()) {
      return AllAcceptance.ofPartial(PropositionalFormula.trueConstant()).orElseThrow();
    }

    var buchiAcceptance = BuchiAcceptance.ofPartial(normalisedExpression);
    if (buchiAcceptance.isPresent()) {
      return buchiAcceptance.get();
    }

    var coBuchiAcceptance = CoBuchiAcceptance.ofPartial(normalisedExpression);
    if (coBuchiAcceptance.isPresent()) {
      return coBuchiAcceptance.get();
    }

    var generalizedBuchiAcceptance = GeneralizedBuchiAcceptance.ofPartial(normalisedExpression);
    if (generalizedBuchiAcceptance.isPresent()) {
      return generalizedBuchiAcceptance.get();
    }

    var generalizedCoBuchiAcceptance = GeneralizedCoBuchiAcceptance.ofPartial(normalisedExpression);
    if (generalizedCoBuchiAcceptance.isPresent()) {
      return generalizedCoBuchiAcceptance.get();
    }

    var rabinAcceptance = RabinAcceptance.ofPartial(normalisedExpression);
    if (rabinAcceptance.isPresent()) {
      return rabinAcceptance.get();
    }

    var generalizedRabinAcceptance = GeneralizedRabinAcceptance.ofPartial(normalisedExpression);
    if (generalizedRabinAcceptance.isPresent()) {
      return generalizedRabinAcceptance.get();
    }

    return new EmersonLeiAcceptance(acceptanceSets(normalisedExpression), normalisedExpression);
  }

  /**
   * Returns the number of acceptance sets, i.e., the size of the index range this condition is
   * defined over.
   *
   * @return the number of colors used by this condition
   */
  public final int acceptanceSets() {
    return sets;
  }

  private static int acceptanceSets(PropositionalFormula<Integer> expression) {
    var variables = expression.variables();
    int max = -1;

    for (int variable : variables) {
      if (variable < 0) {
        throw new IllegalArgumentException();
      }

      max = Math.max(max, variable);
    }

    return max + 1;
  }

  /**
   * Get the canonical representation as {@link PropositionalFormula}.
   */
  public final PropositionalFormula<Integer> booleanExpression() {
    if (expression == null) {
      expression = Objects.requireNonNull(lazyBooleanExpression());
      assert acceptanceSets() >= acceptanceSets(expression);
    }

    return expression;
  }

  /**
   * Computes the canonical Boolean expression of this condition, requested once by {@link
   * #booleanExpression()} when the constructor did not supply an expression.
   *
   * <p>The base implementation returns {@code null} and is meant to be overridden by the conditions
   * that derive their expression from a normal form.
   *
   * <p>An implementation must not use an index at or above {@link #acceptanceSets()}.
   *
   * @return the Boolean expression of this condition, or {@code null} if it is already known
   */
  @Nullable
  protected PropositionalFormula<Integer> lazyBooleanExpression() {
    return null;
  }

  /**
   * Returns the name of this acceptance condition as it is written out by the HOA output, or {@code
   * null} if the condition has no standard name.
   *
   * <p>{@link #nameExtra()} supplies the arguments of that name.
   *
   * @return the name of this condition, possibly {@code null}
   */
  @Nullable
  public String name() {
    return null;
  }

  /**
   * Returns the arguments of the name returned by {@link #name()}, for instance the number of
   * acceptance sets or the sizes of the Rabin pairs.
   *
   * @return the arguments of the name, empty by default
   */
  public List<Object> nameExtra() {
    return List.of();
  }

  /**
   * Returns a set of indices which repeated infinitely often are accepting or
   * {@link Optional#empty()} if no such set exists.
   *
   * @see #isAccepting(BitSet)
   */
  public Optional<ImmutableBitSet> acceptingSet() {
    return Solver.DPLL.model(booleanExpression()).map(ImmutableBitSet::copyOf);
  }

  /**
   * Returns a set of indices which repeated infinitely often are rejecting or
   * {@link Optional#empty()} if no such set exists.
   *
   * @see #isAccepting(BitSet)
   */
  public Optional<ImmutableBitSet> rejectingSet() {
    return Solver.DPLL
      .model(Negation.of(booleanExpression()))
      .map(ImmutableBitSet::copyOf);
  }

  /**
   * Returns whether repeating these acceptance indices infinitely often would be accepting.
   */
  public boolean isAccepting(BitSet set) {
    return isAccepting(BitSet2.asSet(set));
  }

  /**
   * Returns whether repeating the given acceptance indices infinitely often is accepting.
   *
   * <p>An index absent from {@code set} counts as seen only finitely often, i.e., as {@code Fin}.
   *
   * @param set
   *     the indices seen infinitely often
   * @return true if the given set satisfies the condition
   */
  public boolean isAccepting(Set<Integer> set) {
    return booleanExpression().evaluate(set);
  }

  /**
   * Returns whether repeating this edge infinitely often would be accepting.
   */
  public boolean isAcceptingEdge(Edge<?> edge) {
    return isAccepting(edge.colours());
  }

  /**
   * Tests whether every edge of the given automaton uses a color index below {@link
   * #acceptanceSets()}, which is the requirement for an automaton to be well-formed under this
   * condition.
   *
   * <p>The automaton is explored completely.
   *
   * @param automaton
   *     the automaton to test
   * @return true if no edge of the automaton uses an out-of-range color index
   */
  public <S> boolean isWellFormedAutomaton(Automaton<S, ?> automaton) {
    return automaton.states().stream().allMatch(
      state -> automaton.edges(state).stream().allMatch(
        edge -> edge.colours().last().orElse(-1) < acceptanceSets()));
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (o.getClass() != EmersonLeiAcceptance.class) {
      return false;
    }

    EmersonLeiAcceptance that = (EmersonLeiAcceptance) o;
    return sets == that.sets && booleanExpression().equals(that.booleanExpression());
  }

  @Override
  public int hashCode() {
    return 31 * booleanExpression().hashCode() + sets;
  }

  @Override
  public final String toString() {
    String name = name();
    return (name == null ? getClass().getSimpleName() : name + ' ' + nameExtra()) + ": "
      + acceptanceSets() + ' ' + booleanExpression();
  }
}
