/*
 * Copyright (C) 2018, 2022  (Salomon Sickert)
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

package owl.bdd;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.google.common.base.Preconditions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Sets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.checkerframework.checker.nullness.qual.Nullable;
import owl.collections.Collections3;
import owl.collections.Pair;

/**
 * Operations that combine {@link MtBdd} trees value-wise.
 *
 * <p>The methods descend into their operands in parallel and always split on the smallest variable
 * tested by any operand, so that a single valuation restricts all operands at once. Every visited
 * combination of subtrees is memoized for the duration of a call, and results are built through
 * {@link MtBdd#of(int, MtBdd, MtBdd)}, which omits nodes whose children are equal.
 *
 * <p>All methods are static, and trees of unrelated types may be combined as long as the operation
 * supplies a combinator for their values.
 */
public final class MtBddOperations {

  private MtBddOperations() {
  }

  /**
   * Returns a tree storing the values obtained by combining a value of the first tree with a value
   * of the second tree at the same valuation.
   *
   * <p>At a valuation at which the first tree stores {@code L} and the second tree {@code R}, the
   * result stores every non-null result of {@code combinator.apply(l, r)} for {@code l} in {@code
   * L} and {@code r} in {@code R}. The trees need not use disjoint variables, duplicates are stored
   * once, and a valuation at which one of the trees stores nothing yields no value at all.
   *
   * @param factor1
   *     the tree providing the first argument of the combinator
   * @param factor2
   *     the tree providing the second argument of the combinator
   * @param combinator
   *     the function applied to every pair of values; it may return {@code null}, which contributes
   *     no value
   * @param <L>
   *     the type of the values of the first tree
   * @param <R>
   *     the type of the values of the second tree
   * @param <E>
   *     the type of the values of the returned tree
   * @return a tree storing the combined values
   */
  public static <L, R, E> MtBdd<E> cartesianProduct(
      MtBdd<L> factor1, MtBdd<R> factor2, BiFunction<L, R, @Nullable E> combinator) {
    return cartesianProduct(factor1, factor2, combinator, new HashMap<>());
  }

  /**
   * Returns a tree storing the lists that pick one value from each of the given trees, reading a
   * leaf without values as {@code null}.
   *
   * <p>Unlike {@link #cartesianProduct(java.util.List)}, this method yields a list for a valuation
   * at which one of the trees stores nothing: the entry of that tree is then {@code null}. Every
   * leaf of the given trees must therefore store at most one value, and each resulting list has
   * exactly one entry per given tree; since the leaves of the result store sets, equal lists are
   * stored once.
   *
   * @param trees
   *     the trees to draw at most one value from each
   * @param <E>
   *     the type of the values of the given trees
   * @return a tree storing the unmodifiable lists of chosen values, which may contain {@code null}
   * @throws IllegalArgumentException
   *     if one of the leaves stores more than one value
   */
  public static <E> MtBdd<List<E>> cartesianProductWithNull(
      List<? extends MtBdd<E>> trees) {
    return naryCartesianProductWithNull(trees, new HashMap<>());
  }

  /**
   * Returns a tree storing the lists that pick one value from each of the given trees at the same
   * valuation.
   *
   * <p>The entry at position {@code i} of such a list is a value stored by the tree at position
   * {@code i} of {@code trees}. The trees need not use disjoint variables, duplicate lists are
   * stored once, and a valuation at which one of the trees stores nothing yields no value at all.
   * An empty list of trees yields a tree storing the empty list at every valuation.
   *
   * @param trees
   *     the trees to draw one value from each
   * @param <E>
   *     the type of the values of the given trees
   * @return a tree storing the unmodifiable lists of chosen values
   */
  public static <E> MtBdd<List<E>> cartesianProduct(
      List<? extends MtBdd<E>> trees) {
    return naryCartesianProduct(trees, List::copyOf, new HashMap<>());
  }

