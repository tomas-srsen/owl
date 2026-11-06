/*
 * Copyright (C) 2021, 2022  (Salomon Sickert)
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

package owl.collections;

import com.google.common.base.Preconditions;
import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
import com.google.common.collect.Iterators;
import java.util.AbstractSet;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.PrimitiveIterator;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * An immutable bit set: a set of nonnegative integers whose elements are addressed as bit
 * indices, each of which has a {@code boolean} value.
 *
 * <p>This class implements {@link Set} and provides methods to access the integer elements
 * without boxing. Sets are created by the static factories and combined without modifying their
 * operands:
 * <pre>{@code
 * ImmutableBitSet letters = ImmutableBitSet.of(1, 3);
 * ImmutableBitSet extended = letters.union(ImmutableBitSet.of(3, 7));  // {1, 3, 7}
 * ImmutableBitSet common = letters.intersection(extended);              // {1, 3}
 * }</pre>
 *
 * <p>This is a simple implementation backed by either singleton values or a {@link BitSet}. Thus
 * using large indices increases the allocated memory, since the backing {@code BitSet} has no
 * sparse representation. The {@code ImmutableBitSet} instances have the following
 * characteristics:
 *
 * <ul>
 * <li>They are <i>unmodifiable</i>. Elements cannot
 * be added or removed. Calling any mutator method on the Set
 * will always cause {@code UnsupportedOperationException} to be thrown.
 * <li>They disallow {@code null} elements. Attempts to create them with
 * {@code null} elements result in {@code NullPointerException}.
 * <li>They reject duplicate elements at creation time. Duplicate elements
 * passed to a static factory method result in {@code IllegalArgumentException}.
 * <li>They are value-based.
 * Callers should make no assumptions about the identity of the returned instances.
 * Factories are free to create new instances or reuse existing ones. Therefore,
 * identity-sensitive operations on these instances (reference equality ({@code ==}),
 * identity hash code, and synchronization) are unreliable and should be avoided.
 * </ul>
 *
 * <p>The {@linkplain Comparable natural ordering} is a total order intended for sorting: the
 * empty set and the singletons, ordered by their element, come before all larger sets, and larger
 * sets are compared by size and then lexicographically by their elements. The ordering is not
 * consistent with {@code equals}.
 */
