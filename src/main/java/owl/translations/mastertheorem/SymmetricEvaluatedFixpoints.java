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

import com.google.common.collect.Sets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import owl.bdd.Factories;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.EquivalenceClass;
import owl.ltl.FOperator;
import owl.ltl.Fixpoint;
import owl.ltl.Formula;
import owl.ltl.Formulas;
import owl.ltl.GOperator;
import owl.ltl.LtlLanguageExpressible;
import owl.ltl.MOperator;
import owl.ltl.UOperator;
import owl.ltl.XOperator;
import owl.ltl.rewriter.NormalForms;
import owl.ltl.rewriter.SimplifierRepository;
import owl.translations.canonical.DeterministicConstructions;
import owl.translations.canonical.NonDeterministicConstructions;

/**
 * Result of evaluating one symmetric fixpoint selection in the canonical limit.
 *
 * <p>Unlike the asymmetric case both sides are contributed by the selection: every selected least
 * fixpoint yields a GF-co-safety component, collected in {@link #infinitelyOften}, and every
 * selected greatest fixpoint an FG-safety component of the form {@code F G phi}, collected in
 * {@link #almostAlways}. Evaluating a selection may produce several results, since the FG-safety
 * component of each greatest fixpoint is put into disjunctive normal form and every combination of
 * clauses — one per fixpoint — yields one result.
 */