  /**
   * Returns a tree storing the maps that assign each key of the given map a value stored by its
   * tree at the same valuation.
   *
   * <p>The trees need not use disjoint variables, duplicate maps are stored once, and a valuation
   * at which one of the trees stores nothing yields no value at all. An empty map yields a tree
   * storing the empty map at every valuation.
   *
   * @param trees
   *     a map from keys to the tree providing the value of that key
   * @param <K>
   *     the type of the keys
   * @param <V>
   *     the type of the values of the given trees
   * @return a tree storing the unmodifiable maps over the keys of {@code trees}
   */
  public static <K, V> MtBdd<Map<K, V>> cartesianProduct(
      Map<K, ? extends MtBdd<V>> trees) {

    switch (trees.size()) {
      case 0:
        return MtBdd.of(Map.of());

      case 1:
        var entry = trees.entrySet().iterator().next();
        return entry.getValue()
            .map(x -> x.stream().map(y -> Map.of(entry.getKey(), y)).collect(toUnmodifiableSet()));

      default:
        var iterator = trees.entrySet().iterator();
        var entry1 = iterator.next();
        var entry2 = iterator.next();
        var productTree = cartesianProduct(entry1.getValue(), entry2.getValue(),
            (value1, value2) -> Map.of(entry1.getKey(), value1, entry2.getKey(), value2));

        while (iterator.hasNext()) {
          var entryN = iterator.next();
          productTree = cartesianProduct(productTree, entryN.getValue(),
              (x, valueN) -> Map.copyOf(Collections3.add(x, entryN.getKey(), valueN)));
        }

        return productTree;
    }
  }

  /**
   * Returns a tree storing the sets obtained by picking one value from each of the given trees at
   * the same valuation.
   *
   * <p>Values chosen by several trees occur only once, so a resulting set contains the choices of a
   * valuation rather than a tuple, and duplicate sets are stored once. The trees need not use
   * disjoint variables, and a valuation at which one of the trees stores nothing yields no value at
   * all. An empty collection yields a tree storing the empty set at every valuation.
   *
   * @param trees
   *     the trees to draw one value from each
   * @param <E>
   *     the type of the values of the given trees
   * @return a tree storing the unmodifiable sets of chosen values
   */
  public static <E> MtBdd<Set<E>> cartesianProduct(
      Set<? extends MtBdd<E>> trees) {

    switch (trees.size()) {
      case 0:
        return MtBdd.of(Set.of());

      case 1:
        return trees.iterator().next().map(
            x -> x.stream().map(Set::of).collect(toUnmodifiableSet()));

      default:
        var iterator = trees.iterator();
        var productTree = cartesianProduct(iterator.next(), iterator.next(),
            (x, y) -> x.equals(y) ? Set.of(x) : Set.of(x, y));

        while (iterator.hasNext()) {
          productTree = cartesianProduct(productTree, iterator.next(),
              (x, y) -> x.contains(y) ? x : Set.copyOf(Collections3.add(x, y)));
        }

        return productTree;
    }
  }

  /**
   * Returns a tree storing at every valuation the values stored by either of the two given trees.
   *
   * <p>Subtrees are shared with the operands where possible: if a leaf of one operand stores
   * nothing, the subtree of the other operand is taken as it is.
   *
   * @param tree1
   *     the first tree
   * @param tree2
   *     the second tree
   * @param <E>
   *     the type of the stored values
   * @return a tree storing the union of the values of both trees
   */
  public static <E> MtBdd<E> union(MtBdd<E> tree1, MtBdd<E> tree2) {
    return union(tree1, tree2, new HashMap<>());
  }

  /**
   * Returns a tree storing at every valuation the values stored by any of the given trees.
   *
   * <p>An empty collection yields the tree storing no value anywhere, and a collection consisting
   * of a single tree yields that tree itself.
   *
   * @param trees
   *     the trees to combine
   * @param <E>
   *     the type of the stored values
   * @return a tree storing the union of the values of all given trees
   */
  public static <E> MtBdd<E> union(Collection<? extends MtBdd<E>> trees) {
    switch (trees.size()) {
      case 0:
        return MtBdd.of();

      case 1:
        return trees.iterator().next();

      default:
        var iterator = trees.iterator();
        var unionTree = union(iterator.next(), iterator.next());

        while (iterator.hasNext()) {
          unionTree = union(unionTree, iterator.next());
        }

        return unionTree;
    }
  }

