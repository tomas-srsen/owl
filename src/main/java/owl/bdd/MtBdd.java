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

import static owl.logic.propositional.PropositionalFormula.falseConstant;
import static owl.logic.propositional.PropositionalFormula.trueConstant;

import com.google.common.base.Preconditions;
import com.google.common.collect.Maps;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;

/**
 * A multi-terminal binary decision diagram (MTBDD).
 *
 * <p>This class provides an implementation of ordered, but not necessarily reduced, MTBDDs. A tree
 * tests its variables in increasing order and stores, at each leaf, a set of values reached by
 * exactly the valuations that satisfy the tests along the path to it; {@link #get(BitSet)} returns
 * that set for a given valuation. Trees are immutable, and subtrees are freely shared between
 * trees. Construct a tree with the {@code of} factories or over the guards of a map, and combine
 * trees value-wise with {@link MtBddOperations}:
 *
 * <pre>{@code
 * Map<String, PropositionalFormula<Integer>> guards = new HashMap<>();
 * guards.put("red", Variable.of(0));
 * guards.put("blue", Negation.of(Variable.of(0)));
 * MtBdd<String> tree = MtBdd.of(guards);
 *
 * BitSet valuation = new BitSet();  // variable 0 is false
 * Set<String> labels = tree.get(valuation);  // [blue]
 * }</pre>
 *
 * @param <E>
 *     the elements stored at the leaves of the MTBDD
 */
public abstract sealed class MtBdd<E> {

  private MtBdd() {
  }

  /**
   * Returns the tree that stores no value at any valuation.
   *
   * <p>The returned instance is shared.
   *
   * @return the tree consisting of the empty leaf
   */
  @SuppressWarnings("unchecked")
  public static <E> MtBdd<E> of() {
    return (MtBdd<E>) Leaf.EMPTY;
  }

  /**
   * Returns the tree that stores the given value at every valuation.
   *
   * @param value
   *     the value to store
   * @return a leaf storing exactly {@code value}
   * @throws NullPointerException
   *     if {@code value} is null
   */
  public static <E> MtBdd<E> of(E value) {
    return new Leaf<>(Set.of(value));
  }

  /**
   * Returns the tree that stores both given values at every valuation.
   *
   * @param value1
   *     the first value to store
   * @param value2
   *     the second value to store
   * @return a leaf storing exactly {@code value1} and {@code value2}
   * @throws IllegalArgumentException
   *     if both values are equal
   * @throws NullPointerException
   *     if one of the values is null
   */
  public static <E> MtBdd<E> of(E value1, E value2) {
    return new Leaf<>(Set.of(value1, value2));
  }

  /**
   * Returns the tree that stores all given values at every valuation.
   *
   * @param values
   *     the values to store
   * @return a leaf storing exactly the given values
   * @throws IllegalArgumentException
   *     if two of the given values are equal
   * @throws NullPointerException
   *     if one of the values is null
   */
  @SafeVarargs
  @SuppressWarnings("varargs")
  public static <E> MtBdd<E> of(E... values) {
    return new Leaf<>(values);
  }

  /**
   * Returns the tree that stores the values of the given collection at every valuation, or the
   * empty tree if the collection is empty.
   *
   * @param value
   *     the values to store
   * @return a leaf storing exactly the values of {@code value}
   * @throws NullPointerException
   *     if {@code value} or one of its elements is null
   */
  public static <E> MtBdd<E> copyOf(Collection<? extends E> value) {
    return value.isEmpty() ? of() : new Leaf<>(Set.copyOf(value));
  }

  /**
   * Returns the tree that tests the given variable and continues in the child matching its value.
   *
   * <p>If both children are equal, the node is omitted and {@code trueChild} is returned. Since a
   * tree tests its variables in increasing order, the variables of the children must be larger than
   * {@code variable}.
   *
   * @param variable
   *     the index of the tested variable
   * @param trueChild
   *     the subtree to continue in if {@code variable} holds
   * @param falseChild
   *     the subtree to continue in if {@code variable} does not hold
   * @return a tree testing {@code variable} and branching into the two children
   * @throws IndexOutOfBoundsException
   *     if {@code variable} is negative or not smaller than the variable of a child that is
   *     itself a node
   * @throws NullPointerException
   *     if one of the children is null
   */
  public static <E> MtBdd<E> of(int variable, MtBdd<E> trueChild, MtBdd<E> falseChild) {
    if (trueChild.equals(falseChild)) {
      return trueChild;
    }

    return new Node<>(variable, trueChild, falseChild);
  }

