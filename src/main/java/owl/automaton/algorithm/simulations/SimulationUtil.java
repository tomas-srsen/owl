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

package owl.automaton.algorithm.simulations;

import java.util.BitSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;

/**
 * Helper functions used in the construction of the multipebble simulation games.
 */
public final class SimulationUtil {
  private SimulationUtil() {
  }

  /**
   * Computes all non-empty subsets of the given set that contain at most {@code k} elements.
   *
   * @param candidates
   *     the set to draw the subsets from
   * @param k
   *     the maximal cardinality of the returned subsets
   * @param <S>
   *     the type of the elements of the set
   * @return the set of all non-empty subsets of at most {@code k} elements
   * @throws AssertionError
   *     if {@code k} is not positive and assertions are enabled
   */
  public static <S> Set<Set<S>> possibleKSets(Set<S> candidates, int k) {
    // ensure that there actually are candidates and that k is positive
    // assert candidates.size() > 0;
    if (candidates.isEmpty()) {
      return Set.of();
    }
    assert k > 0;

    int i = 1;
    Set<Set<S>> output = new HashSet<>();

    // create first iteration
    candidates.forEach((candidate) -> {
      output.add(Set.of(candidate));
    });

    // iterate up to the maximum set size
    while (i < k) {
      Set<Set<S>> toAdd = new HashSet<>();
      output.forEach((element) -> {
        candidates.forEach((candidate) -> {
          var temp = new HashSet<>(element);
          temp.add(candidate);
          toAdd.add(temp);
        });
      });
      output.addAll(toAdd);
      i++;
    }

    return output;
  }

  /**
   * Computes all successors of the given set of states under a single valuation.
   *
   * @param aut
   *     the automaton to move in
   * @param states
   *     the states to expand
   * @param valuation
   *     the valuation to take the edges under
   * @param <S>
   *     the type of the states of the automaton
   * @param <A>
   *     the type of the acceptance condition of the automaton
   * @return the set of all states reachable from one of the given states under the valuation
   */
  public static <S, A extends BuchiAcceptance> Set<S> allSuccessors(Automaton<S, A> aut,
                                                                    Set<S> states,
                                                                    BitSet valuation) {
    return states.stream()
      .map(state -> aut.successors(state, valuation))
      .flatMap(Collection::stream)
      .collect(Collectors.toSet());
  }
}
