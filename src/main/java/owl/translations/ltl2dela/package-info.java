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
 * Contains the translation from linear temporal logic to deterministic Emerson-Lei automata
 * described in {@value owl.Bibliography#UNDER_SUBMISSION_21_CITEKEY} ({@link
 * owl.Bibliography#UNDER_SUBMISSION_21}).
 *
 * <p>{@link owl.translations.ltl2dela.NormalformDELAConstruction} rewrites the formula locally into
 * the delta-2 normal form and then applies a specialized product construction, so that each
 * temporal subformula can be translated directly into a deterministic Büchi or co-Büchi automaton.
 */
@EverythingIsNonnullByDefault
package owl.translations.ltl2dela;

import owl.util.annotation.EverythingIsNonnullByDefault;
