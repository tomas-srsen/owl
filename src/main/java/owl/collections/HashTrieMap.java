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

import com.google.common.collect.Streams;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;

/**
 * A map whose keys are sequences, which are organized element-wise in a trie so that prefix queries
 * are cheap.
 *
 * <p>Neither {@code null} keys nor {@code null} values are supported. A value is stored at the node
 * reached by its key, and removing a value never removes the nodes of its key.
 *
 * @param <K>
 *     the type of the elements of a key
 * @param <V>
 *     the type of the stored values
 */
public class HashTrieMap<K,V> extends AbstractMap<List<K>, V> implements TrieMap<K, V> {

  @SuppressWarnings("PMD.LooseCoupling")
  private final HashMap<K, HashTrieMap<K,V>> map;
  @Nullable
  private V value;

  // Caches
  @Nullable
  private EntrySet cachedEntrySet;

  /**
   * Creates an empty trie map.
   */
  public HashTrieMap() {
    cachedEntrySet = null;
    map = new HashMap<>();
    value = null;
  }

  // Implement Trie methods.

  /**
   * Tests whether some key of this map starts with the given prefix, without enumerating the stored
   * keys.
   *
   * @param prefix
   *     the sequence of keys to look for
   * @return true if a stored key has {@code prefix} as a prefix
   */
  @Override
  public boolean containsKeyWithPrefix(List<?> prefix) {
    var subTrie = subTrieIfPresent(prefix);
    return subTrie != null && !subTrie.isEmpty();
  }

  /**
   * Returns the immediate subtries of this map, indexed by the first key element of their keys. The
   * subtries are views, so changes to them affect this map.
   *
   * @return a map from the first key element to the corresponding subtrie
   */
  @Override
  public Map<K, ? extends TrieMap<K, V>> subTries() {
    return Collections.unmodifiableMap(map);
  }

  /**
   * Returns the subtrie of the given prefix, creating all nodes that are still missing. The subtrie
   * is a view, so changes to it affect this map and vice versa.
   *
   * @param prefix
   *     the prefix of the keys collected by the returned subtrie
   * @return the subtrie rooted at {@code prefix}
   * @throws NullPointerException
   *     if {@code prefix} or one of its elements is null
   */
  @Override
  public HashTrieMap<K, V> subTrie(List<? extends K> prefix) {
    var subTrie = this;

    for (K key : prefix) { // Implicit null check.
      subTrie = subTrie.map.computeIfAbsent(Objects.requireNonNull(key), x -> new HashTrieMap<>());
    }

    return subTrie;
  }

  @Nullable
  private HashTrieMap<K, V> subTrieIfPresent(Object obj) {
    Objects.requireNonNull(obj);

    if (!(obj instanceof List)) {
      return null;
    }

    var prefix = (List<?>) obj;
    var subTrie = this;

    for (Object key : prefix) {
      subTrie = subTrie.map.get(Objects.requireNonNull(key));

      if (subTrie == null) {
        return null;
      }
    }

    return subTrie;
  }

  // Implement Map methods.

  /**
   * Tests whether a value is associated with the given key. Objects that are not a {@link List} are
   * never contained in this map.
   *
   * @param key
   *     the sequence to look up
   * @return true if a value is associated with {@code key}
   * @throws NullPointerException
   *     if {@code key} or one of its elements is null
   */
  @Override
  public boolean containsKey(Object key) {
    var subTrie = subTrieIfPresent(key);
    return subTrie != null && subTrie.value != null;
  }

  /**
   * Tests whether any key of this trie is associated with the given value.
   *
   * <p>A value may be associated with a key of any length, so the search visits every subtree and
   * is more expensive than a key lookup.
   *
   * @param value
   *     the value to look for
   * @return true if some key of this trie is associated with {@code value}
   * @throws NullPointerException
   *     if {@code value} is null
   */
  @Override
  public boolean containsValue(Object value) {
    if (value.equals(this.value)) { // Implicit null check
      return true;
    }

    for (var subTrie : map.values()) {
      if (subTrie.containsValue(value)) {
        return true;
      }
    }

    return false;
  }

