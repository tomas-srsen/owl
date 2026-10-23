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

package owl.translations.ltl2ldba;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import owl.ltl.Conjunction;
import owl.ltl.EquivalenceClass;
import owl.ltl.LtlLanguageExpressible;
import owl.ltl.SyntacticFragments;
import owl.translations.canonical.RoundRobinState;
import owl.translations.mastertheorem.SymmetricEvaluatedFixpoints;

/**
 * State of the accepting component of the symmetric limit-deterministic construction: a safety
 * component, an optional round-robin counter over the co-safety formulas that have to hold
 * infinitely often, and the set of evaluated fixpoints the component was entered with.
 */
public final class SymmetricProductState implements LtlLanguageExpressible {

  /**
   * The safety part of the state: a formula of the syntactic safety fragment that every word
   * accepted from this state satisfies.
   */
  public final EquivalenceClass safety;
  /**
   * The state of the component checking the co-safety formulas that have to hold infinitely often,
   * or {@code null} if no such formula was guessed.
   */
  @Nullable
  public final RoundRobinState<EquivalenceClass> liveness;

  /**
   * The fixpoint selection the accepting component was entered with: the guessed operators that
   * hold almost everywhere and the ones that hold infinitely often.
   */
  public final SymmetricEvaluatedFixpoints evaluatedFixpoints;
  /**
   * The deterministic automata built for {@link #evaluatedFixpoints}, which the accepting component
   * uses in place of the formulas.
   */
  public final SymmetricEvaluatedFixpoints.DeterministicAutomata automata;

  private final int hashCode;

  SymmetricProductState(
    EquivalenceClass safety,
    @Nullable RoundRobinState<EquivalenceClass> liveness,
    SymmetricEvaluatedFixpoints evaluatedFixpoints,
    SymmetricEvaluatedFixpoints.DeterministicAutomata automata) {
    this.liveness = liveness;
    this.evaluatedFixpoints = evaluatedFixpoints;
    this.safety = safety;
    this.automata = automata;
    this.hashCode = Objects.hash(liveness, evaluatedFixpoints, safety);
    assert SyntacticFragments.isSafety(safety);
    assert liveness == null || SyntacticFragments.isCoSafety(liveness.state());
  }

  /**
   * Tests whether the given object is a state built from the same components.
   *
   * <p>Only the safety formula, the liveness state and the guessed fixpoint operators take part in
   * the comparison; the automata a state carries are derived from the guessed fixpoint operators
   * and are not compared.
   *
   * @param o
   *     the object to compare this state to
   * @return true if the given object is a state with equal components
   */
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (!(o instanceof SymmetricProductState)) {
      return false;
    }

    SymmetricProductState that = (SymmetricProductState) o;
    return hashCode == that.hashCode
      && safety.equals(that.safety)
      && Objects.equals(liveness, that.liveness)
      && evaluatedFixpoints.equals(that.evaluatedFixpoints);
  }

  /**
   * Returns the hash code that was computed from the components compared by {@link #equals(Object)}
   * when this state was created.
   *
   * @return the hash code of this state
   */
  @Override
  public int hashCode() {
    return hashCode;
  }

  @Override
  public EquivalenceClass language() {
    var factory = safety.factory();
    return safety.and(factory.of(Conjunction.of(evaluatedFixpoints.infinitelyOften))).unfold();
  }

  /**
   * Tests whether the given state covers this one, i.e., whether every word accepted from this
   * state is accepted from {@code that} as well.
   *
   * <p>The test compares the components syntactically: the safety formula and the liveness state of
   * this state have to imply those of {@code that}, and both sets of guessed fixpoint operators of
   * this state have to contain the corresponding set of {@code that}. A negative answer therefore
   * does not show that a word is missing from {@code that}.
   *
   * @param that
   *     the state to compare this one to
   * @return true if the components of {@code that} are implied by this state's components
   */
  public boolean isCoveredBy(SymmetricProductState that) {
    if (!this.safety.implies(that.safety)) {
      return false;
    }

    EquivalenceClass thisLiveness = liveness == null
      ? safety.factory().of(true)
      : liveness.state();

    EquivalenceClass thatLiveness = that.liveness == null
      ? safety.factory().of(true)
      : that.liveness.state();

    if (!thisLiveness.implies(thatLiveness)) {
      return false;
    }

    if (!evaluatedFixpoints.almostAlways.containsAll(that.evaluatedFixpoints.almostAlways)) {
      return false;
    }

    return evaluatedFixpoints.infinitelyOften.containsAll(that.evaluatedFixpoints.infinitelyOften);
  }

  /**
   * Prints the guessed fixpoint operators of this state followed by its components in brackets,
   * omitting the trivial ones and labelling the remaining ones {@code GWR=} and {@code FUM=}.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    String[] pieces = {
      safety.isTrue() ? null : "GWR=" + safety,
      liveness == null ? null : "FUM=" + liveness
    };

    return evaluatedFixpoints + Arrays.stream(pieces)
      .filter(Objects::nonNull)
      .collect(Collectors.joining(", ", " [", "]"));
  }
}
