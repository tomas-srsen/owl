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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.algorithm.simulations.SimulationStates.MultipebbleSimulationState;
import owl.automaton.edge.Edge;
import owl.collections.BitSet2;
import owl.collections.Pair;

/**
 * Simulation type for backward direct multipebble simulation games, in which both players move
 * their pebbles backwards along the transition relation.
 *
 * <p>Duplicator loses as soon as the pebble of Spoiler reaches an initial state of the left
 * automaton while none of the pebbles of Duplicator sits on an initial state of the right one,
 * which anchors a backwards play at the beginnings of the runs reaching the two initial states.
 * The predecessors of both players are taken in the left automaton, and the resulting game is a
 * max-even parity condition over two colors.
 */
public class BackwardDirectSimulation<S>
  implements SimulationType<S, MultipebbleSimulationState<S>> {

  final Automaton<S, ? extends BuchiAcceptance> leftAutomaton;
  final Automaton<S, ? extends BuchiAcceptance> rightAutomaton;
  final S leftState;
  final S rightState;
  final MultipebbleSimulationState<S> initialState;
  final MultipebbleSimulationState<S> sinkState;
  final int pebbleCount;
  final Set<Pair<S, S>> knownPairs;

  /**
   * Creates the backward direct simulation game for a pair of automata and a pair of states.
   *
   * @param leftAutomaton
   *     the automaton the predecessors of both players are taken in
   * @param rightAutomaton
   *     the automaton the initial states qualifying Duplicator are read from
   * @param left
   *     the initial state of Spoiler
   * @param right
   *     the initial state of Duplicator
   * @param pebbleCount
   *     the maximal number of pebbles Duplicator may control
   * @param known
   *     the pairs of states already known to be similar, which are made winning without being
   *     played
   */
  public BackwardDirectSimulation(
    Automaton<S, ? extends BuchiAcceptance> leftAutomaton,
    Automaton<S, ? extends BuchiAcceptance> rightAutomaton,
    S left,
    S right,
    int pebbleCount,
    Set<Pair<S, S>> known
  ) {
    this.leftAutomaton = leftAutomaton;
    this.rightAutomaton = rightAutomaton;
    this.leftState = left;
    this.rightState = right;
    this.pebbleCount = pebbleCount;
    this.knownPairs = known;

    this.initialState = MultipebbleSimulationState.of(
      Pebble.of(left, false),
      MultiPebble.of(right, false, pebbleCount)
    );

    this.sinkState = MultipebbleSimulationState.of(
      Pebble.of(left, true),
      MultiPebble.of(List.of(), pebbleCount)
    );
  }

  @Override
  public Set<Edge<MultipebbleSimulationState<S>>> edges(MultipebbleSimulationState<S> state) {

    if (state.equals(sinkState)) {
      return Set.of(Edge.of(sinkState, 1));
    }

    Set<Edge<MultipebbleSimulationState<S>>> out = new HashSet<>();

    if (state.owner().isOdd()) {
      if (state.even().isSingleton()
        && knownPairs.contains(Pair.of(state.odd().state(), state.even().onlyState()))) {

        return Set.of(Edge.of(state, 0));
      }

      // check if Duplicator has a pebble on an initial state
      boolean containsInitial = state.even().pebbles()
        .stream().anyMatch(p -> rightAutomaton.initialStates().contains(p.state()));

      if ((!containsInitial && leftAutomaton.initialStates().contains(state.odd().state()))
        || (!state.even().flag() && state.odd().flag())) {
        // Spoiler reached an initial state while Duplicator did not, go to sink
        return Set.of(Edge.of(sinkState, 1));
      }

      // we obtain the entrySet to be able to exit prematurely if no predecessors are available
      var predecessors = leftAutomaton.predecessors(state.odd().state());
      if (predecessors.isEmpty()) {
        return Set.of(Edge.of(state, 0));
      }

      predecessors.forEach(pred -> leftAutomaton.edgeMap(pred).forEach((e, vS) -> {
        if (e.successor().equals(state.odd().state())) {
          vS.iterator(leftAutomaton.atomicPropositions().size()).forEachRemaining(
            val -> state.odd().predecessors(leftAutomaton, val)
              .forEach(p -> {
                var target = MultipebbleSimulationState.of(
                  p, state.even().setFlag(false), val
                );
                out.add(Edge.of(target, 0));
              }));
        }
      }));
    } else {
      var possibilities = state.even()
        .predecessors(leftAutomaton, BitSet2.fromInt(state.valuation()));
      if (possibilities.isEmpty()) {
        return Set.of(Edge.of(sinkState, 1));
      }

      possibilities.forEach(p -> {
        if (!state.odd().flag() || p.flag()) {
          var target = MultipebbleSimulationState.of(
            state.odd(), p
          );
          out.add(Edge.of(target, 0));
        } else {
          out.add(Edge.of(sinkState, 1));
        }
      });
    }

    return out;
  }

  @Override
  public ParityAcceptance acceptance() {
    return new ParityAcceptance(2, ParityAcceptance.Parity.MAX_EVEN);
  }

  @Override
  public Set<MultipebbleSimulationState<S>> initialStates() {
    return Set.of(initialState);
  }
}
