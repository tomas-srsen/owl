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

/**
 * A translation from LTL to deterministic generalized Rabin automata with transition-based
 * acceptance.
 *
 * <p>Rabinizer translates an LTL formula to a deterministic (generalized) Rabin automaton, as
 * presented in {@value owl.Bibliography#FMSD_16_CITEKEY} ({@link owl.Bibliography#FMSD_16}).
 * Unlike an approach that first builds a non-deterministic automaton and then determinizes it,
 * every state of the result carries the semantic information of the master and the monitor states
 * it combines. The construction is the conceptual father to most other LTL translations in owl.
 *
 * <p>The basic idea of Rabinizer is as follows. The resulting automaton consists of two different
 * building blocks, the "master automaton" and the "monitors", which then are connected by a
 * non-trivial product construction.
 *
 * <ul>
 *   <li>The master tracks the evolution of the formula as implied by the finite prefix read so
 *   far by simple unfolding. For example, after a letter in which neither {@code a} nor {@code b}
 *   holds, the master automaton of {@code a U b | X a} moves to a state holding only the
 *   obligation {@code a}, the remainder of {@code X a}; a state that unfolds to {@code ff} is
 *   never created, since the prefix then already violates the formula. This is sufficient for
 *   formulas without a {@code G} operator in them (or any similar temporal operator requiring
 *   infinite horizon), since a state like {@code G a} will never unfold to {@code tt} but still
 *   might hold for a word.
 *   <li>The monitors are designed to provide this information. For each {@code G psi} in the given
 *   formula, a monitor is constructed which tracks the validity of {@code F G psi}. This, of
 *   course, is not the same as the original subformula. The product construction takes care of
 *   connecting the provided information as needed.
 * </ul>
 *
 * <p>The central idea of the product construction is the following. The state of the master
 * automaton gives us a "safety" condition: it tracks what was definitely satisfied and definitely
 * violated by the finite prefix. If we now "stabilize" to certain non-false states in the master,
 * we use the monitors to decide the infinite time behavior. Consider the following setting. We
 * remain in state {@code G psi} in the master, hence we know that no finite prefix violates
 * {@code G psi}. If the monitor for {@code psi} accepts, we also know that {@code F G psi} holds.
 * Together, we can deduce that the word satisfies {@code G psi}.
 *
 * <p>This concept is encoded into the acceptance condition. We use a big disjunction of conditions
 * which allows the automaton to "guess" which {@code G} subformulas will accept; this guess is
 * called the "active set". The first part of each condition is a check whether the chosen set,
 * together with the monitor states, entails the current master state; the second part checks that
 * all monitors satisfy this "promise".
 *
 * <p>The actual construction is more complicated than this outline as soon as nested {@code G}
 * subformulas are involved: every monitor is itself parameterized by the set of {@code G}
 * subformulas assumed to hold, the entailment of the master state depends on a rank chosen per
 * monitor, and one Rabin pair is created for every combination of an active set and a ranking of
 * its monitors. Explaining these technicalities is beyond the scope of this documentation; the
 * interested reader is referred to {@value owl.Bibliography#FMSD_16_CITEKEY}.
 *
 * @see owl.translations.rabinizer.RabinizerBuilder
 * @see owl.translations.rabinizer.MonitorBuilder
 */
@EverythingIsNonnullByDefault
package owl.translations.rabinizer;

import owl.util.annotation.EverythingIsNonnullByDefault;