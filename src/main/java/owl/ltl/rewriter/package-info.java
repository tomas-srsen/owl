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
 * Contains the rewriting and simplification of LTL formulas.
 *
 * <p>{@link owl.ltl.rewriter.SyntacticSimplifier} and the classes it builds on apply a set of local
 * rewriting rules to a formula in a single bottom-up pass: propositional simplification, the
 * pulling up or pushing down of {@code X} operators, the splitting and merging of {@code U}
 * subformulas, and the simplification of the fairness ({@code FG} and {@code GF}) formulas. The
 * pipelines assembled from these rules are exposed by {@link SimplifierRepository}.
 * {@link owl.ltl.rewriter.NormalForms} computes the conjunctive and the disjunctive normal form of
 * a formula over its temporal atoms, and {@link owl.ltl.rewriter.LiteralMapper} shifts the atomic
 * propositions to a contiguous range of indices. The rewriting driven by fixpoints and the selector
 * lives in {@link owl.translations.mastertheorem}.
 */
@EverythingIsNonnullByDefault
package owl.ltl.rewriter;

import owl.util.annotation.EverythingIsNonnullByDefault;
