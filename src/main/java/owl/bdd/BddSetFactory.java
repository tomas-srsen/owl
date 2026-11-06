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

import java.util.BitSet;
import java.util.Map;
import owl.collections.BitSet2;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;

/**
 * Creates and combines {@link BddSet}s, the symbolic representation of sets of valuations.
 *
 * <p>The variables of the sets are the non-negative indices of the valuations' bits; in the
 * automata constructions of this library they are the indices of the atomic propositions. The
 * factory creates variables on demand, so no variable universe is fixed up front, and every
 * factory instance owns its diagrams — sets of different factories must not be combined.
 *
 * <p>Obtain an instance through {@link FactorySupplier#getBddSetFactory()} or via {@link
 * Factories#vsFactory}. For example:
 *
 * <pre>{@code
 * BddSetFactory factory = FactorySupplier.defaultSupplier().getBddSetFactory();
 * BddSet aOrB = factory.of(0).union(factory.of(1));
 * BddSet onlyA = aOrB.intersection(factory.of(0));
 *
 * BitSet valuation = new BitSet();
 * valuation.set(1);
 * aOrB.contains(valuation);   // true
 * onlyA.contains(valuation);  // false
 * }</pre>
 */
public interface BddSetFactory {

  /**
   * Returns the set of all valuations or the empty set.
   *
   * @param booleanConstant
   *     {@code true} for the set of all valuations, {@code false} for the empty set
   * @return the set of all valuations if {@code booleanConstant} holds, the empty set otherwise
   */
  BddSet of(boolean booleanConstant);

  /**
   * Returns the set of valuations in which the given variable is set.
   *
   * <p>Variables of this factory are created on demand, so a large variable index enlarges the
   * universe of variables it knows.
   *
   * @param variable
   *     the index of the variable
   * @return the set of valuations in which {@code variable} holds
   * @throws IndexOutOfBoundsException
   *     if {@code variable} is negative
   */
  BddSet of(int variable);

  /**
   * Returns the set of valuations that agree with the given one on the variables below {@code
   * upTo}.
   *
   * <p>Bits of {@code valuation} at a position of {@code upTo} or larger are ignored, and every
   * variable not below {@code upTo} remains unrestricted; a negative {@code upTo} therefore fixes
   * no variable at all. The variables below {@code upTo} are created on demand.
   *
   * @param valuation
   *     the valuation to agree with
   * @param upTo
   *     the number of leading variables to fix
   * @return the set of valuations agreeing with {@code valuation} below {@code upTo}
   */
  BddSet of(BitSet valuation, int upTo);

  /**
   * Returns the set of valuations that agree with the given one on the variables contained in
   * {@code support}.
   *
   * <p>Only the variables of {@code support} are restricted, so a variable it does not contain may
   * take any value even if the corresponding bit of {@code valuation} is set. Variables are created
   * on demand up to the largest index of {@code support}.
   *
   * @param valuation
   *     the valuation to agree with
   * @param support
   *     the variables to fix
   * @return the set of valuations agreeing with {@code valuation} on {@code support}
   */
  BddSet of(BitSet valuation, BitSet support);

  /**
   * Returns the union of all given sets; the union of no sets is the empty set.
   *
   * @param bddSets
   *     the sets to combine
   * @return the set of valuations contained in at least one of the given sets
   */
  BddSet union(BddSet... bddSets);

  /**
   * Returns the intersection of all given sets; the intersection of no sets is the set of all
   * valuations.
   *
   * @param bddSets
   *     the sets to combine
   * @return the set of valuations contained in every one of the given sets
   */
  BddSet intersection(BddSet... bddSets);

  /**
   * Returns the set of valuations that agree with the given one on the variables contained in
   * {@code support}.
   *
   * <p>Only the variables of {@code support} are restricted, so a variable it does not contain may
   * take any value even if the corresponding bit of {@code valuation} is set. Variables are created
   * on demand up to the largest index of {@code support}.
   *
   * @param valuation
   *     the valuation to agree with
   * @param support
   *     the variables to fix
   * @return the set of valuations agreeing with {@code valuation} on {@code support}
   */
  default BddSet of(BitSet valuation, ImmutableBitSet support) {
    return of(valuation, BitSet2.copyOf(support));
  }

  /**
   * Returns the set of valuations that agree with the given one on the variables contained in
   * {@code support}.
   *
   * <p>The given bit sets are copied into the representation used by this factory.
   *
   * @param valuation
   *     the valuation to agree with
   * @param support
   *     the variables to fix
   * @return the set of valuations agreeing with {@code valuation} on {@code support}
   */
  default BddSet of(ImmutableBitSet valuation, ImmutableBitSet support) {
    return of(BitSet2.copyOf(valuation), BitSet2.copyOf(support));
  }

  /**
   * Returns the set of valuations satisfying the given propositional formula.
   *
   * <p>The bundled jbdd implementation does not implement this operation and returns {@code null}.
   *
   * @param expression
   *     a propositional formula over variable indices
   * @return the set of valuations satisfying {@code expression}
   */
  BddSet of(PropositionalFormula<Integer> expression);

  /**
   * Returns a tree storing each given key at the valuations of the set it is mapped to.
   *
   * <p>The tree contains a key for a valuation if and only if the set of that key contains it,
   * which makes this the counterpart of {@link MtBdd#inverse(owl.bdd.BddSetFactory)}. The returned
   * tree is ordered but not necessarily reduced.
   *
   * @param sets
   *     a map from values onto the sets of valuations at which they should be stored
   * @param <S>
   *     the type of the stored values
   * @return a tree storing every key at the valuations of its set
   * @throws IllegalArgumentException
   *     if one of the given sets was created by a different factory
   */
  <S> MtBdd<S> toMtBdd(Map<? extends S, ? extends BddSet> sets);

}
