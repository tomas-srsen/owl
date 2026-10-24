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

package owl.ltl.robust;

import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ConsoleErrorListener;
import owl.grammar.LTLLexer;
import owl.grammar.LTLParser;
import owl.ltl.parser.TokenErrorListener;

/**
 * Parses a string containing a formula of robust linear temporal logic into a {@link
 * LabelledSplit}.
 *
 * <p>The input is lexed and parsed by the same ANTLR grammars that {@link owl.ltl.parser.LtlParser}
 * uses, so the operators are written as in the ordinary LTL notation and the robust interpretation
 * of the {@code G} operator is the one of robust LTL; see {@code doc/FORMATS.md} for the notation
 * and {@link owl.ltl.robust} for the semantics. The parse tree is translated immediately by {@link
 * RobustLtlVisitor}, which represents the four truth values of rLTL by a {@link Split} of four LTL
 * formulas.
 *
 * <p>Only the operators with a implemented translation are accepted, i.e., the constants, the
 * atomic propositions, the negation, the conjunction, the disjunction, the implication and the
 * operators {@code X}, {@code F} and the robust {@code G}. Every other operator of the grammar, in
 * particular the until and the release operators, the equivalence and the exclusive disjunction, is
 * rejected; the equivalence is not even present in the grammar.
 */
public final class RobustLtlParser {

  private RobustLtlParser() {}

  /**
   * Parses the given string as an rLTL formula and translates it into a split of four LTL formulas.
   *
   * @param input
   *     the string to parse
   * @return the split together with the names of the propositions occurring in the formula, ordered
   *     by their first appearance from left to right
   * @throws org.antlr.v4.runtime.RecognitionException
   *     if the input cannot be tokenized
   * @throws org.antlr.v4.runtime.misc.ParseCancellationException
   *     if the input is not a formula, since the parser gives up on the first syntax error
   */
  public static LabelledSplit parse(String input) {
    return parse(CharStreams.fromString(input));
  }

  private static LabelledSplit parse(CharStream input) {
    // Tokenize the stream
    LTLLexer lexer = new LTLLexer(input);
    // Don't print long error messages on the console
    lexer.removeErrorListener(ConsoleErrorListener.INSTANCE);
    // Add a fail-fast behaviour for token errors
    lexer.addErrorListener(new TokenErrorListener());
    CommonTokenStream tokens = new CommonTokenStream(lexer);

    // Parse the tokens
    LTLParser parser = new LTLParser(tokens);
    // Set fail-fast behaviour for grammar errors
    parser.setErrorHandler(new BailErrorStrategy());

    // Convert the AST into a proper object
    RobustLtlVisitor visitor = new RobustLtlVisitor();
    Split split = visitor.visit(parser.formula());
    return LabelledSplit.of(split, visitor.variables());
  }
}
