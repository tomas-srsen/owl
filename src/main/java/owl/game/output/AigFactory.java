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

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;

/**
 * Constructs {@link LabelledAig}s, sharing the circuits it has already built.
 *
 * <p>Every circuit handed out for structurally equal arguments is the same instance, which —
 * together with the structural equality of {@link Aig} — keeps the graphs printed by {@link
 * AigerPrinter} small.
 */
public final class AigFactory {
  /* To avoid constructing too many AIGs for the same function, we shall keep
   * track of those we have already constructed.
   */
  private final Map<Aig, Aig> cache = new HashMap<>();

  /**
   * Creates an empty factory.
   */
  public AigFactory() {
    cache.put(Aig.FALSE, Aig.FALSE);
  }

  /**
   * Returns the literal over the variable with the given index.
   *
   * @param variable
   *     the index of the variable
   * @throws IllegalArgumentException
   *     if the index is not positive
   */
  public LabelledAig getNode(int variable) {
    return createNode(variable);
  }

  /**
   * Returns the constantly true literal.
   */
  public LabelledAig getTrue() {
    return not(LabelledAig.of(Aig.FALSE));
  }

  /**
   * Returns the constantly false literal.
   */
  public LabelledAig getFalse() {
    return LabelledAig.of(Aig.FALSE);
  }

  /**
   * Returns the conjunction of the two literals.
   */
  public LabelledAig conjunction(LabelledAig left, LabelledAig right) {
    return createNode(left, right);
  }

  /**
   * Returns the conjunction of one literal per index of the given bit set: the positive literal
   * for a set index and the negative one for an unset index.
   *
   * <p>The conjunction ranges over the indices 0 to {@link BitSet#size()} inclusive. Since the
   * size of a bit set is its capacity — a multiple of 64 — and not the position of its highest
   * set bit, the result always conjoins at least 65 literals and typically mentions variables
   * beyond the inputs and latches of the circuit being built.
   *
   * @param b
   *     the bit set selecting the positive literals
   */
  public LabelledAig cube(BitSet b) {
    LabelledAig product = getTrue();
    for (int i = 0; i <= b.size(); i++) {
      LabelledAig lit = b.get(i) ? getNode(i + 1) : not(getNode(i + 1));
      product = conjunction(product, lit);
    }
    return product;
  }

  /**
   * Returns the disjunction of the two literals, expressed via De Morgan's law.
   */
  public LabelledAig disjunction(LabelledAig left, LabelledAig right) {
    return createNode(left.flip(), right.flip()).flip();
  }

  /**
   * Returns the negation of the given literal.
   */
  public LabelledAig not(LabelledAig a) {
    return a.flip();
  }

  private LabelledAig createNode(int variable) {
    return LabelledAig.of(makeUnique(Aig.leaf(variable)));
  }

  private LabelledAig createNode(LabelledAig left, LabelledAig right) {
    LabelledAig realLeft;
    if (left.isNegated() && left.equals(getTrue())) {
      realLeft = getFalse();
    } else if (left.isNegated() && left.equals(getFalse())) {
      realLeft = getTrue();
    } else {
      realLeft = left;
    }

    LabelledAig realRight;
    if (right.isNegated() && right.equals(getTrue())) {
      realRight = getFalse();
    } else if (right.isNegated() && right.equals(getFalse())) {
      realRight = getTrue();
    } else {
      realRight = right;
    }

    return LabelledAig.of(makeUnique(Aig.node(realLeft.aig(), realLeft.isNegated(),
      realRight.aig(), realRight.isNegated())));
  }

  private Aig makeUnique(Aig object) {
    Aig unique = cache.putIfAbsent(object, object);
    return unique == null ? object : unique;
  }
}
