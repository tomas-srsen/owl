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

import static com.google.common.base.Preconditions.checkArgument;

import java.util.AbstractList;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;
import javax.annotation.Nullable;
import owl.bdd.BddSet;

/**
 * Static utilities for collections: persistent {@code add} operations, views, and predicates.
 *
 * <p>The {@code add} methods leave the argument untouched and return a collection that contains
 * the extra element in addition to the argument's elements, so that small immutable collections
 * can be built up in chains without copying.
 */
@SuppressWarnings("PMD.ClassNamingConventions")
public final class Collections3 {
  private Collections3() {}

  /**
   * Returns an unmodifiable list containing the elements of {@code list} followed by {@code
   * element}.
   *
   * <p>The given list is wrapped rather than copied, so the returned list reads through to it.
   *
   * @param list
   *     the list to extend, not modified
   * @param element
   *     the element to append
   */
  public static <E> List<E> add(List<? extends E> list, E element) {
    if (list.isEmpty()) {
      return List.of(element);
    }

    return new AbstractList<>() {
      @Override
      public boolean contains(Object o) {
        return element.equals(o) || list.contains(o);
      }

      @Override
      public boolean isEmpty() {
        return false;
      }

      @Override
      public E get(int index) {
        int size = list.size();
        Objects.checkIndex(index, size + 1);
        return index == size ? element : list.get(index);
      }

      @Override
      public int size() {
        return list.size() + 1;
      }
    };
  }

  /**
   * Returns an unmodifiable map containing the entries of {@code map} plus the given mapping; the
   * given map is not modified.
   *
   * @throws IllegalArgumentException
   *     if {@code map} already associates a value with {@code key}
   */
  public static <K, V> Map<K, V> add(Map<K, V> map, K key, V value) {
    checkArgument(!map.containsKey(key), "duplicate key: %s", key);

    if (map.isEmpty()) {
      return Map.of(key, value);
    }

    return new AbstractMap<>() {
      @Override
      public boolean containsKey(Object otherKey) {
        return key.equals(otherKey) || map.containsKey(otherKey);
      }

      @Override
      public boolean containsValue(Object otherValue) {
        return value.equals(otherValue) || map.containsValue(otherValue);
      }

      @Override
      public Set<Entry<K, V>> entrySet() {
        return Collections3.add(map.entrySet(), Map.entry(key, value));
      }

      @Override
      public V get(Object otherKey) {
        return key.equals(otherKey) ? value : map.get(otherKey);
      }

      @Override
      public boolean isEmpty() {
        return false;
      }

      @Override
      public Set<K> keySet() {
        return Collections3.add(map.keySet(), key);
      }


      @Override
      public int size() {
        return map.size() + 1;
      }
    };
  }

  /**
   * Returns a set containing the elements of {@code set} plus the given element; the given set is
   * not modified.
   *
   * <p>The result is unmodifiable — unless {@code set} already contains the element, in which case
   * the argument itself is returned and keeps its modifiability.
   */
  public static <E> Set<E> add(Set<E> set, E element) {
    if (set.contains(element)) {
      return set;
    }

    if (set.isEmpty()) {
      return Set.of(element);
    }

    return new AbstractSet<>() {
      @Override
      public boolean contains(Object o) {
        return set.contains(o) || element.equals(o);
      }

      @Override
      public boolean isEmpty() {
        return false;
      }

      @Override
      public Iterator<E> iterator() {
        return new Iterator<>() {
          final Iterator<E> iterator = set.iterator();
          boolean elementReturned;

          @Override
          public boolean hasNext() {
            return iterator.hasNext() || !elementReturned;
          }

          @Override
          public E next() {
            if (iterator.hasNext()) {
              return iterator.next();
            }

            if (!elementReturned) {
              elementReturned = true;
              return element;
            }

            throw new NoSuchElementException();
          }
        };
      }

      @Override
      public int size() {
        return set.size() + 1;
      }
    };
  }

