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

package owl.translations.ltl2nba;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import owl.ltl.Formula;
import owl.translations.canonical.RoundRobinState;
import owl.translations.mastertheorem.SymmetricEvaluatedFixpoints;

/**
 * A state of the accepting component of the symmetric LTL-to-NBA construction, i.e., a formula of
 * the safety component together with the state of the component checking the guessed least
 * fixed-point operators.
 *
 * <p>The liveness component is absent whenever the chosen set of infinitely-often operators is
 * empty.
 */
public final class ProductState {

  /**
   * The safety part of the state: a formula of the syntactic safety fragment that every word
   * accepted from this state satisfies.
   */
  public final Formula safety;
  /**
   * The state of the component checking the guessed least fixpoint operators, or {@code null} if
   * the chosen set of infinitely-often operators is empty.
   */
  @Nullable
  public final RoundRobinState<Formula> liveness;

  /**
   * The fixpoint selection the accepting component was entered with: the guessed operators that
   * hold almost everywhere and the ones that hold infinitely often.
   */
  public final SymmetricEvaluatedFixpoints evaluatedFixpoints;
  /**
   * The non-deterministic automata built for {@link #evaluatedFixpoints}, which the accepting
   * component uses in place of the formulas.
   */
  public final SymmetricEvaluatedFixpoints.NonDeterministicAutomata automata;

  private final int hashCode;

  ProductState(
    Formula safety,
    @Nullable RoundRobinState<Formula> liveness,
    SymmetricEvaluatedFixpoints evaluatedFixpoints,
    SymmetricEvaluatedFixpoints.NonDeterministicAutomata automata) {
    this.liveness = liveness;
    this.evaluatedFixpoints = Objects.requireNonNull(evaluatedFixpoints);
    this.safety = Objects.requireNonNull(safety);
    this.automata = Objects.requireNonNull(automata);
    this.hashCode = Objects.hash(liveness, evaluatedFixpoints, safety);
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

    if (!(o instanceof ProductState that)) {
      return false;
    }

    return that.hashCode == hashCode
      && Objects.equals(safety, that.safety)
      && Objects.equals(liveness, that.liveness)
      && Objects.equals(evaluatedFixpoints, that.evaluatedFixpoints);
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

  /**
   * Prints the guessed fixpoint operators of this state followed by its components in brackets,
   * labelling them {@code GWR=} and {@code FUM=}; the safety formula is always printed and the
   * liveness component is omitted whenever it is {@code null}.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    String[] pieces = {
      "GWR=" + safety,
      liveness == null ? null : "FUM=" + liveness
    };

    return evaluatedFixpoints + Arrays.stream(pieces)
      .filter(Objects::nonNull)
      .collect(Collectors.joining(", ", " [", "]"));
  }
}
