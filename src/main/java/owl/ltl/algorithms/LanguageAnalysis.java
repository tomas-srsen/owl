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

package owl.ltl.algorithms;

import java.util.EnumSet;
import java.util.stream.IntStream;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.algorithm.LanguageEmptiness;
import owl.ltl.Biconditional;
import owl.ltl.Disjunction;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;
import owl.translations.LtlTranslationRepository;

/**
 * Decides basic properties of the language of a formula by translating it and testing the resulting
 * automaton for emptiness.
 *
 * <p>The analysis is complete but expensive: every call runs a translation, so it should not be
 * used
 * <p>inside a construction loop.
 */
public final class LanguageAnalysis {

  private LanguageAnalysis() {}

  /**
   * Tests whether some omega-word satisfies the given formula.
   *
   * @param formula
   *     the formula to test
   * @return true if the language of the formula is not empty
   */
  public static boolean isSatisfiable(Formula formula) {
    if (formula instanceof Disjunction) {
      return formula.operands.stream().anyMatch(LanguageAnalysis::isSatisfiable);
    }

    var labelledFormula = attachDummyAlphabet(formula);
    var translation = LtlTranslationRepository.defaultTranslation(
      EnumSet.of(
        LtlTranslationRepository.Option.SIMPLIFY_FORMULA,
        LtlTranslationRepository.Option.USE_PORTFOLIO_FOR_SYNTACTIC_LTL_FRAGMENTS),
      LtlTranslationRepository.BranchingMode.NON_DETERMINISTIC,
      GeneralizedBuchiAcceptance.class);

    return !LanguageEmptiness.isEmpty(translation.apply(labelledFormula));
  }

  /**
   * Tests whether no omega-word satisfies the given formula.
   *
   * @param formula
   *     the formula to test
   * @return true if the language of the formula is empty
   */
  public static boolean isUnsatisfiable(Formula formula) {
    return !isSatisfiable(formula);
  }

  /**
   * Tests whether every omega-word satisfies the given formula.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula is satisfied by all omega-words
   */
  public static boolean isUniversal(Formula formula) {
    return isUnsatisfiable(formula.not());
  }

  /**
   * Tests whether the two given formulas have the same language.
   *
   * @param formula1
   *     the first formula
   * @param formula2
   *     the second formula
   * @return true if the two formulas are equivalent
   */
  public static boolean isEqual(Formula formula1, Formula formula2) {
    return !isSatisfiable(Biconditional.of(formula1, formula2.not()));
  }

  private static LabelledFormula attachDummyAlphabet(Formula formula) {
    return LabelledFormula.of(formula, IntStream
      .range(0, formula.atomicPropositions(true).length())
      .mapToObj(Integer::toString)
      .toList());
  }
}
