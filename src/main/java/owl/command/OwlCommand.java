/*
 * Copyright (C) 2016 - 2020  (See AUTHORS)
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

package owl.command;

import static owl.thirdparty.picocli.CommandLine.Command;
import static owl.thirdparty.picocli.CommandLine.IExecutionExceptionHandler;
import static owl.thirdparty.picocli.CommandLine.ParameterException;
import static owl.thirdparty.picocli.CommandLine.ParseResult;
import static owl.thirdparty.picocli.CommandLine.Spec;

import com.google.common.util.concurrent.UncheckedExecutionException;
import java.io.UncheckedIOException;
import java.nio.file.NoSuchFileException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import owl.thirdparty.jhoafparser.parser.generated.ParseException;
import owl.thirdparty.picocli.CommandLine;
import owl.thirdparty.picocli.CommandLine.Model.CommandSpec;

/**
 * The entry point of the owl command-line interface, registered under the command name {@code owl}.
 *
 * <p>The class carries no functionality of its own beyond the usage help, the version option, and
 * recording the invocation for the output header; it only registers the subcommands of {@link
 * AutomatonConversionCommands} and of the package-private containers {@code
 * LtlTranslationCommands}, {@code LtlConversionCommands} and {@code MiscCommands}, and delegates
 * to them. Invoking {@code owl} without a subcommand is reported as missing.
 *
 * <p>Translate a formula to a deterministic parity automaton, and pipe the output of one
 * subcommand into another:
 * <pre>{@code
 * owl ltl2dpa -f 'F (a & G b)'
 * owl ltl2dela -f 'F (a & G b) & G F c' | owl aut2parity
 * }</pre>
 */
@Command(name = "owl",
         description =
           "A tool collection and library for ω-words, ω-automata and linear temporal logic.",
         synopsisSubcommandLabel = "COMMAND",
         usageHelpAutoWidth = true,
         subcommands = {
           // LTL Translation Commands
           LtlTranslationCommands.Ltl2NbaCommand.class,
           LtlTranslationCommands.Ltl2NgbaCommand.class,
           LtlTranslationCommands.Ltl2LdbaCommand.class,
           LtlTranslationCommands.Ltl2LdgbaCommand.class,
           LtlTranslationCommands.Ltl2DpaCommand.class,
           LtlTranslationCommands.Ltl2DraCommand.class,
           LtlTranslationCommands.Ltl2DgraCommand.class,
           LtlTranslationCommands.Ltl2DelaCommand.class,

           // LTL Conversion Commands
           LtlConversionCommands.Delta2Normalisation.class,

           // Automaton Conversion Commands
           AutomatonConversionCommands.Ngba2LdbaCommand.class,
           AutomatonConversionCommands.Nba2DpaCommand.class,
           AutomatonConversionCommands.NbaSimCommand.class,
           AutomatonConversionCommands.Aut2ParityCommand.class,
           AutomatonConversionCommands.GfgMinimisation.class,

           // Miscellaneous commands
           MiscCommands.BibliographyCommand.class,
           MiscCommands.LicenseCommand.class,
           MiscCommands.DelagMigrationCommand.class,

           MiscCommands.LtlInspectionCommand.class,
           LtlConversionCommands.LtlUtilities.class,
           LtlConversionCommands.RLtlReader.class,

           MiscCommands.AutInspectionCommand.class,
           AutomatonConversionCommands.AutUtilities.class,
           MiscCommands.Automaton2GameCommand.class,
         })
@SuppressWarnings("PMD.SystemPrintln")
public final class OwlCommand extends AbstractOwlCommand {

  @Spec
  CommandSpec spec = null;

  private final List<String> args;

  private OwlCommand() {
    this.args = null;
  }

  /**
   * Creates the root command for the given command-line arguments. Null entries in the array are
   * dropped, since the native image may pass them for missing arguments.
   *
   * @param args
   *     the command-line arguments, used to reproduce the invocation in the output
   */
  public OwlCommand(String[] args) {
    this.args = Arrays.stream(args).filter(Predicate.not(Objects::isNull)).toList();
  }

  /**
   * Runs the command-line interface on the given arguments and exits with the return code of the
   * selected subcommand. Uncaught exceptions are reported by the bundled execution handler and
   * yield the exit code {@code -1}.
   */
  public static void main(String[] args) {
    System.exit(new CommandLine(new OwlCommand(args))
      .setExecutionExceptionHandler(new ExecutionExceptionHandler())
      .execute(args));
  }

  /**
   * Reports the missing subcommand as a parameter exception, since the root command has no
   * functionality.
   *
   * @throws owl.thirdparty.picocli.CommandLine.ParameterException
   *     always
   */
  @Override
  public Integer call() {
    throw new ParameterException(spec.commandLine(), "Missing required subcommand.");
  }

  /**
   * Returns the arguments the executable was started with.
   *
   * @return the arguments of the root command, without the null entries dropped by the
   *     constructor
   */
  @Override
  protected List<String> rawArgs() {
    return args;
  }

  private static class ExecutionExceptionHandler implements IExecutionExceptionHandler {

    @Override
    public int handleExecutionException(
      Exception ex, CommandLine commandLine, ParseResult parseResult) {

      return handleExecutionException((Throwable) ex, commandLine, parseResult);
    }

    public int handleExecutionException(
      Throwable ex, CommandLine commandLine, ParseResult parseResult) {

      // Unpack unchecked exceptions.
      if (ex instanceof UncheckedIOException || ex instanceof UncheckedExecutionException) {
        return handleExecutionException(ex.getCause(), commandLine, parseResult);
      }

      if (ex instanceof NoSuchFileException noSuchFileException) {

        var file = noSuchFileException.getFile();
        var reason = noSuchFileException.getReason();

        if (reason == null) {
          System.err.printf("Could not access file \"%s\".", file);
        } else {
          System.err.printf(
            "Could not access file \"%s\", because of the following reason: %s", file, reason);
        }
      } else if (ex instanceof IllegalArgumentException) {
        if (ex.getCause() instanceof RecognitionException
          || ex.getCause() instanceof ParseCancellationException) {
          System.err.printf("Could not parse linear temporal logic formula: %s", ex.getMessage());
        } else {
          ex.printStackTrace(System.err);
        }
      } else if (ex instanceof ParseException) {
        System.err.printf(
          "Could not parse HOA automaton due to the following problem:%n%s",
          ex.getMessage());
      } else {
        ex.printStackTrace(System.err);
      }

      // Ensure that error messages are terminated by a new-line.
      System.err.println();
      return -1;
    }
  }
}
