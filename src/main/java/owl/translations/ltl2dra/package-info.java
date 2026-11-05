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
 * Contains translations from linear temporal logic to deterministic Rabin automata.
 *
 * <p>{@link owl.translations.ltl2dra.SymmetricDRAConstruction} determinizes the symmetric
 * limit-deterministic translation of {@link owl.translations.ltl2ldba} by a ranking, following the
 * translation of {@value owl.Bibliography#DISSERTATION_19_CITEKEY} ({@link
 * owl.Bibliography#DISSERTATION_19}) that was sketched in {@value
 * owl.Bibliography#LICS_18_CITEKEY} ({@link owl.Bibliography#LICS_18}). {@link
 * owl.translations.ltl2dra.NormalformDRAConstruction} and its symbolic variant instead rewrite the
 * formula into a normal form first, as described in {@value owl.Bibliography#LICS_20_CITEKEY}
 * ({@link owl.Bibliography#LICS_20}).
 */
@EverythingIsNonnullByDefault
package owl.translations.ltl2dra;

import owl.util.annotation.EverythingIsNonnullByDefault;
