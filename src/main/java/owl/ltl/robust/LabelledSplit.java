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
import java.util.EnumSet;
import java.util.List;
import java.util.function.UnaryOperator;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;

/**
 * A {@link Split} together with the names of the atomic propositions occurring in its four
 * components.
 *
 * <p>Instances are immutable value objects and are created by {@link #of} or obtained from {@link
 * RobustLtlParser#parse(String)}. The accessors package a component and the names into a {@link
 * owl.ltl.LabelledFormula}, dropping trailing names that the component does not use.
 */
@AutoValue
public abstract class LabelledSplit {
  abstract Split split();

  /**
   * Returns the names of the atomic propositions of the components of the underlying split, ordered
   * by index.
   *
   * @return an immutable list of distinct names
   */
  public abstract List<String> variables();

  /**
   * Returns the component of the greatest truth value of the underlying split as a labelled
   * formula.
   *
   * @return the {@code G} component
   */
  public LabelledFormula always() {
    return LabelledFormula.of(split().always(), variables());
  }

  /**
   * Returns the component of the second greatest truth value of the underlying split as a labelled
   * formula.
   *
   * @return the {@code FG} component
   */
  public LabelledFormula eventuallyAlways() {
    return LabelledFormula.of(split().eventuallyAlways(), variables());
  }

  /**
   * Returns the component of the third greatest truth value of the underlying split as a labelled
   * formula.
   *
   * @return the {@code GF} component
   */
  public LabelledFormula infinitelyOften() {
    return LabelledFormula.of(split().infinitelyOften(), variables());
  }

  /**
   * Returns the component of the least truth value of the underlying split as a labelled formula.
   *
   * @return the {@code F} component
   */
  public LabelledFormula eventually() {
    return LabelledFormula.of(split().eventually(), variables());
  }

  /**
   * Combines a split with the names of the atomic propositions of its components.
   *
   * @param split
   *     the split the labelled split is built over
   * @param variables
   *     the names of the atomic propositions of the components, ordered by index
   * @return an immutable labelled split over a copy of the given names
   */
  public static LabelledSplit of(Split split, List<String> variables) {
    return new AutoValue_LabelledSplit(split, List.copyOf(variables));
  }

  /**
   * Constructs the LTL formula that is satisfied exactly by the runs on which the underlying split
   * attains at least one of the given robustness levels.
   *
   * @param robustness
   *     the levels the underlying split should attain at least one of
   * @return the disjunction of the requirements of the given levels, as built by {@link
   *     Robustness#buildFormula}
   */
  public LabelledFormula toLtl(EnumSet<Robustness> robustness) {
    return LabelledFormula.of(Robustness.buildFormula(split(), robustness), variables());
  }

  /**
   * Applies the given function to every component of the underlying split, keeping the names of the
   * atomic propositions.
   *
   * @param map
   *     the function applied to every component of the underlying split
   * @return a labelled split over the mapped components
   */
  public LabelledSplit map(UnaryOperator<Formula> map) {
    return of(split().map(map), variables());
  }

  /**
   * Prints the four components prefixed by {@code G}, {@code FG}, {@code GF} and {@code F},
   * separated by a vertical bar.
   *
   * @return this split as a string
   */
  @Override
  public String toString() {
    return "G: " + always() + " | "
      + "FG: " + eventuallyAlways() + " | "
      + "GF: " + infinitelyOften() + " | "
      + "F: " + eventually();
  }
}
