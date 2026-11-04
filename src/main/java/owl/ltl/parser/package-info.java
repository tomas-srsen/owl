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
 * Contains the parsers for the textual representations of LTL formulas.
 *
 * <p>{@link owl.ltl.parser.LtlParser} and {@link owl.ltl.parser.LtlfParser} read the same
 * Spot-style notation through the same ANTLR-generated lexer and parser; they differ in the
 * semantics of the operators, which {@code LtlParser} reads over infinite words and {@code
 * LtlfParser} over finite words, i.e., over traces that end in a last position. Both translate the
 * parse tree into a {@link owl.ltl.LabelledFormula}, and {@link owl.ltl.parser.LtlfToLtlTranslator}
 * rewrites such a finite-word reading into a formula over infinite words.
 */
@EverythingIsNonnullByDefault
package owl.ltl.parser;

import owl.util.annotation.EverythingIsNonnullByDefault;
