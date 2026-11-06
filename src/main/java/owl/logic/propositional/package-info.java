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
 * Contains the representation of propositional formulas used as edge labels of symbolic automata
 * and as the propositional backbone of an LTL formula.
 *
 * <p>{@link owl.logic.propositional.PropositionalFormula} represents a formula over an arbitrary
 * type of variables, built from variables by negation, conjunction, disjunction and
 * biconditional; a formula can be rewritten into negation normal form by {@link
 * owl.logic.propositional.PropositionalFormula#nnf()}. {@link
 * owl.logic.propositional.ConjunctiveNormalForm} encodes a formula as clauses over numbered
 * variables so that its models can be enumerated, which is delegated to the solvers in {@link
 * owl.logic.propositional.sat}.
 */
@EverythingIsNonnullByDefault
package owl.logic.propositional;

import owl.util.annotation.EverythingIsNonnullByDefault;
