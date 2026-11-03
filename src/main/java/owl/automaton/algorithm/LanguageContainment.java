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

package owl.automaton.algorithm;

import com.google.common.base.Preconditions;
import owl.automaton.Automaton;
import owl.automaton.Automaton.Property;
import owl.automaton.BooleanOperations;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.CoBuchiAcceptance;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.determinization.Determinization;

/**
 * Decides language inclusion and equivalence between explicit automata.
 *
 * <p>Inclusion of the language of a non-deterministic automaton into the language of a
 * deterministic one is decided by complementing the second automaton, intersecting the two, and
 * testing the intersection for emptiness. The methods that accept a non-deterministic second
 * automaton determinize that automaton first, with a construction chosen for its acceptance
 * condition.
 */
public final class LanguageContainment {

  private LanguageContainment() {}

  /**
   * Tests whether the language of the first automaton is contained in the language of the second
   * one.
   *
   * @param automaton1
   *     the automaton whose language is tested for inclusion
   * @param automaton2
   *     the automaton to include into, which has to be deterministic
   * @return true if every word accepted by the first automaton is accepted by the second one
   * @throws IllegalArgumentException
   *     if the second automaton is not deterministic
   */
  public static boolean contains(Automaton<?, ?> automaton1, Automaton<?, ?> automaton2) {
    Preconditions.checkArgument(automaton2.is(Property.DETERMINISTIC),
      "Second argument needs to be deterministic.");

    var automaton2Complement
      = BooleanOperations.deterministicComplement(automaton2, EmersonLeiAcceptance.class);
    var intersection
      = BooleanOperations.intersection(automaton1, automaton2Complement);

    return LanguageEmptiness.isEmpty(intersection);
  }

  /**
   * Tests whether the co-Büchi language of the first automaton is contained in that of the second
   * one.
   *
   * <p>The second automaton is passed through {@link Determinization#determinizeCoBuchiAcceptance}
   * unless it is deterministic already.
   *
   * @param automaton1
   *     the automaton whose language is tested for inclusion
   * @param automaton2
   *     the automaton to include into
   * @return true if every word accepted by the first automaton is accepted by the second one
   */
  public static boolean containsCoBuchi(
    Automaton<?, ? extends CoBuchiAcceptance> automaton1,
    Automaton<?, ? extends CoBuchiAcceptance> automaton2) {

    if (automaton2.is(Property.DETERMINISTIC)) {
      return contains(automaton1, automaton2);
    }

    return contains(automaton1, Determinization.determinizeCoBuchiAcceptance(automaton2));
  }

  /**
   * Tests whether two co-Büchi automata accept the same language by checking both inclusions.
   *
   * @param automaton1
   *     the first automaton
   * @param automaton2
   *     the second automaton
   * @return true if the languages of the two automata coincide
   */
  public static boolean equalsCoBuchi(
    Automaton<?, ? extends CoBuchiAcceptance> automaton1,
    Automaton<?, ? extends CoBuchiAcceptance> automaton2) {
    return containsCoBuchi(automaton1, automaton2) && containsCoBuchi(automaton2, automaton1);
  }

  /**
   * Tests whether the language of the first automaton with trivial acceptance is contained in that
   * of the second one.
   *
   * <p>The second automaton is passed through {@link Determinization#determinizeAllAcceptance}
   * unless it is deterministic already.
   *
   * @param automaton1
   *     the automaton whose language is tested for inclusion
   * @param automaton2
   *     the automaton to include into
   * @return true if every word accepted by the first automaton is accepted by the second one
   */
  public static boolean containsAll(
    Automaton<?, AllAcceptance> automaton1,
    Automaton<?, AllAcceptance> automaton2) {

    if (automaton2.is(Property.DETERMINISTIC)) {
      return contains(automaton1, automaton2);
    }

    return contains(automaton1, Determinization.determinizeAllAcceptance(automaton2));
  }

  /**
   * Tests whether two automata with trivial acceptance accept the same language by checking both
   * inclusions.
   *
   * @param automaton1
   *     the first automaton
   * @param automaton2
   *     the second automaton
   * @return true if the languages of the two automata coincide
   */
  public static boolean equalsAll(
    Automaton<?, AllAcceptance> automaton1,
    Automaton<?, AllAcceptance> automaton2) {
    return containsAll(automaton1, automaton2) && containsAll(automaton2, automaton1);
  }

  /**
   * Tests whether two automata accept the same language by checking both inclusions.
   *
   * <p>Each of the two automata is used once as the deterministic second argument of {@link
   * #contains}, so both of them have to be deterministic.
   *
   * @param automaton1
   *     the first automaton, which has to be deterministic
   * @param automaton2
   *     the second automaton, which has to be deterministic
   * @return true if the languages of the two automata coincide
   * @throws IllegalArgumentException
   *     if one of the automata is not deterministic
   */
  public static boolean languageEquivalent(Automaton<?, ?> automaton1,
    Automaton<?, ?> automaton2) {
    return LanguageContainment.contains(automaton1, automaton2)
      && LanguageContainment.contains(automaton2, automaton1);
  }
}
