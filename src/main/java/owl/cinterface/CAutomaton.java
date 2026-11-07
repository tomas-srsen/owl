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

import static com.google.common.base.Preconditions.checkArgument;
import static org.graalvm.word.WordFactory.nullPointer;
import static owl.cinterface.CAutomaton.AutomatonWrapper.INITIAL;

import com.google.common.collect.Streams;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import org.graalvm.nativeimage.ImageInfo;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.ObjectHandle;
import org.graalvm.nativeimage.ObjectHandles;
import org.graalvm.nativeimage.c.CContext;
import org.graalvm.nativeimage.c.constant.CEnum;
import org.graalvm.nativeimage.c.constant.CEnumLookup;
import org.graalvm.nativeimage.c.constant.CEnumValue;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.struct.CField;
import org.graalvm.nativeimage.c.struct.CStruct;
import org.graalvm.nativeimage.c.struct.SizeOf;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.PointerBase;
import org.graalvm.word.UnsignedWord;
import owl.automaton.Automaton;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.acceptance.CoBuchiAcceptance;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.acceptance.RabinAcceptance;
import owl.automaton.acceptance.transformer.ZielonkaTreeTransformations.AlternatingCycleDecomposition;
import owl.automaton.acceptance.transformer.ZielonkaTreeTransformations.AutomatonWithZielonkaTreeLookup;
import owl.automaton.acceptance.transformer.ZielonkaTreeTransformations.ZielonkaState;
import owl.automaton.edge.Edge;
import owl.automaton.hoa.HoaReader;
import owl.bdd.FactorySupplier;
import owl.bdd.MtBdd;
import owl.logic.propositional.PropositionalFormula;
import owl.ltl.LabelledFormula;
import owl.thirdparty.jhoafparser.parser.generated.ParseException;
import owl.translations.LtlTranslationRepository;
import owl.translations.LtlTranslationRepository.LtlToDpaTranslation;
import owl.translations.LtlTranslationRepository.LtlToDraTranslation;
import owl.translations.canonical.DeterministicConstructions.BreakpointStateRejecting;
import owl.translations.ltl2dela.NormalformDELAConstruction;
import owl.translations.ltl2dela.NormalformDELAConstruction.State;
import owl.translations.ltl2dpa.NormalformDPAConstruction;

/**
 * The automaton view exported to C: an automaton handle is turned into the {@code @CStruct} records
 * that describe its states, edges, and acceptance condition, laid out as the generated C headers
 * declare them.
 */
@SuppressWarnings("PMD.CouplingBetweenObjects")
@CContext(CInterface.CDirectives.class)
public final class CAutomaton {

  private static final String NAMESPACE = "automaton_";
  private static final Pattern WHITE_SPACE = Pattern.compile("\\s+");

  private CAutomaton() {
  }

