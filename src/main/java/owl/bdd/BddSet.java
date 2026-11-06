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
import java.util.Iterator;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;

/**
 * Symbolic representation of a {@code Set<BitSet>}.
 *
 * <p>This interface does not extend {@code Set<BitSet>} in order to make it explicit whenever a
 * slow-path through the explicit representation is taken.
 *
 * <p>A set is stored as a binary decision diagram over the variables of its {@link #factory()
 * factory}, which keeps the representation small for sets that are described by few constraints
 * even if they contain exponentially many valuations. Sets expose no mutating operations, and
 * both the sets and the factory are not thread safe. A set can only be combined with sets of the
 * same factory, since every factory owns its own diagram.
 */
public interface BddSet {

  /**
   * Returns the factory that created this set.
   *
   * <p>Every factory is bound to its own universe of propositional variables, so sets handed out by
   * different factories must not be combined.
   */
  BddSetFactory factory();

  /**
   * Returns true if this set contains no valuation.
   *
   * @return true if this set is empty
   */
  boolean isEmpty();

  /**
   * Returns true if this set contains every valuation of the variables known to its factory.
   *
   * @return true if this set is the set of all valuations
   */
  boolean isUniverse();

  /**
   * Tests whether the given valuation is contained in this set.
   *
   * <p>Bits that are not set in {@code valuation} are read as false; bits beyond the variables on
   * which this set depends are irrelevant.
   *
   * @param valuation
   *     the valuation to test
   * @return true if {@code valuation} is an element of this set
   */
  boolean contains(BitSet valuation);

  /**
   * Tests whether the given set is contained in this one, i.e., whether every valuation of {@code
   * valuationSet} is also contained here.
   *
   * @param valuationSet
   *     the set to test for containment
   * @return true if {@code valuationSet} is a subset of this set
   * @throws IllegalArgumentException
   *     if {@code valuationSet} was created by a different factory
   */
  boolean containsAll(BddSet valuationSet);

  /**
   * Returns some valuation contained in this set.
   *
   * <p>The valuation is freshly created and only records the variables that are set to true along a
   * path through the diagram, so its set bits form a subset of {@link #support()}.
   *
   * @return an {@link java.util.Optional} holding one valuation of this set, or an empty one if
   *     this set is empty
   */
  Optional<BitSet> element();

  /**
   * Returns the complement of this set, i.e., the set of all valuations that are not contained in
   * this set.
   *
   * @return the complement of this set
   */
  BddSet complement();

  /**
   * Returns the union of this set with another one.
   *
   * @param other
   *     the set to take the union with
   * @return a set containing exactly the valuations contained in this or in {@code other}
   * @throws IllegalArgumentException
   *     if {@code other} was created by a different factory
   */
  BddSet union(BddSet other);

  /**
   * Returns the union of this set with all given sets, which is equivalent to repeatedly applying
   * {@link #union(BddSet)}.
   *
   * @param bddSets
   *     the sets to take the union with
   * @return the union of this set and all given sets
   * @throws IllegalArgumentException
   *     if one of the given sets was created by a different factory
   */
  default BddSet union(BddSet... bddSets) {
    BddSet result = this;
    for (BddSet bddSet : bddSets) {
      result = result.union(bddSet);
    }
    return result;
  }

  /**
   * Returns the intersection of this set with another one.
   *
   * @param other
   *     the set to intersect with
   * @return a set containing exactly the valuations contained in this and in {@code other}
   * @throws IllegalArgumentException
   *     if {@code other} was created by a different factory
   */
  BddSet intersection(BddSet other);

  /**
   * Returns the intersection of this set with all given sets, which is equivalent to repeatedly
   * applying {@link #intersection(BddSet)}.
   *
   * @param bddSets
   *     the sets to intersect with
   * @return the intersection of this set and all given sets
   * @throws IllegalArgumentException
   *     if one of the given sets was created by a different factory
   */
  default BddSet intersection(BddSet... bddSets) {
    BddSet result = this;
    for (BddSet bddSet : bddSets) {
      result = result.intersection(bddSet);
    }
    return result;
  }

