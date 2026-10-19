/*
 * Copyright (C) 2016, 2022  (Salomon Sickert, Tobias Meggendorfer)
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

package owl.ltl;

import java.util.BitSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import owl.bdd.EquivalenceClassFactory;
import owl.bdd.MtBdd;

/**
 * A propositional equivalence class of an LTL formula.
 *
 * @implSpec If two implementing objects were created by different factories, methods combining or
 * comparing these objects are allowed to throw exceptions.
 */
public interface EquivalenceClass extends LtlLanguageExpressible {

  /**
   * Collects all literals used in the bdd and stores the corresponding atomic propositions in the
   * BitSet. See also {@link Formula#atomicPropositions(boolean)}.
   */
  default BitSet atomicPropositions(boolean includeNested) {
    BitSet atomicPropositions = new BitSet();

    for (Formula formula : support(includeNested)) {
      if (formula instanceof Literal) {
        atomicPropositions.set(((Literal) formula).getAtom());
      }
    }

    return atomicPropositions;
  }

  /**
   * The canonical representative for this equivalence class, which is defined as the formula
   * representation of the {@link EquivalenceClass#conjunctiveNormalForm}.
   *
   * @return The canonical representative.
   */
  default Formula canonicalRepresentativeCnf() {
    return Conjunction.of(conjunctiveNormalForm().stream().map(Disjunction::of));
  }

  /**
   * The canonical representative for this equivalence class, which is defined as the formula
   * representation of the {@link EquivalenceClass#disjunctiveNormalForm}.
   *
   * @return The canonical representative.
   */
  default Formula canonicalRepresentativeDnf() {
    return Disjunction.of(disjunctiveNormalForm().stream().map(Conjunction::of));
  }

  /**
   * Returns the conjunctive normal form of this class over the literals and temporal operators of
   * its {@link #support(boolean) support}.
   *
   * <p>The class is the conjunction over the returned sets, and every set is a disjunction of
   * formulas.
   *
   * @return the conjunctive normal form of this class
   */
  Set<Set<Formula>> conjunctiveNormalForm();

  /**
   * Returns the disjunctive normal form of this class over the literals and temporal operators of
   * its {@link #support(boolean) support}.
   *
   * <p>The class is the disjunction over the returned sets, and every set is a conjunction of
   * formulas.
   *
   * @return the disjunctive normal form of this class
   */
  Set<Set<Formula>> disjunctiveNormalForm();

  /**
   * Returns the factory that created this class and that has to be used to create further classes
   * to be combined with this one.
   *
   * @return the factory this class belongs to
   */
  EquivalenceClassFactory factory();

  /**
   * Tests whether this class is equivalent to the constant {@code false}.
   *
   * @return true if this class contains only unsatisfiable formulas
   */
  boolean isFalse();

  /**
   * Tests whether this class is equivalent to the constant {@code true}.
   *
   * @return true if this class contains only valid formulas
   */
  boolean isTrue();

  /**
   * A sorted, distinct list of formula objects ({@link Literal} and
   * {@link owl.ltl.Formula.TemporalOperator}) that are used as propositions in the support of the
   * backing BDD.
   *
   * @param includeNested include also nested subformulas.
   * @return sorted, distinct, and unmodifiable list.
   */
  List<Formula> support(boolean includeNested);

  /**
   * Collects the temporal operators appearing as propositions of this class.
   *
   * <p>Returns the shorthand of {@link #temporalOperators(boolean)} that ignores nested operators.
   *
   * @return the top-level temporal operators of this class
   */
  default Set<Formula.TemporalOperator> temporalOperators() {
    return temporalOperators(false);
  }

  /**
   * Collects the temporal operators appearing in this class.
   *
   * @param includeNested
   *     if true, also collect operators occurring below another temporal operator
   * @return the appearing temporal operators
   */
  Set<Formula.TemporalOperator> temporalOperators(boolean includeNested);

  /**
   * Tests whether every formula of the given class is implied by this class.
   *
   * @param other
   *     the implied class
   * @return true if this class implies the given one
   * @throws IllegalArgumentException
   *     if the two classes were created by different factories
   */
  boolean implies(EquivalenceClass other);

  /**
   * Returns the class containing exactly the formulas implied by both this class and the given one.
   *
   * @param other
   *     the class to conjoin
   * @return the conjunction of the two classes
   * @throws IllegalArgumentException
   *     if the two classes were created by different factories
   */
  EquivalenceClass and(EquivalenceClass other);

  /**
   * Returns the class containing exactly the formulas implied by this class or by the given one.
   *
   * @param other
   *     the class to disjoin
   * @return the disjunction of the two classes
   * @throws IllegalArgumentException
   *     if the two classes were created by different factories
   */
  EquivalenceClass or(EquivalenceClass other);

  /**
   * See {@link Formula#substitute(Function)}.
   *
   * @param substitution The substitution function. It is only called on modal / temporal
   *                     operators.
   */
  EquivalenceClass substitute(
      Function<? super Formula.TemporalOperator, ? extends Formula> substitution);

  /**
   * See {@link Formula#temporalStep(BitSet)}.
   *
   * @param valuation The assignment for the atomic propositions.
   */
  default EquivalenceClass temporalStep(BitSet valuation) {
    return temporalStepTree().get(valuation).iterator().next();
  }

  /**
   * Returns one temporal step of this class for every valuation of the atomic propositions as a
   * multi-terminal decision diagram.
   *
   * <p>Querying the returned tree with a valuation yields the classes resulting from {@link
   * #temporalStep(BitSet)}, which is just a query into this tree.
   */
  MtBdd<EquivalenceClass> temporalStepTree();

  /**
   * See {@link Formula#unfold()}.
   */
  EquivalenceClass unfold();

  /**
   * Returns the relative number of valuations of the encoded variables that satisfy this class.
   *
   * <p>The variables are the atomic propositions together with the temporal operators registered as
   * propositions, and the returned value lies in the interval from {@code 0.0} to {@code 1.0}.
   *
   * @return the probability that a uniformly chosen valuation satisfies this class
   */
  double trueness();

  /**
   * Returns the class of the negations of the formulas of this class.
   *
   * @return the negation of this class
   */
  EquivalenceClass not();

  /**
   * Returns the encoding in which the atomic propositions and temporal operators of this class are
   * represented.
   *
   * @return the encoding of this class
   */
  EquivalenceClassFactory.Encoding encoding();

  /**
   * Returns this class in the given encoding of its variables, converting it if it currently uses
   * another one.
   *
   * @param encoding
   *     the encoding to represent this class in
   * @return this class if it already uses the given encoding, and a converted copy otherwise
   */
  EquivalenceClass encode(EquivalenceClassFactory.Encoding encoding);

  @Override
  default EquivalenceClass language() {
    return this;
  }
}
