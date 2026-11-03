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
 * <p>The class collects the formulas that are equivalent to the creating formula up to
 * propositional reasoning, with the literals and temporal operators occurring in it read as
 * propositional atoms. Classes are created by an {@link owl.bdd.EquivalenceClassFactory}; if two
 * objects were created by different factories, methods combining or comparing them throw an
 * exception.
 *
 * <p>Create a class and combine it with another one:
 * <pre>{@code
 * EquivalenceClassFactory factory = FactorySupplier.defaultSupplier()
 *     .getEquivalenceClassFactory(List.of("a", "b"));
 * EquivalenceClass clazz = factory.of(LtlParser.parse("a U b").formula());
 * EquivalenceClass both = clazz.and(factory.of(LtlParser.parse("F a").formula()));
 * }</pre>
 */
public interface EquivalenceClass extends LtlLanguageExpressible {

  /**
   * Collects the atomic propositions appearing in the literals of this class. See also {@link
   * Formula#atomicPropositions(boolean)}.
   *
   * @param includeNested
   *     if true, also collect propositions that occur below a temporal operator
   * @return a bit set containing the index of every appearing atomic proposition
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
   * Returns the canonical representative of this class in conjunctive normal form, i.e., the
   * conjunction of the clauses of {@link #conjunctiveNormalForm()}.
   *
   * @return the canonical representative in conjunctive normal form
   */
  default Formula canonicalRepresentativeCnf() {
    return Conjunction.of(conjunctiveNormalForm().stream().map(Disjunction::of));
  }

  /**
   * Returns the canonical representative of this class in disjunctive normal form, i.e., the
   * disjunction of the terms of {@link #disjunctiveNormalForm()}.
   *
   * @return the canonical representative in disjunctive normal form
   */
  default Formula canonicalRepresentativeDnf() {
    return Disjunction.of(disjunctiveNormalForm().stream().map(Conjunction::of));
  }

  /**
   * Returns the conjunctive normal form of this class over the literals and temporal operators of
   * its {@link #support(boolean) support}.
   *
   * <p>A representative of this class is obtained as the conjunction over the returned sets, where
   * every set is read as a disjunction of formulas.
   *
   * @return the conjunctive normal form of this class
   */
  Set<Set<Formula>> conjunctiveNormalForm();

  /**
   * Returns the disjunctive normal form of this class over the literals and temporal operators of
   * its {@link #support(boolean) support}.
   *
   * <p>A representative of this class is obtained as the disjunction over the returned sets, where
   * every set is read as a conjunction of formulas.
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
   * Returns a sorted, distinct list of the formula objects ({@link Literal} and
   * {@link owl.ltl.Formula.TemporalOperator}) that the backing decision diagram of this class uses
   * as propositional variables.
   *
   * @param includeNested
   *     if true, also include the subformulas below the temporal operators
   * @return the support of this class, sorted, distinct, and unmodifiable
   */
  List<Formula> support(boolean includeNested);

  /**
   * Collects the temporal operators that appear as propositional variables of this class, ignoring
   * the ones nested below them.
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
   * Returns the class obtained by replacing every temporal operator of this class according to the
   * given function; see {@link Formula#substitute(Function)} for the semantics of the substitution.
   *
   * @param substitution
   *     the function applied to every temporal operator
   * @return the class of the substituted formula
   */
  EquivalenceClass substitute(
      Function<? super Formula.TemporalOperator, ? extends Formula> substitution);

  /**
   * Advances this class by a single temporal step, as described by {@link
   * Formula#temporalStep(BitSet)}.
   *
   * @param valuation
   *     the assignment for the atomic propositions
   * @return the class after the step
   */
  default EquivalenceClass temporalStep(BitSet valuation) {
    return temporalStepTree().get(valuation).iterator().next();
  }

  /**
   * Returns one temporal step of this class for every valuation of the atomic propositions as a
   * multi-terminal decision diagram.
   *
   * <p>Querying the returned tree with a valuation yields the same class as {@link
   * #temporalStep(BitSet)} does.
   */
  MtBdd<EquivalenceClass> temporalStepTree();

  /**
   * Returns the class of an unfolding of this class; see {@link Formula#unfold()}.
   *
   * @return the unfolded class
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
   * another one. Only the conversion from {@link EquivalenceClassFactory.Encoding#AP_SEPARATE} to
   * {@link EquivalenceClassFactory.Encoding#AP_COMBINED} is supported.
   *
   * @param encoding
   *     the encoding to represent this class in
   * @return this class if it already uses the given encoding, and a converted copy otherwise
   * @throws IllegalArgumentException
   *     if this class uses the {@code AP_COMBINED} encoding and the given encoding is {@code
   *     AP_SEPARATE}
   */
  EquivalenceClass encode(EquivalenceClassFactory.Encoding encoding);

  @Override
  default EquivalenceClass language() {
    return this;
  }
}
