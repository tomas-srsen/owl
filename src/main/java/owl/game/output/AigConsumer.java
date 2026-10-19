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
 * Sink for a sequential circuit described as inputs, latches with next-state functions, and outputs
 * with boolean functions over them.
 */
public interface AigConsumer {
  /**
   * Registers a primary input.
   *
   * @param name
   *     a name for the input, ignored by some implementations
   *
   * @return the index the input was given
   */
  int addInput(String name);

  /**
   * Registers a latch together with the function computing its next value.
   *
   * @param name
   *     a name for the latch, ignored by some implementations
   * @param circuit
   *     the next-state function
   *
   * @return the index the latch was given
   */
  int addLatch(String name, LabelledAig circuit);

  /**
   * Registers an output together with its boolean function.
   *
   * @param name
   *     a name for the output
   * @param circuit
   *     the function defining the output
   */
  void addOutput(String name, LabelledAig circuit);

  /**
   * Adds a comment to be emitted with the circuit, if the implementation supports comments.
   */
  void addComment(String comment);
}