  /**
   * Creates a tree that stores every key of the given map at the valuations satisfying its formula.
   *
   * <p>The returned tree contains a key {@code k} for a valuation if and only if {@code map.get(k)}
   * is satisfied by that valuation.
   *
   * @param map
   *     a map from values to propositional formulas over variable indices
   * @return a tree mapping every valuation onto the values whose formula it satisfies
   * @throws IllegalArgumentException
   *     if the smallest variable occurring in the formulas is negative or {@code Integer.MAX_VALUE}
   */
  public static <E> MtBdd<E> of(Map<E, PropositionalFormula<Integer>> map) {
    ArrayList<E> keys = new ArrayList<>(map.size());
    ArrayList<PropositionalFormula<Integer>> values = new ArrayList<>(map.size());

    map.forEach((key, value) -> {
      keys.add(key);
      values.add(value);
    });

    return of(keys, values, new HashMap<>());
  }

  private static <E> MtBdd<E> of(
      ArrayList<E> keys,
      ArrayList<PropositionalFormula<Integer>> values,
      HashMap<ArrayList<PropositionalFormula<Integer>>, MtBdd<E>> cache) {

    var tree = cache.get(values);

    if (tree != null) {
      return tree;
    }

    int nextVariable = Integer.MAX_VALUE;

    for (PropositionalFormula<Integer> formula : values) {
      var variable = formula.minVariable(Integer::compareTo);
      if (variable != null) {
        nextVariable = Math.min(nextVariable, variable);
        Preconditions.checkArgument(0 <= nextVariable && nextVariable < Integer.MAX_VALUE);
      }
    }

    if (nextVariable == Integer.MAX_VALUE) {
      List<E> trueKeys = new ArrayList<>();

      for (int i = 0, s = keys.size(); i < s; i++) {
        var value = values.get(i);
        assert value.isTrue() || value.isFalse();
        if (value.isTrue()) {
          trueKeys.add(keys.get(i));
        }
      }

      // Cannot access E[]-constructor.
      @SuppressWarnings("unchecked")
      MtBdd<E> leaf = (MtBdd<E>) MtBdd.of(trueKeys.toArray());
      return leaf;
    }

    int smallestVariable = nextVariable;

    ArrayList<PropositionalFormula<Integer>> trueValues = new ArrayList<>(values.size());
    ArrayList<PropositionalFormula<Integer>> falseValues = new ArrayList<>(values.size());

    for (PropositionalFormula<Integer> value : values) {
      if (value.containsVariable(smallestVariable)) {
        trueValues.add(value.substitute(smallestVariable, trueConstant()));
        falseValues.add(value.substitute(smallestVariable, falseConstant()));
      } else {
        trueValues.add(value);
        falseValues.add(value);
      }
    }

    MtBdd<E> newTree = of(smallestVariable, of(keys, trueValues, cache), of(keys, falseValues, cache));
    cache.put(values, newTree);
    return newTree;
  }

  /**
   * Returns the values stored at the given valuation.
   *
   * <p>Bits that are not set in {@code valuation} are read as false, and the returned set is
   * unmodifiable.
   *
   * @param valuation
   *     the valuation to evaluate this tree at
   * @return the unmodifiable set of values stored at {@code valuation}, possibly empty
   */
  public abstract Set<E> get(BitSet valuation);

  /**
   * Returns the values stored at the given valuation.
   *
   * <p>Elements that are missing from {@code valuation} are read as false, and the returned set is
   * unmodifiable.
   *
   * @param valuation
   *     the valuation to evaluate this tree at
   * @return the unmodifiable set of values stored at {@code valuation}, possibly empty
   */
  public abstract Set<E> get(ImmutableBitSet valuation);

  /**
   * Collects all values occurring in this tree in a single set.
   *
   * <p>The returned set is not retained by this tree. It is freshly created and modifiable unless
   * this tree is a leaf, in which case the unmodifiable value set of that leaf is returned.
   *
   * @return the set of all values stored in this tree
   */
  public Set<E> flatValues() {
    Set<E> values = new HashSet<>();
    memoizedFlatValues(values, Collections.newSetFromMap(new IdentityHashMap<>()));
    return values;
  }

  // TODO: add allLeavesMatch().
  /**
   * Returns the value sets stored at the leaves of this tree, reporting equal leaves only once.
   *
   * <p>The returned set is freshly created and not retained by this tree.
   *
   * @return a set containing the value set of every leaf of this tree
   */
  public final Set<Set<E>> values() {
    Set<Set<E>> values = new HashSet<>();
    memoizedValues(values, Collections.newSetFromMap(new IdentityHashMap<>()));
    return values;
  }