  private static <L, R, E> MtBdd<E> cartesianProduct(
      MtBdd<L> leftTree, MtBdd<R> rightTree, BiFunction<L, R, @Nullable E> merger,
      Map<Pair<MtBdd<L>, MtBdd<R>>, MtBdd<E>> memoizedCalls) {
    var key = Pair.of(leftTree, rightTree);

    MtBdd<E> cartesianProduct = memoizedCalls.get(key);

    if (cartesianProduct != null) {
      return cartesianProduct;
    }

    if (leftTree instanceof MtBdd.Leaf<L> leftLeaf
        && rightTree instanceof MtBdd.Leaf<R> rightLeaf) {

      Set<E> elements = new HashSet<>(leftLeaf.value.size() * rightLeaf.value.size());

      for (L leftValue : leftLeaf.value) {
        for (R rightValue : rightLeaf.value) {
          E element = merger.apply(leftValue, rightValue);

          if (element != null) {
            elements.add(element);
          }
        }
      }

      @SuppressWarnings("unchecked")
      MtBdd<E> casted = (MtBdd<E>) MtBdd.of(elements.toArray());
      cartesianProduct = casted;
    } else {
      int variable = nextVariable(leftTree, rightTree);

      var falseCartesianProduct = cartesianProduct(
          descendFalseIf(leftTree, variable),
          descendFalseIf(rightTree, variable),
          merger, memoizedCalls);
      var trueCartesianProduct = cartesianProduct(
          descendTrueIf(leftTree, variable),
          descendTrueIf(rightTree, variable),
          merger, memoizedCalls);
      cartesianProduct = MtBdd.of(variable, trueCartesianProduct, falseCartesianProduct);
    }

    memoizedCalls.put(key, cartesianProduct);
    return cartesianProduct;
  }

  private static <T> MtBdd<List<T>> naryCartesianProductWithNull(
      List<? extends MtBdd<T>> trees,
      Map<? super List<MtBdd<T>>, MtBdd<List<T>>> memoizedCalls) {

    var cartesianProduct = memoizedCalls.get(trees);

    if (cartesianProduct != null) {
      return cartesianProduct;
    }

    int variable = nextVariable(trees);

    if (variable == Integer.MAX_VALUE) {
      List<T> values = new ArrayList<>(trees.size());

      for (MtBdd<T> x : trees) {
        assert x instanceof MtBdd.Leaf;
        MtBdd.Leaf<T> casted = (MtBdd.Leaf<T>) x;
        Preconditions.checkArgument(casted.value.size() <= 1);
        values.add(Iterables.getOnlyElement(casted.value, null));
      }

      cartesianProduct = MtBdd.of(Collections.unmodifiableList(values));
    } else {
      var falseTrees = trees.stream()
          .map(x -> descendFalseIf(x, variable)).toList();

      var trueTrees = trees.stream()
          .map(x -> descendTrueIf(x, variable)).toList();

      var falseCartesianProduct = naryCartesianProductWithNull(
          falseTrees, memoizedCalls);
      var trueCartesianProduct = naryCartesianProductWithNull(
          trueTrees, memoizedCalls);
      cartesianProduct = MtBdd.of(variable, trueCartesianProduct, falseCartesianProduct);
    }

    memoizedCalls.put(List.copyOf(trees), cartesianProduct);
    return cartesianProduct;
  }

