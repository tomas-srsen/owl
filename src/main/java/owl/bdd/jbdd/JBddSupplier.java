/*
 * Copyright (C) 2017, 2022  (Salomon Sickert, Tobias Meggendorfer)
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

package owl.bdd.jbdd;

import java.util.List;
import owl.bdd.BddSetFactory;
import owl.bdd.EquivalenceClassFactory;
import owl.bdd.FactorySupplier;

/**
 * The {@link owl.bdd.FactorySupplier} that hands out the jbdd implementations of the {@link
 * owl.bdd.BddSetFactory} and of the {@link owl.bdd.EquivalenceClassFactory}.
 */
public enum JBddSupplier implements FactorySupplier {
  /**
   * The singleton instance; the supplier is stateless and can be shared.
   */
  INSTANCE;

  /**
   * Returns a newly created factory over the given atomic propositions, backed by the bundled jbdd
   * library.
   *
   * <p>The classes of the returned factory are independent of those of any other factory handed out
   * by this supplier.
   *
   * @param atomicPropositions
   *     the atomic propositions the created formulas may use
   * @param defaultEncoding
   *     the encoding the classes of the returned factory should use by default
   * @return a fresh jbdd equivalence class factory
   */
  @Override
  public EquivalenceClassFactory getEquivalenceClassFactory(
      List<String> atomicPropositions,
      EquivalenceClassFactory.Encoding defaultEncoding) {

    return new JBddEquivalenceClassFactory(atomicPropositions, defaultEncoding);
  }

  /**
   * Returns a newly created factory for symbolic sets of valuations, backed by the bundled jbdd
   * library.
   *
   * <p>The returned factory owns its own jbdd instance, so its sets must not be combined with those
   * of any other factory.
   *
   * @return a fresh jbdd set factory
   */
  @Override
  public BddSetFactory getBddSetFactory() {
    return new JBddSetFactory(1024);
  }
}
