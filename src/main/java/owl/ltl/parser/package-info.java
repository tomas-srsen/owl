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
 * <p>{@link owl.ltl.parser.LtlParser} accepts the notation used by owl itself and {@link
 * owl.ltl.parser.LtlfParser} the ltlf inputs accepted by the LTL Syntax Competition. Both are
 * generated from an ANTLR grammar and translate the resulting parse tree into a {@link
 * owl.ltl.LabelledFormula}.
 */
@EverythingIsNonnullByDefault
package owl.ltl.parser;

import owl.util.annotation.EverythingIsNonnullByDefault;
