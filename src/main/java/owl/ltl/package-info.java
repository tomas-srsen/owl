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
 * Contains the syntax of linear temporal logic.
 *
 * <p>A {@link owl.ltl.Formula} is an immutable, fully shared tree over the temporal operators
 * {@code X}, {@code F}, {@code G}, {@code U}, {@code W}, {@code M}, {@code R} and the Boolean
 * operators, with the operator classes nested inside {@code Formula}. It supports comparison,
 * syntactic negation, the computation of subformulas and appearing atomic propositions, and the
 * temporal properties of a formula; {@link owl.ltl.Formulas} provides the remaining helpers. {@link
 * owl.ltl.LabelledFormula} pairs a formula with the names of its atomic propositions and is the
 * input of every translation.
 *
 * <p>The position of a formula within the Chrobak hierarchy and its containment in a syntactic
 * fragment are analysed by {@link owl.ltl.SyntacticFragments} and {@link
 * owl.ltl.SyntacticFragment}. A propositional equivalence class of formulas is represented by
 * {@link owl.ltl.EquivalenceClass} and created by an {@link owl.bdd.EquivalenceClassFactory}.
 * Parsing is implemented in {@link owl.ltl.parser} and the visitor pattern in {@link
 * owl.ltl.visitors}.
 */
@EverythingIsNonnullByDefault
package owl.ltl;

import owl.util.annotation.EverythingIsNonnullByDefault;
