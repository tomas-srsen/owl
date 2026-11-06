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
 * Contains the interface to binary decision diagrams, used to represent sets of valuations and
 * propositional formulas symbolically.
 *
 * <p>{@link owl.bdd.BddSet} is the symbolic representation of a {@code Set<BitSet>}, {@link
 * owl.bdd.MtBdd} is a multi-terminal binary decision diagram over such sets, and {@link
 * owl.bdd.EquivalenceClassFactory} creates the propositional equivalence classes that label the
 * edges of a symbolic automaton. The concrete backend is selected through {@link
 * owl.bdd.FactorySupplier#defaultSupplier()}; an implementation on top of the bundled jbdd
 * library lives in {@link owl.bdd.jbdd}.
 */
@EverythingIsNonnullByDefault
package owl.bdd;

import owl.util.annotation.EverythingIsNonnullByDefault;
