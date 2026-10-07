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
 * Contains the translation from nondeterministic Büchi automata to limit-deterministic Büchi
 * automata.
 *
 * <p>{@link owl.translations.nba2ldba.NBA2LDBA} first tries to split the automaton into a
 * deterministic and a universal part, which yields a limit-deterministic automaton without
 * enlarging the state space whenever possible. Otherwise the automaton is determinized by the
 * breakpoint construction of {@link owl.automaton.determinization.Determinization}, yielding a co-
 * Büchi automaton that is turned into a limit-deterministic one.
 */
@EverythingIsNonnullByDefault
package owl.translations.nba2ldba;

import owl.util.annotation.EverythingIsNonnullByDefault;
