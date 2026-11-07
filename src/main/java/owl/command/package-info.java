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

/**
 * Contains the command-line interface of owl, built with the bundled picocli library.
 *
 * <p>{@link owl.command.OwlCommand} is the entry point and registers the subcommands: the
 * package-private container {@code LtlTranslationCommands} translates a formula into an
 * automaton, {@link owl.command.AutomatonConversionCommands} transforms and analyzes a given
 * automaton, and the package-private containers {@code LtlConversionCommands} and {@code
 * MiscCommands} rewrite and print formulas and provide the remaining utilities. Every subcommand
 * derives from the package-private {@code AbstractOwlSubcommand}, which refuses to run outside a
 * native image and otherwise delegates to the subcommand; the shared input, output, simplifier,
 * verification, and diagnostics options live in the option groups of the package-private {@code
 * Mixins}.
 */
package owl.command;