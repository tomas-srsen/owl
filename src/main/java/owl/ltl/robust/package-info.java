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
 * Implements parsing of rLTL and conversion to LTL. Details on the semantics can be found in the
 * <a href="https://arxiv.org/pdf/1510.08970.pdf">paper</a>.
 *
 * <p>An rLTL formula is evaluated in the five truth values of {@link owl.ltl.robust.Robustness}.
 * {@link owl.ltl.robust.RobustLtlParser} parses a formula and translates it into a {@link
 * owl.ltl.robust.Split} of four LTL formulas, one per truth value above the least one, and pairs
 * the split with the names of the atomic propositions in a {@link owl.ltl.robust.LabelledSplit};
 * {@link owl.ltl.robust.LabelledSplit#toLtl} extracts the LTL formula expressing that the formula
 * attains at least one of a given set of robustness levels.
 */
@EverythingIsNonnullByDefault
package owl.ltl.robust;

import owl.util.annotation.EverythingIsNonnullByDefault;
