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

import org.graalvm.nativeimage.c.CContext;
import org.graalvm.nativeimage.c.struct.CField;
import org.graalvm.nativeimage.c.struct.CStruct;
import org.graalvm.nativeimage.c.type.CDoublePointer;
import org.graalvm.word.PointerBase;

/**
 * Struct view over the {@code double_vector} C record: a pointer to contiguous elements plus their
 * count. This layout lets C code read arrays that owl allocated in unmanaged memory.
 */
@CContext(CInterface.CDirectives.class)
@CStruct("double_vector")
public interface CDoubleVector extends PointerBase {

  /**
   * The first of the {@link #size() size} stored doubles.
   */
  @CField
  CDoublePointer elements();

  /**
   * Writes the given pointer into the field read by {@link #elements()}.
   *
   * @param elements
   *     the pointer to the contiguous elements
   */
  @CField
  void elements(CDoublePointer elements);

  /**
   * The number of doubles stored behind {@link #elements()}.
   */
  @CField
  int size();

  /**
   * Writes the given count into the field read by {@link #size()}.
   *
   * @param size
   *     the number of elements stored behind the pointer
   */
  @CField
  void size(int size);
}
