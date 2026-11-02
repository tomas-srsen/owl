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

import static com.google.common.base.Preconditions.checkArgument;

import com.google.auto.value.AutoValue;
import com.google.common.collect.Sets;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiConsumer;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.algorithm.LanguageEmptiness;
import owl.automaton.algorithm.SccDecomposition;
import owl.automaton.edge.Edge;
import owl.bdd.BddSet;
import owl.collections.ImmutableBitSet;

/**
 * Static utilities that inspect the structure of an automaton: the states which are incomplete or
 * non-deterministic, the acceptance sets occurring on transitions, the split into the initial and
 * the accepting component of a limit-deterministic automaton, and a budgeted test of the state-set
 * size.
 *
 * <p>All methods explore the automaton completely and treat it as immutable.
 */
public final class AutomatonUtil {

  private AutomatonUtil() {}

  /**
   * Applies the given action to every edge whose source and destination lie in the same
   * non-transient strongly connected component.
   *
   * @param automaton
   *     the automaton to traverse
   * @param action
   *     the action to apply to each source state and edge of a non-transient component
   */
  public static <S> void forEachNonTransientEdge(Automaton<S, ?> automaton,
    BiConsumer<S, Edge<S>> action) {
    List<Set<S>> sccs = SccDecomposition.of(automaton).sccsWithoutTransient();

    for (Set<S> scc : sccs) {
      for (S state : scc) {
        automaton.edges(state).forEach(edge -> {
          if (scc.contains(edge.successor())) {
            action.accept(state, edge);
          }
        });
      }
    }
  }

  /**
   * Determines all states which are incomplete, i.e. there are valuations for which the
   * state has no successor.
   *
   * @param automaton
   *     The automaton.
   *
   * @return The set of incomplete states, each mapped to the valuations for which it has no
   *     successor.
   */
  public static <S> Map<S, BddSet> getIncompleteStates(Automaton<S, ?> automaton) {
    Map<S, BddSet> incompleteStates = new HashMap<>();

    for (S state : automaton.states()) {
      BddSet union = automaton.factory().of(false);

      for (BddSet valuationSet : automaton.edgeMap(state).values()) {
        union = union.union(valuationSet);
      }

      if (!union.isUniverse()) {
        incompleteStates.put(state, union.complement());
      }
    }

    return incompleteStates;
  }

  /**
   * Computes the states that have more than one outgoing edge under some valuation, exploring the
   * whole automaton.
   *
   * @param automaton
   *     the automaton to inspect
   * @param <S>
   *     the type of the states
   * @return the set of states whose transition relation is non-deterministic
   */
  public static <S> Set<S> getNondeterministicStates(Automaton<S, ?> automaton) {
    Set<S> nondeterministicStates = new HashSet<>();

    for (S state : automaton.states()) {
      if (automaton.edgeTree(state).values().stream().anyMatch(x -> x.size() > 1)) {
        nondeterministicStates.add(state);
      }
    }

    return nondeterministicStates;
  }

  /**
   * Collects the acceptance sets occurring on the outgoing transitions of the given states,
   * regardless of the destination of the transition.
   *
   * @param automaton the automaton
   * @param states the state set
   * @param <S> the type of the states
   * @return a set containing all acceptance indices
   */
  public static <S> ImmutableBitSet getAcceptanceSets(Automaton<S, ?> automaton, Set<S> states) {
    ImmutableBitSet colours = ImmutableBitSet.of();

    for (S state : states) {
      for (Edge<S> edge : automaton.edges(state)) {
        colours = colours.union(edge.colours());
      }
    }

    return colours;
  }

  /**
   * Collects the acceptance sets occurring on the transitions of the automaton.
   *
   * @param automaton the automaton
   * @return a set containing all acceptance indices
   */
  public static <S> ImmutableBitSet getAcceptanceSets(Automaton<S, ?> automaton) {
    return getAcceptanceSets(automaton, automaton.states());
  }

  /**
   * Splits a generalized Büchi automaton into an initial and an accepting component, provided it is
   * limit-deterministic.
   *
   * <p>The accepting component collects the states of the strongly connected components with an
   * accepting cycle, the initial component the states that cannot reach one. The split is only
   * reported when the accepting component is {@link Automaton.Property#SEMI_DETERMINISTIC}, which
   * is what makes the automaton limit-deterministic.
   * @param automaton
   *     the automaton to split
   * @param <S>
   *     the type of the states
   * @param <B>
   *     the type of the acceptance condition
   * @return a witness of the split, or an empty {@link Optional} for an automaton whose accepting
   *     component is not semi-deterministic
   */
  public static <S, B extends GeneralizedBuchiAcceptance>
    Optional<LimitDeterministicGeneralizedBuchiAutomaton<S, ? extends B>>
    ldbaSplit(Automaton<S, ? extends B> automaton) {
    Set<S> acceptingSccs = new HashSet<>();

    for (Set<S> scc : SccDecomposition.of(automaton).sccs()) {
      var sccAutomaton = Views.filtered(automaton,
        Views.Filter.of(Set.of(scc.iterator().next()), scc::contains));

      if (!LanguageEmptiness.isEmpty(sccAutomaton)) {
        acceptingSccs.addAll(scc);
      }
    }

    var acceptingComponentAutomaton = Views.replaceInitialStates(automaton, acceptingSccs);
    if (!acceptingComponentAutomaton.is(Automaton.Property.SEMI_DETERMINISTIC)) {
      return Optional.empty();
    }

    var initialComponent
      = Sets.difference(automaton.states(), acceptingComponentAutomaton.states());
    return Optional.of(LimitDeterministicGeneralizedBuchiAutomaton.of(automaton, initialComponent));
  }

