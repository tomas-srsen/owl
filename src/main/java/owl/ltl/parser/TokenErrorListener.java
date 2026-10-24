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

package owl.ltl.parser;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;

/**
 * Error listener that turns a lexer error into an exception instead of a message on the console.
 *
 * <p>The listener is installed on the lexer of the parsers in this package. Errors reported without
 * an accompanying exception are ignored, which is the case for the errors reported by the recovery
 * of the parser.
 */
public final class TokenErrorListener extends BaseErrorListener {
  /**
   * Rethrows the exception the given error came with, and ignores an error reported without one.
   *
   * @param recognizer
   *     the lexer or parser that reported the error
   * @param offendingSymbol
   *     the symbol the error concerns
   * @param line
   *     the line the offending symbol occurs on
   * @param charPositionInLine
   *     the position of the offending symbol within that line
   * @param msg
   *     the message the recognizer produced for the error
   * @param e
   *     the exception accompanying the error, or {@code null} if there is none
   * @throws RecognitionException
   *     if the error came with an exception, which is rethrown unchanged
   */
  @Override
  public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line,
    int charPositionInLine, String msg, RecognitionException e) {
    if (e == null) {
      // TODO Check this case?
      return;
    }
    throw e;
  }
}
