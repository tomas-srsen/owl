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
 * Contains the determinization of omega-automata by breakpoint constructions.
 *
 * <p>{@link owl.automaton.determinization.Determinization} turns a nondeterministic automaton into
 * a deterministic one whose states track the runs that are still alive. The subset construction
 * handles an automaton that accepts every run, while the breakpoint construction of {@link
 * owl.automaton.determinization.Determinization.BreakpointState} handles a co-Büchi automaton. The
 * construction is used on its own and as the first step of the determinization pipeline in {@link
 * owl.translations.nbadet}.
 */
@EverythingIsNonnullByDefault
package owl.automaton.determinization;

import owl.util.annotation.EverythingIsNonnullByDefault;
