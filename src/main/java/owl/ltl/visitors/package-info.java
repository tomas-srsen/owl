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
 * operator of a formula, {@link owl.ltl.visitors.IntVisitor} computes an integer measure such as
 * the size of a formula or its X-depth, and {@link owl.ltl.visitors.Converter} rewrites a formula
 * into an equisatisfiable one over a smaller signature. The remaining classes print a formula in
 * the infix and in the LaTeX notation.
 */
@EverythingIsNonnullByDefault
package owl.ltl.visitors;

import owl.util.annotation.EverythingIsNonnullByDefault;
