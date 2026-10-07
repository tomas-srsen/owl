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
 * Contains the transformation of Emerson-Lei acceptance conditions into weaker conditions such as
 * parity conditions.
 *
 * <p>The transformation is based on the Zielonka tree of the condition. {@link
 * owl.automaton.acceptance.transformer.ZielonkaTreeTransformations} computes the transformation and
 * the alternating cycle decomposition of the condition, while {@link
 * owl.automaton.acceptance.transformer.ZielonkaDag} builds the tree as a directed acyclic graph so
 * that identical subtrees are shared.
 */
@EverythingIsNonnullByDefault
package owl.automaton.acceptance.transformer;

import owl.util.annotation.EverythingIsNonnullByDefault;
