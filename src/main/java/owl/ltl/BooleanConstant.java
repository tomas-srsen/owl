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

package owl.ltl;

import java.util.BitSet;
import java.util.List;
import java.util.function.Function;
import javax.annotation.Nonnull;
import owl.ltl.visitors.BinaryVisitor;
import owl.ltl.visitors.IntVisitor;
import owl.ltl.visitors.Visitor;

/**
 * The constant {@code true} or {@code false}, used as a nullary operator of propositional logic.
 * Both constants are singletons.
 */
public final class BooleanConstant extends Formula.PropositionalOperator {
  /**
   * The constant false.
   */
  public static final BooleanConstant FALSE = new BooleanConstant(false);
  /**
   * The constant true.
   */
  public static final BooleanConstant TRUE = new BooleanConstant(true);
  /**
   * The truth value carried by this constant.
   */
  public final boolean value;

  private BooleanConstant(boolean value) {
    super(BooleanConstant.class, List.of(), Boolean.hashCode(value));
    this.value = value;
  }

  /**
   * Returns the singleton constant matching the given truth value.
   *
   * @param value
   *     the truth value to represent
   * @return {@link #TRUE} or {@link #FALSE}
   */
  public static BooleanConstant of(boolean value) {
    return value ? TRUE : FALSE;
  }

  @Override
  public int accept(IntVisitor v) {
    return v.visit(this);
  }

  @Override
  public <R> R accept(Visitor<R> v) {
    return v.visit(this);
  }

  @Override
  public <A, B> A accept(BinaryVisitor<B, A> v, B parameter) {
    return v.visit(this, parameter);
  }

  @Override
  public boolean isPureEventual() {
    return true;
  }

  @Override
  public boolean isPureUniversal() {
    return true;
  }

  @Override
  public Formula nnf() {
    return this;
  }

  @Nonnull
  @Override
  public BooleanConstant not() {
    return value ? FALSE : TRUE;
  }

  @Override
  public Formula temporalStep(BitSet valuation) {
    return this;
  }

  @Override
  public Formula substitute(Function<? super TemporalOperator, ? extends Formula> substitution) {
    return this;
  }

  /**
   * Prints the truth value of this constant.
   *
   * @return {@code true} or {@code false}
   */
  @Override
  public String toString() {
    return value ? "true" : "false";
  }

  /**
   * Orders the two constants by their truth value, so that {@code false} precedes {@code true}.
   *
   * @param o
   *     the constant to compare this one to
   * @return a negative value, zero or a positive value as this constant is smaller than, equal to
   *     or greater than {@code o}
   */
  @Override
  protected int compareValue(Formula o) {
    BooleanConstant that = (BooleanConstant) o;
    return Boolean.compare(value, that.value);
  }

  /**
   * Reports the two constants as unequal.
   *
   * <p>The truth value is already part of the hash code compared by {@link #equals(Object)}, so
   * this method is only reached by two constants that carry different values.
   *
   * @param o
   *     the constant to compare this one to
   * @return false
   * @throws AssertionError
   *     if both constants carry the same truth value
   */
  @Override
  protected boolean equalsValue(Formula o) {
    assert o instanceof BooleanConstant;
    assert this.value != ((BooleanConstant) o).value;
    return false;
  }
}
