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
 * <p>{@link owl.command.OwlCommand} is the entry point and registers the subcommands: {@link
 * owl.command.LtlTranslationCommands} translates a formula into an automaton, {@link
 * owl.command.AutomatonConversionCommands} transforms and analyses a given automaton, {@link
 * owl.command.LtlConversionCommands} rewrites and prints a formula, and {@link
 * owl.command.MiscCommands} provides the remaining utilities. Every subcommand derives from {@link
 * owl.command.AbstractOwlSubcommand}, which handles reading the input files, running several
 * constructions in parallel, and choosing the output format.
 */
package owl.command;