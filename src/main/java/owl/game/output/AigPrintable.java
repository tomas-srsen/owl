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

package owl.game.output;

/**
 * A structure that can describe itself as a sequential circuit.
 */
public interface AigPrintable {
  /**
   * Describes this structure to the given consumer.
   *
   * <p>The implementation registers the inputs, latches and outputs of the structure with {@code
   * consumer}, which then emits or stores the circuit; the names it passes may be empty.
   *
   * @param consumer
   *     the sink to describe this structure to
   */
  void feedTo(AigConsumer consumer);
}
