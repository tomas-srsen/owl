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
 * Contains the canonical automata constructions for the fragments of linear temporal logic and the
 * portfolios that pick among them.
 *
 * <p>A portfolio examines the syntactic fragment of the formula and hands it to the first matching
 * construction, returning an empty optional when none applies. {@link
 * owl.translations.canonical.DeterministicConstructionsPortfolio} selects among the deterministic
 * constructions and {@link owl.translations.canonical.NonDeterministicConstructionsPortfolio} among
 * the non-deterministic ones; the individual constructions are exposed by {@link
 * owl.translations.canonical.DeterministicConstructions} and {@link
 * owl.translations.canonical.NonDeterministicConstructions}, and {@link
 * owl.translations.canonical.GenericConstructions} modifies a built automaton independently of the
 * fragment.
 */
@EverythingIsNonnullByDefault
package owl.translations.canonical;

import owl.util.annotation.EverythingIsNonnullByDefault;
