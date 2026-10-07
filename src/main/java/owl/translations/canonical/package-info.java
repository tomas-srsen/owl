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
 * Contains the portfolio constructions that search for the smallest automaton for a given formula.
 *
 * <p>A portfolio runs several translations concurrently and returns the automaton with the fewest
 * states as soon as every remaining candidate is known to be larger. {@link
 * owl.translations.canonical.DeterministicConstructionsPortfolio} collects the deterministic
 * constructions and {@link owl.translations.canonical.NonDeterministicConstructionsPortfolio} the
 * nondeterministic ones; the individual constructions are exposed by {@link
 * owl.translations.canonical.DeterministicConstructions} and {@link
 * owl.translations.canonical.NonDeterministicConstructions}.
 */
@EverythingIsNonnullByDefault
package owl.translations.canonical;

import owl.util.annotation.EverythingIsNonnullByDefault;
