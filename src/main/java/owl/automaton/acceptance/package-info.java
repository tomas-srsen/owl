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
 * Contains the acceptance conditions for omega-automata.
 *
 * <p>Every condition is an Emerson-Lei condition, i.e., a positive Boolean combination of {@code
 * Inf} and {@code Fin} constraints over a finite set of colors. {@link
 * owl.automaton.acceptance.BuchiAcceptance}, {@link owl.automaton.acceptance.CoBuchiAcceptance},
 * {@link owl.automaton.acceptance.GeneralizedBuchiAcceptance}, {@link
 * owl.automaton.acceptance.GeneralizedCoBuchiAcceptance}, {@link
 * owl.automaton.acceptance.RabinAcceptance}, {@link
 * owl.automaton.acceptance.GeneralizedRabinAcceptance}, and {@link
 * owl.automaton.acceptance.ParityAcceptance} are each represented as a {@link
 * owl.automaton.acceptance.EmersonLeiAcceptance} in a fixed normal form; {@link
 * owl.automaton.acceptance.AllAcceptance} accepts every run. The conditions are immutable, so
 * several automata may share one, and {@link owl.automaton.acceptance.OmegaAcceptanceCast} casts
 * an automaton to another of the normal forms whenever its own condition implies the target.
 */
@EverythingIsNonnullByDefault
package owl.automaton.acceptance;

import owl.util.annotation.EverythingIsNonnullByDefault;
