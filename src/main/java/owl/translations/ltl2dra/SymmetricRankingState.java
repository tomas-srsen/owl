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

package owl.translations.ltl2dra;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import java.util.Map;
import owl.automaton.AnnotatedState;
import owl.ltl.EquivalenceClass;
import owl.translations.ltl2ldba.SymmetricProductState;
import owl.translations.mastertheorem.SymmetricEvaluatedFixpoints;

/**
 * State of the symmetric deterministic Rabin construction: the current state of the initial
 * component together with the accepting-component states currently held in the ranking, indexed by
 * initial-component position and set of evaluated fixpoints.
 */
@AutoValue
public abstract class SymmetricRankingState
  implements AnnotatedState<Map<Integer, EquivalenceClass>> {

  SymmetricRankingState() {
    // This constructor is intentionally empty. Only AutoValue is allowed to subclass.
  }

  @Override
  public abstract Map<Integer, EquivalenceClass> state();

  /**
   * The accepting-component states currently held in the ranking, indexed by the position of the
   * initial-component state that was left when they were added and by the fixpoint selection they
   * check.
   *
   * @return the ranking of this state as a table
   */
  public abstract Table<Integer, SymmetricEvaluatedFixpoints, SymmetricProductState> table();

  /**
   * Returns the state over the given macro state with an empty ranking.
   *
   * @param state
   *     the current state of the initial component
   * @return a ranking state holding no accepting-component state
   */
  public static SymmetricRankingState of(Map<Integer, EquivalenceClass> state) {
    return of(state, ImmutableTable.of());
  }

  static SymmetricRankingState of(Map<Integer, EquivalenceClass> state,
    Table<Integer, SymmetricEvaluatedFixpoints, SymmetricProductState> ranking) {
    var copiedState = Map.copyOf(state);
    var copiedRanking = ImmutableTable.copyOf(ranking);
    return new AutoValue_SymmetricRankingState(copiedState, copiedRanking);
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
   * Prints the macro state and the ranking separated by {@code ::} and enclosed in vertical bars.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    return String.format("|%s :: %s|", state(), table());
  }
}
