/*
 * Copyright (C) 2018, 2022  (Salomon Sickert)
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

package owl.translations.ltl2dpa;

import static com.google.common.base.Preconditions.checkState;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import java.util.List;
import java.util.Map;
import owl.automaton.AnnotatedState;
import owl.collections.Collections3;
import owl.ltl.EquivalenceClass;
import owl.translations.ltl2ldba.SymmetricProductState;

/**
 * State of the symmetric ranking-state construction: the current macro state of the initial
 * component, the accepting-component states currently held in the ranking together with the
 * initial-component index each was reached from, and the index of the bucket the safety component
 * was reached from.
 */
@AutoValue
public abstract class SymmetricRankingState
    implements AnnotatedState<Map<Integer, EquivalenceClass>> {

  @Override
  public abstract Map<Integer, EquivalenceClass> state();

  /**
   * The accepting-component states currently held in the ranking, each paired with the index of
   * the initial-component bucket whose class it was reached from.
   */
  public abstract List<Map.Entry<Integer, SymmetricProductState>> ranking();

  /**
   * The index of the initial-component bucket that the safety component held in the ranking was
   * reached from, or {@code 0} if the ranking holds no safety component.
   *
   * <p>A non-zero value is always a key of {@link #state()}.
   */
  public abstract int safetyBucket();

  static SymmetricRankingState of(Map<Integer, EquivalenceClass> state) {
    return of(state, List.of(), 0);
  }

  static SymmetricRankingState of(Map<Integer, EquivalenceClass> state,
      List<Map.Entry<Integer, SymmetricProductState>> ranking,
      int safetyBucket) {
    var copiedState = Map.copyOf(state);
    var copiedRanking = List.copyOf(ranking);

    checkState(safetyBucket >= 0);
    checkState(safetyBucket == 0 || copiedState.containsKey(safetyBucket));
    assert Collections3.isDistinct(copiedRanking) : "The ranking is not distinct: " + copiedRanking;
    return new AutoValue_SymmetricRankingState(copiedState, copiedRanking, safetyBucket);
  }

  /**
   * Tests whether the given object is a state with the same components.
   *
   * <p>AutoValue generates the implementation from the accessors of the state.
   *
   * @param object
   *     the object to compare this state to
   * @return true if {@code object} is a state equal to this one
   */
  @Override
  public abstract boolean equals(Object object);

  /**
   * Returns the hash code AutoValue derives from the components compared by {@link
   * #equals(Object)}, computed on the first call and stored afterwards.
   *
   * @return the hash code of this state
   */
  @Memoized
  @Override
  public abstract int hashCode();

  /**
   * Prints the macro state and the ranking separated by {@code ::} and enclosed in vertical bars,
   * appending the safety bucket only where it is non-zero.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    if (safetyBucket() == 0) {
      return "|%s :: %s|".formatted(state(), ranking());
    }

    return "|%s :: %s :: %d|".formatted(state(), ranking(), safetyBucket());
  }
}
