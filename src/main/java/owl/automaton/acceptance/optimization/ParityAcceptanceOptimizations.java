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

package owl.automaton.acceptance.optimization;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import owl.automaton.MutableAutomaton;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.algorithm.SccDecomposition;
import owl.automaton.edge.Edge;

/**
 * Provides the optimizations that compact the priorities of an automaton with a parity acceptance
 * condition.
 *
 * <p>The class is not instantiable.
 */
public final class ParityAcceptanceOptimizations {

  private ParityAcceptanceOptimizations() {}

  /**
   * Sets the number of acceptance sets of the condition of the given automaton to one plus the
   * highest color any of its edges uses.
   *
   * <p>The automaton is explored completely.
   *
   * @param automaton
   *     the automaton to update
   * @param <S>
   *     the state type
   * @return the given automaton, for chaining
   */
  public static <S> MutableAutomaton<S, ParityAcceptance> setAcceptingSets(
    MutableAutomaton<S, ParityAcceptance> automaton) {
    int maximalAcceptance = automaton.states().stream()
      .map(automaton::edges)
      .flatMap(Collection::stream)
      .flatMapToInt(sEdge -> sEdge.colours().last().stream())
      .max()
      .orElse(-1);
    automaton.acceptance(automaton.acceptance().withAcceptanceSets(maximalAcceptance + 1));
    return automaton;
  }

  /**
   * Compacts the priorities used within each strongly connected component, so that the priorities
   * a component uses become consecutive and start at zero or one.
   *
   * <p>For example, a component using the priorities [0, 2, 4, 5] is rewritten to use only
   * [0, 1]. For a max-parity condition the highest color of a transition decides, for a
   * min-parity condition the lowest; edges leaving the component lose their acceptance marks.
   * The number of acceptance sets of the condition is reduced to the number of priorities still
   * used.
   *
   * @param automaton
   *     the automaton to compact
   * @param <S>
   *     the state type
   * @return the given automaton, for chaining
   */
  public static <S> MutableAutomaton<S, ParityAcceptance> minimizePriorities(
    MutableAutomaton<S, ParityAcceptance> automaton) {

    ParityAcceptance acceptance = automaton.acceptance();
    List<Set<S>> sccs = SccDecomposition.of(automaton).sccs();
    int usedAcceptanceSets = 0;
    boolean max = automaton.acceptance().parity().max();

    for (Set<S> scc : sccs) {
      Map<Integer, Integer> reductionMapping = new HashMap<>();
      SortedSet<Integer> usedPriorities = new TreeSet<>();

      // Determine the used priorities
      for (S state : scc) {
        for (Edge<S> edge : automaton.edges(state)) {
          if (scc.contains(edge.successor())) {
            if (max) {
              edge.colours().last().ifPresent(usedPriorities::add);
            } else {
              edge.colours().first().ifPresent(usedPriorities::add);
            }
          }
        }
      }

      // Construct the mapping
      int currentTarget = usedPriorities.isEmpty()
        ? 0
        : usedPriorities.first() % 2;

      for (int currentPriority : usedPriorities) {
        if (currentTarget % 2 != currentPriority % 2) {
          currentTarget += 1;
        }

        reductionMapping.put(currentPriority, currentTarget);
        usedAcceptanceSets = Math.max(usedAcceptanceSets, currentTarget + 1);
      }

      automaton.updateEdges(scc, (state, edge) -> scc.contains(edge.successor())
        && !edge.colours().isEmpty()
        ? edge.withAcceptance(
          reductionMapping.getOrDefault(edge.colours().first().orElseThrow(), -1))
        : edge.withoutAcceptance());
      automaton.trim();
    }

    automaton.acceptance(acceptance.withAcceptanceSets(usedAcceptanceSets));
    return automaton;
  }
}
