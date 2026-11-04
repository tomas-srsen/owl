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

package owl.translations.rabinizer;

import com.google.auto.value.AutoValue;

/**
 * Options controlling the Rabinizer construction; instances are created by {@link #of}.
 */
@AutoValue
public abstract class RabinizerConfiguration {
  /**
   * Returns whether the master and the monitor automata keep their states unfolded, i.e., whether
   * the temporal step is applied to the unfolded state and the successor is unfolded before it is
   * stored, instead of unfolding a state on the fly for each step. The unfolding of a monitor
   * state leaves the {@code G} operators folded, since they are the object being monitored.
   */
  public abstract boolean eager();

  /**
   * Returns whether the {@code G} subformulas relevant to a master state are read off its support,
   * instead of collecting the {@code G} subformulas of all its temporal operators.
   */
  public abstract boolean supportBasedRelevantFormulaAnalysis();

  /**
   * Returns whether strongly connected components of the master automaton whose acceptance does not
   * depend on atoms outside the relevant {@code G} subformulas have all their monitors suspended.
   */
  public abstract boolean suspendableFormulaDetection();

  /**
   * Creates a configuration from the given options.
   *
   * @param eager
   *     whether states are kept unfolded
   * @param supportBasedRelevantFormulaAnalysis
   *     whether relevant {@code G} subformulas are determined by the support of a state
   * @param suspendableFormulaDetection
   *     whether monitors may be suspended on a suspendable component
   * @return the configuration with the given options
   */
  public static RabinizerConfiguration of(
    boolean eager,
    boolean supportBasedRelevantFormulaAnalysis,
    boolean suspendableFormulaDetection) {
    return new AutoValue_RabinizerConfiguration(
      eager,
      supportBasedRelevantFormulaAnalysis,
      suspendableFormulaDetection);
  }
}
