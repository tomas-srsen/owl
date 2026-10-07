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
 * Contains the encoding of parity games and automata as and-inverter graphs (AIGs) and their export
 * in the AIGER format.
 *
 * <p>{@link owl.game.output.Aig} is the in-memory representation of such a circuit, {@link
 * owl.game.output.AigFactory} builds one from a game, and {@link owl.game.output.AigerPrinter}
 * writes it out. The resulting files can be handed to external tools, in particular to hardware
 * model checkers, for solving the game.
 */
@EverythingIsNonnullByDefault
package owl.game.output;

import owl.util.annotation.EverythingIsNonnullByDefault;
