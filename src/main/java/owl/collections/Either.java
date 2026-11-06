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

package owl.collections;

import com.google.auto.value.AutoOneOf;
import java.util.function.Function;

/**
 * A value that is one of two types: a {@code left} of type {@code A} or a {@code right} of type
 * {@code B}.
 *
 * <p>Unlike {@link Pair} both components never exist at the same time. Use {@link #type()} to
 * distinguish the two cases, or {@link #map(java.util.function.Function,
 * java.util.function.Function)} to collapse them into a single result.
 */
@AutoOneOf(Either.Type.class)
public abstract class Either<A, B> {
  Either() {
    // Constructor should only be visible to package.
  }

  /**
   * Indicates which side of the {@link Either} carries the value.
   */
  public enum Type {
    /**
     * The left side carries the value.
     */
    LEFT,

    /**
     * The right side carries the value.
     */
    RIGHT
  }

  /**
   * Returns which side of this either holds a value.
   */
  public abstract Type type();

  /**
   * Returns the left value.
   *
   * @throws UnsupportedOperationException
   *     if this either holds a right value
   */
  public abstract A left();

  /**
   * Returns the right value.
   *
   * @throws UnsupportedOperationException
   *     if this either holds a left value
   */
  public abstract B right();

  /**
   * Creates an {@code Either} holding the given value on the left.
   *
   * @throws NullPointerException
   *     if {@code value} is null
   */
  public static <A, B> Either<A, B> left(A value) {
    return AutoOneOf_Either.left(value);
  }

  /**
   * Creates an {@code Either} holding the given value on the right.
   *
   * @throws NullPointerException
   *     if {@code value} is null
   */
  public static <A, B> Either<A, B> right(B value) {
    return AutoOneOf_Either.right(value);
  }

  /**
   * Applies the function matching this side and returns its result.
   *
   * @param left
   *     the function to apply if this either holds a left value
   * @param right
   *     the function to apply if this either holds a right value
   * @return the result of the function matching the side carrying the value
   */
  public final <C> C map(Function<? super A, ? extends C> left,
    Function<? super B, ? extends C> right) {
    switch (type()) {
      case LEFT:
        return left.apply(left());

      case RIGHT:
        return right.apply(right());

      default:
        throw new AssertionError("Unreachable.");
    }
  }

  /**
   * Returns the contained value prefixed by the side carrying it: {@code A[...]} for a left value
   * and {@code B[...]} for a right one.
   *
   * @return a string naming the side and the contained value
   */
  @Override
  public final String toString() {
    return map(a -> "A[" + a + ']', b -> "B[" + b + ']');
  }
}
