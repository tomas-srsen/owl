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
import static com.google.common.base.Preconditions.checkState;
import static owl.logic.propositional.PropositionalFormula.Conjunction;
import static owl.logic.propositional.PropositionalFormula.Disjunction;
import static owl.logic.propositional.PropositionalFormula.Negation;
import static owl.logic.propositional.PropositionalFormula.Variable;

import com.google.common.collect.BoundType;
import com.google.common.collect.Range;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import javax.annotation.Nonnegative;
import owl.automaton.edge.Edge;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;

/**
 * Represents a generalized Rabin condition, a disjunction of pairs, each requiring one {@code Fin}
 * set to be seen only finitely often and all of its {@code Inf} sets to be seen infinitely often.
 *
 * <p>As in the HOA format, the indices are monotonically increasing, each used for exactly one
 * {@code Fin} or {@code Inf} atom of one pair. The class is sealed and permits only {@link
 * RabinAcceptance}, the special case in which every pair has a single {@code Inf} set. See {@link
 * EmersonLeiAcceptance} for the hierarchy of the normal forms and {@link OmegaAcceptanceCast} for
 * the casts between them.
 */
public sealed class GeneralizedRabinAcceptance extends EmersonLeiAcceptance
  permits RabinAcceptance {

  /**
   * Contains the pairs of this condition in the order in which they use the acceptance sets: the
   * {@code Fin} index of a pair is the index immediately after the last index of the previous pair,
   * so the pairs cover the acceptance sets without a gap.
   *
   * <p>The list is immutable.
   */
  protected final List<RabinPair> pairs;

  GeneralizedRabinAcceptance(List<RabinPair> pairs) {
    super(validate(pairs));
    this.pairs = List.copyOf(pairs);
    assert pairs == this.pairs
      : "List.copyOf() created a copy, but pairs should have been already immutable.";
  }

  private static int validate(List<RabinPair> pairs) {
    int count = 0;

    // Count sets and check consistency.
    for (RabinPair pair : pairs) {
      checkArgument(count == pair.finIndex);
      checkArgument(pair.finIndex <= pair.infIndex);
      count += pair.infSetCount() + 1;
    }

    return count;
  }

  @Override
  public Optional<ImmutableBitSet> acceptingSet() {
    if (pairs.isEmpty()) {
      return Optional.empty();
    }

    BitSet set = new BitSet();
    pairs.get(0).forEachInfSet(set::set);
    return Optional.of(ImmutableBitSet.copyOf(set));
  }

  @Override
  public Optional<ImmutableBitSet> rejectingSet() {
    BitSet set = new BitSet();
    pairs.forEach(x -> set.set(x.finIndex));
    return Optional.of(ImmutableBitSet.copyOf(set));
  }

  /**
   * Creates the generalized Rabin condition over the given pairs.
   *
   * @param pairs
   *     the pairs, ordering their indices as in the HOA format
   * @return a condition with the given pairs
   * @throws IllegalArgumentException
   *     if the first pair does not start at index zero, a pair does not directly follow its
   *     predecessor, or its {@code Fin} index exceeds its {@code Inf} index
   */
  public static GeneralizedRabinAcceptance of(RabinPair... pairs) {
    return of(List.of(pairs));
  }

  /**
   * Creates the generalized Rabin condition over the given pairs.
   *
   * @param pairs
   *     the pairs, ordering their indices as in the HOA format
   * @return a condition with the given pairs
   * @throws IllegalArgumentException
   *     if the first pair does not start at index zero, a pair does not directly follow its
   *     predecessor, or its {@code Fin} index exceeds its {@code Inf} index
   */
  public static GeneralizedRabinAcceptance of(List<RabinPair> pairs) {
    return new GeneralizedRabinAcceptance(List.copyOf(pairs));
  }

  /**
   * Recognizes a generalized Rabin condition in the given expression.
   *
   * <p>The expression has to be a disjunction of conjunctions of positive variables and exactly one
   * negated variable, the {@code Fin} index, over consecutive indices starting at zero. A disjunct
   * without or with several {@code Fin} literals, a repeated {@code Fin} index, a gap between the
   * {@code Fin} index and the first {@code Inf} index, and {@code Inf} indices that are not
   * consecutive are rejected; a disjunct without {@code Inf} literals yields a pair consisting of
   * a {@code Fin} set only.
   *
   * @param expression
   *     a Boolean expression over the acceptance set indices
   * @return the recognized condition, or {@link java.util.Optional#empty()} if the expression is
   *     not a generalized Rabin condition
   */
  public static Optional<? extends GeneralizedRabinAcceptance> ofPartial(
    PropositionalFormula<Integer> expression) {

    SortedMap<Integer, Range<Integer>> rabinPairs = new TreeMap<>();

    for (PropositionalFormula<Integer> dis : PropositionalFormula.disjuncts(expression)) {
      int fin = -1;
      var infSets = new BitSet();

      for (PropositionalFormula<Integer> element : PropositionalFormula.conjuncts(dis)) {

        if (element instanceof Variable<Integer> variable) { // TEMPORAL_INF
          infSets.set(variable.variable());
        } else if (element instanceof Negation<Integer> negation) { // TEMPORAL_FIN
          if (fin != -1) {
            return Optional.empty();
          }

          fin = ((Variable<Integer>) negation.operand()).variable();
        } else {
          return Optional.empty();
        }
      }

      // There is either no fin or it is already used.
      if (fin < 0 || rabinPairs.containsKey(fin)) {
        return Optional.empty();
      }

      int lower = infSets.nextSetBit(0);
      int upper = infSets.previousSetBit(infSets.length());

      // Range is empty.
      if (lower == -1) {
        rabinPairs.put(fin, Range.closedOpen(fin + 1, fin + 1));
      } else { // Range contains at least one element.
        // Range not continuous.
        if (infSets.cardinality() != (upper + 1) - lower) {
          return Optional.empty();
        }

        rabinPairs.put(fin, Range.closedOpen(lower, upper + 1));
      }
    }

    Builder builder = new Builder();
    int setCount = 0;

    for (Map.Entry<Integer, Range<Integer>> entry : rabinPairs.entrySet()) {
      int fin = entry.getKey();
      Range<Integer> infs = entry.getValue();

      assert infs.lowerBoundType() == BoundType.CLOSED && infs.upperBoundType() == BoundType.OPEN;
      if (fin != setCount || infs.lowerEndpoint() != fin + 1) {
        return Optional.empty();
      }

      setCount = infs.upperEndpoint();
      builder.add(infs.upperEndpoint() - infs.lowerEndpoint());
    }

    return Optional.of(builder.build());
  }

  @Override
  public PropositionalFormula<Integer> lazyBooleanExpression() {
    return Disjunction.of(
      pairs.stream().map(RabinPair::booleanExpression).toList());
  }

  @Override
  public String name() {
    return "generalized-Rabin";
  }

  @Override
  public List<Object> nameExtra() {
    // <pair_count> <inf_pairs_of_1> <inf_pairs_of_2> <...>
    List<Object> extra = new ArrayList<>(pairs.size() + 1);
    extra.add(pairs.size());

    for (RabinPair pair : pairs) {
      extra.add(pair.infSetCount());
    }

    return extra;
  }

  /**
   * Returns an unmodifiable view of the pair collection.
   *
   * @return the Rabin pairs of this condition
   */
  public List<RabinPair> pairs() {
    return pairs;
  }

  /**
   * Creates a condition without the acceptance sets satisfying {@code predicate}, shifting the
   * remaining indices down so that they stay consecutive.
   *
   * <p>A pair is dropped entirely when its {@code Fin} index is removed, otherwise only its removed
   * {@code Inf} indices vanish.
   *
   * @param predicate
   *     tests whether the index of an acceptance set is to be removed
   * @return a condition over the remaining indices, of type {@link
   *     owl.automaton.acceptance.RabinAcceptance} if every remaining pair has a single {@code Inf}
   *     set
   */
  public GeneralizedRabinAcceptance filter(IntPredicate predicate) {
    List<RabinPair> newPairs = new ArrayList<>(pairs.size());
    int removedIndices = 0;

    for (RabinPair pair : pairs) {
      if (predicate.test(pair.finIndex)) {
        removedIndices += pair.infSetCount() + 1;
      } else {
        int removedInfIndices = 0;

        for (int i = pair.finIndex + 1; i <= pair.infIndex; i++) {
          if (predicate.test(i)) {
            removedInfIndices++;
          }
        }

        assert pair.finIndex >= removedIndices;
        assert pair.infIndex >= removedIndices + removedInfIndices;

        newPairs.add(new RabinPair(pair.finIndex - removedIndices,
          pair.infIndex - (removedIndices + removedInfIndices)));
        removedIndices += removedInfIndices;
      }
    }

    if (newPairs.stream().allMatch(x -> x.infSetCount() == 1)) {
      return RabinAcceptance.of(newPairs);
    }

    return GeneralizedRabinAcceptance.of(newPairs);
  }

  // All indices in the interval ]finIndex, infIndex] are considered inf.
  /**
   * One pair of a generalized Rabin condition, given by the index of its {@code Fin} set and the
   * highest index of its {@code Inf} sets.
   *
   * <p>All indices in the interval {@code (finIndex, infIndex]} are {@code Inf} indices of the
   * pair, so a pair may have no {@code Inf} set at all and then only requires its {@code Fin} set
   * to be seen finitely often. Pairs are immutable and compared lexicographically by their two
   * indices.
   */
  public record RabinPair(@Nonnegative int finIndex, @Nonnegative int infIndex)
    implements Comparable<RabinPair> {

    /**
     * Creates the pair over the given indices.
     *
     * @param finIndex
     *     the index of the {@code Fin} set
     * @param infIndex
     *     the highest index of the {@code Inf} sets of the pair
     * @throws IllegalArgumentException
     *     if an index is negative or {@code infIndex} is smaller than {@code finIndex}
     */
    public RabinPair {
      checkArgument(finIndex >= 0);
      checkArgument(infIndex >= finIndex);
    }

    /**
     * Creates the pair over the given {@code Fin} index and a single {@code Inf} set.
     *
     * @param finIndex
     *     the index of the {@code Fin} set
     * @return a pair whose {@code Inf} index is {@code finIndex + 1}
     */
    public static RabinPair of(@Nonnegative int finIndex) {
      return ofGeneralized(finIndex, 1);
    }

    /**
     * Creates the pair over the given {@code Fin} index and the requested number of consecutive
     * {@code Inf} sets.
     *
     * @param finIndex
     *     the index of the {@code Fin} set
     * @param infSets
     *     the number of {@code Inf} sets, may be zero
     * @return a pair ending at index {@code finIndex + infSets}
     */
    public static RabinPair ofGeneralized(@Nonnegative int finIndex, @Nonnegative int infSets) {
      return new RabinPair(finIndex, finIndex + infSets);
    }

    /**
     * Tests whether the given set of indices contains the {@code Fin} index or an {@code Inf} index
     * of this pair.
     *
     * @param indices
     *     the set of indices to test
     * @return true if the set intersects the indices of this pair
     */
    public boolean contains(ImmutableBitSet indices) {
      return !indices.copyInto(new BitSet()).get(finIndex, infIndex + 1).isEmpty();
    }

    /**
     * Tests whether the given edge carries the {@code Fin} index or an {@code Inf} index of this
     * pair.
     *
     * @param edge
     *     the edge to test
     * @return true if the colors of the edge intersect the indices of this pair
     */
    public boolean contains(Edge<?> edge) {
      return edge.colours().contains(finIndex) || containsInfinite(edge);
    }

    /**
     * Tests whether the given edge carries an {@code Inf} index of this pair.
     *
     * @param edge
     *     the edge to test
     * @return true if the colors of the edge contain an {@code Inf} index of this pair
     */
    public boolean containsInfinite(Edge<?> edge) {
      for (int i = finIndex + 1; i <= infIndex; i++) {
        if (edge.colours().contains(i)) {
          return true;
        }
      }

      return false;
    }

    /**
     * Passes the {@code Fin} index and every {@code Inf} index of this pair to the given action.
     *
     * @param action
     *     the consumer receiving the indices
     */
    public void forEachIndex(IntConsumer action) {
      action.accept(finIndex);
      forEachInfSet(action);
    }

    /**
     * Passes every {@code Inf} index of this pair to the given action, in increasing order.
     *
     * @param action
     *     the consumer receiving the indices
     */
    public void forEachInfSet(IntConsumer action) {
      for (int i = finIndex + 1; i <= infIndex; i++) {
        action.accept(i);
      }
    }

    private PropositionalFormula<Integer> booleanExpression() {
      List<PropositionalFormula<Integer>> conjuncts = new ArrayList<>();

      conjuncts.add(Negation.of(Variable.of(finIndex)));
      for (int index = finIndex + 1; index <= infIndex; index++) {
        conjuncts.add(Variable.of(index));
      }

      return Conjunction.of(conjuncts);
    }

    /**
     * Returns the index of the {@code Fin} set of this pair.
     *
     * @return the {@code Fin} index
     */
    @Nonnegative
    public int finSet() {
      return finIndex;
    }

    /**
     * Returns the index of the {@code number}-th {@code Inf} set of this pair, counted from zero.
     *
     * <p>The bound is checked by an {@code assert} and therefore disabled in production.
     *
     * @param number
     *     the position of the {@code Inf} set within the pair
     * @return the index of that {@code Inf} set
     */
    @Nonnegative
    public int infSet(int number) {
      assert finIndex + number < infIndex;
      return finIndex + 1 + number;
    }

    /**
     * Returns the number of {@code Inf} sets of this pair.
     *
     * @return the number of {@code Inf} sets, zero for a pair consisting of a {@code Fin} set only
     */
    @Nonnegative
    public int infSetCount() {
      return infIndex - finIndex;
    }

    /**
     * Tests whether this pair has at least one {@code Inf} set.
     *
     * @return true if {@link #infSetCount()} is positive
     */
    public boolean hasInfSet() {
      return infSetCount() > 0;
    }

    /**
     * Returns the indices of the {@code Inf} sets of this pair, in increasing order.
     *
     * @return a stream over the {@code Inf} indices of this pair
     */
    public IntStream infSetStream() {
      return IntStream.rangeClosed(finIndex + 1, infIndex);
    }

    /**
     * Tests whether the given index is an {@code Inf} index of this pair.
     *
     * @param i
     *     the index to test
     * @return true if {@code i} is greater than the {@code Fin} index and at most the highest
     *     {@code Inf} index
     */
    public boolean isInfinite(int i) {
      return finIndex < i && i <= infIndex;
    }

    /**
     * Returns the index of the only {@code Inf} set of this pair.
     *
     * @return the {@code Inf} index
     * @throws IllegalStateException
     *     if this pair has no or more than one {@code Inf} set
     */
    public int infSet() {
      checkState(infSetCount() == 1);
      return infIndex;
    }

    @Override
    public String toString() {
      return "(" + finIndex + ", " + infIndex + ')';
    }

    /**
     * Orders two pairs by their {@code Fin} index and then by their {@code Inf} index.
     *
     * @param o
     *     the pair to compare this one to
     * @return a negative value if this pair starts at a smaller {@code Fin} index, or at an equal
     *     one ends at a smaller {@code Inf} index
     */
    @Override
    public int compareTo(RabinPair o) {
      return Comparator.comparingInt((RabinPair x) -> x.finIndex)
        .thenComparingInt((RabinPair x) -> x.infIndex)
        .compare(this, o);
    }
    
    @Override
    public boolean equals(Object o) {
      return this == o
        || o instanceof RabinPair that && finIndex == that.finIndex && infIndex == that.infIndex;
    }

    @Override
    public int hashCode() {
      return 31 * (31 + finIndex) + infIndex;
    }
  }

  /**
   * Builds a generalized Rabin condition pair by pair, allocating consecutive acceptance set
   * indices starting at zero.
   *
   * <p>The builder is mutable and not intended for reuse after {@link #build()}.
   */
  public static final class Builder {
    private final List<RabinPair> pairs = new ArrayList<>();
    private int sets = 0;

    /**
     * Appends a pair with the given number of {@code Inf} sets directly after the indices used so
     * far.
     *
     * @param infSets
     *     the number of {@code Inf} sets of the new pair
     * @return the newly created pair
     */
    public RabinPair add(@Nonnegative int infSets) {
      RabinPair pair = new RabinPair(sets, sets + infSets);
      pairs.add(pair);
      sets += 1 + infSets;
      return pair;
    }

    /**
     * Creates the condition over the pairs added so far.
     *
     * @return a generalized Rabin condition with the added pairs
     */
    public GeneralizedRabinAcceptance build() {
      return of(pairs);
    }
  }
}