  /**
   * Applies {@code action} to the elements of both iterables taken pairwise.
   *
   * @param iterable1
   *     the first iterable
   * @param iterable2
   *     the second iterable
   * @param action
   *     the action applied to each pair of elements
   * @throws IllegalArgumentException
   *     if the two iterables have different length
   */
  public static <E1, E2> void forEachPair(Iterable<E1> iterable1, Iterable<E2> iterable2,
    BiConsumer<? super E1, ? super E2> action) {
    Iterator<E1> iterator1 = iterable1.iterator();
    Iterator<E2> iterator2 = iterable2.iterator();

    while (iterator1.hasNext() && iterator2.hasNext()) {
      action.accept(iterator1.next(), iterator2.next());
    }

    checkArgument(!iterator1.hasNext() && !iterator2.hasNext(), "Length mismatch.");
  }

  /**
   * Returns true if all elements of the given list are pairwise different.
   */
  public static <E> boolean isDistinct(List<E> list) {
    Set<E> set = new HashSet<>(list.size());

    for (E element : list) {
      if (!set.add(element)) {
        return false;
      }
    }

    return true;
  }

  /**
   * Returns true if all values of the given map are pairwise different.
   */
  public static <K, V> boolean hasDistinctValues(Map<K, V> map) {
    Set<V> uniqueValues = new HashSet<>(map.size());

    for (V value : map.values()) {
      if (!uniqueValues.add(value)) {
        return false;
      }
    }

    return true;
  }

  /**
   * Returns a singleton set containing the element, or an empty set if the element is null.
   */
  public static <E> Set<E> ofNullable(@Nullable E element) {
    return element == null ? Set.of() : Set.of(element);
  }

  /**
   * Returns the maximal elements of the given collection, preserving the iteration order. Equal
   * elements are reduced to a single occurrence, and {@code null} elements are dropped.
   *
   * @param elements
   *     the elements to filter
   * @param isLessThan
   *     a predicate deciding whether its first argument is less than its second one; only
   *     transitivity is required, since equal elements are handled by this method
   * @param <E>
   *     the type of the elements
   * @return the maximal elements, in iteration order
   */
  @SuppressWarnings("unchecked")
  public static <E> List<E> maximalElements(
    Collection<? extends E> elements, BiPredicate<? super E, ? super E> isLessThan) {

    Object[] maximalElements = elements.toArray();

    int removedElements = 0;

    for (int i = 0; i < maximalElements.length; i++) {
      Object ei = maximalElements[i];

      if (ei == null) {
        continue;
      }

      for (int j = 0; j < maximalElements.length; j++) {
        if (i == j) {
          continue;
        }

        Object ej = maximalElements[j];

        if (ej == null) {
          continue;
        }

        if (ei.equals(ej) || isLessThan.test((E) ej, (E) ei)) {
          maximalElements[j] = null;
          removedElements++;
        }
      }
    }

    List<E> prunedMaximalElements = new ArrayList<>(elements.size() - removedElements);

    for (Object maximalElement : maximalElements) {
      if (maximalElement != null) {
        prunedMaximalElements.add((E) maximalElement);
      }
    }

    return prunedMaximalElements;
  }

  /**
   * Partitions the elements into groups using the given relation.
   *
   * <p>Two elements end up in the same group if they are equal or related, directly or through a
   * chain of related elements; the relation is only required to be symmetric.
   *
   * @param elements
   *     the elements to partition
   * @param relation
   *     the symmetric relation that puts two elements into the same group
   * @param <E>
   *     the type of the elements
   * @return the partition as a list of fresh, modifiable sets
   */
  public static <E> List<Set<E>> partition(
    Collection<? extends E> elements, BiPredicate<? super E, ? super E> relation) {

    List<Set<E>> partitions = new ArrayList<>(elements.size());
    elements.forEach(x -> partitions.add(new HashSet<>(Set.of(x))));

    boolean continueMerging = true;

    while (continueMerging) {
      continueMerging = false;

      for (int i = 0; i < partitions.size() - 1; i++) {
        var partition = partitions.get(i);
        var otherPartitions = partitions.subList(i + 1, partitions.size());

        continueMerging |= otherPartitions.removeIf(otherPartition -> {
          boolean related = partition.stream().anyMatch(
            x -> otherPartition.stream().anyMatch(y -> x.equals(y) || relation.test(x, y)));

          if (related) {
            partition.addAll(otherPartition);
          }

          return related;
        });
      }
    }

    return partitions;
  }

