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

import static owl.cinterface.CLabelledFormula.AtomicPropositionStatus.CONSTANT_FALSE;
import static owl.cinterface.CLabelledFormula.AtomicPropositionStatus.CONSTANT_TRUE;
import static owl.cinterface.CLabelledFormula.AtomicPropositionStatus.UNUSED;
import static owl.cinterface.CLabelledFormula.AtomicPropositionStatus.USED;

import com.google.common.collect.Sets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.graalvm.nativeimage.ImageInfo;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.ObjectHandle;
import org.graalvm.nativeimage.ObjectHandles;
import org.graalvm.nativeimage.c.CContext;
import org.graalvm.nativeimage.c.constant.CEnum;
import org.graalvm.nativeimage.c.constant.CEnumConstant;
import org.graalvm.nativeimage.c.constant.CEnumLookup;
import org.graalvm.nativeimage.c.constant.CEnumValue;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CCharPointerPointer;
import org.graalvm.nativeimage.c.type.CIntPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import owl.ltl.Biconditional;
import owl.ltl.BooleanConstant;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;
import owl.ltl.Literal;
import owl.ltl.SyntacticFragment;
import owl.ltl.parser.LtlParser;
import owl.ltl.parser.LtlfParser;
import owl.ltl.rewriter.PushNextThroughPropositionalVisitor;
import owl.ltl.rewriter.SimplifierRepository;
import owl.ltl.visitors.Converter;

/**
 * The formula view exported to C: parses or builds a labelled formula from C arguments and reports,
 * per atomic proposition, how the formula uses it.
 */
@CContext(CInterface.CDirectives.class)
public final class CLabelledFormula {

  private static final String NAMESPACE = "ltl_formula_";

  private static final int MAX_ITERATIONS = 10;

  private CLabelledFormula() {
  }

