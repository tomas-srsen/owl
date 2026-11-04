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

package owl.translations.canonical;

import static owl.translations.canonical.DeterministicConstructions.BreakpointStateAcceptingRoundRobin;
import static owl.translations.canonical.DeterministicConstructions.BreakpointStateRejectingRoundRobin;
import static owl.translations.canonical.DeterministicConstructions.CoSafety;
import static owl.translations.canonical.DeterministicConstructions.CoSafetySafetyRoundRobin;
import static owl.translations.canonical.DeterministicConstructions.GfCoSafety;
import static owl.translations.canonical.DeterministicConstructions.Safety;
import static owl.translations.canonical.DeterministicConstructions.SafetyCoSafetyRoundRobin;

import java.util.Optional;
import java.util.Set;
import owl.automaton.Automaton;
import owl.automaton.BooleanOperations;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.acceptance.CoBuchiAcceptance;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.acceptance.GeneralizedCoBuchiAcceptance;
import owl.bdd.FactorySupplier;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.EquivalenceClass;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;
import owl.ltl.SyntacticFragments;
import owl.ltl.XOperator;

/**
 * Selects a deterministic canonical construction according to the syntactic fragment of the
 * formula.
 *
 * <p>Safety and co-safety formulas are handed to the matching construction, conjunctions of
 * GF-co-safety formulas and disjunctions of FG-safety formulas to the round-robin construction and
 * its complement, and a formula of the co-safety-safety or safety-co-safety fragment that is
 * itself a temporal operator to the matching round-robin breakpoint construction. The nested
 * methods expose the individual choices for direct use.
 */
