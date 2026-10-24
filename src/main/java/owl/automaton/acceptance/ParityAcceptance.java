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

import static owl.logic.propositional.PropositionalFormula.Conjunction;
import static owl.logic.propositional.PropositionalFormula.Disjunction;
import static owl.logic.propositional.PropositionalFormula.Negation;
import static owl.logic.propositional.PropositionalFormula.Variable;
import static owl.logic.propositional.PropositionalFormula.constant;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nonnegative;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;

/**
 * Represents a parity condition, an acceptance condition that inspects the priorities of the colors
 * seen infinitely often and accepts according to the {@link Parity} it was created for.
 *
 * <p>An automaton parametrized by a condition type is guaranteed that condition, and a subclass
 * guarantees a weaker one, so an automaton can be handed to code requiring any of the conditions
 * that its own one implies, and a construction declares its guarantee through the bound of its type
 * parameter. The normal forms do not line up by inheritance alone: a generalized Rabin condition
 * and a parity condition are siblings in the hierarchy and no subclass relation between them
 * exists, so {@link owl.automaton.acceptance.OmegaAcceptanceCast} rewrites both the condition and
 * the colors of an automaton when another view is requested.
 *
 * <p>The class is final and the number of acceptance sets is the number of priorities, ranging from
 * zero to just below {@link #acceptanceSets()}. Since {@link AllAcceptance} and {@link
 * BuchiAcceptance} belong to another branch of the hierarchy, {@link OmegaAcceptanceCast} is needed
 * to view an automaton with one of them as a parity automaton.
 */
public final class ParityAcceptance extends EmersonLeiAcceptance {
  private final Parity parity;

  /**
   * Creates the parity condition over the given number of priorities.
   *
   * @param colours
   *     the number of priorities, i.e., acceptance sets
   * @param parity
   *     the variant of the condition deciding which priorities are accepting
   * @throws IllegalArgumentException
   *     if {@code colours} is negative
   */
  public ParityAcceptance(@Nonnegative int colours, Parity parity) {
    super(colours);
    this.parity = parity;
  }

  @Override
  public String name() {
    return "parity";
  }

  @Override
  public List<Object> nameExtra() {
    return List.of(parity.maxString(), parity.evenString(), acceptanceSets());
  }

  @Override
  public Optional<ImmutableBitSet> acceptingSet() {
    if (parity.even()) {
      return acceptanceSets() <= 0
        ? Optional.empty()
        : Optional.of(ImmutableBitSet.of(0));
    } else {
      return acceptanceSets() <= 1
        ? Optional.empty()
        : Optional.of(ImmutableBitSet.of(1));
    }
  }

  @Override
  public Optional<ImmutableBitSet> rejectingSet() {
    if (parity.even()) {
      return acceptanceSets() <= 1
        ? Optional.empty()
        : Optional.of(ImmutableBitSet.of(1));
    } else {
      return acceptanceSets() <= 0
        ? Optional.empty()
        : Optional.of(ImmutableBitSet.of(0));
    }
  }

  /**
   * Returns the variant of the parity condition.
   *
   * @return the parity of this condition
   */
  public Parity parity() {
    return parity;
  }

  /**
   * Creates a condition over the same number of priorities but the given parity.
   *
   * @param parity
   *     the parity of the new condition
   * @return a new parity condition
   */
  public ParityAcceptance withParity(Parity parity) {
    return new ParityAcceptance(acceptanceSets(), parity);
  }

  /**
   * Creates the parity condition that rejects exactly the runs this condition accepts, by flipping
   * even and odd.
   *
   * <p>The number of priorities is unchanged.
   *
   * @return the complementing parity condition
   */
  public ParityAcceptance complement() {
    return new ParityAcceptance(acceptanceSets(), parity.flipEven());
  }

  /**
   * Tests whether a run that never uses a color is accepting, which is the case for {@link
   * Parity#MIN_EVEN} and {@link Parity#MAX_ODD}.
   *
   * @return true if the empty set of indices is accepting
   */
  public boolean emptyIsAccepting() {
    return parity == Parity.MIN_EVEN || parity == Parity.MAX_ODD;
  }

  @Override
  protected PropositionalFormula<Integer> lazyBooleanExpression() {
    if (acceptanceSets() == 0) {
      return constant(emptyIsAccepting());
    }

    PropositionalFormula<Integer> exp;

    if (parity.max()) {
      exp = mkColor(0);
      for (int i = 1; i < acceptanceSets(); i++) {
        exp = isAccepting(i) ? Disjunction.of(mkColor(i), exp) : Conjunction.of(mkColor(i), exp);
      }
    } else {
      exp = mkColor(acceptanceSets() - 1);
      for (int i = acceptanceSets() - 2; i >= 0; i--) {
        exp = isAccepting(i) ? Disjunction.of(mkColor(i), exp) : Conjunction.of(mkColor(i), exp);
      }
    }

    return exp;
  }

  private PropositionalFormula<Integer> mkColor(int priority) {
    return isAccepting(priority)
      ? Variable.of(priority)
      : Negation.of(Variable.of(priority));
  }

