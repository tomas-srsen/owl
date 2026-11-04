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

package owl.ltl.robust;

import com.google.auto.value.AutoValue;
import java.util.List;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;
import owl.ltl.BooleanConstant;
import owl.ltl.Formula;

/**
 * An immutable quadruple of LTL formulas that represents a formula of robust linear temporal logic.
 *
 * <p>An rLTL formula is evaluated in the five truth values of {@link Robustness}, and the split of
 * a formula {@code phi} collects the four LTL formulas {@code G phi}, {@code FG phi}, {@code GF
 * phi} and {@code F phi} that express that the value of {@code phi} is at least the corresponding
 * value; the least value is witnessed by the negation of the last component. The components are
 * obtained componentwise for the constants, the literals, the conjunction, the disjunction and
 * the operators {@code X} and {@code F}, and by the rules of robust LTL for the robust {@code G}:
 * over a split with the components {@code phi_G}, {@code phi_FG}, {@code phi_GF} and {@code
 * phi_F}, the robust {@code G phi} has the components {@code G phi_G}, {@code F G phi_FG}, {@code
 * G F phi_GF} and {@code F phi_F}. The negation and the implication combine all four components
 * of their operands whenever an operand involves the robust {@code G}.
 *
 * <p>Apart from the four components, a split carries a package-private flag that records whether
 * its four components coincide, so that the split can be read as one ordinary LTL formula and the
 * classical translation rules apply. Every split obtained without an occurrence of the robust
 * {@code G} operator carries the flag. Equality and hash code of two splits take the flag into
 * account, whereas {@link #all()} and {@link #toString()} report the components only.
 */
@AutoValue
public abstract class Split {

  /**
   * The split of the rLTL constant that is true in every truth value, i.e., all four components are
   * {@code true}.
   */
  public static final Split TRUE = of(BooleanConstant.TRUE, true);

  /**
   * The split of the rLTL constant that is false in every truth value, i.e., all four components
   * are {@code false}.
   */
  public static final Split FALSE = of(BooleanConstant.FALSE, true);


  /**
   * Returns the component of the greatest truth value, printed as {@code G}.
   */
  public abstract Formula always();

  /**
   * Returns the component of the second greatest truth value, printed as {@code FG}.
   */
  public abstract Formula eventuallyAlways();

  /**
   * Returns the component of the third greatest truth value, printed as {@code GF}.
   */
  public abstract Formula infinitelyOften();

  /**
   * Returns the component of the least truth value, printed as {@code F}.
   */
  public abstract Formula eventually();

  abstract boolean grFree();

  static Split of(Formula formula, boolean grFree) {
    return new AutoValue_Split(formula, formula, formula, formula, grFree);
  }

  static Split of(Formula first, Formula second, Formula third, Formula fourth,
    boolean grFree) {
    return new AutoValue_Split(first, second, third, fourth, grFree);
  }

  /**
   * Creates a binary operator that applies the given formula constructor to the components of two
   * splits that occupy the same position.
   *
   * <p>The result carries the flag if both operands do.
   *
   * @param formulaCombiner
   *     the operator combining the two formulas that occupy one position
   * @return the pointwise combination of two splits
   */
  public static BinaryOperator<Split> combiner(BinaryOperator<Formula> formulaCombiner) {
    return (one, other) -> of(formulaCombiner.apply(one.always(), other.always()),
      formulaCombiner.apply(one.eventuallyAlways(), other.eventuallyAlways()),
      formulaCombiner.apply(one.infinitelyOften(), other.infinitelyOften()),
      formulaCombiner.apply(one.eventually(), other.eventually()),
      one.grFree() && other.grFree());
  }


  /**
   * Applies the given function to every one of the four components.
   *
   * @param map
   *     the function applied to every component
   * @return the split over the mapped components, carrying the flag of this split
   */
  public Split map(UnaryOperator<Formula> map) {
    return map(map, grFree());
  }

  /**
   * Applies the given function to every one of the four components and replaces the flag of the
   * result.
   *
   * @param map
   *     the function applied to every component
   * @param grFree
   *     the flag recording whether the four components of the result coincide
   * @return the split over the mapped components, carrying the given flag
   */
  public Split map(UnaryOperator<Formula> map, boolean grFree) {
    return of(map.apply(always()), map.apply(eventuallyAlways()), map.apply(infinitelyOften()),
      map.apply(eventually()), grFree);
  }


  /**
   * Returns the four components of this split, ordered from the greatest truth value to the least
   * one.
   *
   * @return the immutable list consisting of {@link #always()}, {@link #eventuallyAlways()}, {@link
   *     #infinitelyOften()} and {@link #eventually()}
   */
  public List<Formula> all() {
    return List.of(always(), eventuallyAlways(), infinitelyOften(), eventually());
  }

  /**
   * Returns the LTL formula expressing that this split attains at least the given robustness level.
   *
   * <p>The four strongest levels are witnessed by their component, the level {@link
   * Robustness#NEVER} by the negation of the component of the least truth value.
   *
   * @param level
   *     the robustness level to read off this split
   * @return the requirement of the given level
   */
  public Formula get(Robustness level) {
    switch (level) {
      case ALWAYS:
        return always();
      case EVENTUALLY_ALWAYS:
        return eventuallyAlways();
      case INFINITELY_OFTEN:
        return infinitelyOften();
      case EVENTUALLY:
        return eventually();
      case NEVER:
        return eventually().not();
      default:
        throw new AssertionError();
    }
  }

  /**
   * Prints the four components prefixed by {@code G}, {@code FG}, {@code GF} and {@code F}.
   *
   * @return this split as a string
   */
  @Override
  public String toString() {
    return "G: " + always() + " FG: " + eventuallyAlways() + " GF: " + infinitelyOften()
      + " F: " + eventually();
  }
}
