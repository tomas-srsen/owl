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
 * Contains optimizations that reduce the number of colors an acceptance condition uses without
 * changing the accepted language.
 *
 * <p>{@link owl.automaton.acceptance.optimization.ParityAcceptanceOptimizations} compacts the
 * priorities of a parity condition, {@link
 * owl.automaton.acceptance.optimization.GeneralizedRabinAcceptanceOptimizations} removes redundant
 * pairs and colors from (generalized) Rabin conditions, and {@link
 * owl.automaton.acceptance.optimization.AcceptanceOptimizations} provides the shared machinery and
 * the default schedules, including the removal of states that cannot lie on an accepting path.
 */
@EverythingIsNonnullByDefault
package owl.automaton.acceptance.optimization;

import owl.util.annotation.EverythingIsNonnullByDefault;
