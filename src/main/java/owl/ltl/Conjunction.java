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

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import owl.ltl.visitors.BinaryVisitor;
import owl.ltl.visitors.IntVisitor;
import owl.ltl.visitors.Visitor;

/**
 * A conjunction of arbitrarily many formulas.
 *
 * <p>The operator is commutative, idempotent, and associative, and the {@code of} factories exploit
 * this: the operands are stored in the canonical order induced by {@link Formula#compareTo},
 * duplicate operands and the constant {@code true} are removed, nested conjunctions are
 * flattened, and a conjunction containing the constant {@code false} collapses to {@link
 * BooleanConstant#FALSE}. The constructors merely sort and deduplicate the conjuncts, so a directly
 * constructed conjunction may still contain the constant {@code true} or fewer than two operands.
 */
public final class Conjunction extends Formula.NaryPropositionalOperator {

  /**
   * Creates the conjunction over the given conjuncts.
   *
   * <p>Unlike {@link #of(Formula...)}, no simplification is performed: the conjuncts are only
   * sorted, so the result may still contain the constant {@code true} or fewer than two operands.
   *
   * @param conjuncts
   *     the conjuncts, pairwise distinct
   * @throws IllegalArgumentException
   *     if two given conjuncts are equal
   */
  public Conjunction(Formula... conjuncts) {
    this(sortedList(Set.of(conjuncts)), null);
  }

  /**
   * Creates the conjunction over the given conjuncts.
   *
   * <p>Unlike the varargs constructor, duplicate conjuncts are silently removed instead of
   * rejected; otherwise no simplification is performed: the conjuncts are only sorted, so the
   * result may still contain the constant {@code true} or fewer than two operands.
   *
   * @param conjuncts
   *     the conjuncts
   */
  public Conjunction(Collection<? extends Formula> conjuncts) {
    this(sortedList(new HashSet<>(conjuncts)), null);
  }

  // Internal constructor.
  @SuppressWarnings("PMD.UnusedFormalParameter")
  private Conjunction(List<? extends Formula> conjuncts, @Nullable Void internal) {
    super(Conjunction.class, List.copyOf(conjuncts));
  }

  /**
   * Constructs a formula equivalent to {@code (e1 && e2)}. The method examines the operands and
   * might choose to construct a simpler formula. However, the size of the syntax tree is not
   * increased. In order to syntactically construct {@code (e1 && e2)} use the constructor.
   *
   * @param e1
   *     the first conjunct
   * @param e2
   *     the second conjunct
   * @return a formula equivalent to {@code (e1 && e2)}
   */
  public static Formula of(Formula e1, Formula e2) {
    ArrayList<Formula> list = new ArrayList<>();
    list.add(e1);
    list.add(e2);
    return ofInternal(list);
  }

  /**
   * Constructs a formula equivalent to the conjunction over the given formulas. The method examines
   * the operands and might choose to construct a simpler formula. However, the size of the syntax
   * tree is not increased. In order to syntactically construct the conjunction use the constructor.
   *
   * @param formulas
   *     the conjuncts
   * @return a formula equivalent to the conjunction over the given formulas
   */
  public static Formula of(Formula... formulas) {
    ArrayList<Formula> list = new ArrayList<>(formulas.length);
    Collections.addAll(list, formulas);
    return ofInternal(list);
  }

  /**
   * Constructs a formula equivalent to the conjunction over the given formulas. The method examines
   * the operands and might choose to construct a simpler formula. However, the size of the syntax
   * tree is not increased. In order to syntactically construct the conjunction use the constructor.
   *
   * @param collection
   *     the conjuncts
   * @return a formula equivalent to the conjunction over the given formulas
   */
  public static Formula of(Collection<? extends Formula> collection) {
    return ofInternal(new ArrayList<>(collection));
  }

  /**
   * Constructs a formula equivalent to the conjunction over the given formulas. The method examines
   * the operands and might choose to construct a simpler formula. However, the size of the syntax
   * tree is not increased. In order to syntactically construct the conjunction use the constructor.
   *
   * @param stream
   *     the conjuncts
   * @return a formula equivalent to the conjunction over the given formulas
   */
  public static Formula of(Stream<? extends Formula> stream) {
    return ofInternal(stream.collect(Collectors.toCollection(ArrayList::new)));
  }

  @SuppressWarnings("PMD.LooseCoupling")
  static Formula ofInternal(ArrayList<Formula> list) {
    boolean sorted = false;

    while (!sorted) {
      list.sort(null);
      sorted = true;

      for (int i = list.size() - 1; i >= 0; i--) {
        Formula child = list.get(i);

        if (BooleanConstant.FALSE.equals(child)) {
          return BooleanConstant.FALSE;
        }

        if (BooleanConstant.TRUE.equals(child)) {
          list.remove(i);
          continue;
        }

        if (i > 0 && list.get(i - 1).equals(child)) {
          list.remove(i);
          continue;
        }

        if (child instanceof Conjunction) {
          list.remove(i);
          list.addAll(child.operands);
          sorted = false;
        }
      }
    }

    return switch (list.size()) {
      case 0 -> BooleanConstant.TRUE;
      case 1 -> list.get(0);
      default -> new Conjunction(list, null);
    };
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
  public Formula nnf() {
    return Conjunction.ofInternal(mapInternal(Formula::nnf));
  }

  @Override
  public Formula not() {
    return Disjunction.ofInternal(mapInternal(Formula::not));
  }

  @Override
  public Formula substitute(Function<? super TemporalOperator, ? extends Formula> substitution) {
    var conjunction = Conjunction.ofInternal(mapInternal(c -> c.substitute(substitution)));
    return equals(conjunction) ? this : conjunction;
  }

  @Override
  public Formula temporalStep(BitSet valuation) {
    var conjunction = Conjunction.ofInternal(mapInternal(c -> c.temporalStep(valuation)));

    if (this.equals(conjunction)) {
      return this;
    }

    return conjunction;
  }

  /**
   * Returns {@code &}, the symbol separating the operands of a conjunction.
   *
   * @return the conjunction symbol
   */
  @Override
  protected String operatorSymbol() {
    return "&";
  }
}
