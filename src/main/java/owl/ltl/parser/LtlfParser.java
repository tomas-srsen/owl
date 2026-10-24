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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ConsoleErrorListener;
import owl.grammar.LTLLexer;
import owl.grammar.LTLParser;
import owl.ltl.LabelledFormula;

/**
 * Parses a string into a formula read with the semantics over finite words and, optionally,
 * translates the result into a formula over infinite words.
 *
 * <p>The accepted input is the Spot-style notation of {@link LtlParser}, which is the notation used
 * for the LTL fragment of the SYNTCOMP syntax competition; see {@link LtlParser} for the operators,
 * the literals and the precedence rules. The obtained syntax tree is an ordinary {@link
 * owl.ltl.Formula} whose operators have to be read over finite words, i.e., a trace has to end in a
 * last position.
 *
 * <p>In contrast to {@link LtlParser}, the syntax tree is built with the syntactic constructors of
 * the operator classes, so no operator is simplified away and the shape of the tree follows the
 * written formula. The rewriting into formulas that are meaningful over infinite words is performed
 * by {@link LtlfToLtlTranslator}.
 */
public final class LtlfParser {

  private LtlfParser() {}

  /**
   * Parses the LTL formula of the given string as an LTL formula on finite words.
   *
   * @param formula
   *     the string containing the formula
   * @return the syntax tree of the formula annotated with the names of its atomic propositions
   */
  public static LabelledFormula parse(String formula) {
    return parse(formula, null);
  }

  /**
   * Parses the LTL formula of the given string as an LTL formula on finite words.
   *
   * @param formula
   *     the string containing the formula
   * @param atomicPropositions
   *     the names of the literal indices, or {@code null} to take them from the input
   * @return the syntax tree of the formula annotated with the names of its atomic propositions
   */
  public static LabelledFormula parse(String formula, @Nullable List<String> atomicPropositions) {
    // Tokenize the stream
    var lexer = new LTLLexer(CharStreams.fromString(formula));
    // Don't print long error messages on the console
    lexer.removeErrorListener(ConsoleErrorListener.INSTANCE);
    // Add a fail-fast behaviour for token errors
    lexer.addErrorListener(new TokenErrorListener());
    var tokens = new CommonTokenStream(lexer);

    // Parse the tokens
    var parser = new LTLParser(tokens);
    // Set fail-fast behaviour for grammar errors
    parser.setErrorHandler(new BailErrorStrategy());

    // Convert the AST into a proper object
    var treeVisitor = atomicPropositions == null
      ? new LtlfParseTreeVisitor()
      : new LtlfParseTreeVisitor(atomicPropositions);

    return LabelledFormula.of(
      treeVisitor.visit(parser.formula()),
      treeVisitor.atomicPropositions());
  }

  /**
   * Parses the given string as a formula over finite words and translates it into a formula over
   * infinite words.
   *
   * @return the translated formula together with its atomic propositions, which are the
   *     propositions of the input followed by the freshly introduced tail proposition of the
   *     translation and possibly by further fresh propositions of that name
   * @throws org.antlr.v4.runtime.RecognitionException
   *     if the input cannot be tokenized
   * @throws org.antlr.v4.runtime.misc.ParseCancellationException
   *     if the input is not a formula, since the parser gives up on the first syntax error
   */
  public static LabelledFormula parseAndTranslateToLtl(String formula) {
    return parseAndTranslateToLtl(formula, null);
  }

  /**
   * Parses the given string as a formula over finite words and translates it into a formula over
   * infinite words, interpreting the given list as the naming of the literal indices.
   *
   * <p>The translation introduces a tail proposition, see {@link LtlfToLtlTranslator#translate}.
   * The name {@code tail} is used whenever the input does not already mention it, and a randomly
   * suffixed name otherwise.
   *
   * @param formula
   *     the string containing the formula
   * @param atomicPropositions
   *     the names of the literal indices, or {@code null} to take them from the input
   * @return the translated formula together with its atomic propositions, which are the
   *     propositions of the input followed by the freshly introduced tail proposition of the
   *     translation and possibly by further fresh propositions of that name
   * @throws IllegalArgumentException
   *     if {@code atomicPropositions} names one proposition twice
   * @throws IllegalStateException
   *     if the input mentions a proposition that {@code atomicPropositions} does not name
   * @throws org.antlr.v4.runtime.RecognitionException
   *     if the input cannot be tokenized
   * @throws org.antlr.v4.runtime.misc.ParseCancellationException
   *     if the input is not a formula, since the parser gives up on the first syntax error
   */
  public static LabelledFormula parseAndTranslateToLtl(
    String formula, @Nullable List<String> atomicPropositions) {

    var ltlf = parse(formula, atomicPropositions);
    var ltl = LtlfToLtlTranslator.translate(ltlf.formula(), ltlf.atomicPropositions().size());

    var randomID = new Random();
    var atomicPropositionsWithTail = new ArrayList<>(ltlf.atomicPropositions());

    if (!atomicPropositionsWithTail.contains("tail")) {
      atomicPropositionsWithTail.add("tail");
    }

    while (ltlf.atomicPropositions().size() == atomicPropositionsWithTail.size()) {
      String tail = "tail_" + randomID.nextInt();

      if (!atomicPropositionsWithTail.contains(tail)) {
        atomicPropositionsWithTail.add(tail);
      }
    }

    return LabelledFormula.of(ltl, atomicPropositionsWithTail);
  }
}
