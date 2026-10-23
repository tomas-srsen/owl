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

import static java.util.Objects.hash;
import static java.util.Objects.requireNonNull;

import com.google.common.base.Preconditions;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import owl.ltl.EquivalenceClass;
import owl.ltl.LtlLanguageExpressible;
import owl.translations.mastertheorem.AsymmetricEvaluatedFixpoints;

/**
 * State of the accepting component of the asymmetric limit-deterministic construction: the
 * conjunction of the checked {@code G} formulas that lie in the safety fragment, the co-safety
 * operand currently being checked, the remaining co-safety operands, and the set of evaluated
 * fixpoints the component was entered with.
 *
 * <p>The index is the round-robin counter over the co-safety operands; a negative value refers to a
 * {@code G F}-co-safety formula and a non-negative value to a {@code G}-co-safety formula.
 */
@SuppressWarnings("PMD.DataClass")
public final class AsymmetricProductState implements LtlLanguageExpressible {

  /**
   * The fixpoint selection the accepting component was entered with: the guessed greatest fixpoint
   * operators, partitioned into their safety, co-safety and {@code GF}-co-safety parts.
   */
  public final AsymmetricEvaluatedFixpoints evaluatedFixpoints;

  /**
   * The round-robin counter over the co-safety operands that the component checks one after
   * another.
   *
   * <p>A non-negative value is an index into {@link #nextCoSafety} and into the list of {@code G}
   * co-safety operands of {@link #automata}. A negative value selects from the {@code GF} co-safety
   * list instead, counted from its end, so that {@code -1} is the last operand and {@code -size}
   * the first one.
   */
  public final int index;

  /**
   * The operand of the co-safety {@code G} formula that the component is checking at the position
   * selected by {@link #index}.
   */
  public final EquivalenceClass currentCoSafety;

  /**
   * The operands of all other checked co-safety {@code G} formulas, in the order {@link #index}
   * counts through them.
   */
  public final List<EquivalenceClass> nextCoSafety;

  /**
   * The conjunction of the checked {@code G} formulas whose operand lies in the syntactic safety
   * fragment.
   */
  public final EquivalenceClass safety;

  /**
   * The deterministic automata built for {@link #evaluatedFixpoints}, or {@code null} if the
   * component was created without them.
   */
  @Nullable
  public final AsymmetricEvaluatedFixpoints.DeterministicAutomata automata;

  // Precomputed, derived values.

  // The language of the states, expressed as LTL formula.
  private final EquivalenceClass precomputedLanguage;
  private final int precomputedHashCode;

  /**
   * Creates a state of the accepting component.
   *
   * @param index
   *     the round-robin counter selecting the co-safety operand being checked
   * @param safety
   *     the conjunction of the checked {@code G} formulas in the safety fragment
   * @param currentCoSafety
   *     the co-safety operand of the {@code G} formula currently being checked
   * @param nextCoSafety
   *     the co-safety operands of all other checked {@code G} formulas
   * @param evaluatedFixpoints
   *     the set of fixpoint operators guessed for this component
   * @param automata
   *     the deterministic automata of the evaluated fixpoints, or {@code null}
   * @throws IllegalArgumentException
   *     if the index does not select an entry of the given automata
   */
  public AsymmetricProductState(int index, EquivalenceClass safety,
    EquivalenceClass currentCoSafety, List<EquivalenceClass> nextCoSafety,
    AsymmetricEvaluatedFixpoints evaluatedFixpoints,
    @Nullable
    AsymmetricEvaluatedFixpoints.DeterministicAutomata automata) {

    Preconditions.checkArgument(automata == null
      || (0 <= index && index < automata.coSafety.size())
      || (index < 0 && -index <= automata.fCoSafety.size())
      || (automata.coSafety.isEmpty() && automata.fCoSafety.isEmpty() && index == 0));

    this.index = index;
    this.currentCoSafety = requireNonNull(currentCoSafety);
    this.evaluatedFixpoints = requireNonNull(evaluatedFixpoints);
    this.safety = requireNonNull(safety);
    this.nextCoSafety = List.copyOf(nextCoSafety);
    this.automata = automata;

    precomputedHashCode = hash(currentCoSafety, evaluatedFixpoints, safety, index, nextCoSafety);
    precomputedLanguage = Stream
      .concat(
        Stream.of(safety, currentCoSafety, evaluatedFixpoints.language()),
        nextCoSafety.stream())
      .reduce(EquivalenceClass::and).orElseThrow();
  }

  /**
   * Tests whether the given object is a state built from the same components.
   *
   * <p>Only the index, the safety formula, both co-safety operands and the guessed fixpoint
   * operators take part in the comparison; the automata a state carries are derived from the
   * guessed fixpoint operators and are not compared.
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

    if (!(o instanceof AsymmetricProductState)) {
      return false;
    }

    AsymmetricProductState other = (AsymmetricProductState) o;
    return precomputedHashCode == other.precomputedHashCode
      && index == other.index
      && safety.equals(other.safety)
      && currentCoSafety.equals(other.currentCoSafety)
      && nextCoSafety.equals(other.nextCoSafety)
      && evaluatedFixpoints.equals(other.evaluatedFixpoints);
  }

  /**
   * Returns the hash code that was computed from the components compared by {@link #equals(Object)}
   * when this state was created.
   *
   * @return the hash code of this state
   */
  @Override
  public int hashCode() {
    return precomputedHashCode;
  }

  @Override
  public EquivalenceClass language() {
    return precomputedLanguage;
  }

  /**
   * Prints the guessed fixpoint operators of this state followed by its components in brackets,
   * omitting the trivial ones and labelling the remaining ones {@code GWR=}, {@code i=}, {@code C=}
   * and {@code N=}.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    String[] pieces = {
      safety.isTrue() ? null : "GWR=" + safety,
      index == 0 ? null : "i=" + index,
      currentCoSafety.isTrue() ? null : "C=" + currentCoSafety,
      nextCoSafety.isEmpty() ? null : "N=" + nextCoSafety
    };

    return evaluatedFixpoints + Arrays.stream(pieces)
      .filter(Objects::nonNull)
      .collect(Collectors.joining(", ", " [", "]"));
  }
}
