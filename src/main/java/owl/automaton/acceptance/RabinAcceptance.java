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

import static com.google.common.base.Preconditions.checkArgument;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Optional;
import owl.logic.propositional.PropositionalFormula;

/**
 * Represents a Rabin condition, a disjunction of pairs, each requiring its {@code Fin} set to be
 * seen only finitely often and its single {@code Inf} set to be seen infinitely often; the
 * special case of a generalized Rabin condition in which every pair has one {@code Inf} set.
 *
 * <p>A condition without any pairs rejects every run. See {@link EmersonLeiAcceptance} for the
 * hierarchy of the normal forms and {@link OmegaAcceptanceCast} for the casts between them.
 */
public final class RabinAcceptance extends GeneralizedRabinAcceptance {
  private RabinAcceptance(List<RabinPair> pairs) {
    super(List.copyOf(pairs));

    // Check consistency.
    checkArgument(acceptanceSets() == 2 * this.pairs.size());
    for (RabinPair pair : this.pairs) {
      checkArgument(pair.finSet() + 1 == pair.infSet());
    }
  }

  /**
   * Creates the Rabin condition over {@code count} pairs, numbering their indices from zero
   * onwards.
   *
   * @param count
   *     the number of Rabin pairs
   * @return a condition with {@code count} pairs, rejecting every run for {@code count} zero
   */
  public static RabinAcceptance of(int count) {
    List<RabinPair> pairs = new ArrayList<>(count);
    for (int index = 0; index < count; index++) {
      pairs.add(RabinPair.of(index * 2));
    }
    return new RabinAcceptance(pairs);
  }

  /**
   * Creates the Rabin condition over the given pairs.
   *
   * @param pairs
   *     the pairs, each consisting of one {@code Fin} and one directly following {@code Inf} index
   * @return a condition with the given pairs
   * @throws IllegalArgumentException
   *     if a pair has more than one {@code Inf} set or the indices are not consecutive
   */
  public static RabinAcceptance of(List<RabinPair> pairs) {
    return new RabinAcceptance(pairs);
  }

  /**
   * Creates the Rabin condition over the given pairs.
   *
   * @param pairs
   *     the pairs, each consisting of one {@code Fin} and one directly following {@code Inf} index
   * @return a condition with the given pairs
   * @throws IllegalArgumentException
   *     if a pair has more than one {@code Inf} set or the indices are not consecutive
   */
  public static RabinAcceptance of(RabinPair... pairs) {
    return of(List.of(pairs));
  }

  /**
   * Recognizes a Rabin condition in the given formula.
   *
   * <p>The formula has to be a disjunction of conjunctions of exactly one negated and one positive
   * variable over consecutive indices, so that the {@code Fin} index is even and directly followed
   * by its {@code Inf} index.
   *
   * @param formula
   *     a Boolean expression over the acceptance set indices
   * @return the recognized condition, or {@link java.util.Optional#empty()} if the formula is not a
   *     Rabin condition
   */
  public static Optional<RabinAcceptance> ofPartial(PropositionalFormula<Integer> formula) {

    BitSet seenSets = new BitSet();

    for (PropositionalFormula<Integer> pair : PropositionalFormula.disjuncts(formula.nnf())) {
      int fin = Integer.MIN_VALUE;
      int inf = Integer.MIN_VALUE;

      for (PropositionalFormula<Integer> element : PropositionalFormula.conjuncts(pair)) {
        if (element instanceof PropositionalFormula.Variable<Integer> variable) { //  TEMPORAL_INF

          if (inf != Integer.MIN_VALUE) {
            return Optional.empty();
          }

          inf = variable.variable();

        } else if (element instanceof PropositionalFormula.Negation<Integer> negation) { // TEMPORAL_FIN

          if (fin != Integer.MIN_VALUE) {
            return Optional.empty();
          }

          fin = ((PropositionalFormula.Variable<Integer>) negation.operand()).variable();

        } else {
          return Optional.empty();
        }
      }

      // Check that fin is present, even and next to inf.
      if (fin < 0 || fin % 2 != 0 || fin + 1 != inf) {
        return Optional.empty();
      }

      seenSets.set(fin, inf + 1);
    }

    // The set is spare, thus not a proper a Rabin-condition.
    if (seenSets.length() != seenSets.cardinality()) {
      return Optional.empty();
    }

    return Optional.of(RabinAcceptance.of(seenSets.length() / 2));
  }

  @Override
  public String name() {
    return "Rabin";
  }

  @Override
  public List<Object> nameExtra() {
    return List.of(pairs.size());
  }

  /**
   * Builds a Rabin condition pair by pair, allocating one {@code Fin} and one {@code Inf} index per
   * pair.
   *
   * <p>The builder is mutable and not intended for reuse after {@link #build()}.
   */
  public static final class Builder {
    private final List<RabinPair> pairs = new ArrayList<>(); // NOPMD
    private int sets = 0;

    /**
     * Appends a pair with a single {@code Inf} set directly after the indices used so far.
     *
     * @return the newly created pair
     */
    public RabinPair add() {
      RabinPair pair = new RabinPair(sets, sets + 1);
      pairs.add(pair);
      sets += 2;
      return pair;
    }

    /**
     * Creates the condition over the pairs added so far.
     *
     * @return a Rabin condition with the added pairs
     */
    public RabinAcceptance build() {
      return of(pairs);
    }
  }
}
