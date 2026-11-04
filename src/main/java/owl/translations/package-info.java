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
 * Contains the entry point that connects the translations from linear temporal logic to
 * omega-automata implemented in the subpackages.
 *
 * <p>{@link owl.translations.LtlTranslationRepository} lists every available translation together
 * with a description of the construction and of the paper it follows, and turns a selected
 * translation into a function from a {@link owl.ltl.LabelledFormula} to an automaton; its
 * constants are also the choices the command-line tool and the C interface expose. {@link
 * owl.translations.ExternalTranslator} delegates to an external tool instead, and {@link
 * owl.translations.BlockingElements} provides the checks with which the constructions in the
 * subpackages stop expanding a state whose remaining behavior is decided by a finite prefix.
 */
@EverythingIsNonnullByDefault
package owl.translations;

import owl.util.annotation.EverythingIsNonnullByDefault;
