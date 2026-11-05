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
 * <p>{@link owl.translations.ltl2dpa.LTL2DPAFunction} offers the two ranking-state constructions
 * of this package, which determinize the symmetric and the asymmetric limit-deterministic Büchi
 * automata of {@link owl.translations.ltl2ldba} via a ranking, as described in {@value
 * owl.Bibliography#TACAS_17_1_CITEKEY} ({@link owl.Bibliography#TACAS_17_1}). {@link
 * owl.translations.ltl2dpa.NormalformDPAConstruction} instead constructs the deterministic
 * Emerson-Lei automaton of {@link owl.translations.ltl2dela} and transforms its acceptance
 * condition by way of Zielonka trees, as described in {@value
 * owl.Bibliography#UNDER_SUBMISSION_21_CITEKEY} ({@link owl.Bibliography#UNDER_SUBMISSION_21});
 * depending on the lookahead, {@value owl.Bibliography#ICALP_21_CITEKEY} ({@link
 * owl.Bibliography#ICALP_21}) is followed rather than {@value
 * owl.Bibliography#UNDER_SUBMISSION_21_CITEKEY}. {@link
 * owl.translations.ltl2dpa.SymbolicDPAConstruction} combines the symbolic normal-form Rabin
 * construction of {@link owl.translations.ltl2dra} with the Rabin-to-parity transformation of
 * {@value owl.Bibliography#FSTTCS_10_CITEKEY} ({@link owl.Bibliography#FSTTCS_10}).
 */
@EverythingIsNonnullByDefault
package owl.translations.ltl2dpa;

import owl.util.annotation.EverythingIsNonnullByDefault;
