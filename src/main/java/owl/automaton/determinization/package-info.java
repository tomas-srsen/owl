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
 * Contains the determinization of omega-automata with a trivial or a co-Büchi acceptance
 * condition.
 *
 * <p>{@link owl.automaton.determinization.Determinization} turns a non-deterministic automaton into
 * a deterministic one whose states track the runs of the input that are still alive: the subset
 * construction handles an automaton that accepts every run, the breakpoint construction a co-Büchi
 * automaton. The constructions are used by the containment checks of {@link
 * owl.automaton.algorithm.LanguageContainment} and by the translation in {@link
 * owl.translations.nba2ldba}.
 */
@EverythingIsNonnullByDefault
package owl.automaton.determinization;

import owl.util.annotation.EverythingIsNonnullByDefault;
