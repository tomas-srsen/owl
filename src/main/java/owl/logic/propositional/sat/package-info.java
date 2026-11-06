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
 * Contains the interface to satisfiability solvers used for enumerating the models of a
 * propositional formula.
 *
 * <p>{@link owl.logic.propositional.sat.Solver} lists the available solvers - ranging from an
 * internal DPLL procedure and an internal binary-decision-diagram based procedure to external SAT
 * solvers invoked as a subprocess - and offers {@link
 * owl.logic.propositional.sat.Solver#model} for obtaining a single model of a formula and {@link
 * owl.logic.propositional.sat.Solver#maximalModels} for enumerating the maximal ones.
 */
@EverythingIsNonnullByDefault
package owl.logic.propositional.sat;

import owl.util.annotation.EverythingIsNonnullByDefault;