// TODO: implement SortedSet, NavigableSet
// TODO: add ImmutableBitSet.Builder
public sealed abstract class ImmutableBitSet
    extends AbstractSet<Integer>
    implements Comparable<ImmutableBitSet> {

  private ImmutableBitSet() {
  }

  /**
   * Returns the empty set, which is a shared instance.
   *
   * @return the empty set
   */
  public static ImmutableBitSet of() {
    return Small.SMALL_CACHE.get(0);
  }

  /**
   * Returns the set containing the given element.
   *
   * @param element
   *     the single element of the returned set
   * @return an immutable bit set containing exactly {@code element}
   * @throws IllegalArgumentException
   *     if {@code element} is negative
   */
  public static ImmutableBitSet of(int element) {
    Preconditions.checkArgument(element >= 0);
    return element < Small.SMALL_CACHE_LIMIT ? Small.SMALL_CACHE.get(element + 1)
        : new Small(element);
  }

  /**
   * Returns the set containing the given elements.
   *
   * <p>At least two elements are required: for fewer, use {@link #of()} or {@link #of(int)}.
   *
   * @param elements
   *     the elements of the returned set
   * @return an immutable bit set containing exactly the given elements
   * @throws IllegalArgumentException
   *     if fewer than two elements are given or two of them are equal
   * @throws IndexOutOfBoundsException
   *     if an element is negative
   */
  public static ImmutableBitSet of(int... elements) {
    BitSet builder = new BitSet();

    for (int element : elements) {
      Preconditions.checkArgument(!builder.get(element), "duplicate element: " + element);
      builder.set(element);
    }

    return Large.of(builder);
  }

  /**
   * Returns the set of all elements from {@code startInclusive} (inclusive) to {@code endExclusive}
   * (exclusive).
   *
   * <p>The result is empty if {@code startInclusive} is not smaller than {@code endExclusive}.
   *
   * @param startInclusive
   *     the smallest element of the returned set
   * @param endExclusive
   *     the first element not contained in the returned set
   * @return an immutable bit set containing all integers in the given range
   */
  public static ImmutableBitSet range(int startInclusive, int endExclusive) {
    if (startInclusive >= endExclusive) {
      return of();
    } else if (startInclusive == endExclusive - 1) {
      return of(startInclusive);
    } else {
      BitSet bitSet = new BitSet(endExclusive);
      bitSet.set(startInclusive, endExclusive);
      return Large.of(bitSet);
    }
  }

  /**
   * Returns an immutable bit set containing the set bits of the given bit set.
   *
   * <p>The bits are copied, so later modifications of {@code bitSet} do not affect the result.
   *
   * @param bitSet
   *     the bit set to copy
   * @return an immutable bit set containing exactly the set bits of {@code bitSet}
   * @throws NullPointerException
   *     if {@code bitSet} is null
   */
  public static ImmutableBitSet copyOf(BitSet bitSet) {
    switch (bitSet.cardinality()) {
      case 0:
        return of();

      case 1:
        return of(bitSet.nextSetBit(0));

      default:
        BitSet copy;

        if (bitSet.getClass() == BitSet.class) {
          copy = (BitSet) bitSet.clone();
        } else {
          // Manual copy, because the passed bitSet was subclassed and might do wonky stuff
          // in clone().
          copy = new BitSet();
          copy.or(bitSet);
        }

        return Large.of(copy);
    }
  }

  /**
   * Returns an immutable bit set containing the elements of the given collection, or the collection
   * itself if it already is an {@code ImmutableBitSet}.
   *
   * <p>Repeated elements are ignored.
   *
   * @param collection
   *     the collection of nonnegative integers to copy
   * @return an immutable bit set containing exactly the elements of {@code collection}
   * @throws NullPointerException
   *     if {@code collection} or one of its elements is null
   */
  public static ImmutableBitSet copyOf(Collection<Integer> collection) {
    if (collection instanceof ImmutableBitSet) {
      return (ImmutableBitSet) collection;
    }

    Iterator<Integer> iterator = collection.iterator();

    if (!iterator.hasNext()) {
      return of();
    }

    int firstElement = iterator.next();

    if (!iterator.hasNext()) {
      return of(firstElement);
    }

    BitSet elements = new BitSet();
    elements.set(firstElement);
    iterator.forEachRemaining(elements::set);

    if (elements.cardinality() == 1) {
      return of(firstElement);
    }

    return Large.of(elements);
  }

  /**
   * Returns the smallest element of this set.
   *
   * @return the smallest element, or an empty {@link java.util.OptionalInt} if this set is empty
   */
  public abstract OptionalInt first();

  /**
   * Returns the largest element of this set.
   *
   * @return the largest element, or an empty {@link java.util.OptionalInt} if this set is empty
   */
  public abstract OptionalInt last();

  /**
   * Returns the least element in this set strictly greater than the given element.
   *
   * <p>Note that an argument of {@link Integer#MAX_VALUE} is mishandled on sets with more than
   * one element: the internal successor computation overflows, and the least element is returned
   * instead of an empty optional.
   *
   * @param e
   *     the value to match
   * @return an {@link java.util.OptionalInt} holding the least element greater than {@code e}, or
   *     an empty one if there is no such element
   */
  public abstract OptionalInt higher(int e);

  /**
   * Returns the greatest element in this set strictly less than the given element.
   *
   * @param e
   *     the value to match
   * @return an {@link java.util.OptionalInt} holding the greatest element less than {@code e}, or
   *     an empty one if there is no such element
   */
  public abstract OptionalInt lower(int e);

  /**
   * Returns true if this set contains no element.
   *
   * @return true if this set is empty
   */
  @Override
  public abstract boolean isEmpty();

  /**
   * Tests whether the given element is contained in this set.
   *
   * @param element
   *     the element to look for
   * @return true if this set contains {@code element}
   */
  public abstract boolean contains(int element);

  /**
   * Tests whether the given object is an integer contained in this set.
   *
   * <p>Only boxed integers are compared, so a bit set or a collection passed here is reported as
   * absent even when it holds the element.
   *
   * @param o
   *     the object to look for
   * @return true if {@code o} is an integer contained in this set
   */
  @Override
  public final boolean contains(Object o) {
    if (o instanceof Integer) {
      int element = (Integer) o;
      return contains(element);
    }

    return false;
  }

  /**
   * Tests whether this set contains every element of the given bit set.
   *
   * @param set
   *     the set of elements to test
   * @return true if every element of {@code set} is contained in this set
   */
  public abstract boolean containsAll(BitSet set);

  /**
   * Tests whether this set contains every element of the given collection.
   *
   * <p>The test is delegated to {@link #containsAll(BitSet)} when the collection is another
   * immutable bit set, and otherwise the elements are tested one by one.
   *
   * @param c
   *     the collection to test
   * @return true if every element of {@code c} is contained in this set
   */
  @Override
  public final boolean containsAll(Collection<?> c) {
    if (c instanceof ImmutableBitSet.Small smallC) {
      return c.isEmpty() || contains(smallC.element);
    }

    if (c instanceof ImmutableBitSet.Large largeC) {
      return containsAll(largeC.elements);
    }

    return super.containsAll(c);
  }

  /**
   * Returns a sequential stream over the elements of this set, in increasing order.
   *
   * @return a stream of the contained elements
   */
  @Override
  public abstract Stream<Integer> stream();

  /**
   * Returns a sequential stream over the elements of this set, in increasing order, without boxing
   * them.
   *
   * @return an {@link java.util.stream.IntStream} of the contained elements
   */
  public abstract IntStream intStream();

  /**
   * Returns an iterator over the elements of this set, in increasing order, without boxing them.
   *
   * @return an unmodifiable primitive iterator over the contained elements
   */
  public abstract PrimitiveIterator.OfInt intIterator();

  /**
   * Applies the given action to every element of this set, in increasing order.
   *
   * <p>The action is forwarded to {@link #forEach(IntConsumer)}; if it is an {@link IntConsumer}
   * itself, no element is boxed.
   *
   * @param action
   *     the action applied to each element
   */
  @Override
  public final void forEach(Consumer<? super Integer> action) {
    if (action instanceof IntConsumer intAction) {
      forEach(intAction);
    } else {
      forEach((IntConsumer) action::accept);
    }
  }

  /**
   * Applies the given action to every element of this set, in increasing order.
   *
   * @param action
   *     the action applied to each element
   */
  public abstract void forEach(IntConsumer action);

  /**
   * Sets every element of this set in the given target bit set, leaving its other bits untouched.
   *
   * @param target
   *     the bit set to modify
   * @return the target bit set, for chaining
   */
  public abstract BitSet copyInto(BitSet target);

  /**
   * Returns the union of this set with the given collection of elements, which is the same as
   * {@link #union(ImmutableBitSet)} applied to a copy of {@code that}.
   *
   * @param that
   *     the elements to add
   * @return the union of both sets
   */
  public final ImmutableBitSet union(Collection<Integer> that) {
    // TODO: optimise
    return union(ImmutableBitSet.copyOf(that));
  }

  /**
   * Returns the union of this set with the given bit set, which is the same as {@link
   * #union(ImmutableBitSet)} applied to a copy of {@code that}.
   *
   * @param that
   *     the elements to add
   * @return the union of both sets
   */
  public final ImmutableBitSet union(BitSet that) {
    // TODO: optimise
    return union(ImmutableBitSet.copyOf(that));
  }

  /**
   * Returns the union of this set with another one.
   *
   * <p>If one set contains the other, the larger one is returned, so the result may be identical to
   * one of the operands.
   *
   * @param that
   *     the set to take the union with
   * @return the union of both sets
   */
  public final ImmutableBitSet union(ImmutableBitSet that) {
    if (this.containsAll(that)) {
      return this;
    }

    if (that.containsAll(this)) {
      return that;
    }

    // TODO: case distinction: Small and Large Sets.
    BitSet union = this.copyInto(new BitSet());
    that.copyInto(union);

    if (union.cardinality() > 1) {
      return Large.of(union);
    }

    return copyOf(union);
  }

  /**
   * Returns the intersection of this set with the given collection of elements, which is the same
   * as {@link #intersection(ImmutableBitSet)} applied to a copy of {@code that}.
   *
   * @param that
   *     the elements to keep
   * @return the intersection of both sets
   */
  public final ImmutableBitSet intersection(Collection<Integer> that) {
    // TODO: optimise
    return intersection(ImmutableBitSet.copyOf(that));
  }

  /**
   * Returns the intersection of this set with the given bit set, which is the same as {@link
   * #intersection(ImmutableBitSet)} applied to a copy of {@code that}.
   *
   * @param that
   *     the elements to keep
   * @return the intersection of both sets
   */
  public final ImmutableBitSet intersection(BitSet that) {
    // TODO: optimise
    return intersection(ImmutableBitSet.copyOf(that));
  }

  /**
   * Returns the intersection of this set with another one.
   *
   * <p>If one set contains the other, the smaller one is returned, so the result may be identical
   * to one of the operands.
   *
   * @param that
   *     the set to intersect with
   * @return the intersection of both sets
   */
  public final ImmutableBitSet intersection(ImmutableBitSet that) {
    if (this.containsAll(that)) {
      return that;
    }

    if (that.containsAll(this)) {
      return this;
    }

    // TODO: case distinction: Small and Large Sets.
    BitSet intersection = this.copyInto(new BitSet());
    intersection.and(that.copyInto(new BitSet()));

    if (intersection.cardinality() > 1) {
      return Large.of(intersection);
    }

    return copyOf(intersection);
  }

  /**
   * Tests whether this set and the given bit set have a common element.
   *
   * @param that
   *     the bit set to test
   * @return true if some element of this set is set in {@code that}
   */
  public boolean intersects(BitSet that) {
    if (this.isEmpty()) {
      return false;
    }

    if (this instanceof Small thisSmall) {
      return that.get(thisSmall.element);
    } else if (this instanceof Large thisLarge) {
      return thisLarge.elements.intersects(that);
    } else {
      throw new AssertionError("unreachable");
    }
  }

  /**
   * Tests whether this set and the given collection have a common element. A collection identical
   * to this set always intersects with it.
   *
   * @param that
   *     the collection to test
   * @return true if some element of this set is contained in {@code that}
   */
  public boolean intersects(Collection<Integer> that) {
    if (this.isEmpty()) {
      return false;
    }

    if (this == that) {
      return true;
    }

    if (this instanceof Large thisLarge && that instanceof Large thatLarge) {
      return thisLarge.elements.intersects(thatLarge.elements);
    }

    return !Collections.disjoint(this, that);
  }

  private static final class Small extends ImmutableBitSet {

    private static final int EMPTY_ELEMENT_VALUE = -1;
    private static final int SMALL_CACHE_LIMIT = 128;
    private static final List<Small> SMALL_CACHE = IntStream.rangeClosed(-1, 128)
        .mapToObj(Small::new).toList();

    private final int element;

    private Small(int element) {
      assert -1 <= element;
      this.element = element;
    }

    @Override
    public Iterator<Integer> iterator() {
      return isEmpty() ? Collections.emptyIterator() : Iterators.singletonIterator(element);
    }

    @Override
    public boolean isEmpty() {
      return element == EMPTY_ELEMENT_VALUE;
    }

    @Override
    public int size() {
      return isEmpty() ? 0 : 1;
    }

    @Override
    public OptionalInt first() {
      if (isEmpty()) {
        return OptionalInt.empty();
      }

      return OptionalInt.of(element);
    }

    @Override
    public OptionalInt last() {
      if (isEmpty()) {
        return OptionalInt.empty();
      }

      return OptionalInt.of(element);
    }

    @Override
    public OptionalInt higher(int e) {
      if (isEmpty() || e >= element) {
        return OptionalInt.empty();
      }

      return OptionalInt.of(element);
    }

    @Override
    public OptionalInt lower(int e) {
      if (isEmpty() || e <= element) {
        return OptionalInt.empty();
      }

      return OptionalInt.of(element);
    }

    @Override
    public boolean equals(Object o) {
      if (o == this) {
        return true;
      }

      if (!(o instanceof Set)) {
        return false;
      }

      if (o instanceof ImmutableBitSet.Large) {
        return false;
      }

      if (o instanceof ImmutableBitSet.Small) {
        return element == ((Small) o).element;
      }

      return super.equals(o);
    }

    @Override
    public int hashCode() {
      return isEmpty() ? 0 : Integer.hashCode(element);
    }

    @Override
    public boolean contains(int element) {
      return element >= 0 && element == this.element;
    }

    @Override
    public boolean containsAll(BitSet set) {
      return set.isEmpty()
          || (set.cardinality() == 1 && contains(set.nextSetBit(0)));
    }

    @Override
    public Stream<Integer> stream() {
      return isEmpty() ? Stream.empty() : Stream.of(element);
    }

    @Override
    public IntStream intStream() {
      return isEmpty() ? IntStream.empty() : IntStream.of(element);
    }

    @Override
    public PrimitiveIterator.OfInt intIterator() {
      return intStream().iterator();
    }

    @Override
    public void forEach(IntConsumer action) {
      if (!isEmpty()) {
        action.accept(element);
      }
    }

    @Override
    public BitSet copyInto(BitSet target) {
      if (!isEmpty()) {
        target.set(element);
      }

      return target;
    }

    @Override
    public int compareTo(ImmutableBitSet o) {
      if (o instanceof Large) {
        return -1;
      }

      assert o instanceof Small;
      return Integer.compare(this.element, ((Small) o).element);
    }
  }

  private static final class Large extends ImmutableBitSet {

    private static final Interner<Large> LARGE_INTERNER = Interners.newWeakInterner();

    private final BitSet elements;

    private Large(BitSet elements) {
      Preconditions.checkArgument(elements.cardinality() > 1);
      this.elements = Objects.requireNonNull(elements);
    }

    private static Large of(BitSet elements) {
      Large instance = new Large(elements);

      // We cache only 'small' instances.
      if (elements.length() < 2 * Long.SIZE && instance.size() < 4) {
        return LARGE_INTERNER.intern(instance);
      }

      return instance;
    }

    @Override
    public OptionalInt first() {
      return OptionalInt.of(elements.nextSetBit(0));
    }

    private int firstInt() {
      return elements.nextSetBit(0);
    }

    @Override
    public OptionalInt last() {
      return OptionalInt.of(elements.length() - 1);
    }

    @Override
    public OptionalInt higher(int e) {
      int nextElement = elements.nextSetBit(Math.max(0, e + 1));
      return nextElement >= 0
          ? OptionalInt.of(nextElement)
          : OptionalInt.empty();
    }

    @Override
    public OptionalInt lower(int e) {
      int previousElement = elements.previousSetBit(Math.min(-1, e - 1));
      return previousElement >= 0
          ? OptionalInt.of(previousElement)
          : OptionalInt.empty();
    }

    @Override
    public Iterator<Integer> iterator() {
      return elements.stream().boxed().iterator();
    }

    @Override
    public boolean isEmpty() {
      return false;
    }

    @Override
    public int size() {
      return elements.cardinality();
    }

    @Override
    public boolean equals(Object o) {
      if (o == this) {
        return true;
      }

      if (o instanceof ImmutableBitSet.Small) {
        return false;
      }

      if (o instanceof ImmutableBitSet.Large thatLarge) {
        return elements.equals(thatLarge.elements);
      }

      return super.equals(o);
    }

    @Override
    public int hashCode() {
      int h = 0;

      for (int i = elements.nextSetBit(0); i >= 0; i = elements.nextSetBit(i + 1)) {
        h += Integer.hashCode(i);

        // operate on index i here
        if (i == Integer.MAX_VALUE) {
          throw new IllegalStateException("Set to large");
        }
      }

      return h;
    }

    @Override
    public boolean contains(int element) {
      return element >= 0 && elements.get(element);
    }

    @Override
    public boolean containsAll(BitSet set) {
      BitSet copy = BitSet2.copyOf(set);
      copy.andNot(this.elements);
      return copy.isEmpty();
    }

    @Override
    public Stream<Integer> stream() {
      return intStream().boxed();
    }

    @Override
    public IntStream intStream() {
      return elements.stream();
    }

    @Override
    public PrimitiveIterator.OfInt intIterator() {
      return intStream().iterator();
    }

    @Override
    public void forEach(IntConsumer action) {
      intStream().forEach(action);
    }

    @Override
    public BitSet copyInto(BitSet target) {
      // It is safe to use target without worrying about target changing our internal state.
      // Implicit NullCheck.
      if (BitSet.class.equals(target.getClass())) {
        target.or(elements);
      } else {
        // safe-fallback.
        elements.stream().forEach(target::set);
      }

      return target;
    }

    @Override
    public int compareTo(ImmutableBitSet o) {
      if (o instanceof Small) {
        return 1;
      }

      assert o instanceof Large;
      int sizeComparison = Integer.compare(this.size(), o.size());

      if (sizeComparison != 0) {
        return sizeComparison;
      }

      int firstElementComparison = Integer.compare(firstInt(), ((Large) o).firstInt());

      if (firstElementComparison != 0) {
        return firstElementComparison;
      }

      return Arrays.compare(elements.stream().toArray(), ((Large) o).elements.stream().toArray());
    }
  }
}
