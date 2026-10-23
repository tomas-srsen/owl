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

package owl.cinterface;

import java.util.Arrays;
import java.util.Collection;
import java.util.Objects;
import org.graalvm.nativeimage.c.type.CIntPointer;
import org.graalvm.word.WordFactory;
import owl.util.ArraysSupport;

/**
 * Growable {@code int} buffer in unmanaged memory. Moving into a {@link CIntVector} transfers
 * ownership of the buffer, after which the builder must not be used again.
 */
public final class CIntVectorBuilder {

  private CIntPointer elements;
  private int capacity;
  private int size;

  /**
   * Creates a builder with room for 64 values.
   */
  public CIntVectorBuilder() {
    this(64);
  }

  /**
   * Creates a builder with room for a given number of values.
   *
   * @param initialCapacity
   *     the number of values the buffer holds without growing
   * @throws IllegalArgumentException
   *     if {@code initialCapacity} is negative
   */
  public CIntVectorBuilder(int initialCapacity) {
    this.size = 0;
    this.elements = UnmanagedMemory.mallocCIntPointer(initialCapacity);
    this.capacity = initialCapacity;
  }

  /**
   * Adds no values.
   *
   * <p>The overload exists so that adding nothing does not go through the varargs method and its
   * array.
   */
  public void add() {
    // No operation, avoid construction of varargs-array.
  }

  /**
   * Appends one value to the buffer, growing the buffer if it is full.
   *
   * @param e0
   *     the value to append
   */
  public void add(int e0) {
    ensureCapacity(size + 1);
    elements.write(size, e0);
    size = size + 1;
  }

  /**
   * Appends two values to the buffer, growing the buffer if it is full.
   *
   * @param e0
   *     the first value to append
   * @param e1
   *     the second value to append
   */
  public void add(int e0, int e1) {
    ensureCapacity(size + 2);
    elements.write(size, e0);
    elements.write(size + 1, e1);
    size = size + 2;
  }

  /**
   * Appends three values to the buffer, growing the buffer if it is full.
   *
   * @param e0
   *     the first value to append
   * @param e1
   *     the second value to append
   * @param e2
   *     the third value to append
   */
  public void add(int e0, int e1, int e2) {
    ensureCapacity(size + 3);
    elements.write(size, e0);
    elements.write(size + 1, e1);
    elements.write(size + 2, e2);
    size = size + 3;
  }

  /**
   * Appends several values to the buffer, growing the buffer if it is full.
   *
   * @param es
   *     the values to append, in their order
   */
  public void add(int... es) {
    ensureCapacity(size + es.length);

    for (int e : es) {
      add(e);
    }
  }

  /**
   * Appends the values of a collection to the buffer, growing the buffer if it is full.
   *
   * @param collection
   *     the values to append, in the iteration order of the collection
   * @throws NullPointerException
   *     if the collection holds a null value
   */
  public void addAll(Collection<Integer> collection) {
    ensureCapacity(size + collection.size());
    collection.forEach(this::add);
  }

  /**
   * Returns the value stored at an index.
   *
   * @param index
   *     index of the value, in the range {@code [0, size()[}
   * @return the value stored at {@code index}
   * @throws IndexOutOfBoundsException
   *     if {@code index} is not a filled index of the buffer
   */
  public int get(int index) {
    Objects.checkIndex(index, size);
    return elements.read(index);
  }

  /**
   * Overwrites the value stored at an index.
   *
   * @param index
   *     index of the value, in the range {@code [0, size()[}
   * @param value
   *     the value to store at {@code index}
   * @throws IndexOutOfBoundsException
   *     if {@code index} is not a filled index of the buffer
   */
  public void set(int index, int value) {
    Objects.checkIndex(index, size);
    elements.write(index, value);
  }

  /**
   * Returns the number of values the buffer holds.
   *
   * @return the number of values added so far, or {@link Integer#MIN_VALUE} once the buffer was
   *     moved into a {@link CIntVector}
   */
  public int size() {
    return size;
  }

  /**
   * Shrinks the buffer to its used length and hands it over to a vector.
   *
   * <p>The vector takes ownership of the memory, which the caller of the entry point that provided
   * it has to release with {@code free_unmanaged_memory}. The builder keeps neither buffer nor size
   * and must not be used again.
   *
   * @param cIntVector
   *     the vector to write pointer and size into
   * @throws IllegalStateException
   *     if the buffer was moved before
   */
  public void moveTo(CIntVector cIntVector) {
    if (size < 0) {
      throw new IllegalStateException("already moved");
    }

    cIntVector.elements(size == capacity
      ? elements
      : UnmanagedMemory.reallocCIntPointer(elements, size));
    cIntVector.size(size);

    elements = WordFactory.nullPointer();
    size = Integer.MIN_VALUE;
  }

  /**
   * Copies the values of the buffer into a managed array.
   *
   * @return an array holding the values of the buffer in their order
   */
  public int[] toArray() {
    int length = size;
    int[] array = new int[length];

    for (int i = 0; i < length; i++) {
      array[i] = get(i);
    }

    return array;
  }

  /**
   * Returns the values of the buffer as an array string.
   *
   * @return the values in their order, in the format of {@link java.util.Arrays#toString(int[])}
   */
  @Override
  public String toString() {
    return Arrays.toString(toArray());
  }

  private void ensureCapacity(int minCapacity) {
    if (capacity >= minCapacity) {
      return;
    }

    int newCapacity = ArraysSupport.newLength(capacity,
      minCapacity - capacity, /* minimum growth */
      capacity >> 1);

    this.elements = UnmanagedMemory.reallocCIntPointer(elements, newCapacity);
    this.capacity = newCapacity;
  }
}