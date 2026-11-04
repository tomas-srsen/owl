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
 * Contains the translation from non-deterministic Büchi automata to limit-deterministic Büchi
 * automata.
 *
 * <p>An input with trivial acceptance is already handled by the subset construction of {@link
 * owl.automaton.determinization.Determinization}. A Büchi automaton that splits into a
 * non-deterministic initial and a semi-deterministic accepting component is only split by {@link
 * owl.automaton.AutomatonUtil#ldbaSplit}, which does not enlarge the state space. Every other
 * input is determinized by the breakpoint construction of the nested automaton of {@link
 * owl.translations.nba2ldba.NBA2LDBA}, which yields a Büchi automaton that is read as a
 * limit-deterministic one.
 */
@EverythingIsNonnullByDefault
package owl.translations.nba2ldba;

import owl.util.annotation.EverythingIsNonnullByDefault;