  /**
   * Returns a map from every value stored in this tree to the set of valuations that reach a leaf
   * containing it, using the variables of this tree unchanged.
   *
   * <p>This is the counterpart of {@link BddSetFactory#toMtBdd(java.util.Map)}, which builds a tree
   * from such a map.
   *
   * @param factory
   *     the factory to create the returned sets with
   * @return a map from every stored value onto the valuations yielding it
   */
  public final Map<E, BddSet> inverse(BddSetFactory factory) {
    return inverse(factory, IntUnaryOperator.identity());
  }

  /**
   * Returns a map from every value stored in this tree to the set of valuations that reach a leaf
   * containing it, with the variables renamed by the given mapping.
   *
   * <p>If this tree is a leaf, the returned map is a view that maps every stored value onto the set
   * of all valuations.
   *
   * @param factory
   *     the factory to create the returned sets with
   * @param mapping
   *     a function mapping every variable of this tree onto a variable of {@code factory}
   * @return a map from every stored value onto the valuations yielding it
   * @throws IndexOutOfBoundsException
   *     if {@code mapping} returns a negative variable for a variable of this tree
   */
  public final Map<E, BddSet> inverse(BddSetFactory factory, IntUnaryOperator mapping) {
    return memoizedInverse(factory, new HashMap<>(), mapping);
  }

  /**
   * Returns a tree of the same shape whose leaves contain the values obtained by applying the given
   * function to their value sets.
   *
   * <p>Subtrees that are equal are mapped only once, so the function may be called less often than
   * this tree has leaves. Nodes whose two children become equal are omitted.
   *
   * @param mapper
   *     the function applied to the value set of every leaf; it must not return {@code null}
   * @param <T>
   *     the type of the values of the returned tree
   * @return a tree storing the mapped values
   */
  public final <T> MtBdd<T> map(
      Function<? super Set<E>, ? extends Set<? extends T>> mapper) {
    return memoizedMap(mapper, new HashMap<>());
  }

  /**
   * Applies the given function to the value sets of the leaves of this subtree, reusing the results
   * already recorded in {@code memoizedCalls}.
   *
   * <p>Results are recorded per subtree, and subtrees are looked up by {@code equals}, so
   * structurally equal subtrees are mapped only once.
   *
   * @param mapper
   *     the function applied to the value set of every leaf; it must not return {@code null}
   * @param memoizedCalls
   *     a map from the already mapped subtrees onto their result, modified by this method
   * @param <T>
   *     the type of the values of the returned tree
   * @return a tree of the same shape storing the mapped value sets
   */
  protected abstract <T> MtBdd<T> memoizedMap(
      Function<? super Set<E>, ? extends Set<? extends T>> mapper,
      Map<MtBdd<E>, MtBdd<T>> memoizedCalls);

  /**
   * Collects the valuations reaching a leaf that stores each value of this subtree, reusing the
   * results already recorded in {@code memoizedCalls}.
   *
   * @param factory
   *     the factory to create the returned sets with
   * @param memoizedCalls
   *     a map from the already visited subtrees onto their result, modified by this method
   * @param mapping
   *     a function mapping every variable of this tree onto a variable of {@code factory}
   * @return a map from every value stored below this subtree onto the valuations yielding it
   */
  protected abstract Map<E, BddSet> memoizedInverse(
      BddSetFactory factory,
      Map<MtBdd<E>, Map<E, BddSet>> memoizedCalls,
      IntUnaryOperator mapping);

  /**
   * Adds every value stored in this subtree to the given set, skipping the nodes recorded as
   * visited.
   *
   * @param values
   *     the set to add the stored values to, modified by this method
   * @param seenNodes
   *     the nodes already visited; the public entry points pass a set that compares nodes by
   *     identity
   */
  protected abstract void memoizedFlatValues(Set<E> values, Set<MtBdd<E>> seenNodes);

  /**
   * Adds the value set of every leaf below this subtree to the given set, skipping the nodes
   * recorded as visited.
   *
   * @param values
   *     the set to add the leaf value sets to, modified by this method
   * @param seenNodes
   *     the nodes already visited; the public entry points pass a set that compares nodes by
   *     identity
   */
  protected abstract void memoizedValues(
      Set<Set<E>> values, Set<MtBdd<E>> seenNodes);

