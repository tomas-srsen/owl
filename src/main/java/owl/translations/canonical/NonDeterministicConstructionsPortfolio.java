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

import java.util.Optional;
import java.util.Set;
import owl.automaton.Automaton;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.bdd.FactorySupplier;
import owl.ltl.Conjunction;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;
import owl.ltl.SyntacticFragments;
import owl.ltl.XOperator;

/**
 * Selects a non-deterministic canonical construction according to the syntactic fragment of the
 * formula, mirroring {@link DeterministicConstructionsPortfolio}.
 */
public final class NonDeterministicConstructionsPortfolio<A extends EmersonLeiAcceptance>
  extends AbstractPortfolio<A> {

  /**
   * Creates a portfolio that only returns automata with an allowed acceptance condition.
   *
   * @param acceptance
   *     the class of the acceptance conditions the portfolio may return, e.g. {@code
   *     BuchiAcceptance.class}
   */
  public NonDeterministicConstructionsPortfolio(Class<A> acceptance) {
    super(acceptance);
  }

  /**
   * Returns the automaton of the construction that suits the formula, if there is one.
   *
   * <p>The constructions are tried in a fixed order, and one is only used when its acceptance
   * condition is allowed by the bound of this portfolio and the formula lies in the fragment it
   * requires: the safety construction, the co-safety construction, the GF-co-safety construction
   * applied to the conjuncts of the formula, and the FG-safety construction applied to the formula
   * itself. A formula that starts with next operators is unwrapped and handed to the same
   * procedure before the GF-co-safety construction is tried, and the resulting automaton is delayed
   * by {@link GenericConstructions#delay}.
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

    if (isAllowed(BuchiAcceptance.class)
      && SyntacticFragments.isFgSafety(formula.formula())) {
      return box(fgSafety(formula));
    }

    return Optional.empty();
  }

  /**
   * Returns the non-deterministic Büchi automaton for a co-safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the co-safety formula to translate
   * @return the automaton of {@link NonDeterministicConstructions.CoSafety} for {@code formula}
   */
  public static Automaton<Formula, BuchiAcceptance> coSafety(
    LabelledFormula formula) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    return NonDeterministicConstructions.CoSafety.of(factories, formula.formula());
  }

  /**
   * Returns the non-deterministic automaton with trivial acceptance for a safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the safety formula to translate
   * @return the automaton of {@link NonDeterministicConstructions.Safety} for {@code formula}
   */
  public static Automaton<Formula, AllAcceptance> safety(
    LabelledFormula formula) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    return NonDeterministicConstructions.Safety.of(factories, formula.formula());
  }

  /**
   * Returns the non-deterministic round-robin automaton for the conjuncts of a formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the formula whose conjuncts become the summands, or the formula itself if it is not a
   *     conjunction
   * @param generalized
   *     whether the single-step conjuncts are pulled out of the summands
   * @return the automaton of {@link NonDeterministicConstructions.GfCoSafety} for the conjuncts of
   *     {@code formula}
   */
  public static Automaton<RoundRobinState<Formula>, GeneralizedBuchiAcceptance> gfCoSafety(
    LabelledFormula formula, boolean generalized) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    var formulas = formula.formula() instanceof Conjunction
      ? Set.copyOf(formula.formula().operands)
      : Set.of(formula.formula());
    return NonDeterministicConstructions.GfCoSafety.of(factories, formulas, generalized);
  }

  /**
   * Returns the non-deterministic Büchi automaton for an FG-safety formula.
   *
   * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
   *
   * @param formula
   *     the FG-safety formula to translate
   * @return the automaton of {@link NonDeterministicConstructions.FgSafety} for {@code formula}
   */
  public static Automaton<Formula, BuchiAcceptance> fgSafety(
    LabelledFormula formula) {
    var factories = FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions());
    return NonDeterministicConstructions.FgSafety.of(factories, formula.formula());
  }
}
