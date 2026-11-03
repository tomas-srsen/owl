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
 * Contains algorithms that operate on an explicit automaton.
 *
 * <p>This covers the decision of language emptiness, membership, and inclusion, and the
 * decomposition of an automaton into its strongly connected components. Language inclusion between
 * a non-deterministic automaton and a deterministic one is decided by complementing the second
 * automaton, intersecting, and testing the result for emptiness; the emptiness check of {@link
 * owl.automaton.algorithm.LanguageEmptiness} looks for an accepting lasso or an accepting strongly
 * connected component, whichever the acceptance condition admits.
 */
@EverythingIsNonnullByDefault
package owl.automaton.algorithm;

import owl.util.annotation.EverythingIsNonnullByDefault;
