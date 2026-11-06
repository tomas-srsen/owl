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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bijective numbering of an expanding set of objects with consecutive integers starting at zero.
 *
 * <p>Numbering is the standard way of turning states, edges, or propositions into indices for
 * arrays and bit sets. {@link #lookup(Object)} assigns the next free index to a previously unseen
 * element, so indices reflect the order in which the elements were first seen.
 */
public class Numbering<E> {

  private final Map<E, Integer> mapping;
  private final List<E> reverseMapping;

  /**
   * Creates an empty numbering.
   */
  public Numbering() {
    mapping = new HashMap<>();
    reverseMapping = new ArrayList<>();
  }

  /**
   * Creates an empty numbering with room for the expected number of elements.
   */
  public Numbering(int initialCapacity) {
    mapping = new HashMap<>(initialCapacity);
    reverseMapping = new ArrayList<>(initialCapacity);
  }

  /**
   * Returns the index of the given element, assigning the next free index to it if it was not seen
   * before.
   *
   * @param element
   *     the element to number
   * @return the index of the element, in the order in which elements were first seen
   */
  public int lookup(E element) {
    Integer number = mapping.get(element);

    if (number == null) {
      mapping.put(element, reverseMapping.size());
      reverseMapping.add(element);
      return reverseMapping.size() - 1;
    }

    return number;
  }

  /**
   * Returns the element carrying the given index.
   *
   * @throws IllegalArgumentException
   *     if no element has been assigned the given index
   * @throws IndexOutOfBoundsException
   *     if the given index is negative
   */
  public E lookup(int index) {
    if (reverseMapping.size() <= index) {
      throw new IllegalArgumentException("no mapping defined");
    }

    return reverseMapping.get(index);
  }

  /**
   * Returns an unmodifiable view of the element-to-index mapping. Lookups performed after this
   * call are reflected in the view.
   */
  public Map<E, Integer> asMap() {
    return Collections.unmodifiableMap(mapping);
  }
}