  /**
   * Restricts the domain of the given tree to this set.
   *
   * <p>The returned tree stores the values of {@code tree} for every valuation contained in this
   * set and no values for all other valuations. Like {@link MtBdd#of(int, MtBdd, MtBdd)}, the
   * result is ordered but not necessarily reduced.
   *
   * @param <E>
   *     the type of the values stored at the leaves of the tree
   * @param tree
   *     the tree to restrict
   * @return a tree that agrees with {@code tree} on the valuations of this set and is empty
   *     elsewhere
   */
  <E> MtBdd<E> intersection(MtBdd<E> tree);

  /**
   * Returns the set obtained from this one by existentially quantifying the given variables.
   *
   * <p>This method copies the given bit set and delegates to {@link
   * #project(ImmutableBitSet)}.
   *
   * @param quantifiedAtomicPropositions
   *     the variables to abstract from
   * @return the projection of this set onto the remaining variables
   */
  default BddSet project(BitSet quantifiedAtomicPropositions) {
    return project(ImmutableBitSet.copyOf(quantifiedAtomicPropositions));
  }

  /**
   * Returns the set obtained from this one by existentially quantifying the given variables.
   *
   * <p>The result contains a valuation whenever this set contains a valuation that agrees with it
   * on all variables outside {@code quantifiedAtomicPropositions}.
   *
   * @param quantifiedAtomicPropositions
   *     the variables to abstract from
   * @return the projection of this set onto the remaining variables
   */
  BddSet project(ImmutableBitSet quantifiedAtomicPropositions);

  /**
   * Returns the set obtained by replacing every variable of this set according to the given
   * mapping.
   *
   * <p>The mapping is only queried for the variables of {@link #support()}, and a value of {@code
   * -1} leaves the variable unchanged. Variables required by the image are created on demand in the
   * factory of this set.
   *
   * @param mapping
   *     a function mapping every variable of this set onto its replacement
   * @return the relabeled set
   * @throws IllegalArgumentException
   *     if the mapping returns a value smaller than {@code -1} for a variable of this set
   */
  BddSet relabel(IntUnaryOperator mapping);

  /**
   * Returns the set of variables on which this set depends, i.e., the variables on which the
   * underlying diagram takes a decision.
   *
   * <p>The returned bit set is a fresh copy, so modifying it does not affect this set.
   *
   * @return the set of variables this set depends on
   */
  BitSet support();

  /**
   * Returns a propositional formula over variable indices that is satisfied by exactly the
   * valuations contained in this set.
   *
   * <p>The formula is obtained by expanding the diagram node by node and is not simplified further.
   *
   * @return a propositional formula defining this set
   */
  PropositionalFormula<Integer> toExpression();

  /**
   * Returns an iterator over the valuations of this set below {@code support}.
   *
   * <p>Since the number of variables is dynamic, an explicit support needs to be given: only
   * the variables below {@code support} are considered, and every returned valuation sets only
   * these variables.
   *
   * @param support
   *     the number of variables to consider
   * @return an iterator over the valuations of this set over the variables below {@code support}
   * @throws IllegalArgumentException
   *     if this set depends on a variable that is not below {@code support}
   * @throws IndexOutOfBoundsException
   *     if {@code support} is negative
   */
  Iterator<BitSet> iterator(int support);

  /**
   * Returns an iterator over the valuations of this set that is lazily computed from the diagram.
   *
   * <p>Since the number of variables is dynamic, an explicit support needs to be given: the
   * iteration ranges over the variables of {@code support}, and every returned valuation sets only
   * these variables. This method copies the given bit set and delegates to {@link
   * #iterator(ImmutableBitSet)}.
   *
   * @param support
   *     the variables to consider
   * @return an iterator over the valuations of this set over the variables of {@code support}
   * @throws IllegalArgumentException
   *     if this set depends on a variable that is not contained in {@code support}
   */
  default Iterator<BitSet> iterator(BitSet support) {
    return iterator(ImmutableBitSet.copyOf(support));
  }

  /**
   * Returns an iterator over the valuations of this set that is lazily computed from the diagram.
   *
   * <p>Since the number of variables is dynamic, an explicit support needs to be given: the
   * iteration ranges over the variables of {@code support}, and every returned valuation sets only
   * these variables.
   *
   * @param support
   *     the variables to consider
   * @return an iterator over the valuations of this set over the variables of {@code support}
   * @throws IllegalArgumentException
   *     if this set depends on a variable that is not contained in {@code support}
   */
  Iterator<BitSet> iterator(ImmutableBitSet support);
}
