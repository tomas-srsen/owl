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
 * <p>{@link owl.translations.ltl2dela.NormalformDELAConstruction} rewrites every temporal
 * subformula outside the {@code Delta_2} class locally into the {@code Delta_2} normal form of
 * {@value owl.Bibliography#LICS_20_CITEKEY} and then applies a specialized product construction:
 * each subformula ends up in the {@code Sigma_2} or {@code Pi_2} class and is tracked by the
 * deterministic Büchi automaton for the safety-co-safety fragment, a {@code Sigma_2} subformula
 * through its negation.
 */
@EverythingIsNonnullByDefault
package owl.translations.ltl2dela;

import owl.util.annotation.EverythingIsNonnullByDefault;
