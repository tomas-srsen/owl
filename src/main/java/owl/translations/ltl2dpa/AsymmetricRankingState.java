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

package owl.translations.ltl2dpa;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import java.util.List;
import owl.automaton.AnnotatedState;
import owl.collections.Collections3;
import owl.ltl.EquivalenceClass;
import owl.translations.ltl2ldba.AsymmetricProductState;

/**
 * State of the asymmetric ranking-state construction: the current equivalence class of the initial
 * component, the accepting-component states currently held in the ranking, and the position of the
 * last safety component in the order over the evaluated fixpoints.
 */
@AutoValue
public abstract class AsymmetricRankingState implements AnnotatedState<EquivalenceClass> {
  @Override
  public abstract EquivalenceClass state();

  /**
   * The accepting-component states currently held in the ranking, in the order of decreasing rank.
   */
  public abstract List<AsymmetricProductState> ranking();

  /**
   * The position of the safety component last added to the ranking in the order over the evaluated
   * fixpoints, or {@code -1} if the ranking holds no safety component.
   */
  public abstract int safetyIndex();

  static AsymmetricRankingState of(EquivalenceClass state) {
    return of(state, List.of(), -1);
  }

  static AsymmetricRankingState of(EquivalenceClass state, List<AsymmetricProductState> ranking,
    int safetyProgress) {
    var rankingCopy = List.copyOf(ranking);
    assert Collections3.isDistinct(rankingCopy) : "The ranking is not distinct: " + rankingCopy;
    return new AutoValue_AsymmetricRankingState(state, rankingCopy, safetyProgress);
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
   * Prints the three components of this state separated by {@code ::} and enclosed in vertical
   * bars.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    return String.format("|%s :: %s :: %s|", state(), ranking(), safetyIndex());
  }
}
