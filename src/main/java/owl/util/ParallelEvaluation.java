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

package owl.util;

import com.google.common.util.concurrent.Uninterruptibles;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import owl.automaton.Automaton;
import owl.automaton.acceptance.EmersonLeiAcceptance;

/**
 * Evaluates a list of suppliers in parallel and selects the smallest of a list of {@link Automaton}
 * instances.
 *
 * <p>The two concerns belong together in the translation pipelines, which evaluate several
 * candidate constructions in parallel and then keep the smallest resulting automaton.
 */
public final class ParallelEvaluation {

  private ParallelEvaluation() {}

  /**
   * Evaluates all given suppliers, the first one on the calling thread and the others on a cached
   * thread pool, and collects the values of those that produced a result.
   *
   * <p>The results are returned in the order of the given suppliers. An exception thrown by the
   * first supplier propagates unchanged, while an exception thrown by any other supplier makes
   * this method fail.
   *
   * @param suppliers
   *     the computations to evaluate, of which the first one runs on the calling thread
   * @param <T>
   *     the type of the computed values
   * @return the present results of all suppliers
   * @throws RuntimeException
   *     if one of the suppliers evaluated on the thread pool failed
   * @throws IndexOutOfBoundsException
   *     if the given list of suppliers is empty
   */
  public static <T> List<T> evaluate(List<? extends Supplier<Optional<T>>> suppliers) {
    ExecutorService executorService = Executors.newCachedThreadPool();
    List<Future<Optional<? extends T>>> futures = new ArrayList<>();

    // All suppliers, except the first one, are executed by the executor, i.e., on another thread.
    for (int i = 1, s = suppliers.size(); i < s; i++) {
      futures.add(executorService.submit(suppliers.get(i)::get));
    }

    List<T> results = new ArrayList<>();
    suppliers.get(0).get().ifPresent(results::add);

    // Retrieve results.
    for (Future<Optional<? extends T>> future : futures) {
      try {
        Uninterruptibles.getUninterruptibly(future).ifPresent(results::add);
      } catch (ExecutionException e) {
        throw new RuntimeException(e);
      }
    }

    executorService.shutdownNow();
    return results;
  }

  /**
   * Returns the automaton with the fewest states, breaking ties in favour of the one with fewer
   * acceptance sets and, if still tied, in favour of the earlier one in the list.
   *
   * @param automata
   *     the automata to choose from, all with the same type of acceptance condition
   * @param <A>
   *     the type of the acceptance condition
   * @return the smallest of the given automata
   * @throws NoSuchElementException
   *     if the given list is empty
   */
  public static <A extends EmersonLeiAcceptance> Automaton<?, A> takeSmallest(
    List<? extends Automaton<?, A>> automata) {

    if (automata.isEmpty()) {
      throw new NoSuchElementException();
    }

    var smallestAutomaton = automata.get(0);
    int smallestSize = smallestAutomaton.states().size();
    int smallestAcceptanceSets = smallestAutomaton.acceptance().acceptanceSets();

    for (var automaton : automata.subList(1, automata.size())) {
      int automatonSize = automaton.states().size();
      int automatonAcceptanceSize = automaton.acceptance().acceptanceSets();

      if (smallestSize < automatonSize) {
        continue;
      }

      if (smallestSize == automatonSize && smallestAcceptanceSets <= automatonAcceptanceSize) {
        continue;
      }

      // Current automaton is smaller than the so-far found smallest automaton.
      smallestAutomaton = automaton;
      smallestSize = automatonSize;
      smallestAcceptanceSets = automatonAcceptanceSize;
    }

    return smallestAutomaton;
  }

  /**
   * Returns the automaton with the fewest states from a list whose elements may have different
   * state types, breaking ties as described in {@link #takeSmallest}.
   *
   * @param automata
   *     the automata to choose from, all with the same type of acceptance condition
   * @param <A>
   *     the type of the acceptance condition
   * @return the smallest of the given automata
   * @throws NoSuchElementException
   *     if the given list is empty
   */
  @SuppressWarnings({"unchecked", "raw"})
  public static <A extends EmersonLeiAcceptance> Automaton<?, ? extends A>
    takeSmallestWildcardStateType(
    List<? extends Automaton<?, ? extends A>> automata) {
    return takeSmallest((List) automata);
  }
}
