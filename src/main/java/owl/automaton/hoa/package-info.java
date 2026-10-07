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
 * Contains the reader and the writer for the HOA format, the exchange format for omega-automata and
 * omega-words used by the Hardware Model Checking Competition.
 *
 * <p>{@link owl.automaton.hoa.HoaReader} is built on the bundled jhoafparser library and accepts
 * the automata produced by the tools participating in the format's competition. {@link
 * owl.automaton.hoa.HoaWriter} produces a subset of the format that these tools understand.
 */
@EverythingIsNonnullByDefault
package owl.automaton.hoa;

import owl.util.annotation.EverythingIsNonnullByDefault;
