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

import com.google.auto.value.AutoValue;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * An immutable pair in which either component may be {@code null}.
 *
 * <p>{@link Pair} cannot represent a missing component, so this type is used where {@code null} is
 * the idiomatic way of saying "absent". Both components remain {@code null}-tolerant, so callers
 * have to check them before use.
 */
@AutoValue
public abstract class NullablePair<A, B> {

  /**
   * Returns the first component, possibly {@code null}.
   */
  @Nullable
  public abstract A fst();

  /**
   * Returns the second component, possibly {@code null}.
   */
  @Nullable
  public abstract B snd();

  /**
   * Returns a pair of the two components, both of which may be null.
   */
  public static <A, B> NullablePair<A, B> of(@Nullable A fst, @Nullable B snd) {
    return new AutoValue_NullablePair<>(fst, snd);
  }

  /**
   * Returns the Cartesian product of the two given sets as pairs.
   *
   * @param fstSet
   *     the possible first components
   * @param sndSet
   *     the possible second components
   * @return a fresh set containing every combination of an element of {@code fstSet} and one of
   *     {@code sndSet}
   */
  public static <A, B> Set<NullablePair<A, B>> allPairs(Set<A> fstSet, Set<B> sndSet) {
    Set<NullablePair<A, B>> pairs = new HashSet<>();

    for (A fst : fstSet) {
      for (B snd : sndSet) {
        pairs.add(NullablePair.of(fst, snd));
      }
    }

    return pairs;
  }

  /**
   * Returns a pair with the two components exchanged.
   *
   * @return the pair consisting of {@link #snd()} followed by {@link #fst()}
   */
  public final NullablePair<B, A> swap() {
    return NullablePair.of(snd(), fst());
  }

  /**
   * Applies the given function to the first component and pairs its result with the unchanged
   * second component.
   *
   * <p>The function is called without a null check, so it receives {@code null} if this pair has no
   * first component.
   *
   * @param mapper
   *     the function applied to the first component
   * @param <C>
   *     the type of the new first component
   * @return a pair consisting of the mapped first and the unchanged second component
   */
  public final <C> NullablePair<C, B> mapFst(Function<A, C> mapper) {
    return NullablePair.of(mapper.apply(fst()), snd());
  }

  /**
   * Applies the given function to the second component and pairs the unchanged first component with
   * its result.
   *
   * <p>The function is called without a null check, so it receives {@code null} if this pair has no
   * second component.
   *
   * @param mapper
   *     the function applied to the second component
   * @param <C>
   *     the type of the new second component
   * @return a pair consisting of the unchanged first and the mapped second component
   */
  public final <C> NullablePair<A, C> mapSnd(Function<B,C> mapper) {
    return NullablePair.of(fst(), mapper.apply(snd()));
  }

  /**
   * Returns the two components in parentheses, printing an absent component as {@code null}.
   *
   * @return the components of this pair in parentheses
   */
  @Override
  public final String toString() {
    return String.format("(%s, %s)", fst(), snd());
  }
}