  /**
   * Parses a deterministic automaton from a string in the HOA format and returns a handle to it.
   *
   * <p>If the file declares a {@code controllable-AP} header, the propositions it lists are moved
   * to the end of the atomic proposition list, so that the uncontrollable ones occupy the indices
   * {@code [0, s[} of the resulting automaton and {@code s} is the value reported by {@link
   * #atomicPropositionsUncontrollableSize(IsolateThread, ObjectHandle)}.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cCharPointer
   *     a null-terminated string holding an automaton in the HOA format
   * @return a handle to the parsed automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws ParseException
   *     if the string is not a valid HOA automaton
   * @throws IllegalArgumentException
   *     if the string holds no {@code AP:} header, declares a different number of atomic
   *     propositions than it lists, or holds more than one automaton
   * @throws java.util.NoSuchElementException
   *     if the string holds no automaton at all
   * @throws NumberFormatException
   *     if an {@code AP:} or {@code controllable-AP:} header does not start with a number
   * @throws StringIndexOutOfBoundsException
   *     if the string ends within its {@code AP:} or {@code controllable-AP:} line, without a
   *     trailing newline
   */
  @CEntryPoint(
      name = NAMESPACE + "parse",
      documentation = {
          "Read a (deterministic) automaton from a char* serialised in the HOA format.",
          CInterface.CHAR_TO_STRING,
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle parse(
      IsolateThread thread,
      CCharPointer cCharPointer)
      throws ParseException {

    var hoa = CTypeConversion.toJavaString(cCharPointer);

    // Parse controllable-AP

    BitSet controllableAPIndices = new BitSet();

    {
      String fieldName = "controllable-AP: ";
      int controllableAPStringIndex = hoa.indexOf(fieldName);

      if (controllableAPStringIndex >= 0) {
        String begin = hoa.substring(controllableAPStringIndex + fieldName.length());
        String indices = begin.substring(0, begin.indexOf('\n'));

        for (String index : WHITE_SPACE.split(indices)) {
          controllableAPIndices.set(Integer.parseInt(index));
        }
      }
    }

    // Parse AP:

    List<String> atomicPropositions;

    {
      String fieldName = "AP: ";
      int APStringIndex = hoa.indexOf(fieldName);

      checkArgument(APStringIndex >= 0, "Malformed HOA file.");

      String begin = hoa.substring(APStringIndex + fieldName.length());
      String indices = begin.substring(0, begin.indexOf('\n'));
      String[] splitString = WHITE_SPACE.split(indices);

      int size = Integer.parseInt(splitString[0]);

      atomicPropositions = new ArrayList<>(
          Arrays.asList(splitString).subList(1, splitString.length));

      checkArgument(atomicPropositions.size() == size, "Malformed HOA file.");
    }

    List<String> reorderedAtomicPropositions = new ArrayList<>();
    List<String> uncontrollableAp = new ArrayList<>();
    List<String> controllableAp = new ArrayList<>();

    for (int i = 0, s = atomicPropositions.size(); i < s; i++) {
      if (controllableAPIndices.get(i)) {
        controllableAp.add(atomicPropositions.get(i));
      } else {
        uncontrollableAp.add(atomicPropositions.get(i));
      }
    }

    reorderedAtomicPropositions.addAll(uncontrollableAp);
    reorderedAtomicPropositions.addAll(controllableAp);

    var automaton = AutomatonWrapper.of(
        HoaReader.read(hoa, FactorySupplier.defaultSupplier()::getBddSetFactory,
            List.copyOf(reorderedAtomicPropositions)), uncontrollableAp.size());
    return ObjectHandles.getGlobal().create(automaton);
  }

  /**
   * Translates a formula into an automaton and returns a handle to it.
   *
   * <p>The construction is one of the translations that {@link LtlToDpaTranslation} and {@link
   * LtlToDraTranslation} enumerate, run without any option and without a bound on its lookahead.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of",
      documentation = {
          "Translate the given formula to deterministic parity automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation) {

    return of(cLabelledFormula, translation, Set.of(), -1);
  }

  // Varargs-simulation

  /**
   * Translates a formula into an automaton, bounding the lookahead of the translation.
   *
   * <p>This entry point stands in for the variadic function that C cannot export: the family {@code
   * automaton_of0} to {@code automaton_of5} runs a translation with a bound on its lookahead and up
   * to five options.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @param lookahead
   *     the number of input symbols the translation may read ahead, or a negative value for no
   *     bound
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of0",
      documentation = {
          "Translate the given formula to an automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation,
      int lookahead) {

    return of(cLabelledFormula, translation, Set.of(), lookahead);
  }

  /**
   * Translates a formula into an automaton, passing 1 option on to the translation.
   *
   * <p>This entry point stands in for the variadic function that C cannot export: the family {@code
   * automaton_of0} to {@code automaton_of5} runs a translation with a bound on its lookahead and up
   * to five options.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @param lookahead
   *     the number of input symbols the translation may read ahead, or a negative value for no
   *     bound
   * @param o1
   *     an option passed on to the translation
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of1",
      documentation = {
          "Translate the given formula to an automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation,
      int lookahead,
      LtlTranslationRepository.Option o1) {

    return of(cLabelledFormula, translation, Set.of(o1), lookahead);
  }

  /**
   * Translates a formula into an automaton, passing 2 options on to the translation.
   *
   * <p>This entry point stands in for the variadic function that C cannot export: the family {@code
   * automaton_of0} to {@code automaton_of5} runs a translation with a bound on its lookahead and up
   * to five options.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @param lookahead
   *     the number of input symbols the translation may read ahead, or a negative value for no
   *     bound
   * @param o1
   *     an option passed on to the translation
   * @param o2
   *     an option passed on to the translation
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of2",
      documentation = {
          "Translate the given formula to an automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation,
      int lookahead,
      LtlTranslationRepository.Option o1,
      LtlTranslationRepository.Option o2) {

    return of(cLabelledFormula, translation, Set.of(o1, o2), lookahead);
  }

  /**
   * Translates a formula into an automaton, passing 3 options on to the translation.
   *
   * <p>This entry point stands in for the variadic function that C cannot export: the family {@code
   * automaton_of0} to {@code automaton_of5} runs a translation with a bound on its lookahead and up
   * to five options.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @param lookahead
   *     the number of input symbols the translation may read ahead, or a negative value for no
   *     bound
   * @param o1
   *     an option passed on to the translation
   * @param o2
   *     an option passed on to the translation
   * @param o3
   *     an option passed on to the translation
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of3",
      documentation = {
          "Translate the given formula to an automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation,
      int lookahead,
      LtlTranslationRepository.Option o1,
      LtlTranslationRepository.Option o2,
      LtlTranslationRepository.Option o3) {

    return of(cLabelledFormula, translation, Set.of(o1, o2, o3), lookahead);
  }

  /**
   * Translates a formula into an automaton, passing 4 options on to the translation.
   *
   * <p>This entry point stands in for the variadic function that C cannot export: the family {@code
   * automaton_of0} to {@code automaton_of5} runs a translation with a bound on its lookahead and up
   * to five options.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @param lookahead
   *     the number of input symbols the translation may read ahead, or a negative value for no
   *     bound
   * @param o1
   *     an option passed on to the translation
   * @param o2
   *     an option passed on to the translation
   * @param o3
   *     an option passed on to the translation
   * @param o4
   *     an option passed on to the translation
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of4",
      documentation = {
          "Translate the given formula to an automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation,
      int lookahead,
      LtlTranslationRepository.Option o1,
      LtlTranslationRepository.Option o2,
      LtlTranslationRepository.Option o3,
      LtlTranslationRepository.Option o4) {

    return of(cLabelledFormula, translation, Set.of(o1, o2, o3, o4), lookahead);
  }

  /**
   * Translates a formula into an automaton, passing 5 options on to the translation.
   *
   * <p>This entry point stands in for the variadic function that C cannot export: the family {@code
   * automaton_of0} to {@code automaton_of5} runs a translation with a bound on its lookahead and up
   * to five options.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cLabelledFormula
   *     handle of the formula to translate
   * @param translation
   *     the value naming the translation to run
   * @param lookahead
   *     the number of input symbols the translation may read ahead, or a negative value for no
   *     bound
   * @param o1
   *     an option passed on to the translation
   * @param o2
   *     an option passed on to the translation
   * @param o3
   *     an option passed on to the translation
   * @param o4
   *     an option passed on to the translation
   * @param o5
   *     an option passed on to the translation
   * @return a handle to the translated automaton, which the caller has to release by {@code
   *     destroy_object_handle}
   * @throws IllegalArgumentException
   *     if {@code translation} names neither a parity nor a Rabin translation
   * @throws ClassCastException
   *     if {@code cLabelledFormula} does not refer to a formula
   */
  @CEntryPoint(
      name = NAMESPACE + "of5",
      documentation = {
          "Translate the given formula to an automaton.",
          CInterface.CALL_DESTROY
      }
  )
  public static ObjectHandle of(
      IsolateThread thread,
      ObjectHandle cLabelledFormula,
      int translation,
      int lookahead,
      LtlTranslationRepository.Option o1,
      LtlTranslationRepository.Option o2,
      LtlTranslationRepository.Option o3,
      LtlTranslationRepository.Option o4,
      LtlTranslationRepository.Option o5) {

    return of(cLabelledFormula, translation, Set.of(o1, o2, o3, o4, o5), lookahead);
  }

  private static ObjectHandle of(ObjectHandle cLabelledFormula,
      int translation,
      Set<LtlTranslationRepository.Option> translationOptions,
      int lookahead) {

    OptionalInt lookaheadOptional = lookahead >= 0
        ? OptionalInt.of(lookahead)
        : OptionalInt.empty();

    Function<LabelledFormula, ? extends Automaton<?, ?>> translationFunction;

    LtlToDpaTranslation dpaTranslation = LtlToDpaTranslation.fromCValue(translation);
    LtlToDraTranslation draTranslation = LtlToDraTranslation.fromCValue(translation);

    if (dpaTranslation != null) {
      assert draTranslation == null;
      translationFunction = dpaTranslation
          .translation(ParityAcceptance.class, translationOptions, lookaheadOptional);
    } else if (draTranslation != null) {
      translationFunction = draTranslation
          .translation(RabinAcceptance.class, translationOptions, lookaheadOptional);
    } else {
      throw new IllegalArgumentException("Selected unknown translation");
    }

    var formula = ObjectHandles.getGlobal().<LabelledFormula>get(cLabelledFormula);
    var automaton = translationFunction.apply(formula);
    return ObjectHandles.getGlobal().create(AutomatonWrapper.of(automaton, -1));
  }

  /**
   * Returns the acceptance condition of the automaton.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cDeterministicAutomaton
   *     handle of the automaton
   * @return the acceptance condition of the automaton, as the C enumeration spells it
   */
  @CEntryPoint(
      name = NAMESPACE + "acceptance_condition"
  )
  public static Acceptance acceptanceCondition(
      IsolateThread thread,
      ObjectHandle cDeterministicAutomaton) {

    return get(cDeterministicAutomaton).acceptance;
  }

  /**
   * Returns the number of acceptance sets of the automaton.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cDeterministicAutomaton
   *     handle of the automaton
   * @return the number of acceptance indices the acceptance condition of the automaton uses
   */
  @CEntryPoint(
      name = NAMESPACE + "acceptance_condition_sets"
  )
  public static int acceptanceConditionSets(
      IsolateThread thread,
      ObjectHandle cDeterministicAutomaton) {

    return get(cDeterministicAutomaton).automaton.acceptance().acceptanceSets();
  }

  /**
   * Returns the number of atomic propositions the automaton is defined over.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cDeterministicAutomaton
   *     handle of the automaton
   * @return the size of the atomic proposition list of the automaton
   */
  @CEntryPoint(
      name = NAMESPACE + "atomic_propositions"
  )
  public static int atomicPropositions(
      IsolateThread thread,
      ObjectHandle cDeterministicAutomaton) {

    return get(cDeterministicAutomaton).automaton.atomicPropositions().size();
  }

  /**
   * Returns how many atomic propositions of the automaton are not controllable.
   *
   * <p>The propositions are ordered so that the indices {@code [0, s[} name the uncontrollable ones
   * and {@code [s, l[} the ones controlled by the system, where {@code s} is the value returned
   * here and {@code l} the total reported by {@link #atomicPropositions(IsolateThread,
   * ObjectHandle)}. For an automaton parsed from a file that declares no {@code controllable-AP}
   * header, every proposition is uncontrollable and the total {@code l} is returned; for an
   * automaton obtained from a translation the split is unknown and {@code -1} is returned.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cDeterministicAutomaton
   *     handle of the automaton
   * @return the number of uncontrollable atomic propositions, or {@code -1} if the automaton does
   *     not distinguish them
   */
  @CEntryPoint(
      name = NAMESPACE + "atomic_propositions_uncontrollable_size",
      documentation = "Atomic propositions of the range [0, s[ are uncontrollable and [s, l[ are "
          + "controllable, where s is the value returned by this method. -1 is the default return "
          + "value, when this value cannot be determined."
  )
  public static int atomicPropositionsUncontrollableSize(
      IsolateThread thread,
      ObjectHandle cDeterministicAutomaton) {

    return get(cDeterministicAutomaton).uncontrollableApSize;
  }

  /**
   * Writes the name of one atomic proposition of the automaton into a buffer.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cDeterministicAutomaton
   *     handle of the automaton
   * @param index
   *     index of the proposition, in the range {@code [0, l[} of the total reported by {@link
   *     #atomicPropositions(IsolateThread, ObjectHandle)}
   * @param buffer
   *     buffer the name is written into
   * @param bufferSize
   *     size of {@code buffer} in bytes
   * @return the number of bytes of the name written to {@code buffer}, at most {@code bufferSize};
   *     no terminating zero is written
   * @throws IndexOutOfBoundsException
   *     if {@code index} is not an index of an atomic proposition of the automaton
   */
  @CEntryPoint(
      name = NAMESPACE + "atomic_propositions_label"
  )
  public static UnsignedWord atomicPropositions(
      IsolateThread thread,
      ObjectHandle cDeterministicAutomaton,
      int index,
      CCharPointer buffer,
      UnsignedWord bufferSize) {

    return CTypeConversion.toCString(
        get(cDeterministicAutomaton).automaton.atomicPropositions().get(index), buffer, bufferSize);
  }

  /**
   * Serializes the edges leaving one state into a tree buffer, an edge buffer and a score buffer.
   *
   * <p>The tree buffer lists the decision tree over the atomic propositions: a node is stored as
   * the triple of its variable and of the positions of its false and its true child, and a negative
   * position {@code -p - 1} denotes the group of edges starting at index {@code p} of the edge
   * buffer. Such a group lists, for every edge leaving the state under the reached valuation, the
   * index of the successor state followed by the acceptance indices of the edge; the edges of the
   * group are separated by {@link CInterface#owlEdgeDelimiter()} and the group is ended by {@link
   * CInterface#owlEdgeGroupDelimiter()}.
   *
   * <p>The three buffers are shrunk to their used length and their memory becomes owned by the
   * caller, which has to release it with {@code free_unmanaged_memory}. If {@code cScoreBuffer} is
   * a null pointer, no scores are computed and the vector it would point to is left untouched. The
   * scores themselves are only meaningful for an automaton carrying a Zielonka-tree lookup, as the
   * normal-form constructions produce; every edge of any other automaton scores {@code 0.5}.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param cDeterministicAutomaton
   *     handle of the automaton
   * @param state
   *     index of the state whose successors are serialized, {@link CInterface#owlInitialState()}
   *     for the initial state
   * @param cTreeBuffer
   *     vector the decision tree is written into
   * @param cEdgeBuffer
   *     vector the groups of edges are written into
   * @param cScoreBuffer
   *     vector the scores are written into, or a null pointer to compute none
   */
  @CEntryPoint(
      name = NAMESPACE + "edge_tree",
      documentation = {
          "Serialise the edges leaving the given state into a tree buffer, edge buffer, and an ",
          "optional score buffer. If the scores are not required, the pointer may be set to NULL.",
          "The pointer returned via the vector_{int,double}_t structures must be freed using",
          "the method `free_unmanaged_memory`."
      }
  )
  public static void edgeTree(
      IsolateThread thread,
      ObjectHandle cDeterministicAutomaton,
      int state,
      CIntVector cTreeBuffer,
      CIntVector cEdgeBuffer,
      CDoubleVector cScoreBuffer) {

    boolean computeScores = cScoreBuffer.isNonNull();
    var tree = get(cDeterministicAutomaton).edgeTree(state, computeScores);

    tree.tree.moveTo(cTreeBuffer);
    tree.edges.moveTo(cEdgeBuffer);

    if (tree.scores != null) {
      tree.scores.moveTo(cScoreBuffer);
    }
  }

  /**
   * Returns one feature vector per requested state, describing how that state is built.
   *
   * <p>A vector names the state formula of the underlying normal-form construction by an index
   * shared by all requested states, lists the active round-robin counters and the path through
   * the Zielonka tree, and describes the breakpoint states the state maps to by their profiles.
   *
   * <p>The returned array and every vector it holds are allocated in unmanaged memory but stay
   * managed by Java: no entry point releases them.
   *
   * @param thread
   *     the isolate thread of the calling C code
   * @param automatonObjectHandle
   *     handle of an automaton whose states are looked up in a Zielonka tree
   * @param stateIds
   *     vector of indices of the states to describe, {@link CInterface#owlInitialState()} for the
   *     initial state
   * @return a freshly allocated array with one struct per requested state, or a null pointer if
   *     {@code stateIds} is empty
   * @throws IllegalArgumentException
   *     if {@code stateIds} is a null pointer or reports a negative size, or if one of its indices
   *     names a state that is not a Zielonka state
   * @throws ClassCastException
   *     if the automaton of {@code automatonObjectHandle} carries no Zielonka-tree lookup
   */
  @CEntryPoint(
      name = CAutomaton.NAMESPACE + "extract_features_normal_form_zielonka_construction",
      documentation = {
          "Returns a feature vector of the same length as the passed state vector. The memory is ",
          "managed by Java and at the moment there is no API-call to deallocate it."
      }
  )
  @SuppressWarnings("unchecked")
  public static ZielonkaNormalFormState extractFeatures(
      IsolateThread thread, ObjectHandle automatonObjectHandle, CIntVector stateIds) {

    var automaton = get(automatonObjectHandle);

    checkArgument(stateIds.isNonNull());

    int size = stateIds.size();
    checkArgument(size >= 0);

    var zielonkaAutomaton = (AutomatonWithZielonkaTreeLookup<
        ZielonkaState<NormalformDELAConstruction.State>, ParityAcceptance>) automaton.automaton;

    ZielonkaNormalFormState decomposedStates = size == 0
        ? nullPointer()
        : org.graalvm.nativeimage.UnmanagedMemory
            .malloc(SizeOf.unsigned(ZielonkaNormalFormState.class).multiply(size));

    // Extract states.
    List<ZielonkaState<NormalformDELAConstruction.State>> states = new ArrayList<>();
    Set<PropositionalFormula<Integer>> stateFormulas = new HashSet<>();
    Map<Integer, EquivalenceClassEncoder> encoders = new HashMap<>();

    for (int i = 0; i < size; i++) {
      int stateId = stateIds.elements().read(i);

      var uncastedState = stateId == INITIAL && automaton.index2StateMap.isEmpty()
          ? automaton.automaton.initialState()
          : automaton.index2StateMap.get(stateId);

      if (!(uncastedState instanceof ZielonkaState)) {
        throw new IllegalArgumentException(
            "feature extraction only works for 'unpublished zielonka'");
      }

      var state = (ZielonkaState<NormalformDELAConstruction.State>) uncastedState;
      states.add(state);
      stateFormulas.add(state.state().stateFormula());
      Streams.forEachPair(
          state.state().stateMapKeys().stream(),
          state.state().stateMapValues().stream(),
          (key, breakPointState) -> encoders
              .computeIfAbsent(key, x -> new EquivalenceClassEncoder())
              .put(breakPointState));
    }

    List<PropositionalFormula<Integer>> stateFormulasSorted = new ArrayList<>(stateFormulas);
    stateFormulasSorted.sort(Comparator.comparingInt(PropositionalFormula::height));

    for (int i = 0; i < size; i++) {
      // Load state fields.
      var state = states.get(i);
      var stateFormula = state.state().stateFormula();
      State state1 = state.state();
      Set<Entry<Integer, BreakpointStateRejecting>> stateMap = new HashSet<>();
      Streams.forEachPair(state1.stateMapKeys().stream(), state1.stateMapValues().stream(),
          (x, y) -> stateMap.add(Map.entry(x, y)));
      var roundRobinCounters = state.state().roundRobinCounters();
      var zielonkaPath = state.path();
      var zielonkaTree = zielonkaAutomaton.lookup(state);

      // If we use ACD, we can project path to subtree.
      if (zielonkaTree instanceof AlternatingCycleDecomposition) {
        var acd = (AlternatingCycleDecomposition<NormalformDELAConstruction.State>) zielonkaTree;
        zielonkaPath = acd.restrictPathToSubtree(state.state(), zielonkaPath);
      }

      // Store into struct.
      var decomposedState = decomposedStates.addressOf(i);
      decomposedState.stateFormula(stateFormulasSorted.indexOf(stateFormula));
      decomposedState.roundRobinCounters(CIntVectors.copyOf(roundRobinCounters));
      decomposedState.zielonkaPath(CIntVectors.copyOf(zielonkaPath));

      var iterator = stateMap.iterator();
      ZielonkaNormalFormState.StateMapEntry entries = iterator.hasNext()
          ? org.graalvm.nativeimage.UnmanagedMemory.malloc(
          SizeOf.unsigned(ZielonkaNormalFormState.StateMapEntry.class).multiply(stateMap.size()))
          : nullPointer();

      decomposedState.stateMap(entries);
      decomposedState.stateMapSize(stateMap.size());

      for (int j = 0, s = stateMap.size(); j < s; j++) {
        var entry = iterator.next();
        var cEntry = entries.addressOf(j);

        // Copy fields
        var dbwState = entry.getValue();
        var encoder = encoders.get(entry.getKey());
        cEntry.key(entry.getKey());
        cEntry.allProfile(CIntVectors.copyOf(encoder.getAllProfile(dbwState)));
        cEntry.rejectingProfile(CIntVectors.copyOf(encoder.getRejectingProfile(dbwState)));
        cEntry.disambiguation(encoder.disambiguation(dbwState));
      }

      assert !iterator.hasNext();
    }

    return decomposedStates;
  }

  @CContext(CInterface.CDirectives.class)
  @CStruct("owl_zielonka_normal_form_state")
  interface ZielonkaNormalFormState extends PointerBase {

    // allows access to individual structs in an array
    ZielonkaNormalFormState addressOf(int index);

    /**
     * A non-negative id assigned to the state formula of the underlying normal-form construction.
     */
    @CField("state_formula")
    int stateFormula();

    @CField("state_formula")
    void stateFormula(int stateFormula);

    /**
     * An array of {@code stateMapSize} entries mapping the variables of the state formula to states
     * of the underlying deterministic Büchi automata. The keys used in the mapping are exactly the
     * variables of the state formula; they are unordered and need not be contiguous.
     */
    @CField("state_map")
    StateMapEntry stateMap();

    @CField("state_map")
    void stateMap(StateMapEntry map);

    /**
     * The size of the array stored in {@code stateMap}.
     */
    @CField("state_map_size")
    int stateMapSize();

    @CField("state_map_size")
    void stateMapSize(int size);

    /**
     * An ascending list of the indices whose round-robin counter is currently active.
     */
    @CField("round_robin_counters")
    CIntVector roundRobinCounters();

    @CField("round_robin_counters")
    void roundRobinCounters(CIntVector roundRobinCounters);

    /**
     * The current path in the Zielonka tree.
     */
    @CField("zielonka_path")
    CIntVector zielonkaPath();

    @CField("zielonka_path")
    void zielonkaPath(CIntVector path);

    @CContext(CInterface.CDirectives.class)
    @CStruct("owl_zielonka_normal_form_state_state_map_entry")
    interface StateMapEntry extends PointerBase {

      // allows access to individual structs in an array
      StateMapEntry addressOf(int index);

      /**
       * The variable of the state formula that the mapped state is assigned to.
       */
      @CField("key")
      int key();

      @CField("key")
      void key(int key);

      /**
       * A vector of features for the {@code all} field of the DBW-state.
       */
      @CField("all_profile")
      CIntVector allProfile();

      @CField("all_profile")
      void allProfile(CIntVector profile);

      /**
       * A vector of features for the {@code rejecting} field of the DBW-state.
       */
      @CField("rejecting_profile")
      CIntVector rejectingProfile();

      @CField("rejecting_profile")
      void rejectingProfile(CIntVector profile);

      /**
       * A non-negative integer that disambiguates this state from the other states sharing its
       * {@code all} and {@code rejecting} profiles.
       */
      @CField("disambiguation")
      int disambiguation();

      @CField("disambiguation")
      void disambiguation(int disambiguation);
    }
  }

  private static AutomatonWrapper<?, ?> get(ObjectHandle cDeterministicAutomaton) {
    return ObjectHandles.getGlobal().get(cDeterministicAutomaton);
  }

  /**
   * The acceptance conditions a translated automaton may carry, under the names the C headers spell
   * out.
   */
  @CEnum("owl_acceptance_condition")
  public enum Acceptance {

    /**
     * The Büchi condition.
     */
    OWL_BUCHI,

    /**
     * The co-Büchi condition; an acceptance condition that accepts every run is reported under
     * this name as well, as the co-Büchi condition with an empty rejecting set.
     */
    OWL_CO_BUCHI,

    /**
     * The parity condition whose highest priority seen infinitely often must be even.
     */
    OWL_PARITY_MAX_EVEN,

    /**
     * The parity condition whose highest priority seen infinitely often must be odd.
     */
    OWL_PARITY_MAX_ODD,

    /**
     * The parity condition whose lowest priority seen infinitely often must be even.
     */
    OWL_PARITY_MIN_EVEN,

    /**
     * The parity condition whose lowest priority seen infinitely often must be odd.
     */
    OWL_PARITY_MIN_ODD,

    /**
     * The Rabin condition.
     */
    OWL_RABIN;

    /**
     * Returns the value this constant has in the C enumeration.
     *
     * @return the value of this constant in {@code owl_acceptance_condition}
     */
    @CEnumValue
    public native int getCValue();

    /**
     * Returns the constant that the C enumeration spells with a given value.
     *
     * @param value
     *     a value of {@code owl_acceptance_condition}
     * @return the constant with that value
     */
    @CEnumLookup
    public static native Acceptance fromCValue(int value);

    /**
     * Returns the constant that names an acceptance condition.
     *
     * <p>An acceptance condition that accepts every run is reported as {@link #OWL_CO_BUCHI}, the
     * co-Büchi condition with an empty rejecting set.
     *
     * @param acceptance
     *     the acceptance condition of an automaton
     * @return the constant naming {@code acceptance}
     * @throws IllegalArgumentException
     *     if {@code acceptance} is neither Büchi, co-Büchi, trivial, parity nor Rabin
     */
    public static Acceptance fromOmegaAcceptance(EmersonLeiAcceptance acceptance) {
      if (acceptance instanceof BuchiAcceptance) {
        return OWL_BUCHI;
      }

      if (acceptance instanceof CoBuchiAcceptance || acceptance instanceof AllAcceptance) {
        return OWL_CO_BUCHI;
      }

      if (acceptance instanceof ParityAcceptance parityAcceptance) {
        if (parityAcceptance.parity().even()) {
          if (parityAcceptance.parity().max()) {
            return OWL_PARITY_MAX_EVEN;
          } else {
            return OWL_PARITY_MIN_EVEN;
          }
        } else {
          if (parityAcceptance.parity().max()) {
            return OWL_PARITY_MAX_ODD;
          } else {
            return OWL_PARITY_MIN_ODD;
          }
        }
      }

      if (acceptance instanceof RabinAcceptance) {
        return OWL_RABIN;
      }

      throw new IllegalArgumentException();
    }
  }

  static final class AutomatonWrapper<S, T> {

    // Public constants
    static final int INITIAL = 0;
    static final int EDGE_DELIMITER = -1;
    static final int EDGE_GROUP_DELIMITER = -2;

    final Automaton<S, ?> automaton;
    final Acceptance acceptance;
    final int uncontrollableApSize;

    // Mapping information
    private final List<S> index2StateMap;
    private final Map<S, Integer> state2indexMap;

    // Additional features for C interface
    private final ToDoubleFunction<? super Edge<S>> qualityScore;

    private <A extends EmersonLeiAcceptance> AutomatonWrapper(
        Automaton<S, ? extends A> automaton,
        Acceptance acceptance,
        ToDoubleFunction<? super Edge<S>> qualityScore,
        int uncontrollableApSize) {

      checkArgument(automaton.initialStates().size() == 1);

      this.automaton = automaton;
      this.acceptance = acceptance;
      this.qualityScore = qualityScore;

      this.index2StateMap = new ArrayList<>();
      this.state2indexMap = new HashMap<>();
      this.uncontrollableApSize = uncontrollableApSize;

      // Ensure that the initial state is assigned 0 in the mapping.
      index(automaton.initialState());

      if (ImageInfo.inImageCode()) {
        boolean consistentDeclarations = INITIAL == CInterface.owlInitialState()
            && EDGE_DELIMITER == CInterface.owlEdgeDelimiter()
            && EDGE_GROUP_DELIMITER == CInterface.owlEdgeGroupDelimiter();

        if (!consistentDeclarations) {
          throw new AssertionError("C headers declare conflicting constants.");
        }
      }
    }

    static <S> AutomatonWrapper<S, ?> of(Automaton<S, ?> automaton, int uncontrollableApSize) {

      ToDoubleFunction<Edge<S>> scoring;

      // Inject scoring if the automaton is known.
      if (automaton instanceof AutomatonWithZielonkaTreeLookup castedAutomaton) {
        scoring = NormalformDPAConstruction.scoringFunction(castedAutomaton);
      } else {
        scoring = x -> 0.5d;
      }

      return new AutomatonWrapper<>(
          automaton,
          Acceptance.fromOmegaAcceptance(automaton.acceptance()),
          scoring,
          uncontrollableApSize
      );
    }

    private int index(S state) {
      Objects.requireNonNull(state);

      Integer index = state2indexMap.get(state);

      if (index == null) {
        index = index2StateMap.size();
        index2StateMap.add(state);
        state2indexMap.put(state, index);
      }

      return index;
    }

    private void serialise(
        MtBdd<Edge<S>> edgeTree,
        SerialisedEdgeTree buffers,
        int treeBufferWriteBackPosition,
        Map<MtBdd<Edge<S>>, Integer> cachedPositions) {

      CIntVectorBuilder treeBuffer = buffers.tree;
      Integer position = cachedPositions.get(edgeTree);

      if (position == null) {
        if (edgeTree instanceof MtBdd.Node<Edge<S>> node) {
          position = treeBuffer.size();
          treeBuffer.add(node.variable, -1, -1);
          serialise(node.falseChild, buffers, position + 1, cachedPositions);
          serialise(node.trueChild, buffers, position + 2, cachedPositions);
        } else if (edgeTree instanceof MtBdd.Leaf<Edge<S>> leaf) {
          position = -(serialise(leaf.value, buffers) + 1);
        } else {
          throw new AssertionError("unreachable");
        }

        cachedPositions.put(edgeTree, position);
      }

      if (treeBufferWriteBackPosition >= 0) {
        treeBuffer.set(treeBufferWriteBackPosition, position);
      }
    }

    private int serialise(Set<Edge<S>> edges, SerialisedEdgeTree buffers) {
      var edgeBuffer = buffers.edges;
      var scoreBuffer = buffers.scores;
      int position = edgeBuffer.size();

      Iterator<Edge<S>> edgeIterator = edges.iterator();

      while (edgeIterator.hasNext()) {
        Edge<S> edge = edgeIterator.next();
        edgeBuffer.add(index(edge.successor()));
        edge.colours().intStream().forEachOrdered(edgeBuffer::add);

        if (edgeIterator.hasNext()) {
          edgeBuffer.add(EDGE_DELIMITER);
        }

        if (scoreBuffer != null) {
          scoreBuffer.add(qualityScore.applyAsDouble(edge));
        }
      }

      edgeBuffer.add(EDGE_GROUP_DELIMITER);
      return position;
    }

    SerialisedEdgeTree edgeTree(int stateIndex, boolean computeScores) {
      // If the automaton accepts everything, then index2stateMap is empty.
      S state = stateIndex == INITIAL && index2StateMap.isEmpty()
          ? automaton.initialState()
          : index2StateMap.get(stateIndex);

      var edgeTree = automaton.edgeTree(state);
      var serialisedEdgeTree = new SerialisedEdgeTree(computeScores);
      serialise(edgeTree, serialisedEdgeTree, -1, new HashMap<>());
      return serialisedEdgeTree;
    }
  }

  static class SerialisedEdgeTree {

    final CIntVectorBuilder tree;
    final CIntVectorBuilder edges;
    @Nullable
    final CDoubleVectorBuilder scores;

    SerialisedEdgeTree(boolean computeScores) {
      this.tree = new CIntVectorBuilder();
      this.edges = new CIntVectorBuilder();
      this.scores = computeScores ? new CDoubleVectorBuilder() : null;
    }
  }
}
