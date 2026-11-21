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
 * Contains the representation of two-player games and their transformation into other games and
 * into circuits.
 *
 * <p>A {@link owl.game.Game} is an {@link owl.automaton.Automaton} with an Emerson-Lei acceptance
 * condition together with an assignment of each state to one of the two players. Games can be
 * written out in the pgsolver format, exported as an and-inverter graph through {@link
 * owl.game.output}, and solved by one of the solvers in {@link owl.game.algorithms}. {@link
 * owl.game.GameViews} provides the transformations that turn a game into another game.
 */
@EverythingIsNonnullByDefault
package owl.game;

import owl.util.annotation.EverythingIsNonnullByDefault;
