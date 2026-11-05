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

package owl.translations.ltl2dpa;

import static owl.translations.ltl2dpa.LTL2DPAFunction.Configuration.COMPLEMENT_CONSTRUCTION_EXACT;
import static owl.translations.ltl2dpa.LTL2DPAFunction.Configuration.POST_PROCESS;
import static owl.translations.ltl2dpa.LTL2DPAFunction.Configuration.SYMMETRIC;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import owl.automaton.AnnotatedState;
import owl.automaton.AnnotatedStateOptimisation;
import owl.automaton.Automaton;
import owl.automaton.BooleanOperations;
import owl.automaton.acceptance.OmegaAcceptanceCast;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.acceptance.optimization.ParityAcceptanceOptimizations;
import owl.ltl.LabelledFormula;
import owl.util.ParallelEvaluation;

/**
 * Translates a formula into a deterministic parity automaton by the symmetric or the asymmetric
 * ranking-state construction of this package, selected by the configuration, and applies the
 * configured post-processing.
 *
 * <p>Depending on the configuration, the automaton for the negated formula is built and
 * complemented as well, and the smaller of both results is returned.
 *
 * <p>Translate a formula with the symmetric construction:
 * <pre>{@code
 * Automaton<?, ParityAcceptance> automaton = new LTL2DPAFunction(
 *     EnumSet.of(
 *         LTL2DPAFunction.Configuration.SYMMETRIC,
 *         LTL2DPAFunction.Configuration.POST_PROCESS))
 *     .apply(LtlParser.parse("F G p"));
 * }</pre>
 */
public class LTL2DPAFunction implements Function<LabelledFormula, Automaton<?, ParityAcceptance>> {

  private final EnumSet<Configuration> configuration;

  private final AsymmetricDPAConstruction asymmetricDPAConstruction;
  private final SymmetricDPAConstruction symmetricDPAConstruction;

  /**
   * Creates a translation with the given configuration.
   *
   * @param configuration
   *     the options controlling the underlying limit-deterministic construction, the parallel
   *     translation of the complement, and the post-processing
   */
  public LTL2DPAFunction(Set<Configuration> configuration) {
    this.configuration = EnumSet.copyOf(configuration);

    asymmetricDPAConstruction = new AsymmetricDPAConstruction();
    symmetricDPAConstruction = new SymmetricDPAConstruction();
  }

  /**
   * Constructs a deterministic parity automaton for the given formula.
   *
   * <p>If {@link Configuration#COMPLEMENT_CONSTRUCTION_EXACT} is set, the automaton for the negated
   * formula is complemented as well; both candidates are evaluated in parallel and the smaller one
   * is returned.
   *
   * @param formula
   *     the formula to translate
   * @return a deterministic parity automaton recognizing the language of the given formula
   */
  @Override
  public Automaton<?, ParityAcceptance> apply(LabelledFormula formula) {
    Supplier<Optional<Automaton<?, ? extends ParityAcceptance>>> automatonSupplier;
    Supplier<Optional<Automaton<?, ? extends ParityAcceptance>>> complementSupplier;

    automatonSupplier = configuration.contains(SYMMETRIC)
      ? () -> Optional.of(postProcess(symmetricDPAConstruction.of(formula, false)))
      : () -> Optional.of(postProcess(asymmetricDPAConstruction.of(formula, false)));

    if (configuration.contains(COMPLEMENT_CONSTRUCTION_EXACT)) {
      complementSupplier = configuration.contains(SYMMETRIC)
        ? () -> Optional.of(
          BooleanOperations.deterministicComplementOfCompleteAutomaton(
            postProcess(symmetricDPAConstruction.of(formula.not(), true)),
            ParityAcceptance.class))
        : () -> Optional.of(
          BooleanOperations.deterministicComplementOfCompleteAutomaton(
            postProcess(asymmetricDPAConstruction.of(formula.not(), true)),
            ParityAcceptance.class));
    } else {
      complementSupplier = Optional::empty;
    }

    return OmegaAcceptanceCast.cast(
      ParallelEvaluation.takeSmallest((List)
        ParallelEvaluation.evaluate(List.of(automatonSupplier, complementSupplier))),
      ParityAcceptance.class);
  }

  private <T extends AnnotatedState<?>> Automaton<T, ParityAcceptance> postProcess(
    Automaton<T, ParityAcceptance> automaton) {

    if (!configuration.contains(POST_PROCESS)) {
      return automaton;
    }

    return ParityAcceptanceOptimizations.minimizePriorities(
      AnnotatedStateOptimisation.optimizeInitialState(automaton));
  }

  /**
   * Options controlling which constructions {@link LTL2DPAFunction} uses, passed to the
   * constructor as a set.
   */
  public enum Configuration {
    /**
     * The symmetric variant of the underlying limit-deterministic construction.
     */
    SYMMETRIC,

    /**
     * The translation of the negated formula, whose complemented result is evaluated in parallel
     * with the translation of the formula itself; the smaller automaton is returned.
     */
    COMPLEMENT_CONSTRUCTION_EXACT,

    /**
     * The postprocessing that optimizes the initial state and compresses the priorities.
     */
    POST_PROCESS
  }
}
