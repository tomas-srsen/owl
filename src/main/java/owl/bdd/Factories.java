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

package owl.bdd;

/**
 * Bundle of the two factories that are needed to work with symbolic automata and symbolic formulas.
 *
 * <p>Instances only group an {@link EquivalenceClassFactory}, which provides the propositional
 * <p>variables, with the {@link BddSetFactory}, which builds sets over them; both halves therefore
 * <p>belong together and must not be mixed with the corresponding part of another instance.
 */
public final class Factories {
  /**
   * The factory providing the propositional variables and the encoding of formulas.
   */
  public final EquivalenceClassFactory eqFactory;
  /**
   * The factory building sets of valuations over the variables of {@link #eqFactory}.
   */
  public final BddSetFactory vsFactory;

  /**
   * Creates a new bundle from the given, mutually compatible factories.
   */
  public Factories(EquivalenceClassFactory eqFactory, BddSetFactory vsFactory) {
    this.eqFactory = eqFactory;
    this.vsFactory = vsFactory;
  }
}