public final class SymmetricEvaluatedFixpoints
    implements Comparable<SymmetricEvaluatedFixpoints>, LtlLanguageExpressible {

  /**
   * The selection that was evaluated.
   */
  public final Fixpoints fixpoints;

  /**
   * The almost-always components of the selection: the {@code F G phi} formulas obtained from the
   * selected greatest fixpoints, which the safety automaton runs on.
   */
  public final Set<FOperator> almostAlways;

  /**
   * The infinitely-often components of the selection: the GF-co-safety formulas obtained from
   * the selected least fixpoints, which the GF-co-safety automaton runs on.
   */
  public final Set<GOperator> infinitelyOften;

  private final EquivalenceClass language;

  private SymmetricEvaluatedFixpoints(
      Fixpoints fixpoints,
      Collection<FOperator> almostAlways,
      Collection<GOperator> infinitelyOften,
      EquivalenceClass language) {
    this.fixpoints = fixpoints;
    this.almostAlways = Set.copyOf(almostAlways);
    this.infinitelyOften = Set.copyOf(infinitelyOften);
    this.language = language;
  }

  /**
   * Evaluates the given selection on the given formula.
   *
   * <p>Every selected least fixpoint contributes a GF-co-safety component and every selected
   * greatest fixpoint one or several FG-safety alternatives. Every fixpoint of the selection must
   * be used by the rewrite, which visits it nested under the fixpoints of the formula; otherwise
   * the selection does not evaluate.
   *
   * @param formula
   *     the formula to evaluate the selection on
   * @param fixpoints
   *     the selection to evaluate
   * @param factories
   *     the equivalence-class and valuation factories to evaluate the selection on
   * @return every combination of almost-always and infinitely-often components the selection
   *     yields, or an empty set if the selection is inconsistent or one of its fixpoints is not
   *     used by the rewrite
   */
  public static Set<SymmetricEvaluatedFixpoints> build(
      Formula formula, Fixpoints fixpoints, Factories factories) {
    var unusedFixpoints = new HashSet<>(fixpoints.fixpoints());
    var toCoSafety = new ExtendedRewriter.ToCoSafety(fixpoints, unusedFixpoints::remove);
    var toSafety = new ExtendedRewriter.ToSafety(fixpoints, unusedFixpoints::remove);

    Set<GOperator> infinitelyOftenFormulas = new HashSet<>();

    for (Fixpoint.LeastFixpoint leastFixpoint : fixpoints.leastFixpoints()) {
      Formula result = GOperator.of(FOperator.of(toCoSafety.apply(leastFixpoint.widen())));
      result = SimplifierRepository.SYNTACTIC_FIXPOINT.apply(result);
      result = SimplifierRepository.PULL_UP_X.apply(result);
      Formula infinitelyOften = unwrapX(result);

      if (infinitelyOften.equals(BooleanConstant.TRUE)) {
        continue;
      }

      // Fixpoints are inconsistent.
      if (infinitelyOften.equals(BooleanConstant.FALSE)) {
        return Set.of();
      }

      for (Set<Formula> clause : NormalForms.toCnf(infinitelyOften)) {
        assert !clause.isEmpty();
        Formula disjunction = Disjunction.of(clause.stream()
            .map(SymmetricEvaluatedFixpoints::unwrapGf));
        assert !(disjunction instanceof BooleanConstant);
        infinitelyOftenFormulas.add(wrapGf(disjunction));
      }
    }

    {
      List<GOperator> sortedInfinitelyOftenFormulas = new ArrayList<>(infinitelyOftenFormulas);
      sortedInfinitelyOftenFormulas.sort(Comparator.reverseOrder());

      for (GOperator gOperator : sortedInfinitelyOftenFormulas) {
        var operand = unwrapGf(gOperator);

        if (operand instanceof Conjunction) {
          for (Formula conjunct : operand.operands) {
            Formula unwrappedConjunct = unwrapX(conjunct);

            if (unwrappedConjunct instanceof FOperator) {
              infinitelyOftenFormulas.removeIf(
                  y -> y.operand().equals(unwrappedConjunct));
            } else if (unwrappedConjunct instanceof UOperator) {
              infinitelyOftenFormulas.removeIf(
                  y -> unwrapGf(y).equals(unwrapX(((UOperator) unwrappedConjunct).rightOperand())));
            } else if (unwrappedConjunct instanceof MOperator) {
              infinitelyOftenFormulas.removeIf(
                  y -> unwrapGf(y).equals(unwrapX(((MOperator) unwrappedConjunct).leftOperand())));
            } else {
              infinitelyOftenFormulas.remove(wrapGf(unwrappedConjunct));
            }
          }
        }
      }
    }

    infinitelyOftenFormulas = Set.of(infinitelyOftenFormulas.toArray(GOperator[]::new));

    List<Set<FOperator>> almostAlwaysFormulasAlternatives = new ArrayList<>();

    for (Fixpoint.GreatestFixpoint greatestFixpoint : fixpoints.greatestFixpoints()) {
      Formula result = FOperator.of(GOperator.of(toSafety.apply(greatestFixpoint.widen())));
      result = SimplifierRepository.SYNTACTIC_FIXPOINT.apply(result);
      result = SimplifierRepository.PULL_UP_X.apply(result);
      Formula almostAlways = unwrapX(result);

      if (almostAlways.equals(BooleanConstant.TRUE)) {
        continue;
      }

      // Fixpoints are inconsistent.
      if (almostAlways.equals(BooleanConstant.FALSE)) {
        return Set.of();
      }

      Set<FOperator> alternatives = new HashSet<>();

      for (Set<Formula> clause : NormalForms.toDnf(almostAlways)) {
        assert !clause.isEmpty();
        Formula conjunction = Conjunction.of(
            clause.stream().map(SymmetricEvaluatedFixpoints::unwrapFg));
        assert !(conjunction instanceof BooleanConstant);
        alternatives.add(wrapFg(conjunction));
      }

      assert !alternatives.isEmpty();
      almostAlwaysFormulasAlternatives.add(alternatives);
    }

    // Detect un-used fixpoint operators outside of a fixpoint scope by examining the top-level
    // formula.
    var toSafetyWithoutGreatestFixpoints
        = new ExtendedRewriter.ToSafety(fixpoints.leastFixpoints(), unusedFixpoints::remove);

    for (Formula.TemporalOperator greatestFixpoint :
        formula.subformulas(Fixpoint.GreatestFixpoint.class::isInstance,
            Formula.TemporalOperator.class::cast)) {
      toSafetyWithoutGreatestFixpoints.apply(greatestFixpoint);
    }

    if (!unusedFixpoints.isEmpty()) {
      return Set.of();
    }

    Set<SymmetricEvaluatedFixpoints> fixpointsSet = new HashSet<>();

    for (List<FOperator> almostAlwaysFormulas
        : Sets.cartesianProduct(almostAlwaysFormulasAlternatives)) {
      var language = Conjunction.of(Stream.concat(
          almostAlwaysFormulas.stream().map(Formula.UnaryTemporalOperator::operand),
          infinitelyOftenFormulas.stream()));
      var languageClazz = factories.eqFactory.of(language.unfold());

      if (languageClazz.isFalse()) {
        continue;
      }

      fixpointsSet.add(new SymmetricEvaluatedFixpoints(fixpoints,
          almostAlwaysFormulas, infinitelyOftenFormulas, languageClazz));
    }

    return fixpointsSet;
  }

  /**
   * Compares two selections by the size of their parts, putting the selections with a large
   * infinitely-often part first and those with a large almost-always part later, and falling back
   * to the fixpoints they were built from.
   *
   * @param that
   *     the selection to compare this one to
   * @return a negative value, zero or a positive value as this selection is smaller than, equal to
   *     or greater than {@code that}
   */
  @Override
  public int compareTo(SymmetricEvaluatedFixpoints that) {
    // Order fixpoints with large infinitelyOften components early.
    int comparison = Formulas.compare(this.infinitelyOften, that.infinitelyOften);

    if (comparison != 0) {
      return -comparison;
    }

    // Order fixpoints with large almostAlways components later.
    comparison = Formulas.compare(this.almostAlways, that.almostAlways);

    if (comparison != 0) {
      return comparison;
    }

    // Original fixpoints are the tie-breaker.
    return this.fixpoints.compareTo(that.fixpoints);
  }

  /**
   * Tests whether the given object was built from the same fixpoints and split into the same two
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

    if (!(o instanceof SymmetricEvaluatedFixpoints)) {
      return false;
    }

    SymmetricEvaluatedFixpoints that = (SymmetricEvaluatedFixpoints) o;
    return fixpoints.equals(that.fixpoints)
        && almostAlways.equals(that.almostAlways)
        && infinitelyOften.equals(that.infinitelyOften);
  }

  /**
   * Returns the hash code derived from the components that {@link #equals(Object)} compares.
   *
   * @return the hash code of this selection
   */
  @Override
  public int hashCode() {
    return Objects.hash(fixpoints, almostAlways, infinitelyOften);
  }

  /**
   * Returns true if the selection contributed no component at all.
   */
  public boolean isEmpty() {
    return almostAlways.isEmpty() && infinitelyOften.isEmpty();
  }

  /**
   * Returns true if the selection contributes almost-always components only, so its deterministic
   * automata consist of the safety automaton alone.
   */
  public boolean isSafety() {
    return infinitelyOften.isEmpty();
  }

  /**
   * Returns true if the selection contributes infinitely-often components only, so its safety
   * automaton runs over the trivially true formula.
   */
  public boolean isLiveness() {
    return almostAlways.isEmpty();
  }

  @Override
  public EquivalenceClass language() {
    return language;
  }

  /**
   * Prints the almost-always part and the infinitely-often part of this selection in angle
   * brackets.
   *
   * @return this selection as a string
   */
  @Override
  public String toString() {
    return "<" + almostAlways + ", " + infinitelyOften + '>';
  }

  // Automata Classes

  /**
   * Builds the deterministic automata witnessing the language of this selection.
   *
   * @param factories
   *     the equivalence-class and valuation factories to build the automata on
   * @param generalized
   *     whether the GF-co-safety automaton may use a generalized Büchi condition
   * @return the safety automaton of the almost-always part and, if there is an infinitely-often
   *     part, the GF-co-safety automaton
   */
  public DeterministicAutomata deterministicAutomata(Factories factories, boolean generalized) {
    var safetyAutomaton = DeterministicConstructions.Safety.of(factories,
        Conjunction.of(almostAlways.stream().map(Formula.UnaryTemporalOperator::operand)), false);

    var gfCoSafetyAutomaton = infinitelyOften.isEmpty()
        ? null
        : DeterministicConstructions.GfCoSafety
            .of(factories, new TreeSet<>(infinitelyOften), generalized);

    assert !safetyAutomaton.initialState().isFalse();
    return new DeterministicAutomata(gfCoSafetyAutomaton, safetyAutomaton);
  }

  /**
   * Builds the non-deterministic automata witnessing the language of this selection.
   *
   * @param factories
   *     the equivalence-class and valuation factories to build the automata on
   * @param generalized
   *     whether the GF-co-safety automaton may use a generalized Büchi condition
   * @return the safety automaton of the almost-always part and, if there is an infinitely-often
   *     part, the GF-co-safety automaton
   */
  public NonDeterministicAutomata nonDeterministicAutomata(
      Factories factories, boolean generalized) {

    var safetyAutomaton = NonDeterministicConstructions.Safety.of(factories,
        Conjunction.of(almostAlways.stream().map(Formula.UnaryTemporalOperator::operand)));

    var gfCoSafetyAutomaton = infinitelyOften.isEmpty()
        ? null
        : NonDeterministicConstructions.GfCoSafety
            .of(factories, new TreeSet<>(infinitelyOften), generalized);

    return new NonDeterministicAutomata(gfCoSafetyAutomaton, safetyAutomaton);
  }

  /**
   * The deterministic automata obtained from a selection: a safety automaton, and a GF-co-safety
   * automaton which is null whenever the selection has no liveness part.
   */
  public static final class DeterministicAutomata {

    /**
     * The automaton recognizing the infinitely-often part of the selection, or {@code null} if the
     * selection has no such part.
     */
    @Nullable
    public final DeterministicConstructions.GfCoSafety gfCoSafetyAutomaton;
    /**
     * The automaton recognizing the almost-always part of the selection.
     */
    public final DeterministicConstructions.Safety safetyAutomaton;

    private DeterministicAutomata(
        @Nullable DeterministicConstructions.GfCoSafety gfCoSafetyAutomaton,
        DeterministicConstructions.Safety safetyAutomaton) {
      this.gfCoSafetyAutomaton = gfCoSafetyAutomaton;
      this.safetyAutomaton = safetyAutomaton;
    }
  }

  /**
   * The non-deterministic counterpart of {@link DeterministicAutomata}.
   */
  public static final class NonDeterministicAutomata {

    /**
     * The automaton recognizing the infinitely-often part of the selection, or {@code null} if the
     * selection has no such part.
     */
    @Nullable
    public final NonDeterministicConstructions.GfCoSafety gfCoSafetyAutomaton;
    /**
     * The automaton recognizing the almost-always part of the selection.
     */
    public final NonDeterministicConstructions.Safety safetyAutomaton;

    private NonDeterministicAutomata(
        @Nullable NonDeterministicConstructions.GfCoSafety gfCoSafetyAutomaton,
        NonDeterministicConstructions.Safety safetyAutomaton) {
      this.gfCoSafetyAutomaton = gfCoSafetyAutomaton;
      this.safetyAutomaton = safetyAutomaton;
    }
  }

  // Utility functions

  private static Formula unwrapFg(Formula formula) {
    return ((GOperator) ((FOperator) formula).operand()).operand();
  }

  private static Formula unwrapGf(Formula formula) {
    return ((FOperator) ((GOperator) formula).operand()).operand();
  }

  private static Formula unwrapX(Formula formula) {
    var unwrappedFormula = formula;

    while (unwrappedFormula instanceof XOperator) {
      unwrappedFormula = ((XOperator) unwrappedFormula).operand();
    }

    return unwrappedFormula;
  }

  private static FOperator wrapFg(Formula formula) {
    if (formula instanceof FOperator && ((FOperator) formula).operand() instanceof GOperator) {
      return (FOperator) formula;
    }

    return formula instanceof GOperator
        ? new FOperator(formula)
        : new FOperator(new GOperator(formula));
  }

  private static GOperator wrapGf(Formula formula) {
    if (formula instanceof GOperator && ((GOperator) formula).operand() instanceof FOperator) {
      return (GOperator) formula;
    }

    return formula instanceof FOperator
        ? new GOperator(formula)
        : new GOperator(new FOperator(formula));
  }
}