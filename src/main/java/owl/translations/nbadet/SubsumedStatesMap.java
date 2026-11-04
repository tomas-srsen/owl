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

package owl.translations.nbadet;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import owl.collections.BitSet2;
import owl.collections.Numbering;
import owl.collections.Pair;

/**
 * Holds the language inclusions between the states of an automaton as a map from every state to
 * the states it subsumes, which is the shape the determinization applies them in.
 */
final class SubsumedStatesMap {
  private final Map<Integer, BitSet> mask;

  private SubsumedStatesMap(Map<Integer, BitSet> mask) {
    this.mask = mask;
  }

  /**
   * Removes from the given bit set, in place, all states that the given state subsumes.
   *
   * @param i
   *     the bit of the subsuming state
   * @param bs
   *     the bit set to remove the subsumed states from
   */
  public void removeSubsumed(int i, BitSet bs) {
    if (!mask.containsKey(i)) {
      return;
    }
    bs.andNot(mask.get(i));
  }

  /**
   * Adds to the given bit set, in place, all states that the given state subsumes.
   *
   * @param i
   *     the bit of the subsuming state
   * @param bs
   *     the bit set to add the subsumed states to
   */
  public void addSubsumed(int i, BitSet bs) {
    if (!mask.containsKey(i)) {
      return;
    }
    bs.or(mask.get(i));
  }

  /**
   * Builds the map from the given inclusions between the states numbered by the given bijection.
   *
   * <p>Be careful when the given relation contains equivalences: if two states subsume each other,
   * a careless use of the result marks both as subsumed, although usually one of them should be
   * kept.
   *
   * @param <S>
   *     the type of the states
   * @param stateMap
   *     the bijection between the states and their bit indices
   * @param incls
   *     the language inclusions between the states, where a pair {@code (a, b)} means that
   *     {@code a} may be removed once {@code b} is present
   * @return the map holding one entry per subsuming state
   */
  public static <S> SubsumedStatesMap of(Numbering<S> stateMap, Set<Pair<S, S>> incls) {
    final var mask = new HashMap<Integer, BitSet>();
    incls.forEach(p -> {
      int a = stateMap.lookup(p.fst());
      int b = stateMap.lookup(p.snd());
      if (a != b) {
        if (!mask.containsKey(b)) {
          mask.put(b, new BitSet());
        }
        mask.get(b).set(a); //if we have b, we can remove a
      }
    });
    return new SubsumedStatesMap(mask);
  }

  /**
   * Returns the map that encodes no inclusions.
   *
   * @return a map holding no entry
   */
  public static SubsumedStatesMap empty() {
    return new SubsumedStatesMap(new HashMap<>());
  }

  public boolean isEmpty() {
    return mask.isEmpty();
  }

  public <S> String toString(IntFunction<S> stmap) {
    var sb = new StringBuilder();
    mask.entrySet().stream().map(e ->
      stmap.apply(e.getKey()) + " > " + BitSet2.asSet(e.getValue(), stmap) + '\n')
           .forEach(sb::append);
    return sb.toString();
  }
}
