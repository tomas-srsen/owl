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
 * Contains the visitor interfaces for LTL formulas and their implementations.
 *
 * <p>{@link owl.ltl.visitors.Visitor} and {@link owl.ltl.visitors.BinaryVisitor} dispatch on the
 * operator of a formula, {@link owl.ltl.visitors.IntVisitor} computes an integer measure —
 * {@link owl.ltl.visitors.XDepthVisitor}, for example, computes the next-time depth — and {@link
 * owl.ltl.visitors.PropositionalVisitor} and {@link owl.ltl.visitors.PropositionalIntVisitor}
 * treat the temporal operators as atoms of a propositional skeleton. {@link
 * owl.ltl.visitors.Converter} rewrites a formula bottom-up into an equivalent one over a
 * restricted set of operators, and its subclass {@link owl.ltl.visitors.UnabbreviateVisitor}
 * eliminates the operators {@code W}, {@code M} and {@code R}. Finally, {@link
 * owl.ltl.visitors.PrintVisitor} and {@link owl.ltl.visitors.LatexPrintVisitor} print a formula in
 * the syntax the parser accepts and in LaTeX notation.
 */
@EverythingIsNonnullByDefault
package owl.ltl.visitors;

import owl.util.annotation.EverythingIsNonnullByDefault;