  /**
   * Tests whether a run whose deciding priority is the given one satisfies this condition.
   *
   * @param priority
   *     the priority seen infinitely often
   * @return true if the priority is accepting for the parity of this condition
   */
  public boolean isAccepting(int priority) {
    return parity.isAccepting(priority);
  }

  /**
   * Creates a condition with the same parity over the given number of priorities.
   *
   * @param colours
   *     the number of priorities of the new condition
   * @return a new parity condition
   * @throws IllegalArgumentException
   *     if {@code colours} is negative
   */
  public ParityAcceptance withAcceptanceSets(@Nonnegative int colours) {
    return new ParityAcceptance(colours, parity);
  }

  /**
   * Tests whether the given object is a parity condition with the same number of acceptance sets
   * and the same parity variant.
   *
   * <p>The Boolean expression is derived from these two and is therefore not compared.
   *
   * @param o
   *     the object to compare this condition to
   * @return true if {@code o} is a parity condition equal to this one
   */
  @Override
  public boolean equals(Object o) {
    return o instanceof ParityAcceptance that
      && acceptanceSets() == that.acceptanceSets() && parity == that.parity;
  }

  /**
   * Returns the hash code derived from the number of acceptance sets and the parity variant,
   * consistent with {@link #equals(Object)}.
   *
   * @return the hash code of this condition
   */
  @Override
  public int hashCode() {
    return (31 * (31 + acceptanceSets())) + parity.hashCode();
  }

  /**
   * The variant of a parity condition, determined by whether the highest or the lowest priority
   * seen infinitely often decides acceptance and whether even or odd priorities are accepting.
   *
   * <p>Flipping the parity of the accepting priorities yields the condition rejecting exactly the
   * runs the original one accepts, which is what {@link ParityAcceptance#complement()} does,
   * whereas flipping the inspected end of the priority range does not complement a condition.
   */
  @SuppressWarnings("MethodReturnAlwaysConstant")
  public enum Parity {
    /**
     * The variant accepting when the lowest priority seen infinitely often is even.
     */
    MIN_EVEN,

    /**
     * The variant accepting when the lowest priority seen infinitely often is odd.
     */
    MIN_ODD,

    /**
     * The variant accepting when the highest priority seen infinitely often is even.
     */
    MAX_EVEN,

    /**
     * The variant accepting when the highest priority seen infinitely often is odd.
     */
    MAX_ODD;

    /**
     * Returns the parity variant described by the two flags.
     *
     * @param max
     *     true if the highest rather than the lowest priority decides acceptance
     * @param even
     *     true if even rather than odd priorities are accepting
     * @return the corresponding parity variant
     */
    @SuppressWarnings("BooleanParameter")
    public static Parity of(boolean max, boolean even) {
      if (max && even) {
        return MAX_EVEN;
      }

      if (max) {
        return MAX_ODD;
      }

      if (even) {
        return MIN_EVEN;
      }

      return MIN_ODD;
    }

    /**
     * Returns the parity variant that inspects the other end of the priority range.
     *
     * @return this variant with {@link #max()} inverted
     */
    public Parity flipMax() {
      return switch (this) {
        case MIN_ODD -> MAX_ODD;
        case MIN_EVEN -> MAX_EVEN;
        case MAX_EVEN -> MIN_EVEN;
        case MAX_ODD -> MIN_ODD;
      };
    }

    /**
     * Returns the parity variant that accepts the other priority parity.
     *
     * @return this variant with {@link #even()} inverted
     */
    public Parity flipEven() {
      return switch (this) {
        case MIN_ODD -> MIN_EVEN;
        case MIN_EVEN -> MIN_ODD;
        case MAX_EVEN -> MAX_ODD;
        case MAX_ODD -> MAX_EVEN;
      };
    }

    /**
     * Tests whether even priorities are accepting.
     *
     * @return true for {@link #MIN_EVEN} and {@link #MAX_EVEN}
     */
    public boolean even() {
      return equals(MIN_EVEN) || equals(MAX_EVEN);
    }

    /**
     * Tests whether the highest rather than the lowest priority seen infinitely often decides
     * acceptance.
     *
     * @return true for {@link #MAX_EVEN} and {@link #MAX_ODD}
     */
    public boolean max() {
      return equals(MAX_EVEN) || equals(MAX_ODD);
    }

    /**
     * Returns {@code even} or {@code odd}, the name of this parity as used by the HOA output.
     *
     * @return the string describing {@link #even()}
     */
    public String evenString() {
      return even() ? "even" : "odd";
    }

    /**
     * Returns {@code max} or {@code min}, the name of this parity as used by the HOA output.
     *
     * @return the string describing {@link #max()}
     */
    public String maxString() {
      return max() ? "max" : "min";
    }

    /**
     * Tests whether a priority of this parity variant is an accepting one.
     *
     * <p>The end of the priority range the variant inspects, {@link #max()}, does not influence
     * which priorities are accepting.
     *
     * @param priority
     *     the priority a run reaches infinitely often
     * @return true if the parity of {@code priority} agrees with {@link #even()}
     */
    public boolean isAccepting(int priority) {
      return priority % 2 == 0 ^ !even();
    }
  }
}
