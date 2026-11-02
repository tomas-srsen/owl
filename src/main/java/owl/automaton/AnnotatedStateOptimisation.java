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

package owl.automaton;

import java.util.Set;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.algorithm.SccDecomposition;

/**
 * Optimizes an automaton whose states implement {@link AnnotatedState} by replacing the initial
 * state with one that annotates the same underlying state and from which fewer states are
 * reachable.
 *
 * <p>The class is not instantiable.
 */
public final class AnnotatedStateOptimisation {

  private AnnotatedStateOptimisation() {}

  /**
   * Selects, among the states that annotate the same underlying state as the current initial one,
   * a new initial state from which the reachable part of the automaton is smallest.
   *
   * <p>Only states in non-transient strongly connected components are considered as candidates.
   * If no candidate shrinks the automaton, the initial state is left unchanged.
   *
   * @param automaton the automaton
   * @param <S> the type of the states
   * @param <A> the type of the acceptance
   * @return a copy of the automaton with the new initial state set. For performance reasons a
   *     copy is made, but this might change.
   * @throws IllegalStateException
   *     if the automaton has several initial states
   */
  public static <S extends AnnotatedState<?>, A extends EmersonLeiAcceptance>
    MutableAutomaton<S, A> optimizeInitialState(Automaton<S, A> automaton) {

    var mutableAutomatonCopy = HashMapAutomaton.copyOf(automaton);

    if (mutableAutomatonCopy.initialStates().isEmpty()) {
      return mutableAutomatonCopy;
    }

    var originalInitialState = mutableAutomatonCopy.initialState().state();

    S candidateInitialState = null;
    int size = mutableAutomatonCopy.states().size();

    for (Set<S> scc : SccDecomposition.of(mutableAutomatonCopy).sccsWithoutTransient()) {
      for (S state : scc) {
        if (!originalInitialState.equals(state.state())) {
          continue;
        }

        int newSize = Views
          .replaceInitialStates(mutableAutomatonCopy, Set.of(state))
          .states()
          .size();

        if (newSize < size) {
          candidateInitialState = state;
          size = newSize;
        }
      }
    }

    if (candidateInitialState != null) {
      mutableAutomatonCopy.initialStates(Set.of(candidateInitialState));
      mutableAutomatonCopy.trim();
    }

    return mutableAutomatonCopy;
  }
}