  /**
   * Returns the value associated with the given key, or {@code null} if there is none. Objects that
   * are not a {@link List} are treated as absent keys.
   *
   * @param key
   *     the sequence to look up
   * @return the value associated with {@code key}, or {@code null}
   * @throws NullPointerException
   *     if {@code key} or one of its elements is null
   */
  @Override
  @Nullable
  public V get(Object key) {
    var subTrie = subTrieIfPresent(key);
    return subTrie == null ? null : subTrie.value;
  }

  /**
   * Associates the given value with the given key, creating all nodes of the key that are still
   * missing.
   *
   * @param key
   *     the sequence to store the value at
   * @param value
   *     the value to associate with {@code key}
   * @return the value previously associated with {@code key}, or {@code null}
   * @throws NullPointerException
   *     if {@code key}, one of its elements, or {@code value} is null
   */
  @Override
  public V put(List<K> key, V value) {
    var subTrie = subTrie(key);
    V oldValue = subTrie.value;
    subTrie.value = Objects.requireNonNull(value);
    return oldValue;
  }

  /**
   * Dissociates the given key from its value. The nodes of the key remain in the trie, so only
   * {@link #size()} and {@link #isEmpty()} change.
   *
   * @param key
   *     the sequence to remove the value of
   * @return the value previously associated with {@code key}, or {@code null}
   * @throws NullPointerException
   *     if {@code key} or one of its elements is null
   */
  @Nullable
  @Override
  public V remove(Object key) {
    var subTrie = subTrieIfPresent(key);

    if (subTrie == null) {
      return null;
    }

    V oldValue = subTrie.value;
    subTrie.value = null;
    return oldValue;
  }

  /**
   * Removes the values stored in this trie and in all its subtries. The nodes of the trie remain,
   * so only {@link #size()} and {@link #isEmpty()} change.
   */
  @Override
  public void clear() {
    value = null;
    map.values().forEach(HashTrieMap::clear);
  }

  /**
   * Tests whether this trie and all its subtries store no value. The whole trie is traversed.
   *
   * @return true if no value is stored in this trie
   */
  @Override
  public boolean isEmpty() {
    return value == null && map.values().stream().allMatch(TrieMap::isEmpty);
  }

  /**
   * Returns the number of values stored in this trie and in all its subtries, i.e., the number
   * of keys of this map. The whole trie is traversed.
   *
   * @return the number of entries of this map
   */
  @Override
  public int size() {
    int size = value == null ? 0 : 1;

    for (var subTrie : map.values()) {
      size += subTrie.size();
    }

    return size;
  }

  /**
   * Returns a view on the entries of this map and all its subtries, which is created once and then
   * reused.
   *
   * <p>The key of an entry is a freshly constructed list, the empty list being the key of the value
   * stored at this node itself.
   *
   * @return a view on the entries stored in this trie
   */
  @Override
  public Set<Entry<List<K>, V>> entrySet() {
    if (cachedEntrySet == null) {
      cachedEntrySet = new EntrySet();
    }

    return cachedEntrySet;
  }

  private class EntrySet extends AbstractSet<Entry<List<K>, V>> {
    @Override
    public Iterator<Entry<List<K>, V>> iterator() {
      return stream().iterator();
    }

    @Override
    public Stream<Entry<List<K>, V>> stream() {
      Stream<Entry<List<K>, V>> childrenStream = map.entrySet().stream().flatMap(x ->
        x.getValue().entrySet().stream().map(y -> {
          List<K> newKey = new ArrayList<>();
          newKey.add(x.getKey());
          newKey.addAll(y.getKey());
          return Map.entry(newKey, y.getValue());
        }));

      if (value == null) {
        return childrenStream;
      }

      return Streams.concat(Stream.of(Map.entry(List.of(), value)), childrenStream);
    }

    @Override
    public void clear() {
      HashTrieMap.this.clear();
    }

    @Override
    public boolean isEmpty() {
      return HashTrieMap.this.isEmpty();
    }

    @Override
    public int size() {
      return HashTrieMap.this.size();
    }
  }
}
