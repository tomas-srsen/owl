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

package owl.translations.nbadet;

import java.util.Set;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.collections.Pair;

/**
 * A simulation algorithm that computes language inclusions between the states of a Büchi
 * automaton.
 *
 * @param <S>
 *     the type of the states of the automaton
 * @param <T>
 *     the type of the parsed command-line argument of the algorithm
 */
public interface NbaSimAlgorithm<S, T> {

  /**
   * Parses the given argument into the type the algorithm needs.
   *
   * @param arg
   *     the argument provided to the simulation
   * @return the argument in the type the algorithm requires
   * @throws IllegalArgumentException
   *     if the argument can not be meaningfully parsed
   */
  T parseArg(String arg);

  /**
   * Computes the language inclusions between the states of the given automaton.
   *
   * @param aut
   *     the input Büchi automaton
   * @param parsedArg
   *     the argument provided to the simulation
   * @return the obtained language inclusions, where a pair {@code (a, b)} means that the language
   *     of {@code a} is contained in the language of {@code b}
   */
  Set<Pair<S, S>> compute(Automaton<S, ? extends BuchiAcceptance> aut, T parsedArg);

  /**
   * Parses the given argument and runs the algorithm with it.
   *
   * @param aut
   *     the input Büchi automaton
   * @param cliArg
   *     the argument provided by the user, unparsed
   * @return the obtained language inclusions, where a pair {@code (a, b)} means that the language
   *     of {@code a} is contained in the language of {@code b}
   * @throws IllegalArgumentException
   *     if the argument can not be meaningfully parsed
   */
  default Set<Pair<S, S>> run(Automaton<S, ? extends BuchiAcceptance> aut, String cliArg) {
    try {
      return compute(aut, parseArg(cliArg));
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("ERROR: failed parsing provided argument: " + cliArg, e);
    }
  }

}