public final class DeterministicConstructionsPortfolio<A extends EmersonLeiAcceptance>
  extends AbstractPortfolio<A> {

  /**
   * Creates a portfolio that only returns automata with an allowed acceptance condition.
   *
   * @param acceptanceBound
   *     the class of the acceptance conditions the portfolio may return, e.g. {@code
   *     BuchiAcceptance.class}
   */
  public DeterministicConstructionsPortfolio(Class<A> acceptanceBound) {
    super(acceptanceBound);
  }

  /**
   * Returns the automaton of the construction that suits the formula, if there is one.
   *
   * <p>The constructions are tried in a fixed order, and one is only used when its acceptance
   * condition is allowed by the bound of this portfolio and the formula lies in the fragment it
   * requires: first the safety and the co-safety construction, then the GF-co-safety construction
   * applied to the conjuncts of the formula and, dually, the FG-safety construction applied to its
   * disjuncts, each in a generalized and a plain variant. A formula that starts with next
   * operators is handed to the same procedure without them and the result is delayed by {@link
   * GenericConstructions#delay}. The two round-robin breakpoint constructions are tried last, for a
   * formula that is itself a temporal operator of the co-safety-safety or the safety-co-safety
   * fragment.
   *
   * @param formula
   *     the formula to translate
   * @return an automaton accepting the models of {@code formula}, or an empty optional if no
   *     construction applies to it
   */
  @Override
  public Optional<Automaton<?, ? extends A>> apply(LabelledFormula formula) {
    if (isAllowed(AllAcceptance.class)
      && SyntacticFragments.isSafety(formula.formula())) {
      return box(safety(formula));
    }

    if (isAllowed(BuchiAcceptance.class)
      && SyntacticFragments.isCoSafety(formula.formula())) {
      return box(coSafety(formula));
    }

    var formulas = formula.formula() instanceof Conjunction
      ? formula.formula().operands
      : Set.of(formula.formula());

    if (isAllowed(GeneralizedBuchiAcceptance.class)
      && formulas.stream().allMatch(SyntacticFragments::isGfCoSafety)) {
      return box(gfCoSafety(formula, true));
    }

    if (isAllowed(BuchiAcceptance.class)
      && formulas.stream().allMatch(SyntacticFragments::isGfCoSafety)) {
      return box(gfCoSafety(formula, false));
    }

    formulas = formula.formula() instanceof Disjunction
      ? formula.formula().operands
      : Set.of(formula.formula());

    if (isAllowed(GeneralizedCoBuchiAcceptance.class)
      && formulas.stream().allMatch(SyntacticFragments::isFgSafety)) {
      return box(fgSafety(formula, true));
    }

    if (isAllowed(CoBuchiAcceptance.class)
      && formulas.stream().allMatch(SyntacticFragments::isFgSafety)) {
      return box(fgSafety(formula, false));
    }

    if (formula.formula() instanceof XOperator) {
      int xCount = 0;
      var unwrappedFormula = formula.formula();

      while (unwrappedFormula instanceof XOperator) {
        xCount++;
        unwrappedFormula = ((XOperator) unwrappedFormula).operand();
      }

      var xCountFinal = xCount;
      return apply(formula.wrap(unwrappedFormula))
        .map(x -> GenericConstructions.delay(x, xCountFinal));
    }

    if (isAllowed(CoBuchiAcceptance.class)
      && formula.formula() instanceof Formula.TemporalOperator
      && SyntacticFragments.isCoSafetySafety(formula.formula())) {
      return box(coSafetySafety(formula));
    }

    if (isAllowed(BuchiAcceptance.class)
      && formula.formula() instanceof Formula.TemporalOperator
      && SyntacticFragments.isSafetyCoSafety(formula.formula())) {
      return box(safetyCoSafety(formula));
    }

    return Optional.empty();
  }

  /**
   * Returns the deterministic automaton with trivial acceptance for a safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the safety formula to translate
   * @return the automaton of {@link DeterministicConstructions.Safety} for {@code formula}
   */
  public static Automaton<EquivalenceClass, AllAcceptance> safety(LabelledFormula formula) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    return Safety.of(factories, formula.formula());
  }

  /**
   * Returns the deterministic Büchi automaton for a co-safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the co-safety formula to translate
   * @return the automaton of {@link DeterministicConstructions.CoSafety} for {@code formula}
   */
  public static Automaton<EquivalenceClass, BuchiAcceptance> coSafety(LabelledFormula formula) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    return CoSafety.of(factories, formula.formula());
  }

  /**
   * Returns the deterministic round-robin automaton for the conjuncts of a formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the formula whose conjuncts become the summands, or the formula itself if it is not a
   *     conjunction
   * @param generalized
   *     whether the single-step conjuncts are pulled out of the summands
   * @return the automaton of {@link DeterministicConstructions.GfCoSafety} for the conjuncts of
   *     {@code formula}
   */
  public static Automaton<RoundRobinState<EquivalenceClass>, GeneralizedBuchiAcceptance>
    gfCoSafety(LabelledFormula formula, boolean generalized) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    var formulas = formula.formula() instanceof Conjunction
      ? Set.copyOf(formula.formula().operands)
      : Set.of(formula.formula());
    return GfCoSafety.of(factories, formulas, generalized);
  }

  /**
   * Returns the deterministic co-Büchi automaton for the disjuncts of a formula.
   *
   * <p>The construction is dual to {@link #gfCoSafety(LabelledFormula, boolean)}: the round-robin
   * automaton of the conjuncts of the negated formula is complemented, which requires it to be
   * deterministic and complete with a single initial state.
   *
   * @param formula
   *     the formula whose disjuncts become the summands of the negated formula, or the formula
   *     itself if it is not a disjunction
   * @param generalized
   *     whether the single-step disjuncts are pulled out of the summands
   * @return the complemented automaton accepting the models of {@code formula}
   */
  public static Automaton<RoundRobinState<EquivalenceClass>, ? extends GeneralizedCoBuchiAcceptance>
    fgSafety(LabelledFormula formula, boolean generalized) {
    var automaton = gfCoSafety(formula.not(), generalized);
    return BooleanOperations
      .deterministicComplementOfCompleteAutomaton(automaton, GeneralizedCoBuchiAcceptance.class);
  }

  /**
   * Returns the deterministic co-Büchi automaton for a co-safety-safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the co-safety-safety formula to translate
   * @return the automaton of {@link DeterministicConstructions.CoSafetySafetyRoundRobin} for {@code
   *     formula}
   */
  public static Automaton<BreakpointStateAcceptingRoundRobin, CoBuchiAcceptance>
    coSafetySafety(LabelledFormula formula) {
    return CoSafetySafetyRoundRobin.of(formula);
  }

  /**
   * Returns the deterministic Büchi automaton for a safety-co-safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the safety-co-safety formula to translate
   * @return the automaton of {@link DeterministicConstructions.SafetyCoSafetyRoundRobin} for {@code
   *     formula}
   */
  public static Automaton<BreakpointStateRejectingRoundRobin, BuchiAcceptance>
    safetyCoSafety(LabelledFormula formula) {
    return SafetyCoSafetyRoundRobin.of(formula);
  }
}
