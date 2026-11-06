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

import java.util.List;
import owl.bdd.jbdd.JBddSupplier;

/**
 * Provides the symbolic factories for a given set of atomic propositions.
 *
 * <p>The interface hides which BDD library is used underneath; {@link #defaultSupplier()} returns
 * the supplier built into the distribution. All other methods are defined in terms of {@link
 * #getBddSetFactory()} and {@link #getEquivalenceClassFactory(java.util.List,
 * owl.bdd.EquivalenceClassFactory.Encoding)}, so an implementation only has to provide those two.
 */
public interface FactorySupplier {

  /**
   * Returns the supplier used when no particular BDD library is requested.
   *
   * <p>The returned instance is shared. It is currently always {@link JBddSupplier#INSTANCE}, since
   * the choice of the underlying library is not configurable at runtime.
   */
  static FactorySupplier defaultSupplier() {
    // TODO: add compile-time switch (JDD vs sylvan)
    return JBddSupplier.INSTANCE;
  }

  /**
   * Returns a factory for symbolic sets of valuations.
   *
   * <p>Sets produced by different factories must not be combined, so the returned instance should
   * be kept and reused rather than requested again. The factory is not bound to a set of atomic
   * propositions; it operates on the variable indices of the classes created by an {@link
   * EquivalenceClassFactory}.
   *
   * @return a factory for symbolic sets of valuations
   */
  BddSetFactory getBddSetFactory();

  /**
   * Returns a factory for propositional equivalence classes over the given atomic propositions,
   * whose classes use {@link EquivalenceClassFactory.Encoding#AP_COMBINED} by default.
   *
   * @param atomicPropositions
   *     the atomic propositions the created formulas may use
   * @return a factory over {@code atomicPropositions}
   */
  default EquivalenceClassFactory getEquivalenceClassFactory(List<String> atomicPropositions) {
    return getEquivalenceClassFactory(
      atomicPropositions,
      EquivalenceClassFactory.Encoding.AP_COMBINED);
  }

  /**
   * Returns a factory for propositional equivalence classes over the given atomic propositions.
   *
   * <p>The classes created by the returned factory represent literals in {@code defaultEncoding} by
   * default; see {@link EquivalenceClassFactory.Encoding}.
   *
   * @param atomicPropositions
   *     the atomic propositions the created formulas may use
   * @param defaultEncoding
   *     the encoding the classes of the returned factory should use by default
   * @return a factory over {@code atomicPropositions} using {@code defaultEncoding}
   */
  EquivalenceClassFactory getEquivalenceClassFactory(
    List<String> atomicPropositions, EquivalenceClassFactory.Encoding defaultEncoding);

  /**
   * Returns a bundle of an equivalence class factory over the given atomic propositions and a set
   * factory, using {@link EquivalenceClassFactory.Encoding#AP_COMBINED} by default.
   *
   * @param atomicPropositions
   *     the atomic propositions the created formulas may use
   * @return a freshly created bundle of compatible factories
   */
  default Factories getFactories(List<String> atomicPropositions) {
    return getFactories(atomicPropositions, EquivalenceClassFactory.Encoding.AP_COMBINED);
  }

  /**
   * Returns a bundle of an equivalence class factory whose classes use the given encoding by
   * default and of a set factory, both over the given atomic propositions.
   *
   * <p>Both factories are freshly created for every call; since sets of different set factories
   * must not be combined, the bundle should be kept and reused.
   *
   * @param atomicPropositions
   *     the atomic propositions the created formulas may use
   * @param defaultEncoding
   *     the encoding the classes of the bundle should use by default
   * @return a freshly created bundle of compatible factories
   */
  default Factories getFactories(
    List<String> atomicPropositions, EquivalenceClassFactory.Encoding defaultEncoding) {

    return new Factories(
      getEquivalenceClassFactory(atomicPropositions, defaultEncoding),
      getBddSetFactory());
  }
}
