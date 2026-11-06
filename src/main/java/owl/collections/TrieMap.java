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

import java.util.List;
import java.util.Map;

/**
 * A trie map assigns a value to sequences of keys, which are organized element-wise in a trie so
 * that prefix queries are cheap.
 *
 * <p>Neither {@code null} keys nor {@code null} values are supported. {@link HashTrieMap} is the
 * implementation provided by this package.
 *
 * @param <K>
 *     the type of the elements of a key
 * @param <V>
 *     the type of the stored values
 */
public interface TrieMap<K, V> extends Map<List<K>, V> {

  /**
   * Tests whether some key of this trie map starts with the given prefix, without enumerating the
   * stored keys.
   *
   * @param prefix
   *     the sequence of keys to look for
   * @return true if a stored key has {@code prefix} as a prefix
   */
  boolean containsKeyWithPrefix(List<?> prefix);

  /**
   * Returns the immediate subtries of this map, indexed by the first key element of their keys.
   *
   * @return a map from the first key element to the corresponding subtrie
   */
  Map<K, ? extends TrieMap<K, V>> subTries();

  /**
   * Returns the subtrie that collects the keys starting with the given prefix. Any change to the
   * subtrie is reflected in this map and vice versa.
   *
   * @param prefix
   *     the prefix of the keys collected by the returned subtrie
   * @return the subtrie rooted at {@code prefix}
   */
  TrieMap<K, V> subTrie(List<? extends K> prefix);
}
