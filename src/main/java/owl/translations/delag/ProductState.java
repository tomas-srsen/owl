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

package owl.translations.delag;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import java.util.HashMap;
import java.util.Map;
import owl.ltl.EquivalenceClass;
import owl.ltl.Formula;

/**
 * The component-wise state of the delag product: the states of the fallback automata, the
 * components that have already been decided, and the current derivative of every safety component.
 */
@AutoValue
public abstract class ProductState<T> {
  /**
   * Returns the state each fallback automaton currently sits in, keyed by the subformula it was
   * built for.
   *
   * <p>A fallback automaton handles a subformula that is neither safety, nor co-safety, nor of the
   * {@code FG} and {@code GF} fragment. Once its automaton has no outgoing edge, the entry is
   * replaced by a decided value and disappears from this map.
   *
   * @return the states of the fallback components
   */
  public abstract Map<Formula, T> fallback();

  /**
   * Returns the value each component of the tree contributes once it has been decided, keyed by
   * that component.
   *
   * <p>A component is decided as soon as its value cannot change any more: a safety or co-safety
   * leaf when its derivative evaluates to false or to true, a fallback leaf when its automaton gets
   * stuck, and a node when a child short-circuits it or all of its children agree. A decided
   * component is not evaluated again and its value is carried into every successor state.
   *
   * @return the fixed value of every decided component
   */
  public abstract Map<DependencyTree<T>, Boolean> finished();

  /**
   * Returns the derivative of every safety and co-safety subformula after the letters read so far,
   * keyed by the subformula.
   *
   * <p>The derivative is refined on every step and dropped from this map once it evaluates to false
   * or to true, at which point the component turns into a decided value.
   *
   * @return the current derivative of every undecided safety and co-safety component
   */
  public abstract Map<Formula, EquivalenceClass> safety();

  static <T> Builder<T> builder() {
    return new Builder<>();
  }

  /**
   * Tests whether the given object is a product state with the same three maps as this one.
   *
   * <p>AutoValue generates the implementation from the accessors of the product state.
   *
   * @param object
   *     the object to compare this product state to
   * @return true if {@code object} is a product state equal to this one
   */
  @Override
  public abstract boolean equals(Object object);

  /**
   * Returns the hash code AutoValue derives from the components compared by {@link
   * #equals(Object)}, computed on the first call and stored afterwards.
   *
   * @return the hash code of this product state
   */
  @Memoized
  @Override
  public abstract int hashCode();

  static final class Builder<T> {
    private final Map<Formula, T> fallback;
    private final Map<DependencyTree<T>, Boolean> finished;
    private final Map<Formula, EquivalenceClass> safety;

    Builder() {
      fallback = new HashMap<>();
      finished = new HashMap<>();
      safety = new HashMap<>();
    }

    ProductState<T> build() {
      return new AutoValue_ProductState<>(
        Map.copyOf(fallback), Map.copyOf(finished), Map.copyOf(safety));
    }

    void merge(Builder<T> other) {
      other.fallback.forEach(this::addFallback);
      other.finished.forEach(this::addFinished);
      other.safety.forEach(this::addSafety);
    }

    private static <K, V> void add(Map<K, V> map, K key, V value) {
      V oldValue = map.put(key, value);
      assert oldValue == null || value.equals(oldValue);
    }

    void addFallback(Formula key, T value) {
      add(fallback, key, value);
    }

    void addSafety(Formula key, EquivalenceClass value) {
      add(safety, key, value);
    }

    void addFinished(DependencyTree<T> tree, Boolean value) {
      add(finished, tree, value);
    }
  }
}

