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

package owl.collections;

import java.util.AbstractSet;
import java.util.BitSet;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Static helpers for {@link java.util.BitSet}, which the library uses as its mutable set of small
 * integers.
 *
 * <p>{@code java.util.BitSet} does not implement {@link java.util.Set}; {@link #asSet(BitSet)}
 * provides a view when a collection is required, and the {@code copyOf}/{@code of} methods bridge
 * to and from the immutable {@link ImmutableBitSet}.
 */
public final class BitSet2 {

  private BitSet2() {}

  /**
   * Returns an empty bit set.
   */
  public static BitSet of() {
    return new BitSet();
  }

  /**
   * Returns a bit set containing the single given index.
   */
  public static BitSet of(int e0) {
    BitSet bitSet = new BitSet();
    bitSet.set(e0);
    return bitSet;
  }

  /**
   * Returns a bit set containing the two given indices.
   *
   * @throws IllegalArgumentException
   *     if the two indices are equal
   */
  public static BitSet of(int e0, int e1) {
    if (e0 == e1) {
      throw new IllegalArgumentException("duplicate element: " + e0);
    }

    BitSet bitSet = new BitSet();
    bitSet.set(e0);
    bitSet.set(e1);
    return bitSet;
  }

  /**
   * Returns a bit set containing the given indices.
   *
   * @throws IllegalArgumentException
   *     if two of the given indices are equal
   */
  public static BitSet of(int... elements) {
    BitSet bitSet = new BitSet(elements.length);

    for (int element : elements) {
      if (bitSet.get(element)) {
        throw new IllegalArgumentException("duplicate element: " + element);
      }

      bitSet.set(element);
    }

    return bitSet;
  }

  /**
   * Returns a shallow copy of the given bit set.
   */
  public static BitSet copyOf(BitSet bitSet) {
    if (bitSet.getClass() == BitSet.class) {
      return (BitSet) bitSet.clone();
    }

    // Manual copy, because the passed bitSet was subclassed and might do wonky stuff in clone().
    BitSet copy = new BitSet();
    copy.or(bitSet);
    return copy;
  }

  /**
   * Returns a mutable bit set holding the same indices as the given immutable set.
   */
  public static BitSet copyOf(ImmutableBitSet set) {
    return set.copyInto(new BitSet());
  }

  /**
   * Returns a bit set holding the indices contained in the given collection.
   */
  public static BitSet copyOf(Collection<Integer> set) {
    BitSet bitSet = new BitSet(set.size());
    set.forEach(bitSet::set);
    return bitSet;
  }

  /**
   * Returns a bit set holding the indices that the given function assigns to the elements of the
   * given collection.
   *
   * @param set
   *     the collection of elements to convert
   * @param mapping
   *     the function assigning an index to each element
   * @return a bit set containing the index of every element of {@code set}
   */
  public static <S> BitSet copyOf(Collection<? extends S> set, ToIntFunction<? super S> mapping) {
    BitSet bitSet = new BitSet(set.size());

    for (S s : set) {
      bitSet.set(mapping.applyAsInt(s));
    }

    return bitSet;
  }

  /**
   * Returns a view of the given bit set as a {@link SortedSet} of integers. All changes of the
   * underlying bit set are reflected in the view and vice versa.
   *
   * <p>This method acts as bridge between bit-set-based and collection-based APIs, in combination
   * with {@link BitSet2#copyOf(Collection)}, similar to {@link java.util.Arrays#asList}.
   *
   * <p>The view iterates in ascending order. The {@link SortedSet} operations {@code subSet},
   * {@code headSet}, and {@code tailSet} are not supported and throw an {@link
   * UnsupportedOperationException}.
   *
   * @param bitSet
   *     the bit set for which the view is created
   * @return a sorted-set view of {@code bitSet}
   */
  // TODO: add asUnmodifiableSet() to give an unmodifiable view of the BitSet.
  public static SortedSet<Integer> asSet(BitSet bitSet) {
    return new SetView(bitSet);
  }

  /**
   * Returns a fresh set of the elements that the given function assigns to the indices of the
   * given bit set.
   *
   * <p>Unlike the single-argument {@link #asSet(BitSet)}, the result is not a view: it is
   * unconnected to the bit set.
   *
   * @param bs
   *     the bit set whose set indices are converted
   * @param stateMap
   *     the function assigning an element to each set index
   * @return a set containing the image of every index set in {@code bs}
   */
  public static <S> Set<? extends S> asSet(BitSet bs, IntFunction<? extends S> stateMap) {
    return bs.stream().mapToObj(stateMap).collect(Collectors.toSet());
  }

  /**
   * Returns the integer that encodes the given bit set: the returned value has bit {@code i} set
   * if and only if {@code bs} contains the index {@code i}.
   *
   * <p>The empty bit set is encoded as {@code 0}. {@link #fromInt(int)} is the inverse of this
   * method.
   *
   * @param bs
   *     the bit set to encode
   * @return the integer whose bits are the elements of {@code bs}
   * @throws IllegalArgumentException
   *     if {@code bs} has a set bit at index 64 or above
   * @throws ArithmeticException
   *     if the two's-complement value of the bits does not fit into an {@code int}, i.e., some
   *     but not all of the bits 31 to 63 are set
   */
  public static int toInt(BitSet bs) {
    if (bs.isEmpty()) {
      return 0;
    }

    long[] bits = bs.toLongArray();

    if (bits.length != 1) {
      throw new IllegalArgumentException();
    }

    return StrictMath.toIntExact(bits[0]);
  }

  /**
   * Returns the bit set that encodes the given integer: the returned set contains the index
   * {@code j} if and only if bit {@code j} of the integer's two's-complement representation (as
   * a 64-bit value) is set.
   *
   * <p>For a negative integer, the sign extension sets the indices 32 to 63.
   *
   * @param i
   *     the integer to decode
   * @return the bit set whose elements are the set bits of {@code i}
   */
  public static BitSet fromInt(int i) {
    return BitSet.valueOf(new long[] {i});
  }

  /**
   * Returns the union of the two bit sets without modifying either of them.
   */
  public static BitSet union(BitSet a, BitSet b) {
    BitSet ret = (BitSet) a.clone();
    ret.or(b);
    return ret;
  }

  /**
   * Returns the intersection of the two bit sets without modifying either of them.
   */
  public static BitSet intersection(BitSet a, BitSet b) {
    BitSet ret = (BitSet) a.clone();
    ret.and(b);
    return ret;
  }

  /**
   * Returns the difference of the two bit sets without modifying either of them.
   */
  public static BitSet without(BitSet a, BitSet b) {
    BitSet ret = (BitSet) a.clone();
    ret.andNot(b);
    return ret;
  }

  private static class SetView extends AbstractSet<Integer> implements SortedSet<Integer> {

    private final BitSet bitSet;

    private SetView(BitSet bitSet) {
      this.bitSet = bitSet;
    }

    @Override
    public Comparator<? super Integer> comparator() {
      return Integer::compareTo;
    }

    @Override
    public SortedSet<Integer> subSet(Integer fromElement, Integer toElement) {
      throw new UnsupportedOperationException();
    }

    @Override
    public SortedSet<Integer> headSet(Integer toElement) {
      throw new UnsupportedOperationException();
    }

    @Override
    public SortedSet<Integer> tailSet(Integer fromElement) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Integer first() {
      int value = bitSet.nextSetBit(0);

      if (value < 0) {
        throw new NoSuchElementException();
      }

      return value;
    }

    @Override
    public Integer last() {
      int value = bitSet.previousSetBit(bitSet.length() - 1);

      if (value < 0) {
        throw new NoSuchElementException();
      }

      return value;
    }

    @Override
    public boolean contains(Object o) {
      if (o instanceof Integer) {
        int element = (Integer) o;
        return bitSet.get(element);
      }

      return false;
    }

    @Override
    public boolean add(Integer i) {
      boolean oldValue = bitSet.get(i);
      bitSet.set(i);
      return !oldValue;
    }

    @Override
    public boolean remove(Object o) {
      if (!(o instanceof Integer)) {
        return false;
      }

      int i = (Integer) o;
      boolean oldValue = bitSet.get(i);
      bitSet.clear(i);
      return oldValue;
    }

    @Override
    public void clear() {
      bitSet.clear();
    }

    @Override
    public boolean removeAll(Collection<?> c) {
      Objects.requireNonNull(c);
      boolean modified = false;

      if (size() > c.size()) {
        for (Object e : c) {
          modified |= remove(e);
        }
      } else {
        for (int i = bitSet.nextSetBit(0); i >= 0; i = bitSet.nextSetBit(i + 1)) {
          if (c.contains(i)) {
            bitSet.clear(i);
            modified = true;
          }

          if (i == Integer.MAX_VALUE) {
            break; // or (i+1) would overflow
          }
        }
      }

      return modified;
    }

    @Override
    public boolean retainAll(Collection<?> c) {
      Objects.requireNonNull(c);
      boolean modified = false;

      for (int i = bitSet.nextSetBit(0); i >= 0; i = bitSet.nextSetBit(i + 1)) {
        if (!c.contains(i)) {
          bitSet.clear(i);
          modified = true;
        }

        if (i == Integer.MAX_VALUE) {
          break; // or (i+1) would overflow
        }
      }

      return modified;
    }

    @Override
    public Iterator<Integer> iterator() {
      return bitSet.stream().iterator();
    }

    @Override
    public Stream<Integer> stream() {
      return bitSet.stream().boxed();
    }

    @Override
    public boolean isEmpty() {
      return bitSet.isEmpty();
    }

    @Override
    public int size() {
      return bitSet.cardinality();
    }
  }

  /**
   * Returns an iterable over all bit sets whose elements are drawn from the indices below {@code
   * i}, i.e., over every subset of the indices from {@code 0} to {@code i - 1}.
   *
   * <p>Every yielded bit set is freshly constructed. Creating the iterator of the returned
   * iterable throws an {@link IndexOutOfBoundsException} if {@code i} is negative.
   *
   * @param i
   *     the number of indices to draw from, i.e., the maximal length of the yielded bit sets
   * @return an iterable yielding every subset of the indices below {@code i}
   */
  public static Iterable<BitSet> powerSet(int i) {
    if (i < PowerBitSetSimpleIterator.MAX_LENGTH) {
      return () -> new PowerBitSetSimpleIterator(i);
    }

    return () -> new PowerBitSetIterator(ImmutableBitSet.range(0, i));
  }

  /**
   * Returns an iterable over all subsets of the given bit set, i.e., over every bit set whose
   * elements are drawn from the elements of {@code basis}.
   *
   * <p>Every yielded bit set is freshly constructed. The bit sets need not be contiguous: for a
   * basis containing the indices 3 and 7, the iterable yields the four subsets of that index set.
   *
   * @param basis
   *     the set of indices the subsets are drawn from
   * @return an iterable yielding every subset of {@code basis}
   */
  public static Iterable<BitSet> powerSet(BitSet basis) {
    int length = basis.length();

    // Check if the basis is continuous and does not exceed MAX_LENGTH.
    if (length == basis.cardinality()
      && length < PowerBitSetSimpleIterator.MAX_LENGTH) {

      return () -> new PowerBitSetSimpleIterator(length);
    }

    var basisCopy = ImmutableBitSet.copyOf(basis);
    return () -> new PowerBitSetIterator(basisCopy);
  }

  private static final class PowerBitSetSimpleIterator implements Iterator<BitSet> {

    // MAX_LENGTH < Long.SIZE - 1
    private static final int MAX_LENGTH = 60;

    private final long maxValue;
    private long value;

    private PowerBitSetSimpleIterator(int size) {
      Objects.checkIndex(size, MAX_LENGTH);
      maxValue = 1L << ((long) size);
      value = 0;
    }

    @Override
    public boolean hasNext() {
      return value < maxValue;
    }

    @Override
    public BitSet next() {
      if (!hasNext()) {
        throw new NoSuchElementException("No next element");
      }

      BitSet bitSet = BitSet.valueOf(new long[]{value});
      value++;
      return bitSet;
    }
  }

  private static final class PowerBitSetIterator implements Iterator<BitSet> {
    private final ImmutableBitSet baseSet;
    private final BitSet iteration;
    private final int baseCardinality;
    private int numSetBits = -1;

    private PowerBitSetIterator(ImmutableBitSet baseSet) {
      this.baseSet = baseSet;
      this.baseCardinality = baseSet.size();
      this.iteration = new BitSet(32);
    }

    @Override
    public boolean hasNext() {
      return numSetBits < baseCardinality;
    }

    @Override
    public BitSet next() {
      if (numSetBits == -1) {
        numSetBits = 0;
        return copyOf(iteration);
      }

      if (numSetBits == baseCardinality) {
        throw new NoSuchElementException("No next element");
      }

      var iterator = baseSet.intIterator();
      while (iterator.hasNext()) {
        int index = iterator.nextInt();
        if (iteration.get(index)) {
          iteration.clear(index);
          numSetBits -= 1;
        } else {
          iteration.set(index);
          numSetBits += 1;
          break;
        }
      }

      return copyOf(iteration);
    }
  }
}
