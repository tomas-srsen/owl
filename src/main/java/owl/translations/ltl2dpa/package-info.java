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
 * Contains the translations from linear temporal logic to deterministic parity automata.
 *
 * <p>The symmetric and asymmetric ranking-state constructions, {@link
 * owl.translations.ltl2dpa.SymmetricDPAConstruction} and {@link
 * owl.translations.ltl2dpa.AsymmetricDPAConstruction}, determinize the symmetric and asymmetric
 * limit-deterministic Büchi automata of {@link owl.translations.ltl2ldba} via a ranking, as
 * described in {@value owl.Bibliography#TACAS_17_1_CITEKEY} ({@link owl.Bibliography#TACAS_17_1}).
 * {@link owl.translations.ltl2dpa.NormalformDPAConstruction} instead rewrites the formula into a
 * normal form first, and a symbolic variant keeps the states under a binary-decision-diagram
 * encoding.
 */
@EverythingIsNonnullByDefault
package owl.translations.ltl2dpa;

import owl.util.annotation.EverythingIsNonnullByDefault;