  private static <T, R> MtBdd<R> naryCartesianProduct(
      List<? extends MtBdd<T>> trees,
      Function<? super List<T>, ? extends R> mapper,
      Map<? super List<MtBdd<T>>, MtBdd<R>> memoizedCalls) {

    MtBdd<R> cartesianProduct = memoizedCalls.get(trees);

    if (cartesianProduct != null) {
      return cartesianProduct;
    }

    int variable = nextVariable(trees);

    if (variable == Integer.MAX_VALUE) {
      Set<R> elements = new HashSet<>();
      List<Set<T>> values = new ArrayList<>(trees.size());

      for (MtBdd<T> x : trees) {
        assert x instanceof MtBdd.Leaf;
        values.add(((MtBdd.Leaf<T>) x).value);
      }

      for (List<T> values2 : Sets.cartesianProduct(values)) {
        R element = mapper.apply(values2);

        if (element != null) {
          elements.add(element);
        }
      }

      @SuppressWarnings("unchecked")
      var mtbdd = (MtBdd<R>) MtBdd.of(elements.toArray(Object[]::new));
      cartesianProduct = mtbdd;
    } else {
      var falseTrees = trees.stream()
          .map(x -> descendFalseIf(x, variable)).toList();

      var trueTrees = trees.stream()
          .map(x -> descendTrueIf(x, variable)).toList();

      var falseCartesianProduct = naryCartesianProduct(
          falseTrees,
          mapper, memoizedCalls);
      var trueCartesianProduct = naryCartesianProduct(
          trueTrees,
          mapper, memoizedCalls);
      cartesianProduct = MtBdd.of(variable, trueCartesianProduct, falseCartesianProduct);
    }

    memoizedCalls.put(List.copyOf(trees), cartesianProduct);
    return cartesianProduct;
  }


  private static <E> MtBdd<E> union(MtBdd<E> tree1, MtBdd<E> tree2,
      Map<Set<?>, MtBdd<E>> memoizedCalls) {
    if (tree1.equals(tree2)) {
      return tree1;
    }

    var key = Set.of(tree1, tree2);

    MtBdd<E> union = memoizedCalls.get(key);

    if (union != null) {
      return union;
    }

    int variable = nextVariable(tree1, tree2);

    if (variable == Integer.MAX_VALUE) {
      Set<E> value1 = ((MtBdd.Leaf<E>) tree1).value;
      Set<E> value2 = ((MtBdd.Leaf<E>) tree2).value;

      if (value1.isEmpty()) {
        union = tree2;
      } else if (value2.isEmpty()) {
        union = tree1;
      } else {
        var value = new HashSet<E>(value1.size() + value2.size());
        value.addAll(value1);
        value.addAll(value2);
        @SuppressWarnings("unchecked")
        var mtbdd = (MtBdd<E>) MtBdd.of(value.toArray(Object[]::new));
        union = mtbdd;
      }
    } else {
      var falseUnionProduct = union(
          descendFalseIf(tree1, variable),
          descendFalseIf(tree2, variable), memoizedCalls);
      var trueUnionProduct = union(
          descendTrueIf(tree1, variable),
          descendTrueIf(tree2, variable), memoizedCalls);
      union = MtBdd.of(variable, trueUnionProduct, falseUnionProduct);
    }

    memoizedCalls.put(key, union);
    return union;
  }

  private static int nextVariable(MtBdd<?> tree1, MtBdd<?> tree2) {
    return Math.min(
        tree1 instanceof MtBdd.Node node1 ? node1.variable : Integer.MAX_VALUE,
        tree2 instanceof MtBdd.Node node2 ? node2.variable : Integer.MAX_VALUE);
  }

  private static int nextVariable(Collection<? extends MtBdd<?>> trees) {
    int variable = Integer.MAX_VALUE;

    for (var tree : trees) {
      variable = Math.min(variable, tree instanceof MtBdd.Node node
          ? node.variable
          : Integer.MAX_VALUE);
    }

    return variable;
  }

  private static <E> MtBdd<E> descendFalseIf(MtBdd<E> tree, int variable) {
    if (tree instanceof MtBdd.Node<E> node && node.variable == variable) {
      return node.falseChild;
    } else {
      return tree;
    }
  }

  private static <E> MtBdd<E> descendTrueIf(MtBdd<E> tree, int variable) {
    if (tree instanceof MtBdd.Node<E> node && node.variable == variable) {
      return node.trueChild;
    } else {
      return tree;
    }
  }
}
