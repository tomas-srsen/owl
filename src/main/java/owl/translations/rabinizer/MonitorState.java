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

package owl.translations.rabinizer;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.collect.Iterables;
import java.util.List;
import owl.ltl.EquivalenceClass;

/**
 * State of a monitor automaton: the ranking of equivalence classes of the monitored operand,
 * ordered from the most recently produced class to the oldest one.
 */
@AutoValue
public abstract class MonitorState {
  /**
   * Returns the ranking of the monitored operand, ordered from the most recently produced
   * equivalence class to the oldest one.
   *
   * @return the classes of the monitored ranking
   */
  public abstract List<EquivalenceClass> formulaRanking();

  static MonitorState of(EquivalenceClass initialClass) {
    return of(List.of(initialClass));
  }

  static MonitorState of(List<EquivalenceClass> ranking) {
    return new AutoValue_MonitorState(List.copyOf(ranking));
  }

  /**
   * Tests whether the given object is a state with the same components as this one.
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
   * Prints the classes of the ranking separated by a vertical bar.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    return String.join("|", Iterables.transform(formulaRanking(), Object::toString));
  }
}
