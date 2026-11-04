/*
 * Copyright (C) 2018, 2022  (Salomon Sickert)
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

import com.google.common.base.Preconditions;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import owl.bdd.Factories;
import owl.collections.Collections3;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.EquivalenceClass;
import owl.ltl.FOperator;
import owl.ltl.Fixpoint;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.LtlLanguageExpressible;
import owl.ltl.SyntacticFragment;
import owl.ltl.SyntacticFragments;
import owl.translations.canonical.DeterministicConstructions;

// TODO: migrate to record / AutoValue.
/**
 * Result of evaluating one asymmetric fixpoint selection in the canonical limit.
 *
 * <p>The selected greatest fixpoints are rewritten and partitioned according to the fragment they
 * fall into: safety, G-co-safety, and GF-co-safety. The conjunction of all three parts describes
 * the language of the selection, which {@link #deterministicAutomata} realizes as a safety
 * automaton over the first part, tracked co-safety obligations for the second, and a generalized
 * Büchi automaton for the single-step conjuncts of the third. A selection whose parts are
 * inconsistent evaluates to no object at all.
 */
public final class AsymmetricEvaluatedFixpoints
    implements Comparable<AsymmetricEvaluatedFixpoints>, LtlLanguageExpressible {

  /**
   * The selection that was evaluated.
   */
  public final Fixpoints fixpoints;

  /**
   * The selected greatest fixpoints that are safety formulas.
   */
  public final Set<GOperator> gSafety;
  /**
   * The selected greatest fixpoints that are G-co-safety formulas.
   */
  public final Set<GOperator> gCoSafety;
  /**
   * The selected greatest fixpoints that are GF-co-safety formulas.
   */
  public final Set<GOperator> gfCoSafety;

  /**
   * The canonical limit class describing the language of the selection.
   */
  public final EquivalenceClass language;

  private AsymmetricEvaluatedFixpoints(Fixpoints fixpoints, Set<GOperator> gSafety,
      Set<GOperator> gCoSafety, Set<GOperator> gfCoSafety, EquivalenceClass language) {

    this.fixpoints = fixpoints;

    this.gSafety = Set.copyOf(gSafety);
    this.gCoSafety = Set.copyOf(gCoSafety);
    this.gfCoSafety = Set.copyOf(gfCoSafety);

    this.language = language;

    assert this.gSafety.stream().allMatch(SyntacticFragments::isSafety);
    assert this.gCoSafety.stream().allMatch(SyntacticFragments::isGCoSafety);
    assert this.gfCoSafety.stream().allMatch(SyntacticFragments::isGfCoSafety);
  }

  /**
   * Evaluates the given asymmetric selection.
   *
   * <p>Every selected greatest fixpoint is rewritten relative to the selection, and the
   * rewritten fixpoints are partitioned into the safety, the G-co-safety, and the GF-co-safety
   * part.
   *
   * @param fixpoints
   *     the asymmetric selection to evaluate, which must contain greatest fixpoints only
   * @param factories
   *     the equivalence-class and valuation factories to evaluate the selection on
   * @return the evaluated selection, or {@code null} if the selection is inconsistent: a
   *     rewritten fixpoint unfolds to {@code false}, no fixpoint survives the rewrite, or the
   *     conjunction of the parts is {@code false}
   * @throws IllegalArgumentException
   *     if {@code fixpoints} contains a least fixpoint
   */
  @Nullable
  public static AsymmetricEvaluatedFixpoints build(Fixpoints fixpoints, Factories factories) {
    Preconditions.checkArgument(fixpoints.leastFixpoints().isEmpty());
    Rewriter.ToCoSafety toCoSafety = new Rewriter.ToCoSafety(fixpoints.greatestFixpoints());
    Set<GOperator> gOperatorsRewritten = new HashSet<>();

    for (Fixpoint.GreatestFixpoint greatestFixpoint : fixpoints.greatestFixpoints()) {
      GOperator gOperator = (GOperator) greatestFixpoint;
      Formula operand = gOperator.operand().substitute(toCoSafety);

      // Skip trivial formulas
      if (BooleanConstant.FALSE.equals(operand)) {
        return null;
      }

      if (BooleanConstant.TRUE.equals(operand)) {
        continue;
      }

      Formula gOperatorRewritten = GOperator.of(operand);

      if (gOperatorRewritten instanceof Conjunction) {
        gOperatorRewritten.operands.forEach(x -> gOperatorsRewritten.add((GOperator) x));
      } else {
        gOperatorsRewritten.add((GOperator) gOperatorRewritten);
      }
    }

    Set<GOperator> gSafety = new HashSet<>();
    Set<GOperator> gCoSafety = new HashSet<>();
    Set<GOperator> gfCoSafety = new HashSet<>();

    for (GOperator gOperator : gOperatorsRewritten) {
      if (SyntacticFragments.isSafety(gOperator)) {
        gSafety.add(gOperator);
      } else if (gOperator.operand() instanceof FOperator) {
        gfCoSafety.add(gOperator);
      } else {
        gCoSafety.add(gOperator);
      }
    }

    var language = factories.eqFactory.of(
            Conjunction.of(
                Stream.of(gSafety, gCoSafety, gfCoSafety).flatMap(Collection::stream)))
        .unfold();

    if (language.isFalse() || gOperatorsRewritten.isEmpty()) {
      return null;
    }

    return new AsymmetricEvaluatedFixpoints(fixpoints, gSafety, gCoSafety, gfCoSafety, language);
  }

  /**
   * Compares two selections by the fixpoints they were built from, and then by their safety,
   * co-safety and GF-co-safety parts in that order.
   *
   * @param that
   *     the selection to compare this one to
   * @return a negative value, zero or a positive value as this selection is smaller than, equal to
   *     or greater than {@code that}
   */
  @Override
  public int compareTo(AsymmetricEvaluatedFixpoints that) {
    int comparison = fixpoints.compareTo(that.fixpoints);

    if (comparison != 0) {
      return comparison;
    }

    comparison = Collections3.compare(gSafety, that.gSafety);

    if (comparison != 0) {
      return comparison;
    }

    comparison = Collections3.compare(gCoSafety, that.gCoSafety);

    if (comparison != 0) {
      return comparison;
    }

    return Collections3.compare(gfCoSafety, that.gfCoSafety);
  }

  /**
   * Tests whether the given object was built from the same fixpoints and split into the same three
   * parts.
   *
   * <p>The language of the selection follows from its parts and is not compared.
   *
   * @param o
   *     the object to compare this selection to
   * @return true if {@code o} is a selection equal to this one
   */
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (!(o instanceof AsymmetricEvaluatedFixpoints)) {
      return false;
    }

    AsymmetricEvaluatedFixpoints that = (AsymmetricEvaluatedFixpoints) o;
    return fixpoints.equals(that.fixpoints)
        && gSafety.equals(that.gSafety)
        && gCoSafety.equals(that.gCoSafety)
        && gfCoSafety.equals(that.gfCoSafety);
  }

  /**
   * Returns the hash code derived from the components that {@link #equals(Object)} compares.
   *
   * @return the hash code of this selection
   */
  @Override
  public int hashCode() {
    return Objects.hash(fixpoints, gSafety, gCoSafety, gfCoSafety);
  }

  /**
   * Returns true if the selection denotes a safety language.
   */
  public boolean isSafety() {
    return gCoSafety.isEmpty() && gfCoSafety.isEmpty();
  }

  /**
   * Returns true if the selection denotes a liveness language.
   */
  public boolean isLiveness() {
    return gSafety.isEmpty() && gCoSafety.isEmpty();
  }

  /**
   * Returns the language of the selection.
   */
  @Override
  public EquivalenceClass language() {
    return language;
  }

  /**
   * Prints the three parts of this selection as sorted sets, followed by the fixpoints it was built
   * from, all in parentheses.
   *
   * @return this selection as a string
   */
  @Override
  public String toString() {
    return String.format("(%s, %s, %s, %s)",
        new TreeSet<>(gSafety), new TreeSet<>(gCoSafety), new TreeSet<>(gfCoSafety), fixpoints);
  }

  // Automata Classes

  /**
   * Builds the deterministic automata witnessing the language of this selection.
   *
   * @param factories
   *     the equivalence-class and valuation factories to build the automata on
   * @param generalized
   *     whether the GF-co-safety automaton may use a generalized Büchi condition
   * @return the safety and, if needed, GF-co-safety automaton of the selection, together with the
   *     co-safety obligations that are tracked as classes
   */
  public AsymmetricEvaluatedFixpoints.DeterministicAutomata deterministicAutomata(
      Factories factories, boolean generalized) {

    var safetyAutomaton = DeterministicConstructions.Safety.of(
        factories, Conjunction.of(gSafety), false);

    var coSafety = gCoSafety.stream()
        .sorted()
        .map(x -> factories.eqFactory.of(x.operand().unfold()))
        .toList();

    var fCoSafety = new ArrayList<EquivalenceClass>();
    var gfCoSafetyAutomaton = (DeterministicConstructions.GfCoSafety) null;

    if (generalized) {
      var fCoSafetySingleStep = new ArrayList<GOperator>();

      gfCoSafety.stream().sorted().forEachOrdered(x -> {
        if (SyntacticFragment.SINGLE_STEP.contains(((FOperator) x.operand()).operand())) {
          fCoSafetySingleStep.add(x);
        } else {
          fCoSafety.add(factories.eqFactory.of(x.operand().unfold()));
        }
      });

      if (coSafety.isEmpty() && fCoSafety.isEmpty() && !fCoSafetySingleStep.isEmpty()) {
        fCoSafety.add(factories.eqFactory.of(fCoSafetySingleStep.remove(0).operand()).unfold());
      }

      if (!fCoSafetySingleStep.isEmpty()) {
        gfCoSafetyAutomaton = DeterministicConstructions.GfCoSafety.of(factories,
            new HashSet<>(fCoSafetySingleStep), true);
      }
    } else {
      gfCoSafety.stream().sorted().forEachOrdered(
          x -> fCoSafety.add(factories.eqFactory.of(x.operand().unfold())));
    }

    assert !safetyAutomaton.initialState().isFalse();
    return new AsymmetricEvaluatedFixpoints
        .DeterministicAutomata(gfCoSafetyAutomaton, safetyAutomaton, coSafety, fCoSafety);
  }

  /**
   * The deterministic automata obtained from a selection, together with the co-safety obligations
   * the limit-deterministic construction tracks directly.
   *
   * <p>The safety automaton recognizes the safety part of the selection; the GF-co-safety
   * automaton, if present, its GF-co-safety conjuncts whose obligation is a single-step formula;
   * and the two lists express the remaining obligations as equivalence classes rather than as
   * automata.
   */
  public static final class DeterministicAutomata {

    /**
     * The automaton recognizing the GF-co-safety conjuncts of the selection whose obligation is a
     * single-step formula, or {@code null} if there is none or the selection was built without
     * the generalized switch.
     */
    @Nullable
    public final DeterministicConstructions.GfCoSafety gfCoSafetyAutomaton;
    /**
     * The automaton recognizing the safety part of the selection.
     */
    public final DeterministicConstructions.Safety safetyAutomaton;

    // Legacy
    /**
     * The co-safety part of the selection: the unfolded operands of the G-co-safety fixpoints, one
     * equivalence class per fixpoint, in increasing order.
     */
    public final List<EquivalenceClass> coSafety;
    /**
     * The GF-co-safety conjuncts that {@link #gfCoSafetyAutomaton} does not recognize, as one
     * unfolded obligation each, in increasing order; with the generalized switch unset this holds
     * all of them.
     */
    public final List<EquivalenceClass> fCoSafety;

    private DeterministicAutomata(
        @Nullable DeterministicConstructions.GfCoSafety gfCoSafetyAutomaton,
        DeterministicConstructions.Safety safetyAutomaton,
        List<EquivalenceClass> coSafety,
        List<EquivalenceClass> fCoSafety) {
      this.gfCoSafetyAutomaton = gfCoSafetyAutomaton;
      this.safetyAutomaton = safetyAutomaton;
      this.coSafety = List.copyOf(coSafety);
      this.fCoSafety = List.copyOf(fCoSafety);
    }
  }
}