  /**
   * Parses a formula over infinite words and returns a handle to it.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cFormulaString
   *     a null-terminated string holding the formula in the Spot-style notation
   * @param cAtomicPropositions
   *     array of null-terminated strings naming the atomic propositions of the formula
   * @param cAtomicPropositionsLength
   *     length of {@code cAtomicPropositions}
   * @return a handle to the parsed formula, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code cAtomicPropositions} names one proposition twice
   * @throws IllegalStateException
   *     if the formula uses a proposition that {@code cAtomicPropositions} does not name
   * @throws org.antlr.v4.runtime.misc.ParseCancellationException
   *     if the string is not a well-formed formula
   */
  @CEntryPoint(
      name = NAMESPACE + "parse",
      documentation = {
          "Parse the given string with the given atomic propositions and return an LTL formula.",
          CInterface.CHAR_TO_STRING,
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle parse(
      IsolateThread thread,
      CCharPointer cFormulaString,
      CCharPointerPointer cAtomicPropositions,
      int cAtomicPropositionsLength) {

    var labelledFormula = LtlParser.parse(
        CTypeConversion.toJavaString(cFormulaString),
        atomicPropositions(cAtomicPropositions, cAtomicPropositionsLength));
    return ObjectHandles.getGlobal().create(labelledFormula);
  }

  /**
   * Parses a formula over finite words, translates it into a formula over infinite words, and
   * returns a handle to the result.
   *
   * <p>The input notation is the Spot-style notation of {@link owl.ltl.parser.LtlParser}, read with
   * the semantics over finite words, i.e., every word ends in a last position. The translation into
   * a formula over infinite words follows {@link owl.ltl.parser.LtlfParser}.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cFormulaString
   *     a null-terminated string holding the formula in the Spot-style notation
   * @param cAtomicPropositions
   *     array of null-terminated strings naming the atomic propositions of the formula
   * @param cAtomicPropositionsLength
   *     length of {@code cAtomicPropositions}
   * @return a handle to the translated formula, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code cAtomicPropositions} names one proposition twice
   * @throws IllegalStateException
   *     if the formula uses a proposition that {@code cAtomicPropositions} does not name
   * @throws org.antlr.v4.runtime.misc.ParseCancellationException
   *     if the string is not a well-formed formula
   */
  @CEntryPoint(
      name = NAMESPACE + "parse_with_finite_semantics",
      documentation = {
          "Parse the given string with the given atomic propositions and return an LTL formula "
              + "with finite semantics.",
          CInterface.CHAR_TO_STRING,
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle create(
      IsolateThread thread,
      CCharPointer cFormulaString,
      CCharPointerPointer cAtomicPropositions,
      int cAtomicPropositionsLength) {

    var labelledFormula = LtlfParser.parseAndTranslateToLtl(
        CTypeConversion.toJavaString(cFormulaString),
        atomicPropositions(cAtomicPropositions, cAtomicPropositionsLength));
    return ObjectHandles.getGlobal().create(labelledFormula);
  }

  private static List<String> atomicPropositions(CCharPointerPointer pointer, int length) {
    var atomicPropositions = Arrays.asList(new String[length]);

    for (int i = 0; i < length; i++) {
      var cAtomicProposition = pointer.read(i);
      atomicPropositions.set(i, CTypeConversion.toJavaString(cAtomicProposition));
    }

    return atomicPropositions;
  }

  /**
   * How a simplification disposed of an atomic proposition: decided to a constant, still occurring
   * in the result, or not mentioned by the formula.
   */
  @CEnum("owl_atomic_proposition_status")
  public enum AtomicPropositionStatus {

    /**
     * The proposition was decided to the constant true.
     */
    @CEnumConstant("OWL_AP_CONSTANT_TRUE")
    CONSTANT_TRUE,

    /**
     * The proposition was decided to the constant false.
     */
    @CEnumConstant("OWL_AP_CONSTANT_FALSE")
    CONSTANT_FALSE,

    /**
     * The proposition still occurs in the formula.
     */
    @CEnumConstant("OWL_AP_USED")
    USED,

    /**
     * The formula does not mention the proposition.
     */
    @CEnumConstant("OWL_AP_UNUSED")
    UNUSED;

    /**
     * Returns the value this constant has in the C enumeration.
     *
     * @return the value of this constant in {@code owl_atomic_proposition_status}
     */
    @CEnumValue
    public native int getCValue();

    /**
     * Returns the constant that the C enumeration spells with a given value.
     *
     * @param value
     *     a value of {@code owl_atomic_proposition_status}
     * @return the constant with that value
     */
    @CEnumLookup
    public static native AtomicPropositionStatus fromCValue(int value);
  }

  /**
   * Simplifies a formula under the assumption that the environment and the system each control
   * their own atomic propositions.
   *
   * <p>The propositions with an index below {@code firstOutputAtomicProposition} are chosen by the
   * environment trying to falsify the formula, the ones from that index on by the system trying to
   * satisfy it. A proposition that occurs with a single polarity is therefore decided: an input
   * proposition that only occurs positively becomes false, an output proposition that only occurs
   * positively becomes true, and dually for a negative occurrence. The propositions that occur in
   * both polarities are kept, and the procedure repeats until the formula stops changing, at most
   * ten times.
   *
   * <p>Before the first iteration, the next-operators of the formula are pushed through the Boolean
   * operators and every maximal temporal subformula is put into negation normal form, while the
   * propositional skeleton is kept; the handle returned wraps the rewritten and simplified formula
   * over the same atomic propositions.
   *
   * <p>What became of every proposition is reported by index: {@link AtomicPropositionStatus#USED}
   * if it still occurs, {@link AtomicPropositionStatus#CONSTANT_TRUE} or {@link
   * AtomicPropositionStatus#CONSTANT_FALSE} if it was decided to that value, and {@link
   * AtomicPropositionStatus#UNUSED} if the formula does not mention it. Statuses are written for
   * the first {@code cAtomicPropositionsStatusesLength} indices; an index past the atomic
   * propositions of the formula is written as {@link AtomicPropositionStatus#UNUSED}.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to simplify
   * @param firstOutputAtomicProposition
   *     index of the first proposition controlled by the system
   * @param cAtomicPropositionStatuses
   *     buffer the reported statuses are written into, as values of {@code
   *     owl_atomic_proposition_status}
   * @param cAtomicPropositionsStatusesLength
   *     length of {@code cAtomicPropositionStatuses}
   * @return a handle to the simplified formula, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "simplify",
      documentation = {
          "Simplify the given LTL formula assuming a Game-semantics where atomic propositions less ",
          "than `firstOutputAtomicProposition` is controlled by the environment trying to dissatisfy ",
          "the formula and atomic proposition greater or equal are controlled by the system. The ",
          "status of atomic proposition is written to the passed int pointer using the encoding ",
          "provided by `owl_atomic_proposition_status`",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle simplify(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int firstOutputAtomicProposition,
      CIntPointer cAtomicPropositionStatuses,
      int cAtomicPropositionsStatusesLength) {

    return ObjectHandles.getGlobal().create(
        simplify(
            ObjectHandles.getGlobal().get(cLabelledFormula),
            firstOutputAtomicProposition,
            cAtomicPropositionStatuses,
            cAtomicPropositionsStatusesLength));
  }

  static LabelledFormula simplify(
      LabelledFormula labelledFormula,
      int firstOutputAtomicProposition,
      CIntPointer cAtomicPropositionStatuses,
      int cAtomicPropositionsStatusesLength) {

    int atomicPropositions = labelledFormula.atomicPropositions().size();
    var atomicPropositionStatuses = new AtomicPropositionStatus[atomicPropositions];
    Arrays.fill(atomicPropositionStatuses, UNUSED);

    // Translate to a restricted negation normal form.
    var processedFormula = PushNextThroughPropositionalVisitor
        .apply(labelledFormula).formula().substitute(Formula::nnf);

    Formula oldFormula;
    Formula newFormula = processedFormula;
    int iterations = 0;

    // Iterate simplifier.
    do {
      oldFormula = newFormula;
      var polaritySimplifier = new PolaritySimplifier(
          oldFormula, atomicPropositionStatuses, firstOutputAtomicProposition);
      newFormula = SimplifierRepository.SYNTACTIC_FIXPOINT.apply(
          oldFormula.accept(polaritySimplifier)
      );
      iterations++;
    } while (iterations < MAX_ITERATIONS && !oldFormula.equals(newFormula));

    processedFormula = newFormula;

    // Mark all occurring atomic propositions as USED.
    processedFormula.atomicPropositions(true).stream().forEach(
        atomicProposition -> {
          assert atomicPropositionStatuses[atomicProposition] == UNUSED;
          atomicPropositionStatuses[atomicProposition] = USED;
        }
    );

    // Write the atomic proposition statuses to the specified destination.
    for (int i = 0; i < cAtomicPropositionsStatusesLength; i++) {
      var status = i < atomicPropositions ? atomicPropositionStatuses[i] : UNUSED;
      cAtomicPropositionStatuses.write(i,
          ImageInfo.inImageCode() ? status.getCValue() : status.ordinal());
    }

    return labelledFormula.wrap(processedFormula);
  }

  private static class PolaritySimplifier extends Converter {

    private final AtomicPropositionStatus[] atomicPropositionStatuses;
    private final Set<Literal> singlePolarityInputVariables;
    private final Set<Literal> singlePolarityOutputVariables;

    @SuppressWarnings("PMD")
    private PolaritySimplifier(Formula formula,
        AtomicPropositionStatus[] atomicPropositionStatuses,
        int firstOutputVariable) {
      super(SyntacticFragment.ALL);

      this.atomicPropositionStatuses = atomicPropositionStatuses;

      Set<Literal> atoms = formula.nnf().subformulas(Literal.class);

      singlePolarityInputVariables = atoms.stream()
          .filter(x -> x.getAtom() < firstOutputVariable && !atoms.contains(x.not()))
          .collect(Collectors.toSet());

      singlePolarityOutputVariables = atoms.stream()
          .filter(x -> firstOutputVariable <= x.getAtom() && !atoms.contains(x.not()))
          .collect(Collectors.toSet());
    }

    @Override
    public Formula visit(Literal literal) {
      if (singlePolarityInputVariables.contains(literal)) {
        var constant = literal.isNegated() ? CONSTANT_TRUE : CONSTANT_FALSE;

        assert atomicPropositionStatuses[literal.getAtom()] == UNUSED
            || atomicPropositionStatuses[literal.getAtom()] == constant;

        atomicPropositionStatuses[literal.getAtom()] = constant;
        return BooleanConstant.FALSE;
      }

      if (singlePolarityOutputVariables.contains(literal)) {
        var constant = literal.isNegated() ? CONSTANT_FALSE : CONSTANT_TRUE;

        assert atomicPropositionStatuses[literal.getAtom()] == UNUSED
            || atomicPropositionStatuses[literal.getAtom()] == constant;

        atomicPropositionStatuses[literal.getAtom()] = constant;
        return BooleanConstant.TRUE;
      }

      assert atomicPropositionStatuses[literal.getAtom()] == UNUSED;
      return literal;
    }

    @Override
    public Formula visit(Biconditional biconditional) {
      assert Collections.disjoint(
          biconditional.subformulas(Literal.class),
          Sets.union(singlePolarityInputVariables, singlePolarityOutputVariables));

      return biconditional;
    }
  }
}
