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

package owl.ltl;

import java.util.Collection;
import java.util.Set;
import owl.collections.Collections3;

/**
 * Provides helper functions for sets of formulas.
 */
public final class Formulas {
  private Formulas() {}

  /**
   * Compares two sets of formulas. Sets are ordered by size first, then by the maximum height of
   * their elements, and finally lexicographically by their sorted elements, using {@link
   * Formula#compareTo}.
   *
   * @param set1
   *     the first set
   * @param set2
   *     the second set
   * @return a negative integer, zero, or a positive integer as the first set is smaller than, equal
   *     to, or greater than the second set
   */
  public static int compare(Set<? extends Formula> set1, Set<? extends Formula> set2) {
    int lengthComparison = Integer.compare(set1.size(), set2.size());

    if (lengthComparison != 0) {
      return lengthComparison;
    }

    int heightComparison = Integer.compare(height(set1), height(set2));

    if (heightComparison != 0) {
      return heightComparison;
    }

    return Collections3.compare(set1, set2);
  }

  /**
   * Returns the maximum height of the given formulas.
   *
   * @param formulas
   *     the formulas to measure
   * @return the height of the tallest formula, or zero if none is given
   */
  public static int height(Formula... formulas) {
    int height = 0;

    for (var formula : formulas) {
      height = Math.max(height, formula.height());
    }

    return height;
  }

  /**
   * Returns the maximum height of the given formulas.
   *
   * @param collection
   *     the formulas to measure
   * @return the height of the tallest formula, or zero if none is given
   */
  public static int height(Collection<? extends Formula> collection) {
    int height = 0;

    for (var formula : collection) {
      height = Math.max(height, formula.height());
    }

    return height;
  }
}
