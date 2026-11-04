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

package owl.translations.canonical;

import com.google.auto.value.AutoValue;
import java.util.Objects;
import javax.annotation.Nonnegative;

/**
 * State of a construction that advances several summands in turn: pairs the current summand with
 * the state used inside it.
 */
@AutoValue
public abstract class RoundRobinState<E> {
  /**
   * Returns the index of the summand that is currently scheduled.
   */
  @Nonnegative
  public abstract int index();

  /**
   * Returns the state of the currently scheduled summand.
   */
  public abstract E state();

  /**
   * Creates the state scheduling the summand with the given index.
   *
   * @param index
   *     a nonnegative summand index
   * @param state
   *     the state of that summand
   * @throws IndexOutOfBoundsException
   *     if the index is negative or {@code Integer.MAX_VALUE}
   */
  public static <E> RoundRobinState<E> of(int index, E state) {
    Objects.checkIndex(index, Integer.MAX_VALUE);
    return new AutoValue_RoundRobinState<>(index, state);
  }
}
