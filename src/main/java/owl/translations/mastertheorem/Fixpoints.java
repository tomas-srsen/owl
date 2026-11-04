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

package owl.translations.mastertheorem;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.collect.Sets;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import owl.ltl.FOperator;
import owl.ltl.Fixpoint;
import owl.ltl.Formula;
import owl.ltl.Formulas;
import owl.ltl.GOperator;
import owl.ltl.MOperator;
import owl.ltl.ROperator;
import owl.ltl.UOperator;
import owl.ltl.WOperator;

/**
 * A selection of fixpoints for the master theorem: a set of least and a set of greatest temporal
 * operators.
 *
 * <p>The selection determines which subformulas are treated as the safety and which as the liveness
 * component of the resulting automaton. {@link Selector} enumerates the selections worth trying for
 * a formula.
 */
@AutoValue
public abstract class Fixpoints implements Comparable<Fixpoints> {

  /**
   * Returns the selected least fixpoints, i.e., the occurrences of F, U, and M.
   */
  public abstract Set<? extends Fixpoint.LeastFixpoint> leastFixpoints();

  /**
   * Returns the selected greatest fixpoints, i.e., the occurrences of G, R, and W.
   */
  public abstract Set<? extends Fixpoint.GreatestFixpoint> greatestFixpoints();

  /**
   * Creates the selection consisting of the given fixpoints.
   *
   * @param leastFixpoints
   *     the selected occurrences of F, U, and M
   * @param greatestFixpoints
   *     the selected occurrences of G, R, and W
   */
  public static Fixpoints of(Collection<? extends Fixpoint.LeastFixpoint> leastFixpoints,
    Collection<? extends Fixpoint.GreatestFixpoint> greatestFixpoints) {

    return new AutoValue_Fixpoints(
      Set.copyOf(leastFixpoints),
      Set.copyOf(greatestFixpoints));
  }

  /**
   * Creates the selection consisting of the given temporal operators, split according to their
   * fixpoint type.
   *
   * <p>Every given operator must be one of {@code F}, {@code U}, {@code M}, {@code G}, {@code R},
   * or {@code W}: the next-time operator is no fixpoint, and it is only rejected by an assertion,
   * silently landing among the greatest fixpoints otherwise.
   */
  public static Fixpoints of(Collection<? extends Formula.TemporalOperator> fixpoints) {
    Set<Fixpoint.LeastFixpoint> leastFixpoints = new HashSet<>();
    Set<Fixpoint.GreatestFixpoint> greatestFixpoints = new HashSet<>();

    for (Formula.TemporalOperator fixpoint : fixpoints) {
      if (fixpoint instanceof Fixpoint.LeastFixpoint leastFixpoint) {
        leastFixpoints.add(leastFixpoint);
      } else {
        assert fixpoint instanceof Fixpoint.GreatestFixpoint;
        greatestFixpoints.add((Fixpoint.GreatestFixpoint) fixpoint);
      }
    }

    return of(Set.of(leastFixpoints.toArray(Fixpoint.LeastFixpoint[]::new)),
      Set.of(greatestFixpoints.toArray(Fixpoint.GreatestFixpoint[]::new)));
  }

  /**
   * Returns true if the given collection contains every fixpoint of this selection.
   *
   * @param formulas
   *     the temporal operators to search, e.g. the ones occurring in the state of a construction
   */
  public boolean allFixpointsPresent(
    Collection<? extends Formula.TemporalOperator> formulas) {
    Set<Fixpoint> waitingFixpoints = new HashSet<>(leastFixpoints());
    waitingFixpoints.addAll(greatestFixpoints());
    waitingFixpoints.removeAll(formulas);
    return waitingFixpoints.isEmpty();
  }

  /**
   * Compares the union of the selected least and greatest fixpoints with {@link Formulas#compare(
   * Set, Set)}: by size, then by the maximum height of their elements, and then element-wise.
   *
   * @param that
   *     the selection to compare this one to
   * @return a negative value, zero or a positive value as this selection is smaller than, equal to
   *     or greater than {@code that}
   */
  @Override
  public int compareTo(Fixpoints that) {
    return Formulas.compare((Set) this.fixpoints(), (Set) that.fixpoints());
  }

  /**
   * Tests whether the given object selects the same least and the same greatest fixpoints.
   *
   * @param o
   *     the object to compare this selection to
   * @return true if {@code o} selects the same fixpoints
   */
  @Override
  public abstract boolean equals(Object o);

  /**
   * Returns the union of the selected least and greatest fixpoints.
   */
  @Memoized
  public Set<Fixpoint> fixpoints() {
    return Set.copyOf(Sets.union(leastFixpoints(), greatestFixpoints()));
  }

  /**
   * Returns the hash code AutoValue derives from the two selected sets of fixpoints, computed on
   * the first call and stored afterwards.
   *
   * @return the hash code of this selection
   */
  @Memoized
  @Override
  public abstract int hashCode();

  /**
   * Returns the selection with every fixpoint replaced by its F- or G-companion: {@code F a} and
   * {@code a M b} map to {@code F a}, and {@code a U b} to {@code F b}, while {@code G b} and
   * {@code a R b} map to {@code G b}, and {@code a W b} to {@code G a}.
   *
   * <p>Two selections that differ only in the operator binding the same operand have the same
   * simplified form, and a construction keyed by the simplified selection builds the automaton of
   * both only once.
   */
  @Memoized
  public Fixpoints simplified() {
    Set<FOperator> fOperators = new HashSet<>();
    Set<GOperator> gOperators = new HashSet<>();

    leastFixpoints().forEach(x -> {
      if (x instanceof MOperator) {
        fOperators.add(new FOperator(((MOperator) x).leftOperand()));
      } else if (x instanceof UOperator) {
        fOperators.add(new FOperator(((UOperator) x).rightOperand()));
      } else {
        fOperators.add((FOperator) x);
      }
    });

    greatestFixpoints().forEach(x -> {
      if (x instanceof ROperator) {
        gOperators.add(new GOperator(((ROperator) x).rightOperand()));
      } else if (x instanceof WOperator) {
        gOperators.add(new GOperator(((WOperator) x).leftOperand()));
      } else {
        gOperators.add((GOperator) x);
      }
    });

    var simplifiedFixpoints = of(fOperators, gOperators);
    return this.equals(simplifiedFixpoints) ? this : simplifiedFixpoints;
  }
}