  /**
   * Returns a list of the results of applying the given function to each element of {@code list},
   * in order.
   *
   * <p>The implementation does not access {@link Collection#isEmpty()} or {@link
   * Collection#size()}, since computing these values on live views might be expensive and cause a
   * full traversal. The returned list is modifiable unless the input is empty or a singleton, in
   * which case an immutable list is returned.
   *
   * @param list
   *     the input list
   * @param transformer
   *     the function applied to each element; it must not return {@code null}
   * @param <E1>
   *     the element type of the input
   * @param <E2>
   *     the element type of the result
   * @return a list containing the transformed elements
   */
  public static <E1, E2> List<E2> transformList(List<E1> list, Function<E1, E2> transformer) {
    List<E2> transformedList = new ArrayList<>();
    list.forEach(x -> transformedList.add(transformer.apply(x)));

    if (transformedList.isEmpty()) {
      return List.of();
    }

    if (transformedList.size() == 1) {
      return List.of(transformedList.iterator().next());
    }

    return transformedList;
  }

  /**
   * Returns a map obtained by applying the given function to every key, uniting the values of all
   * keys that become equal.
   */
  public static <K1, K2> Map<K2, BddSet> transformMap(Map<K1, BddSet> map,
    Function<K1, K2> transformer) {
    return transformMap(map, transformer, BddSet::union);
  }

  /**
   * Returns a map whose keys are transformed by the given function, merging the values of all keys
   * that become equal.
   *
   * <p>The result is an immutable map if it has at most one entry, and the given map is not
   * modified.
   *
   * @param map
   *     the map to transform
   * @param transformer
   *     the function mapping every key onto its new value
   * @param valueMerger
   *     the function combining the values of colliding keys
   * @param <K1>
   *     the type of the original keys
   * @param <K2>
   *     the type of the new keys
   * @param <V>
   *     the type of the values
   * @return the transformed map
   */
  public static <K1, K2, V> Map<K2, V> transformMap(Map<K1, V> map, Function<K1, K2> transformer,
    BiFunction<? super V, ? super V, ? extends V> valueMerger) {
    Map<K2, V> transformedMap = new HashMap<>();
    map.forEach((key, set) -> transformedMap.merge(transformer.apply(key), set, valueMerger));

    if (transformedMap.isEmpty()) {
      return Map.of();
    }

    if (transformedMap.size() == 1) {
      var entry = transformedMap.entrySet().iterator().next();
      return Map.of(entry.getKey(), entry.getValue());
    }

    return transformedMap;
  }

  /**
   * Returns a set of the results of applying the given function to each element of {@code set}.
   * Elements whose images coincide are collapsed.
   *
   * <p>The implementation does not access {@link Collection#isEmpty()} or {@link
   * Collection#size()}, since computing these values on live views might be expensive and cause a
   * full traversal. The returned set is modifiable unless the input is empty or a singleton, in
   * which case an immutable set is returned.
   *
   * @param set
   *     the input set
   * @param transformer
   *     the function applied to each element; it must not return {@code null}
   * @param <E1>
   *     the element type of the input
   * @param <E2>
   *     the element type of the result
   * @return a set containing the transformed elements
   */
  public static <E1, E2> Set<E2> transformSet(Set<E1> set, Function<E1, E2> transformer) {
    // This function is usually called with either the empty set or a singleton. Thus the following
    // code is optimised for exactly these cases.

    Iterator<E1> iterator = set.iterator();

    if (!iterator.hasNext()) {
      return Set.of();
    }

    E2 element = transformer.apply(iterator.next());

    if (!iterator.hasNext()) {
      return Set.of(element);
    }

    Set<E2> transformedSet = new HashSet<>();

    transformedSet.add(element);

    while (iterator.hasNext()) {
      transformedSet.add(transformer.apply(iterator.next()));
    }

    return transformedSet;
  }

  /**
   * Compares two sets of comparable elements lexicographically by their sorted contents.
   *
   * @return a negative value, zero, or a positive value as the first set is smaller than, equal to,
   *     or greater than the second one.
   */
  public static <E extends Comparable<? super E>> int compare(
    Set<? extends E> s1, Set<? extends E> s2) {
    var a1 = s1.toArray(Comparable[]::new);
    var a2 = s2.toArray(Comparable[]::new);
    Arrays.sort(a1);
    Arrays.sort(a2);
    @SuppressWarnings("unchecked")
    int value = Arrays.compare(a1, a2);
    return value;
  }

}
