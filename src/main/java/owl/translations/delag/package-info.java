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
 * Contains the translation from linear temporal logic to deterministic omega-automata that derives
 * the acceptance condition from the alternating cycle decomposition, originally implemented here
 * and presented in {@value owl.Bibliography#GANDALF_17_CITEKEY} ({@link
 * owl.Bibliography#GANDALF_17}).
 *
 * <p>The construction runs a delay-automaton over the formula, keeps a history of the recently
 * visited states in {@link owl.translations.delag.History}, and reads the Emerson-Lei acceptance
 * condition off the alternating cycles of the resulting graph. Subformulas outside the supported
 * fragment are handed to the fallback translation passed to {@link
 * owl.translations.delag.DelagBuilder}.
 */
@EverythingIsNonnullByDefault
package owl.translations.delag;

import owl.util.annotation.EverythingIsNonnullByDefault;
