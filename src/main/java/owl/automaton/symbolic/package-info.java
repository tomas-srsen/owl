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
 * Contains the representation of automata whose initial states and transition relation are stored
 * symbolically as binary decision diagrams, together with the transformations that turn such an
 * automaton into a deterministic parity automaton.
 *
 * <p>A {@link owl.automaton.symbolic.SymbolicAutomaton} encodes the initial states and the
 * transition relation of an automaton as binary decision diagrams, so that a single diagram may
 * stand for exponentially many explicit states or edges. {@link
 * owl.automaton.symbolic.SymbolicDPASolver} solves the games appearing in a determinization
 * directly on this representation, and {@link
 * owl.automaton.symbolic.SymbolicDRA2DPAConstruction} reads an equivalent parity condition off a
 * symbolic deterministic Rabin automaton whenever its structure admits one. The remaining classes
 * allocate the binary variables for the states, the atomic propositions, and the colors.
 */
@EverythingIsNonnullByDefault
package owl.automaton.symbolic;

import owl.util.annotation.EverythingIsNonnullByDefault;
