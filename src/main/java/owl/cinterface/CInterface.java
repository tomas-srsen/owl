/*
 * Copyright (C) 2020, 2022  (Salomon Sickert)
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

import java.util.List;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.ObjectHandle;
import org.graalvm.nativeimage.ObjectHandles;
import org.graalvm.nativeimage.c.CContext;
import org.graalvm.nativeimage.c.constant.CConstant;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.PointerBase;
import org.graalvm.word.UnsignedWord;
import owl.util.OwlVersion;

/**
 * Entry point of the C interface: the handful of exported functions that are not specific to
 * formulas or automata, together with the {@link CContext} directives that locate the generated C
 * header.
 */
@CContext(CInterface.CDirectives.class)
public final class CInterface {

  /**
   * Documentation line of every entry point that returns an object handle.
   *
   * <p>It tells the reader of the generated C header that the handle keeps the Java object alive
   * until it is destroyed.
   */
  public static final String CALL_DESTROY
      = "This function returns a void pointer to an opaque Java object handle. The object is not "
      + "collected by the garbage collected unless 'destroy_object_handle' is called on the pointer.";

  /**
   * Documentation line of every entry point that reads a string from a C argument.
   *
   * <p>It tells the reader of the generated C header which encoding a {@code char*} argument is
   * read with.
   */
  public static final String CHAR_TO_STRING
      = "Decodes a 0 terminated C char* to a Java string using the platform's default charset.";

  /**
   * The value that ended the features of one state in the serialized feature buffer of an earlier
   * version of the interface.
   *
   * <p>No entry point writes it in this version of the interface and no C header declares it.
   */
  public static final int SEPARATOR = -232_323;

  /**
   * The value that separated two features of one state in the serialized feature buffer of an
   * earlier version of the interface.
   *
   * <p>No entry point writes it in this version of the interface and no C header declares it.
   */
  public static final int FEATURE_SEPARATOR = -424_242;

  private CInterface() {
  }

  /**
   * Releases an object handle and lets the object behind it be collected.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param handle
   *     the handle to destroy
   */
  @CEntryPoint(
      name = "destroy_object_handle"
  )
  public static void destroyObjectHandle(IsolateThread thread, ObjectHandle handle) {
    ObjectHandles.getGlobal().destroy(handle);
  }

  /**
   * Releases memory that the interface handed out to the C side.
   *
   * <p>Passing a null pointer does nothing.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param ptr
   *     the pointer to release
   */
  @CEntryPoint(
      name = "free_unmanaged_memory"
  )
  public static void freeUnmanagedMemory(IsolateThread thread, PointerBase ptr) {
    UnmanagedMemory.free(ptr);
  }

  /**
   * Writes the description of the object behind a handle into a buffer.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param handle
   *     handle of the object to describe
   * @param buffer
   *     buffer the description is written into
   * @param bufferSize
   *     size of {@code buffer} in bytes
   * @return the number of bytes of the description written to {@code buffer}, at most {@code
   *     bufferSize}; no terminating zero is written
   */
  @CEntryPoint(
      name = "print_object_handle"
  )
  public static UnsignedWord printObjectHandle(
      IsolateThread thread, ObjectHandle handle, CCharPointer buffer, UnsignedWord bufferSize) {

    return CTypeConversion.toCString(
        ObjectHandles.getGlobal().get(handle).toString(), buffer, bufferSize);
  }

  /**
   * Writes the name and version of the running Owl into a buffer.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param buffer
   *     buffer the version is written into
   * @param bufferSize
   *     size of {@code buffer} in bytes
   * @return the number of bytes of the version string written to {@code buffer}, at most {@code
   *     bufferSize}; no terminating zero is written
   */
  @CEntryPoint(
      name = "owl_version"
  )
  public static UnsignedWord owlVersion(
      IsolateThread thread, CCharPointer buffer, UnsignedWord bufferSize) {

    return CTypeConversion.toCString(
        OwlVersion.getNameAndVersion().version(), buffer, bufferSize);
  }

  /**
   * Resolves the include directory from the {@code owlInclude} system property so that the
   * native-image tool finds {@code owl_types.h} at build time.
   */
  public static class CDirectives implements CContext.Directives {

    /**
     * Returns the C headers that the annotations of the interface refer to.
     *
     * <p>The directory holding them is read from the {@code owlInclude} system property, which the
     * invocation of the native-image tool has to set.
     *
     * @return the list holding {@code owl_types.h}, as an include directive of that directory
     * @throws IllegalArgumentException
     *     if the {@code owlInclude} system property is not set
     */
    @Override
    public List<String> getHeaderFiles() {
      // The header file with the C declarations that are imported.
      var headerLocation = System.getProperty("owlInclude");

      if (headerLocation == null) {
        throw new IllegalArgumentException("Location of header file is missing."
            + "Use -DowlInclude=/foo/bar/ to define location.");
      }

      return List.of(String.format("\"%s/owl_types.h\"", headerLocation));
    }
  }

  /**
   * Returns the state index that stands for the initial state.
   *
   * @return {@code OWL_INITIAL_STATE}, the index every automaton handle gives to its initial state
   */
  @CConstant("OWL_INITIAL_STATE")
  public static native int owlInitialState();
  
  /**
   * Returns the value that separates two groups of edges in an edge buffer.
   *
   * @return {@code OWL_EDGE_DELIMITER}
   */
  @CConstant("OWL_EDGE_DELIMITER")
  public static native int owlEdgeDelimiter();

  /**
   * Returns the value that ends the groups of edges in an edge buffer.
   *
   * @return {@code OWL_EDGE_GROUP_DELIMITER}
   */
  @CConstant("OWL_EDGE_GROUP_DELIMITER")
  public static native int owlEdgeGroupDelimiter();

  /**
   * Does nothing, and only exists as the entry point the native-image tool builds the interface
   * around.
   *
   * @param args
   *     ignored
   */
  public static void main(String... args) {
    // Empty method for native-image.
  }
}
