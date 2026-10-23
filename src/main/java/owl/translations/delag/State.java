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

package owl.translations.delag;

import java.util.Objects;

/**
 * State of the automaton constructed by {@link DelagBuilder}: the product of the dependency-tree
 * components together with the finite history of the letters read so far.
 */
public final class State<T> {
  /**
   * The finite history of the letters read so far, needed to evaluate the subformulas of bounded
   * {@code X}-depth.
   */
  public final History past;
  /**
   * The state of the product of the dependency-tree components that the history is paired with.
   */
  public final ProductState<T> productState;

  State() {
    past = new History();
    productState = ProductState.<T>builder().build();
  }

  State(ProductState<T> state, History past) {
    this.past = past;
    this.productState = state;
  }

  /**
   * Tests whether the given object is a state with the same product state and the same history.
   *
   * @param o
   *     the object to compare this state to
   * @return true if {@code o} is a state equal to this one
   */
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }

    if (!(o instanceof State)) {
      return false;
    }

    State<?> state = (State<?>) o;
    return Objects.equals(productState, state.productState)
      && Objects.equals(past, state.past);
  }

  /**
   * Returns the hash code derived from the product state and the history of this state.
   *
   * @return the hash code of this state
   */
  @Override
  public int hashCode() {
    return Objects.hash(productState, past);
  }

  /**
   * Prints the three maps of the product state and the history, each under a fixed label.
   *
   * @return this state as a string
   */
  @Override
  public String toString() {
    return "Fallback: " + productState.fallback()
      + " Finished: " + productState.finished()
      + " Safety: " + productState.safety()
      + " History: " + past;
  }
}
