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

package owl.automaton.acceptance;

import static owl.logic.propositional.PropositionalFormula.Variable;

import java.util.BitSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;
import owl.logic.propositional.PropositionalFormula.Negation;

/**
 * Represents a generalized co-Büchi condition, a disjunction of negated {@code Inf} constraints
 * over consecutive indices starting at zero, i.e., a conjunction of {@code Fin} constraints.
 *
 * <p>An automaton parametrized by a condition type is guaranteed that condition, and a subclass
 * guarantees a weaker one, so an automaton can be handed to code requiring any of the conditions
 * that its own one implies, and a construction declares its guarantee through the bound of its type
 * parameter. The normal forms do not line up by inheritance alone: a generalized Rabin condition
 * and a parity condition are siblings in the hierarchy and no subclass relation between them
 * exists, so {@link owl.automaton.acceptance.OmegaAcceptanceCast} rewrites both the condition and
 * the colors of an automaton when another view is requested.
 *
 * <p>The class is sealed and permits only {@link owl.automaton.acceptance.CoBuchiAcceptance}, so an
 * instance over several acceptance sets is the most specific representation available for such a
 * condition.
 */
public sealed class GeneralizedCoBuchiAcceptance extends EmersonLeiAcceptance
  permits CoBuchiAcceptance {

  GeneralizedCoBuchiAcceptance(int size) {
    super(size);
  }

  /**
   * Creates the generalized co-Büchi condition over the requested number of acceptance sets.
   *
   * @param size
   *     the number of acceptance sets
   * @return {@link owl.automaton.acceptance.CoBuchiAcceptance#INSTANCE} for {@code size} one, and a
   *     condition over {@code size} acceptance sets otherwise
   * @throws IllegalArgumentException
   *     if {@code size} is negative
   */
  public static GeneralizedCoBuchiAcceptance of(int size) {
    return size == 1 ? CoBuchiAcceptance.INSTANCE : new GeneralizedCoBuchiAcceptance(size);
  }

  /**
   * Recognizes a generalized co-Büchi condition in the given formula.
   *
   * <p>The formula has to be a disjunction of distinct, negated variables covering the indices from
   * zero upwards without a gap; any other operand is rejected.
   *
   * @param formula
   *     a Boolean expression over the acceptance set indices
   * @return the recognized condition, or {@link java.util.Optional#empty()} if the formula is not a
   *     generalized co-Büchi condition
   */
  public static Optional<? extends GeneralizedCoBuchiAcceptance> ofPartial(
    PropositionalFormula<Integer> formula) {

    var usedSets = new BitSet();

    for (var disjunct : PropositionalFormula.disjuncts(formula)) {
      if (disjunct instanceof Negation<Integer> negation
        && negation.operand() instanceof Variable<Integer> variable) {
        usedSets.set(variable.variable());
      } else {
        return Optional.empty();
      }

    }

    if (usedSets.cardinality() == usedSets.length()) {
      return Optional.of(of(usedSets.length()));
    }

    return Optional.empty();
  }

  @Override
  protected final PropositionalFormula<Integer> lazyBooleanExpression() {
    return PropositionalFormula.Disjunction.of(IntStream.range(0, acceptanceSets())
      .mapToObj(x -> Negation.of(Variable.of(x)))
      .toList());
  }

  @Override
  public String name() {
    return "generalized-co-Buchi";
  }

  @Override
  public List<Object> nameExtra() {
    return List.of(acceptanceSets());
  }

  @Override
  public Optional<ImmutableBitSet> acceptingSet() {
    return acceptanceSets() == 0 ? Optional.empty() : Optional.of(ImmutableBitSet.of());
  }

  @Override
  public Optional<ImmutableBitSet> rejectingSet() {
    BitSet set = new BitSet();
    set.set(0, acceptanceSets());
    return Optional.of(ImmutableBitSet.copyOf(set));
  }
}
