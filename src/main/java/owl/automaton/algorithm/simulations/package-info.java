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

/**
 * Contains simulation relations for omega-automata.
 *
 * <p>The relations differ in the direction the game is played in and in how much of the acceptance
 * condition it takes into account: forward and backward direct simulation, forward delayed and
 * forward direct lookahead simulation, and fair simulation, all for Büchi automata. Most of them
 * are computed as a game over pairs of states, described by implementations of {@link
 * owl.automaton.algorithm.simulations.SimulationType} and turned into a parity game by {@link
 * owl.automaton.algorithm.simulations.SimulationGame}; the direct simulation can instead be
 * obtained from a plain coloring of the states by {@link
 * owl.automaton.algorithm.simulations.ColorRefinement}. Every relation implies language inclusion.
 * {@link owl.automaton.algorithm.simulations.BuchiSimulation} drives the computation and reduces
 * an automaton by the equivalence a relation induces.
 */
@EverythingIsNonnullByDefault
package owl.automaton.algorithm.simulations;

import owl.util.annotation.EverythingIsNonnullByDefault;