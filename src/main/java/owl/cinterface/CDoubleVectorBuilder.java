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
import java.util.Objects;
import org.graalvm.nativeimage.c.type.CDoublePointer;
import org.graalvm.word.WordFactory;
import owl.util.ArraysSupport;

/**
 * Growable {@code double} buffer in unmanaged memory. {@link #moveTo(CDoubleVector)} transfers
 * ownership of the buffer to a {@link CDoubleVector}, after which the builder must not be used
 * again.
 */
public final class CDoubleVectorBuilder {

  private CDoublePointer elements;
  private int capacity;
  private int size;

  /**
   * Creates a builder with room for 64 values.
   */
  public CDoubleVectorBuilder() {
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
  public CDoubleVectorBuilder(int initialCapacity) {
    this.size = 0;
    this.elements = UnmanagedMemory.mallocCDoublePointer(initialCapacity);
    this.capacity = initialCapacity;
  }

  /**
   * Appends a value to the buffer, growing the buffer if it is full.
   *
   * <p>Growing outside a native image is broken: the emulation of {@link
   * UnmanagedMemory#reallocCDoublePointer(CDoublePointer, long)} does not rewind the buffer it
   * allocates, so a builder that has grown once can be neither read nor written on a plain JVM.
   *
   * @param value
   *     the value to append
   */
  public void add(double value) {
    ensureCapacity(size + 1);
    elements.write(size, value);
    size = size + 1;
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
  public double get(int index) {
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
  public void set(int index, double value) {
    Objects.checkIndex(index, size);
    elements.write(index, value);
  }

  /**
   * Returns the number of values the buffer holds.
   *
   * @return the number of values added so far, or {@link Integer#MIN_VALUE} once the buffer was
   *     moved into a {@link CDoubleVector}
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
   * @param cDoubleVector
   *     the vector to write pointer and size into
   * @throws IllegalStateException
   *     if the buffer was moved before
   */
  public void moveTo(CDoubleVector cDoubleVector) {
    if (size < 0) {
      throw new IllegalStateException("already moved");
    }

    cDoubleVector.elements(size == capacity
      ? elements
      : UnmanagedMemory.reallocCDoublePointer(elements, size));
    cDoubleVector.size(size);

    elements = WordFactory.nullPointer();
    size = Integer.MIN_VALUE;
  }

  /**
   * Copies the values of the buffer into a managed array.
   *
   * @return an array holding the values of the buffer in their order
   */
  public double[] toArray() {
    int length = size;
    double[] array = new double[length];

    for (int i = 0; i < length; i++) {
      array[i] = get(i);
    }

    return array;
  }

  /**
   * Returns the values of the buffer as an array string.
   *
   * @return the values in their order, in the format of {@link java.util.Arrays#toString(double[])}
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

    this.elements = UnmanagedMemory.reallocCDoublePointer(elements, newCapacity);
    this.capacity = newCapacity;
  }
}