  /**
   * A leaf of an {@link MtBdd}, storing an unmodifiable set of values that is returned for every
   * valuation.
   */
  public static final class Leaf<E> extends MtBdd<E> {

    private static final MtBdd<?> EMPTY = new Leaf<>(Set.of());

    /**
     * The unmodifiable set of values that this leaf stores at every valuation.
     */
    public final Set<E> value;

    private Leaf(E[] value) {
      this.value = Set.of(value);
    }

    private Leaf(Set<E> value) {
      this.value = Set.copyOf(value);
    }

    @Override
    public Set<E> get(BitSet valuation) {
      return value;
    }

    @Override
    public Set<E> get(ImmutableBitSet valuation) {
      return value;
    }

    @Override
    public Set<E> flatValues() {
      return value;
    }

    /**
     * Adds all values stored in this leaf to {@code values}, without regard to {@code seenNodes}.
     */
    @Override
    protected void memoizedFlatValues(Set<E> values, Set<MtBdd<E>> seenNodes) {
      values.addAll(value);
    }

    /**
     * Adds the value set of this leaf to {@code values}, without regard to {@code seenNodes}.
     */
    @Override
    protected void memoizedValues(Set<Set<E>> values, Set<MtBdd<E>> seenNodes) {
      values.add(value);
    }

    /**
     * Returns the leaf storing the image of this leaf's value set under the given function,
     * recording the result in {@code memoizedCalls} and returning a recorded result again.
     */
    @Override
    protected <T> MtBdd<T> memoizedMap(
        Function<? super Set<E>, ? extends Set<? extends T>> mapper,
        Map<MtBdd<E>, MtBdd<T>> memoizedCalls) {

      return memoizedCalls.computeIfAbsent(this, x -> copyOf(mapper.apply(value)));
    }

    /**
     * Returns a view that maps every value stored in this leaf onto the set of all valuations of
     * {@code factory}, recording it in {@code memoizedCalls} and returning a recorded result again.
     *
     * <p>The {@code mapping} is not used, since a leaf is reached from every valuation.
     *
     * @return a view mapping the values of this leaf onto the set of all valuations
     */
    @Override
    protected Map<E, BddSet> memoizedInverse(
        BddSetFactory factory,
        Map<MtBdd<E>, Map<E, BddSet>> memoizedCalls,
        IntUnaryOperator mapping) {

      return memoizedCalls.computeIfAbsent(this, x -> Maps.asMap(value, y -> factory.of(true)));
    }

    /**
     * Returns true if the given object is a leaf storing exactly the same values as this leaf.
     *
     * @param o
     *     the object to compare this leaf with
     * @return true if {@code o} is a leaf storing exactly the values of this leaf
     */
    @Override
    public boolean equals(Object o) {
      return this == o || (o instanceof Leaf && value.equals(((Leaf<?>) o).value));
    }

    /**
     * Returns the hash code of the value set of this leaf.
     *
     * @return the hash code of the value set of this leaf
     */
    @Override
    public int hashCode() {
      return value.hashCode();
    }

    /**
     * Returns the value set of this leaf enclosed in parentheses.
     *
     * @return the value set of this leaf in parentheses
     */
    @Override
    public String toString() {
      return "(" + value + ')';
    }
  }

  /**
   * A node of an {@link MtBdd} testing a propositional variable and continuing in the child
   * matching its value.
   *
   * <p>The variables of both children are strictly larger than {@link #variable}, and the two
   * children are never equal.
   */
  public static final class Node<E> extends MtBdd<E> {

    /**
     * The index of the propositional variable tested at this node.
     */
    public final int variable;
    /**
     * The subtree to continue in if {@link #variable} holds.
     */
    public final MtBdd<E> trueChild;
    /**
     * The subtree to continue in if {@link #variable} does not hold.
     */
    public final MtBdd<E> falseChild;
    private final int hashCode;

    private Node(int variable, MtBdd<E> trueChild, MtBdd<E> falseChild) {
      if (trueChild instanceof Node<E> trueNode) {
        Objects.checkIndex(variable, trueNode.variable);
      }

      if (falseChild instanceof Node<E> falseNode) {
        Objects.checkIndex(variable, falseNode.variable);
      }

      this.variable = variable;
      this.trueChild = trueChild;
      this.falseChild = falseChild;

      int result = (1000003) ^ variable;
      result = (1000003 * result) ^ trueChild.hashCode();
      result = (1000003 * result) ^ falseChild.hashCode();
      this.hashCode = result;
    }

