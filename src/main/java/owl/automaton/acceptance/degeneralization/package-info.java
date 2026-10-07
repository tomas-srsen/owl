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
 * Contains the degeneralization of an automaton with a generalized acceptance condition into one
 * with a weaker condition.
 *
 * <p>{@link owl.automaton.acceptance.degeneralization.BuchiDegeneralization} turns a generalized
 * Büchi condition into a Büchi condition and {@link
 * owl.automaton.acceptance.degeneralization.RabinDegeneralization} turns a generalized Rabin
 * condition into a Rabin condition. Both work by guessing the order in which the constraints of the
 * condition are satisfied and tracking that order in the state.
 */
@EverythingIsNonnullByDefault
package owl.automaton.acceptance.degeneralization;

import owl.util.annotation.EverythingIsNonnullByDefault;
