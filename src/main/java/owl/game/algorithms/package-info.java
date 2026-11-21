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
 * Contains algorithms for solving parity games.
 *
 * <p>{@link owl.game.algorithms.ParityGameSolver} is the interface every solver implements and
 * yields the winning regions of a game. {@link owl.game.algorithms.ZielonkaGameSolver} implements
 * the recursive divide-and-conquer algorithm of Zielonka and {@link
 * owl.game.algorithms.OinkGameSolver} delegates to the external oink solver. The solvers are used
 * by the Büchi simulations of {@link owl.automaton.algorithm.simulations}, which solve one parity
 * game per pair of states.
 */
@EverythingIsNonnullByDefault
package owl.game.algorithms;

import owl.util.annotation.EverythingIsNonnullByDefault;
