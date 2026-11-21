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

import static com.google.common.base.Preconditions.checkArgument;

import com.google.auto.value.AutoValue;
import javax.annotation.Nullable;

/**
 * Node of an and-inverter graph: a boolean circuit built from conjunctions whose inputs may be
 * negated.
 *
 * <p>An inner node has two children, each optionally negated, and a leaf is either the constant
 * {@link #FALSE} or a variable with a positive index. Every boolean function can be represented
 * this way since negation is pushed into the incoming edges, which is also what the AIGER format
 * expects. Instances are immutable and compared structurally.
 */
@AutoValue
public abstract class Aig {
  /**
   * The constantly false circuit, and the only constant expressible.
   */
  public static final Aig FALSE = new AutoValue_Aig(0, null, false, null, false);

  /**
   * Returns the index of the variable of a leaf, and 0 if this is an inner node or {@link #FALSE}.
   */
  public abstract int variable();

  /**
   * Returns the left child, or null if this is a leaf.
   */
  @Nullable
  public abstract Aig left();

  /**
   * Returns true if the edge to the left child is negated.
   */
  public abstract boolean leftIsNegated();

  /**
   * Returns the right child, or null if this is a leaf.
   */
  @Nullable
  public abstract Aig right();

  /**
   * Returns true if the edge to the right child is negated.
   */
  public abstract boolean rightIsNegated();


  /**
   * Returns the leaf testing the variable with the given index.
   *
   * @param variable
   *     a positive variable index
   * @throws IllegalArgumentException
   *     if the index is not positive
   */
  public static Aig leaf(int variable) {
    checkArgument(variable > 0, "Variables need to have positive indices");
    return new AutoValue_Aig(variable, null, false, null, false);
  }

  /**
   * Returns the conjunction of the two given circuits.
   */
  public static Aig node(Aig left, Aig right) {
    return new AutoValue_Aig(0, left, false, right, false);
  }

  /**
   * Returns the conjunction of the two given circuits, negating either edge if requested.
   */
  public static Aig node(Aig left, boolean leftNegated, Aig right, boolean rightNegated) {
    return new AutoValue_Aig(0, left, leftNegated, right, rightNegated);
  }

  /**
   * Returns true if this node has no children.
   */
  public boolean isLeaf() {
    return left() == null && right() == null;
  }

  /**
   * Returns true if this is the constant false.
   */
  @SuppressWarnings({"ReferenceEquality", "ObjectEquality"})
  public boolean isConstant() {
    return this == FALSE;
  }

  /**
   * Returns true if this is a leaf other than {@link #FALSE}.
   */
  public boolean isVariable() {
    return isLeaf() && !isConstant();
  }
}
