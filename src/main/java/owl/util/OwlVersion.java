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

package owl.util;

import owl.thirdparty.picocli.CommandLine;

/**
 * Reports the name and version of the running owl component, as recorded in the jar manifest.
 */
public final class OwlVersion implements CommandLine.IVersionProvider {

  // Fall-back strings if MANIFEST cannot be accessed correctly.
  private static final String NAME = "owl";
  private static final String VERSION = "22.0-development";

  private OwlVersion() {}

  /**
   * Returns the single line printed by the {@code --version} option of the command line interface.
   */
  @Override
  public String[] getVersion() throws Exception {
    var nameAndVersion = getNameAndVersion();
    return new String[]{nameAndVersion.name() + " (version: " + nameAndVersion.version() + ')'};
  }

  /**
   * Returns the name and the version of the currently running owl component, taken from the
   * {@code Implementation-Title} and {@code Implementation-Version} attributes of the jar manifest.
   * Falls back to the compile-time constants if the manifest is not accessible, for example when
   * running from unpacked class files.
   *
   * @throws IllegalStateException
   *     if the manifest records a name or version that differs from the compile-time constants
   */
  public static NameAndVersion getNameAndVersion() {
    Package owlPackage = OwlVersion.class.getPackage();

    String mainName = owlPackage.getImplementationTitle();

    if (mainName == null) {
      mainName = NAME;
    } else if (!mainName.equals(NAME)) {
      throw new IllegalStateException("Conflicting main names.");
    }

    String version = owlPackage.getImplementationVersion();

    if (version == null) {
      version = VERSION;
    } else if (!version.equals(VERSION)) {
      throw new IllegalStateException("Conflicting versions.");
    }

    return new NameAndVersion(mainName, version);
  }

  /**
   * The implementation title and version taken from the manifest.
   */
  public record NameAndVersion(String name, String version) {}
}
