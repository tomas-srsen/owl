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

import java.util.Optional;
import java.util.function.Function;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.symbolic.SymbolicAutomaton;
import owl.automaton.symbolic.SymbolicBooleanOperations;
import owl.automaton.symbolic.SymbolicDRA2DPAConstruction;
import owl.bdd.FactorySupplier;
import owl.ltl.LabelledFormula;
import owl.translations.ltl2dra.SymbolicNormalformDRAConstruction;

/**
 * Symbolic translation from LTL to deterministic parity automata that builds the
 * binary-decision-diagram encoded Rabin automaton of {@link
 * owl.translations.ltl2dra.SymbolicNormalformDRAConstruction} and converts it into a parity
 * automaton, combining the LTL-to-deterministic-Rabin translation of {@value
 * owl.Bibliography#LICS_20_CITEKEY} with the Rabin-to-parity transformation of {@value
 * owl.Bibliography#FSTTCS_10_CITEKEY}.
 *
 * <p>If the structure of the Rabin automaton already yields a parity automaton, the second
 * construction of the negated formula and the product over both structures are skipped.
 *
 * <p>Translate a formula:
 * <pre>{@code
 * SymbolicAutomaton<ParityAcceptance> automaton
 *     = SymbolicDPAConstruction.of().apply(LtlParser.parse("F G p"));
 * }</pre>
 */
public final class SymbolicDPAConstruction
  implements Function<LabelledFormula, SymbolicAutomaton<ParityAcceptance>> {

  private SymbolicDPAConstruction() {}

  /**
   * Returns the symbolic parity construction.
   *
   * @return a stateless function mapping a formula onto a symbolic deterministic parity automaton
   */
  public static SymbolicDPAConstruction of() {
    return new SymbolicDPAConstruction();
  }

  /**
   * Constructs a symbolic deterministic parity automaton for the given formula.
   *
   * <p>If no parity automaton can be read off the Rabin automaton of the formula, the automaton of
   * the negated formula is built as well and both are combined by a deterministic structure product
   * before the transformation into parity acceptance.
   *
   * @param labelledFormula
   *     the formula to translate
   * @return a symbolic automaton with parity acceptance
   */
  @Override
  public SymbolicAutomaton<ParityAcceptance> apply(LabelledFormula labelledFormula) {
    var factory = FactorySupplier.defaultSupplier().getBddSetFactory();
    var draConstructor = new SymbolicNormalformDRAConstruction(factory);
    var symbolicRabinProductAutomaton = draConstructor.apply(labelledFormula);

    Optional<SymbolicAutomaton<ParityAcceptance>> parity = SymbolicDRA2DPAConstruction
      .of(symbolicRabinProductAutomaton)
      .tryToParity();

    if (parity.isPresent()) {
      return parity.get();
    }

    var symbolicStreettProductAutomaton = draConstructor.apply(labelledFormula.not());

    SymbolicAutomaton<?> symbolicDpwStructure = SymbolicBooleanOperations
      .deterministicStructureProduct(
        symbolicRabinProductAutomaton,
        symbolicStreettProductAutomaton
      );

    return SymbolicDRA2DPAConstruction.of(symbolicDpwStructure).toParity();
  }
}
