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
 * Contains the interface that exposes the library to foreign code.
 *
 * <p>The classes here are prepared for the GraalVM native-image tool and hand out handles into the
 * managed heap through {@link owl.cinterface.UnmanagedMemory}, so that C and C++ code may construct
 * formulas, run translations, and traverse the resulting automaton. {@link
 * owl.cinterface.CInterface} holds the exported functions, {@link owl.cinterface.CAutomaton} and
 * {@link owl.cinterface.CLabelledFormula} are the objects passed across the boundary, and {@link
 * owl.cinterface.CIntVector} together with {@link owl.cinterface.CDoubleVector} provide the memory
 * layout expected by the C headers.
 */
@EverythingIsNonnullByDefault
package owl.cinterface;

import owl.util.annotation.EverythingIsNonnullByDefault;
