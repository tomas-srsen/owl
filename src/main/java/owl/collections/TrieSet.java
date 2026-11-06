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
import java.util.Set;

/**
 * A set of lists, organized as a trie so that membership and prefix queries are cheap.
 *
 * <p>The stored lists share their nodes along common prefixes. {@link
 * #containsKeyWithPrefix(java.util.List)} decides whether any stored list starts with a given
 * prefix without enumerating the stored lists.
 */
public interface TrieSet<E> extends Set<List<E>> {

  /**
   * Tests whether some stored list starts with the given prefix.
   *
   * @param prefix
   *     the sequence of elements to look for
   * @return true if some stored list has {@code prefix} as a prefix
   */
  boolean containsKeyWithPrefix(List<?> prefix);

  /**
   * Returns the immediate subtries of this set, indexed by the first element of their lists.
   *
   * @return a map from the first element to the corresponding subtrie
   */
  Map<E, ? extends TrieSet<E>> subTries();

  /**
   * Returns the subtrie that collects the stored lists starting with the given prefix. Any change
   * to the subtrie is reflected in this set and vice versa.
   *
   * @param prefix
   *     the prefix of the lists collected by the returned subtrie
   * @return the subtrie rooted at {@code prefix}
   */
  TrieSet<E> subTrie(List<? extends E> prefix);
}
