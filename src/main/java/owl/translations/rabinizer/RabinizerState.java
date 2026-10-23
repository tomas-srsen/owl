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
import java.util.List;
import owl.ltl.EquivalenceClass;

/**
 * A state of the Rabinizer product automaton: the state of the master automaton together with the
 * state of every monitor.
 */
@AutoValue
public abstract class RabinizerState {
  /**
   * Returns the state of the master automaton the monitors are paired with.
   *
   * @return the state of the master automaton
   */
  public abstract EquivalenceClass masterState();

  /**
   * Returns the state of every monitor of the product.
   *
   * @return the states of the monitors
   */
  public abstract List<MonitorState> monitorStates();

  static RabinizerState of(EquivalenceClass masterState, MonitorState[] monitorStates) {
    return of(masterState, List.of(monitorStates));
  }

  static RabinizerState of(EquivalenceClass masterState, List<MonitorState> monitorStates) {
    return new AutoValue_RabinizerState(masterState, List.copyOf(monitorStates));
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
   * Prints the master state and the monitor states separated by {@code ::} and enclosed in double
   * angle brackets.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    StringBuilder builder = new StringBuilder(50 * (1 + monitorStates().size()));
    builder.append("<<").append(masterState());
    for (MonitorState monitorState : monitorStates()) {
      builder.append("::").append(monitorState);
    }
    builder.append(">>");
    return builder.toString();
  }
}
