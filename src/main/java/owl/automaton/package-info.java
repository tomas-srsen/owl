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
 * Contains the infrastructure for omega-automata.
 *
 * <p>An {@link owl.automaton.Automaton} is a transition system over an alphabet of labels together
 * with an acceptance condition on infinite runs; it is immutable and its states need only support
 * equality. {@link owl.automaton.HashMapAutomaton} is the explicit implementation backed by a hash
 * map, {@link owl.automaton.MutableAutomaton} the builder used during a construction, and {@link
 * owl.automaton.AbstractMemoizingAutomaton} the base class for automata that compute their
 * transitions on demand. {@link owl.automaton.Views} collects the transformations that turn an
 * automaton into another one - by renaming states, restricting labels, or changing the acceptance
 * condition - and {@link owl.automaton.BooleanOperations} the union, intersection, and complement
 * of two automata.
 */
@EverythingIsNonnullByDefault
package owl.automaton;

import owl.util.annotation.EverythingIsNonnullByDefault;
