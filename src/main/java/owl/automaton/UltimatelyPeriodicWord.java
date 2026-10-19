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

package owl.automaton;

import com.google.common.base.Preconditions;
import java.util.List;
import owl.collections.ImmutableBitSet;

/**
 * An ultimately periodic infinite word, given by a finite prefix and a non-empty period that is
 * repeated forever.
 *
 * <p>Both components are lists of {@link ImmutableBitSet}s, each of them encoding the set of atomic
 * propositions holding in one position of the word, and are copied defensively on construction.
 */
public record UltimatelyPeriodicWord(List<ImmutableBitSet> prefix, List<ImmutableBitSet> period) {
  /**
   * Copies the given prefix and period.
   *
   * @throws IllegalArgumentException
   *     if the period is empty
   */
  public UltimatelyPeriodicWord {
    prefix = List.copyOf(prefix);
    period = List.copyOf(period);
    Preconditions.checkArgument(!period.isEmpty());
  }
}