  /**
   * The result of splitting a generalized Büchi automaton into an initial and an accepting
   * component, i.e., a witness that the automaton is limit-deterministic.
   *
   * <p>The initial component consists of the states that cannot reach an accepting cycle, and every
   * accepting run visits it only finitely often. Instances are created by {@link
   * AutomatonUtil#ldbaSplit(Automaton)}, which only returns one if the accepting component is
   * semi-deterministic, and are compared by value.
   */
  @AutoValue
  public abstract static class
    LimitDeterministicGeneralizedBuchiAutomaton<S, B extends GeneralizedBuchiAcceptance> {
    /**
     * Returns the automaton of the split, i.e., the original automaton with the generalized Büchi
     * acceptance condition.
     *
     * @return the automaton consisting of both components
     */
    public abstract Automaton<S, B> automaton();

    /**
     * Returns the states belonging to the initial component of the split.
     *
     * @return the set of states of the initial component
     */
    public abstract Set<S> initialComponent();

    /**
     * Creates the witness of a split of the given automaton into two components.
     *
     * @param automaton
     *     the generalized Büchi automaton that was split
     * @param initialComponent
     *     the states belonging to the initial component
     * @param <S>
     *     the type of the states
     * @param <B>
     *     the type of the acceptance condition
     * @return a new instance holding the given automaton and initial component
     */
    public static <S, B extends GeneralizedBuchiAcceptance>
      LimitDeterministicGeneralizedBuchiAutomaton<S, B>
      of(Automaton<S, B> automaton, Set<S> initialComponent) {
      return new AutoValue_AutomatonUtil_LimitDeterministicGeneralizedBuchiAutomaton<>(
        automaton, Set.copyOf(initialComponent));
    }
  }

  /**
   * Tests whether at most the given number of distinct states are reachable from the initial
   * states, giving up as soon as the budget is exceeded.
   *
   * <p>Automata extending {@link AbstractMemoizingAutomaton} are handled by the more efficient
   * overload.
   *
   * @param automaton
   *     the automaton to explore
   * @param numberOfStates
   *     the maximal number of states that may be visited
   * @param <S>
   *     the type of the states
   * @return true if the automaton has at most {@code numberOfStates} reachable states
   * @throws IllegalArgumentException
   *     if the budget is negative
   */
  public static <S> boolean isLessOrEqual(Automaton<S, ?> automaton, int numberOfStates) {
    if (automaton instanceof AbstractMemoizingAutomaton) {
      return isLessOrEqual((AbstractMemoizingAutomaton<?, ?>) automaton, numberOfStates);
    }

    Deque<S> workList = new ArrayDeque<>(automaton.initialStates());
    Set<S> visitedStates = new HashSet<>(automaton.initialStates());

    checkArgument(numberOfStates >= 0);

    while (!workList.isEmpty()) {
      // We looked at too many states and exceeded our budget.
      if (visitedStates.size() > numberOfStates) {
        return false;
      }

      S state = workList.remove();

      for (S successor : automaton.successors(state)) {
        if (visitedStates.add(successor)) {
          workList.add(successor);
        }
      }
    }

    return true;
  }

  /**
   * Tests whether at most the given number of distinct states are reachable from the initial states
   * of a memoizing automaton.
   *
   * <p>The work list is ordered so that states whose transition tree is already memoized are
   * explored first, which avoids exploring more of the automaton than necessary.
   *
   * @param automaton
   *     the automaton to explore
   * @param numberOfStates
   *     the maximal number of states that may be visited
   * @param <S>
   *     the type of the states
   * @return true if the automaton has at most {@code numberOfStates} reachable states
   * @throws IllegalArgumentException
   *     if the budget is negative
   */
  public static <S> boolean isLessOrEqual(
    AbstractMemoizingAutomaton<S, ?> automaton, int numberOfStates) {

    checkArgument(numberOfStates >= 0);

    Queue<S> workList = new PriorityQueue<>(
      numberOfStates + 1, Comparator.comparing(automaton::edgeTreePrecomputed).reversed());
    Set<S> visitedStates = new HashSet<>(numberOfStates + 1);

    workList.addAll(automaton.initialStates);
    visitedStates.addAll(automaton.initialStates);

    while (!workList.isEmpty()) {
      // We looked at too many states and exceeded our budget.
      if (visitedStates.size() > numberOfStates) {
        return false;
      }

      S state = workList.remove();

      for (S successor : automaton.successors(state)) {
        if (visitedStates.add(successor)) {
          workList.add(successor);
        }
      }
    }

    return true;
  }


}
