/*
 * Copyright (C) 2020, 2022  (Anton Pirogov, Salomon Sickert)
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
import java.util.List;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.algorithm.simulations.SimulationType.SimulationState;
import owl.automaton.edge.Edge;
import owl.automaton.hoa.HoaWriter;
import owl.bdd.MtBdd;
import owl.game.Game;

/**
 * A two-player parity game built from a description of a simulation game.
 *
 * <p>The description, an implementation of {@link SimulationType}, fixes the states, the edges,
 * and the parity condition; this class exposes them as an automaton that is playable as a {@link
 * Game} by consulting the description on demand.
 *
 * @param <S>
 *     the type of state in the underlying automata
 * @param <T>
 *     the type of simulation state that is used
 */
public class SimulationGame<S, T extends SimulationState>
    extends AbstractMemoizingAutomaton.EdgeTreeImplementation<T, ParityAcceptance>
    implements Game<T, ParityAcceptance> {

  final SimulationType<S, T> simulationType;

  /**
   * Creates the game described by the given simulation type.
   *
   * <p>The game works over a single atomic proposition whose valuation encodes the move, and it
   * takes its states, its edges, and its parities from the simulation type. {@link
   * #variables(owl.game.Game.Owner)} and {@link #choice(Object, owl.game.Game.Owner)} are
   * unsupported on the result.
   *
   * @param type
   *     the description of the states and the transitions of the game
   */
  public SimulationGame(SimulationType<S, T> type) {
    super(List.of("a"), type.initialStates(), type.acceptance());
    simulationType = type;
  }

  @Override
  public MtBdd<Edge<T>> edgeTreeImpl(T state) {
    return MtBdd.copyOf(simulationType.edges(state));
  }

  @Override
  public Owner owner(T state) {
    return state.owner();
  }

  @Override
  public List<String> variables(Owner owner) {
    throw new UnsupportedOperationException();
  }

  @Override
  public BitSet choice(T state, Owner owner) {
    throw new UnsupportedOperationException();
  }

  /**
   * Prints the game as an automaton in the HOA format.
   *
   * @return the HOA print of this game
   */
  @Override
  public String toString() {
    return HoaWriter.toString(this);
  }
}
