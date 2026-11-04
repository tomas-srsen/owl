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

package owl.translations.nba2ldba;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.base.Preconditions;
import java.util.Set;
import javax.annotation.Nonnegative;

/**
 * State of the breakpoint automaton: the states of the input automaton the construction tracks,
 * the subset of them whose runs have passed an edge of the acceptance set currently being checked
 * since the round began, and the index of that set in the round-robin over the acceptance sets of
 * the input.
 */
@AutoValue
public abstract class BreakpointState<S> {

  @Nonnegative
  abstract int ix();

  abstract Set<S> mx();

  abstract Set<S> nx();

  static <S> BreakpointState<S> of(@Nonnegative int i, Set<S> m, Set<S> n) {
    Preconditions.checkArgument(i >= 0, "Index needs to be non-negative.");
    return new AutoValue_BreakpointState<>(i, Set.copyOf(m), Set.copyOf(n));
  }

  /**
   * Tests whether the given object is a breakpoint with the same tracked states and the same
   * round-robin index.
   *
   * <p>AutoValue generates the implementation from the three package-private accessors of the
   * state.
   *
   * @param object
   *     the object to compare this breakpoint to
   * @return true if {@code object} is a breakpoint equal to this one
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
   * Prints the round-robin index and the two tracked sets in parentheses.
   *
   * @return this breakpoint as a string
   */
  @Override
  public String toString() {
    return String.format("(%d, %s, %s)", ix(), mx(), nx());
  }
}
