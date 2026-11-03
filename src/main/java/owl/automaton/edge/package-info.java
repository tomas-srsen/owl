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
 * Contains the representation of a single transition of an automaton.
 *
 * <p>An {@link owl.automaton.edge.Edge} combines a successor state with the acceptance marks of the
 * transition, a set of color indices consulted by the {@link
 * owl.automaton.acceptance.EmersonLeiAcceptance} of the automaton. The valuation of a transition is
 * not part of the edge; it is supplied separately by the automaton, which groups edges into an
 * {@link owl.bdd.MtBdd} over the valuations of its atomic propositions. {@link
 * owl.automaton.edge.Edges} provides the corresponding helper operations.
 */
@EverythingIsNonnullByDefault
package owl.automaton.edge;

import owl.util.annotation.EverythingIsNonnullByDefault;