    @Override
    public Set<E> get(BitSet valuation) {
      return valuation.get(variable) ? trueChild.get(valuation) : falseChild.get(valuation);
    }

    @Override
    public Set<E> get(ImmutableBitSet valuation) {
      return valuation.contains(variable) ? trueChild.get(valuation) : falseChild.get(valuation);
    }

    /**
     * Adds the values stored below this node to {@code values}, returning immediately if {@code
     * seenNodes} already contains this node.
     */
    @Override
    protected void memoizedFlatValues(Set<E> values, Set<MtBdd<E>> seenNodes) {
      if (!seenNodes.add(this)) {
        return;
      }

      trueChild.memoizedFlatValues(values, seenNodes);
      falseChild.memoizedFlatValues(values, seenNodes);
    }

    /**
     * Adds the value sets of the leaves below this node to {@code values}, returning immediately if
     * {@code seenNodes} already contains this node.
     */
    @Override
    protected void memoizedValues(
        Set<Set<E>> values,
        Set<MtBdd<E>> seenNodes) {

      if (!seenNodes.add(this)) {
        return;
      }

      trueChild.memoizedValues(values, seenNodes);
      falseChild.memoizedValues(values, seenNodes);
    }

    // Perfect for fork/join-parallesism
    /**
     * Maps the value sets below both children and rebuilds this node from the results, returning
     * the recorded result if this node was mapped before.
     *
     * <p>The node is omitted if the two mapped children turn out to be equal; see {@link
     * MtBdd#of(int, MtBdd, MtBdd)}.
     */
    @Override
    protected <T> MtBdd<T> memoizedMap(
        Function<? super Set<E>, ? extends Set<? extends T>> mapper,
        Map<MtBdd<E>, MtBdd<T>> memoizedCalls) {

      MtBdd<T> mappedNode = memoizedCalls.get(this);

      if (mappedNode != null) {
        return mappedNode;
      }

      MtBdd<T> newTree = of(variable,
          trueChild.memoizedMap(mapper, memoizedCalls),
          falseChild.memoizedMap(mapper, memoizedCalls));
      memoizedCalls.put(this, newTree);
      return newTree;
    }

    /**
     * Merges the maps of the two children, restricting the sets of the true child to the valuations
     * in which the mapped variable of this node holds and those of the false child to the
     * valuations in which it does not.
     *
     * <p>The merged map is recorded in {@code memoizedCalls} and returned by later calls for this
     * node.
     *
     * @return a map from every value stored below this node onto the valuations yielding it
     */
    @Override
    protected Map<E, BddSet> memoizedInverse(
        BddSetFactory factory,
        Map<MtBdd<E>, Map<E, BddSet>> memoizedCalls,
        IntUnaryOperator mapping) {

      Map<E, BddSet> map = memoizedCalls.get(this);

      if (map != null) {
        return map;
      }

      var trueMask = factory.of(mapping.applyAsInt(variable));
      var falseMask = trueMask.complement();
      var newMap = new HashMap<E, BddSet>();

      trueChild.memoizedInverse(factory, memoizedCalls, mapping).forEach(
          (key, set) -> newMap.merge(key, set.intersection(trueMask), BddSet::union));
      falseChild.memoizedInverse(factory, memoizedCalls, mapping).forEach(
          (key, set) -> newMap.merge(key, set.intersection(falseMask), BddSet::union));

      memoizedCalls.put(this, newMap);
      return newMap;
    }

    /**
     * Returns true if the given object is a node testing the same variable with pointwise equal
     * children.
     *
     * @param o
     *     the object to compare this node with
     * @return true if {@code o} is a node testing the same variable with equal children
     */
    @Override
    public boolean equals(Object o) {
      if (this == o) {
        return true;
      }

      if (!(o instanceof Node<?> that)) {
        return false;
      }

      return hashCode == that.hashCode
          && variable == that.variable
          && trueChild.equals(that.trueChild)
          && falseChild.equals(that.falseChild);
    }

    /**
     * Returns the hash code that was computed from the tested variable and the two children when
     * this node was created.
     *
     * @return the precomputed hash code of this node
     */
    @Override
    public int hashCode() {
      return hashCode;
    }

    /**
     * Returns the tested variable together with the two children, in the form {@code (V: 3, tt:
     * ..., ff: ...)}.
     *
     * @return a parenthesized representation of this node
     */
    @Override
    public String toString() {
      return String.format("(V: %d, tt: %s, ff: %s)", variable, trueChild, falseChild);
    }
  }
}
