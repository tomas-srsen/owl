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

package owl.util;

/**
 * Provides the {@link #MAX_ARRAY_LENGTH} bound and a matching growth computation for arrays that
 * have to grow on demand.
 */
public final class ArraysSupport {

  /**
   * The maximum length of an array to allocate. Some VMs reserve header words in an array, so
   * attempts to allocate a longer one may fail with {@code OutOfMemoryError: Requested array size
   * exceeds VM limit}.
   */
  public static final int MAX_ARRAY_LENGTH = Integer.MAX_VALUE - 8;

  private ArraysSupport() {}

  /**
   * Returns the new length of an array that has to grow by at least {@code minGrowth}.
   *
   * <p>The preferred growth is used whenever the result stays within {@link #MAX_ARRAY_LENGTH};
   * the maximum length itself is returned otherwise, even where this falls short of {@code
   * oldLength + minGrowth}.
   *
   * @param oldLength
   *     the current length of the array
   * @param minGrowth
   *     the number of free slots that must be created
   * @param prefGrowth
   *     the number of free slots that would be convenient
   * @throws OutOfMemoryError
   *     if {@code oldLength + minGrowth} overflows the range of {@code int}
   * @return the new length, at least {@code oldLength + minGrowth} unless even the minimum growth
   *     exceeds {@link #MAX_ARRAY_LENGTH}
   */
  public static int newLength(int oldLength, int minGrowth, int prefGrowth) {
    assert oldLength >= 0;
    assert minGrowth > 0;

    int newLength = Math.max(minGrowth, prefGrowth) + oldLength;

    if (newLength - MAX_ARRAY_LENGTH <= 0) {
      return newLength;
    }

    int minLength = oldLength + minGrowth;

    if (minLength < 0) { // overflow
      throw new OutOfMemoryError("Required array length too large");
    }

    return MAX_ARRAY_LENGTH;
  }
}
