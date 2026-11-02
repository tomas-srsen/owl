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

import com.google.common.math.Stats;
import java.math.BigInteger;
import java.util.Arrays;

/**
 * Small collection of descriptive statistics over {@code int} samples, used when reporting the
 * results of benchmark runs.
 */
public final class Statistics {

  private Statistics() {}

  /**
   * Returns the arithmetic mean of the given values, or {@code NaN} if there are none.
   */
  public static double arithmeticMean(int... values) {
    return Arrays.stream(values).summaryStatistics().getAverage();
  }

  /**
   * Returns the geometric mean of the given values, or {@code NaN} if there are none.
   *
   * <p>The product of the values is computed exactly before the root is taken in floating point.
   * The result is {@code Infinity} if the product does not fit into a {@code double}, even though
   * the mean itself may be representable.
   */
  public static double geometricMean(int... values) {
    if (values.length == 0) {
      return Double.NaN;
    }

    var product = BigInteger.ONE;

    for (int value : values) {
      product = product.multiply(BigInteger.valueOf(value));
    }

    return Math.pow(Math.E, Math.log(product.doubleValue()) / (double) values.length);
  }

  /**
   * Returns the median of the given values, or {@code NaN} if there are none. For an even number of
   * values the mean of the two middle ones is returned. The given array is not modified.
   */
  public static double median(int... values) {
    if (values.length == 0) {
      return Double.NaN;
    }

    var valuesCopy = values.clone();

    Arrays.sort(valuesCopy);
    int middle = valuesCopy.length / 2;

    if (valuesCopy.length % 2 == 1) {
      return valuesCopy[middle];
    } else {
      return (valuesCopy[middle - 1] + valuesCopy[middle]) / 2.0;
    }
  }

  /**
   * Returns the population standard deviation of the given values, or {@code NaN} if there are
   * none.
   */
  public static double standardDeviation(int... values) {
    if (values.length == 0) {
      return Double.NaN;
    }

    return Stats.of(values).populationStandardDeviation();
  }
}
