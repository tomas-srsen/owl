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

package owl.automaton.determinization;

import com.google.auto.value.AutoValue;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.Automaton;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.CoBuchiAcceptance;
import owl.automaton.edge.Edge;

/**
 * Determinizes omega-automata whose acceptance condition is trivial or a co-Büchi condition.
 *
 * <p>The subset construction handles an automaton that accepts every run, while the breakpoint
 * construction of {@link Determinization.BreakpointState} handles a co-Büchi automaton. Both return
 * an automaton that is built on the fly and memoizes its edges.
 */
public class Determinization {

  private Determinization() {}

  /**
   * Applies the subset construction to an automaton with trivial acceptance.
   *
   * <p>A state of the result is the set of states of the input a run may be in; a set without
   * successors gets no outgoing edge.
   *
   * @param automaton
   *     the automaton to determinize
   * @return a deterministic automaton over the subsets of the states of the input, accepting the
   *     same language
   */
  public static <S> Automaton<Set<S>, AllAcceptance>
    determinizeAllAcceptance(Automaton<S, ? extends AllAcceptance> automaton) {

    return new AbstractMemoizingAutomaton.EdgeImplementation<>(
      automaton.atomicPropositions(),
      automaton.factory(),
      Set.of(automaton.initialStates()),
      AllAcceptance.INSTANCE) {

      @Override
      public Edge<Set<S>> edgeImpl(Set<S> state, BitSet valuation) {
        Set<S> successors = state.stream()
          .flatMap(x -> automaton.successors(x, valuation).stream())
          .collect(Collectors.toUnmodifiableSet());
        return successors.isEmpty() ? null : Edge.of(successors);
      }
    };
  }

  /**
   * Applies the breakpoint construction to a co-Büchi automaton.
   *
   * <p>A state of the result tracks the states a run of the input may be in, together with those of
   * them that are reachable from the last marking along a run that has not crossed an accepting
   * edge. An edge of the construction carries the co-Büchi colour exactly when no tracked state
   * survives such a run.
   *
   * @param ncw
   *     the co-Büchi automaton to determinize
   * @return a deterministic co-Büchi automaton accepting the same language
   */
  public static <S> Automaton<BreakpointState<S>, CoBuchiAcceptance>
    determinizeCoBuchiAcceptance(Automaton<S, ? extends CoBuchiAcceptance> ncw) {

    return new AbstractMemoizingAutomaton.EdgeImplementation<>(
      ncw.atomicPropositions(),
      ncw.factory(),
      Set.of(BreakpointState.of(ncw.initialStates(), ncw.initialStates())),
      CoBuchiAcceptance.INSTANCE) {

      @Override
      public Edge<BreakpointState<S>> edgeImpl(
        BreakpointState<S> breakpointState, BitSet valuation) {

        Set<S> successors = new HashSet<>();
        Set<S> rejectingSuccessors = new HashSet<>();

        for (S state : breakpointState.states()) {
          for (Edge<S> edge : ncw.edges(state, valuation)) {
            successors.add(edge.successor());
          }
        }

        for (S rejectingState : breakpointState.rejecting()) {
          for (Edge<S> edge : ncw.edges(rejectingState, valuation)) {
            if (!edge.colours().contains(0)) {
              rejectingSuccessors.add(edge.successor());
            }
          }
        }

        if (successors.isEmpty()) {
          return null;
        }

        if (rejectingSuccessors.isEmpty()) {
          return Edge.of(BreakpointState.of(successors, successors), 0);
        }

        return Edge.of(BreakpointState.of(successors, rejectingSuccessors));
      }
    };
  }

  /**
   * A state of the breakpoint construction, tracking the states a run of the input automaton may be
   * in and the subset of them reachable without crossing an accepting edge since the last marking.
   */
  @AutoValue
  public abstract static class BreakpointState<S> {
    /**
     * Returns the states of the input automaton a run may currently be in.
     */
    public abstract Set<S> states();

    /**
     * Returns the tracked states reachable from the last marking along a run that never crossed an
     * accepting edge.
     */
    public abstract Set<S> rejecting();

    /**
     * Creates the breakpoint state tracking the given states and the given rejecting subset.
     *
     * @param states
     *     the states a run may currently be in
     * @param rejecting
     *     the subset reachable without an accepting edge since the last marking
     * @return a breakpoint state holding defensive copies of the given sets
     */
    public static <S> BreakpointState<S> of(Set<S> states, Set<S> rejecting) {
      return new AutoValue_Determinization_BreakpointState<>(
        Set.copyOf(states), Set.copyOf(rejecting));
    }
  }
}
