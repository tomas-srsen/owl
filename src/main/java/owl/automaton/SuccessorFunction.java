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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import owl.automaton.edge.Edge;

/**
 * A function mapping a state onto its successors, used by the automaton algorithms instead of a
 * full automaton interface.
 *
 * <p>The static factory {@link #of(java.util.function.Function)} adapts an arbitrary function, and
 * {@code filter} restricts the successors of an automaton to a given set of states, optionally
 * requiring the edges to satisfy a predicate. States outside that set have no successors in the
 * filtered function, so no exception is raised for them.
 */
@FunctionalInterface
public interface SuccessorFunction<S> extends Function<S, Collection<S>> {

  /**
   * Returns the successors of the given state, so that a successor function can be used wherever a
   * function is expected.
   *
   * @param s
   *     the state whose successors are sought
   * @return the successors of the given state
   */
  @Override
  default Collection<S> apply(S s) {
    return successors(s);
  }

  /**
   * Returns the successors of the given state.
   *
   * @param state
   *     the state to take the successors of
   * @return the states reachable from {@code state} by one transition
   * @throws IllegalArgumentException
   *     if the transition function is not defined for {@code state}
   */
  Collection<S> successors(S state);

  /**
   * Returns a successor function yielding the successors of the given automaton that stay inside
   * {@code states}.
   *
   * <p>An edge leaving {@code states} is dropped, and a state outside {@code states} has no
   * successors rather than raising an exception.
   *
   * @param automaton
   *     the automaton to take the successors from
   * @param states
   *     the states to restrict the function to
   * @param <S>
   *     the type of the states of the automaton
   * @return a function mapping every state onto its successors within {@code states}
   */
  static <S> SuccessorFunction<S> filter(Automaton<S, ?> automaton,
    Set<S> states) {
    return filter(automaton, states, e -> true);
  }

  /**
   * Returns a successor function yielding the successors of the given automaton that are reached
   * through an edge satisfying the given predicate and stay inside {@code states}.
   *
   * <p>Edge and successor must both pass their test, and a state outside {@code states} has no
   * successors rather than raising an exception.
   *
   * @param automaton
   *     the automaton to take the successors from
   * @param states
   *     the states to restrict the function to
   * @param edgeFilter
   *     the predicate every edge has to satisfy
   * @param <S>
   *     the type of the states of the automaton
   * @return a function mapping every state onto its filtered successors within {@code states}
   */
  static <S> SuccessorFunction<S> filter(Automaton<S, ?> automaton,
    Set<S> states, Predicate<? super Edge<S>> edgeFilter) {
    return state -> {
      if (!states.contains(state)) {
        return List.of();
      }

      List<S> successors = new ArrayList<>();

      for (Edge<S> edge : automaton.edges(state)) {
        if (edgeFilter.test(edge) && states.contains(edge.successor())) {
          successors.add(edge.successor());
        }
      }

      return successors;
    };
  }

  /**
   * Adapts an arbitrary function into a successor function.
   *
   * @param successorFunction
   *     the function computing the successors of a state
   * @param <S>
   *     the type of the states
   * @return a successor function applying the given function
   */
  static <S> SuccessorFunction<S> of(Function<S, ? extends Collection<S>> successorFunction) {
    return successorFunction::apply;
  }
}
