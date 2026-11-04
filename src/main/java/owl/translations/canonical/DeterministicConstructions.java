/*
 * Copyright (C) 2018, 2022  (Salomon Sickert)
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

package owl.translations.canonical;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkState;
import static owl.bdd.EquivalenceClassFactory.Encoding.AP_COMBINED;
import static owl.bdd.EquivalenceClassFactory.Encoding.AP_SEPARATE;
import static owl.bdd.MtBddOperations.cartesianProduct;
import static owl.collections.Collections3.maximalElements;
import static owl.collections.Collections3.transformSet;
import static owl.ltl.SyntacticFragments.isCoSafety;
import static owl.ltl.SyntacticFragments.isSafety;

import com.google.auto.value.AutoValue;
import com.google.common.collect.Iterables;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import javax.annotation.Nullable;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.acceptance.CoBuchiAcceptance;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.edge.Edge;
import owl.bdd.EquivalenceClassFactory;
import owl.bdd.Factories;
import owl.bdd.FactorySupplier;
import owl.bdd.MtBdd;
import owl.collections.BitSet2;
import owl.collections.Collections3;
import owl.collections.ImmutableBitSet;
import owl.collections.Pair;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.EquivalenceClass;
import owl.ltl.FOperator;
import owl.ltl.Formula;
import owl.ltl.Formula.TemporalOperator;
import owl.ltl.FormulaStatistics;
import owl.ltl.Formulas;
import owl.ltl.GOperator;
import owl.ltl.LabelledFormula;
import owl.ltl.Literal;
import owl.ltl.MOperator;
import owl.ltl.ROperator;
import owl.ltl.SyntacticFragment;
import owl.ltl.SyntacticFragments;
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;
import owl.ltl.rewriter.SimplifierRepository;
import owl.ltl.visitors.Converter;
import owl.translations.BlockingElements;

/**
 * Canonical deterministic automata for the fragments of LTL that admit them.
 *
 * <p>Each nested construction targets one fragment and chooses the acceptance condition that keeps
 * the automaton small: {@link Safety} and {@link CoSafety} translate the safety and the co-safety
 * fragment with a trivial and a Büchi condition, {@link GfCoSafety} conjunctions of GF-co-safety
 * formulas with a (generalized) Büchi condition, {@link CoSafetySafety} and {@link
 * CoSafetySafetyRoundRobin} a formula of the sigma-2 class with a co-Büchi condition, and {@link
 * SafetyCoSafety} and {@link SafetyCoSafetyRoundRobin} dually one of the pi-2 class with a Büchi
 * condition. The states are built from equivalence classes of the formula: a successor class is
 * obtained by taking the temporal step under a valuation and unfolding the result, and {@link
 * Tracking} follows a formula without imposing any acceptance, which the other constructions use
 * as a component.
 */
public final class DeterministicConstructions {

  private static final boolean DISABLE_EXPENSIVE_ASSERT = true;

  private DeterministicConstructions() {
  }

  /*
   * While pushing down {F,G}-operators as far as possible is exposes more of the Boolean structure
   * of an LTL formula, it has adverse effects on the performance of the BDD-representation as more
   * variables must be used and caching of unfold() is slower. This method tries to pull G and F up
   * in the AST.
   */
  private static Formula normalise(Formula formula) {
    return recombineUniqueOperators(SimplifierRepository.PULL_UP_X.apply(formula));
  }

  private static Formula recombineUniqueOperators(Formula formula) {
    var nonUniqueOperators = FormulaStatistics.countTemporalOperators(formula);
    nonUniqueOperators.values().removeIf(x -> x == 1);
    class RecombineOperators extends Converter {

      private RecombineOperators() {
        super(SyntacticFragment.NNF);
      }

      @Override
      public Formula visit(Conjunction conjunction) {
        int size = conjunction.operands.size();

        List<Formula> gOperatorOperands = new ArrayList<>(size);
        List<Formula> operands = new ArrayList<>(size);

        for (Formula operand : conjunction.operands) {
          Formula visitedOperand = operand.accept(this);

          if (visitedOperand instanceof GOperator gOperator
              && !nonUniqueOperators.containsKey(gOperator)) {

            gOperatorOperands.add(gOperator.operand());
          } else {
            operands.add(operand);
          }
        }

        if (!gOperatorOperands.isEmpty()) {
          operands.add(new GOperator(Conjunction.of(gOperatorOperands)));
        }

        return Conjunction.of(operands);
      }

      public Formula visit(Disjunction disjunction) {
        int size = disjunction.operands.size();

        List<Formula> fOperatorOperands = new ArrayList<>(size);
        List<Formula> operands = new ArrayList<>(size);

        for (Formula operand : disjunction.operands) {
          Formula visitedOperand = operand.accept(this);

          if (visitedOperand instanceof FOperator fOperator
              && !nonUniqueOperators.containsKey(fOperator)) {

            fOperatorOperands.add(fOperator.operand());
          } else {
            operands.add(operand);
          }
        }

        if (!fOperatorOperands.isEmpty()) {
          operands.add(new FOperator(Disjunction.of(fOperatorOperands)));
        }

        return Disjunction.of(operands);
      }
    }

    return formula.accept(new RecombineOperators());
  }

  abstract static class Base<S, A extends EmersonLeiAcceptance>
      extends AbstractMemoizingAutomaton.EdgeTreeImplementation<S, A> {

    final EquivalenceClassFactory factory;

    Base(Factories factories, S initialState, A acceptance) {
      super(factories.eqFactory.atomicPropositions(),
          factories.vsFactory,
          Set.of(initialState),
          acceptance);

      this.factory = factories.eqFactory;
    }

    @Override
    public boolean is(Property property) {
      if (property == Property.DETERMINISTIC
          || property == Property.SEMI_DETERMINISTIC
          || property == Property.LIMIT_DETERMINISTIC) {
        return true;
      }

      return super.is(property);
    }

    static EquivalenceClass initialStateInternal(EquivalenceClass clazz) {
      return clazz.unfold();
    }

    static EquivalenceClass successorInternal(EquivalenceClass clazz, BitSet valuation) {
      return clazz.temporalStep(valuation).unfold();
    }

    static EquivalenceClass successorInternal(EquivalenceClass clazz, ImmutableBitSet valuation) {
      return successorInternal(clazz, BitSet2.copyOf(valuation));
    }

    static MtBdd<EquivalenceClass> successorTreeInternal(EquivalenceClass clazz) {
      return clazz.temporalStepTree()
          .map(preSuccessors -> transformSet(preSuccessors, EquivalenceClass::unfold));
    }
  }

  private abstract static class Looping<A extends EmersonLeiAcceptance>
      extends Base<EquivalenceClass, A> {

    private Looping(Factories factories, Formula formula, A acceptance) {
      super(factories,
          initialStateInternal(factories.eqFactory.of(formula)),
          acceptance);
    }

    @Override
    public final MtBdd<Edge<EquivalenceClass>> edgeTreeImpl(EquivalenceClass clazz) {
      return clazz.temporalStepTree()
          .map(x -> Collections3.ofNullable(buildEdge(Iterables.getOnlyElement(x).unfold())));
    }

    @Nullable
    protected abstract Edge<EquivalenceClass> buildEdge(EquivalenceClass successor);
  }

  /**
   * Deterministic Büchi automaton for a co-safety formula.
   *
   * <p>The only accepting transitions are the ones leading to the class implying {@code true},
   * which is a sink with an accepting self-loop: a run accepts exactly if it reaches a good prefix
   * of the formula. The sink for {@code false} is omitted, so a run that violates the formula gets
   * stuck instead.
   */
  public static final class CoSafety extends Looping<BuchiAcceptance> {

    private CoSafety(Factories factories, Formula formula) {
      super(factories, formula, BuchiAcceptance.INSTANCE);
    }

    /**
     * Creates the deterministic Büchi automaton for a co-safety formula.
     *
     * <p>The X operators of the formula are pulled up and the operands of its {@code G} and {@code
     * F} operators that occur only once are merged under a single operator before the initial
     * class is created. The states are explored lazily.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the co-safety formula to translate
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a co-safety formula
     */
    public static CoSafety of(Factories factories, Formula formula) {
      checkArgument(isCoSafety(formula), formula);
      return new CoSafety(factories, normalise(formula));
    }

    /**
     * Returns the edge leading to a successor class of the co-safety construction.
     *
     * @param successor
     *     the class reached by the step
     * @return the edge to {@code successor}, carrying the accepting index {@code 0} if it implies
     *     {@code true}, and {@code null} if it implies {@code false} and therefore has no successor
     */
    @Override
    @Nullable
    protected Edge<EquivalenceClass> buildEdge(EquivalenceClass successor) {
      if (successor.isFalse()) {
        return null;
      }

      return successor.isTrue()
          ? Edge.of(successor.factory().of(true), 0)
          : Edge.of(successor);
    }
  }

  /**
   * Deterministic automaton with trivial acceptance for a safety formula.
   *
   * <p>The automaton omits the sink for {@code false}: the unique run over a word gets stuck as
   * soon as the formula is violated, and a word is accepted exactly if its run never gets stuck.
   */
  public static final class Safety extends Looping<AllAcceptance> {

    private Safety(Factories factories, Formula formula) {
      super(factories, formula, AllAcceptance.INSTANCE);
    }

    /**
     * Creates the deterministic automaton with trivial acceptance for a safety formula.
     *
     * <p>Shorthand for {@link #of(Factories, Formula, boolean)} with {@code normalise} set to
     * {@code true}.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the safety formula to translate
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a safety formula
     */
    public static Safety of(Factories factories, Formula formula) {
      return of(factories, formula, true);
    }

    /**
     * Creates the deterministic automaton with trivial acceptance for a safety formula.
     *
     * <p>Every state is accepting and the sink for {@code false} is omitted, so a word is accepted
     * if the run over it never gets stuck. The states are explored lazily.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the safety formula to translate
     * @param normalise
     *     whether to pull up the X operators of the formula and to merge the operands of its
     *     singly occurring {@code G} and {@code F} operators
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a safety formula
     */
    public static Safety of(Factories factories, Formula formula, boolean normalise) {
      checkArgument(isSafety(formula), formula);
      return new Safety(factories, normalise ? normalise(formula) : formula);
    }

    /**
     * Returns the edge leading to a successor class of the safety construction.
     *
     * @param successor
     *     the class reached by the step
     * @return the edge to {@code successor}, or {@code null} if it implies {@code false}, whose
     *     sink this automaton omits
     */
    @Override
    @Nullable
    protected Edge<EquivalenceClass> buildEdge(EquivalenceClass successor) {
      return successor.isFalse() ? null : Edge.of(successor);
    }

    // TODO: this method violates the assumption of AbstractCachedStatesAutomaton
    /**
     * Returns the initial state of this automaton conjoined with the given remainder.
     *
     * <p>The resulting class is not a state of this automaton: it is neither cached by it nor
     * reported as an initial state.
     *
     * @param remainder
     *     the class that the run additionally has to satisfy
     * @return the conjunction of the initial state of this automaton and the unfolded {@code
     *     remainder}
     */
    public EquivalenceClass onlyInitialStateWithRemainder(EquivalenceClass remainder) {
      return initialState().and(initialStateInternal(remainder));
    }
  }

  /**
   * Deterministic automaton tracking a single step of the canonical limit construction.
   *
   * <p>Used as a component by other constructions when the automaton has to follow the remainder of
   * a formula without imposing any acceptance condition on it.
   */
  public static final class Tracking extends Base<EquivalenceClass, AllAcceptance> {

    /**
     * Creates the tracking automaton over the propositions of {@code factories}.
     *
     * <p>The automaton starts in the class implying {@code true} and imposes no acceptance
     * condition on its runs, which makes it a component for constructions that have to follow a
     * formula without constraining it; {@link #asInitialState(Formula)} starts such a run from a
     * given formula.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     */
    public Tracking(Factories factories) {
      super(factories, factories.eqFactory.of(BooleanConstant.TRUE), AllAcceptance.INSTANCE);
    }

    // TODO: this method violates the assumption of AbstractCachedStatesAutomaton
    /**
     * Returns the state this automaton starts in when it is to follow the given formula.
     *
     * <p>The class of the formula is unfolded once, and a class implying {@code true} or {@code
     * false} is replaced by the corresponding constant so that the states remain canonical.
     *
     * @param state
     *     the formula the run has to satisfy
     * @return the unfolded class of {@code state}, canonicalised for the two constants
     */
    public EquivalenceClass asInitialState(Formula state) {
      var initialState = factory.of(state).unfold();

      if (initialState.isTrue()) {
        return initialState.factory().of(true);
      } else if (initialState.isFalse()) {
        return initialState.factory().of(false);
      }

      return initialState;
    }

    /**
     * Returns the tree of the successors of a class under every valuation.
     *
     * <p>Every leaf holds the unfolded result of the temporal step, replaced by the constant {@code
     * true} or {@code false} where the step implies one of them. Unlike {@link
     * #edgeTreeImpl(EquivalenceClass)}, the leaves are classes rather than edges.
     *
     * @param clazz
     *     the class to step from
     * @return the tree of the successor classes of {@code clazz}
     */
    public MtBdd<EquivalenceClass> successorTree(EquivalenceClass clazz) {
      return clazz.temporalStepTree().map(x -> transformSet(x, y -> {
        var yUnfold = y.unfold();

        if (yUnfold.isFalse()) {
          return factory.of(false);
        }

        if (yUnfold.isTrue()) {
          return factory.of(true);
        }

        return yUnfold;
      }));
    }

    @Override
    public MtBdd<Edge<EquivalenceClass>> edgeTreeImpl(EquivalenceClass clazz) {
      return clazz.temporalStepTree().map(x -> transformSet(x, y -> {
        var yUnfold = y.unfold();

        if (yUnfold.isFalse()) {
          return Edge.of(factory.of(false));
        }

        if (yUnfold.isTrue()) {
          return Edge.of(factory.of(true));
        }

        return Edge.of(yUnfold);
      }));
    }
  }

  /**
   * Deterministic automaton for a conjunction of GF-co-safety formulas.
   *
   * <p>The conjuncts become the summands of a round-robin construction: a state records, in {@link
   * RoundRobinState}, the index of the summand currently scheduled and the unfolded co-safety
   * obligation of that summand. The automaton advances to the next summand whose obligation is not
   * yet satisfied and marks the shared Büchi set on the edges that complete a pass over the
   * summands in which every summand was satisfied; with the generalized switch, every summand
   * whose obligation is propositional contributes one further set, marked on the edges whose
   * valuation satisfies it.
   */
  public static class GfCoSafety
      extends Base<RoundRobinState<EquivalenceClass>, GeneralizedBuchiAcceptance> {

    private final RoundRobinState<EquivalenceClass> fallbackInitialState;
    private final MtBdd<Pair<List<RoundRobinState<EquivalenceClass>>, ImmutableBitSet>>
        initialStatesSuccessorTree;

    private GfCoSafety(Factories factories, RoundRobinState<EquivalenceClass> initialState,
        RoundRobinState<EquivalenceClass> fallbackInitialState,
        MtBdd<Pair<List<RoundRobinState<EquivalenceClass>>, ImmutableBitSet>> tree,
        GeneralizedBuchiAcceptance acceptance) {
      super(factories, initialState, acceptance);
      this.fallbackInitialState = fallbackInitialState;
      this.initialStatesSuccessorTree = tree;
    }

    /**
     * Creates the deterministic automaton for a set of GF-co-safety formulas, accepting their
     * conjunction.
     *
     * <p>The conjuncts become the summands of a round-robin construction that the automaton
     * advances one summand at a time, wrapping around; each summand tracks the co-safety
     * obligation under the {@code F} of its conjunct, and an edge is accepting once every summand
     * has been satisfied in the current pass over the summands. With {@code generalized} set, the
     * conjuncts whose obligation — the formula under {@code G} and {@code F} — lies in {@link
     * SyntacticFragment#SINGLE_STEP} are handled by a common tree of single-step obligations, and
     * each of them adds one Büchi set to the acceptance condition, marked on the edges whose
     * valuation satisfies it. The initial state is obtained by performing one step over the empty
     * valuation, which the construction uses to avoid, or at least make unlikely, an unreachable
     * initial state.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formulas
     *     the formulas to conjoin, all of which have to be GF-co-safety formulas
     * @param generalized
     *     whether the single-step conjuncts are pulled out of the summands
     * @return a complete automaton accepting the models of the conjunction of {@code formulas}
     * @throws IllegalArgumentException
     *     if {@code formulas} is empty or contains a formula that is not a GF-co-safety formula
     */
    public static GfCoSafety of(Factories factories, Set<? extends Formula> formulas,
        boolean generalized) {

      checkArgument(!formulas.isEmpty());

      EquivalenceClassFactory factory = factories.eqFactory;
      List<FOperator> automata = new ArrayList<>();
      List<Formula> singletonAutomata = new ArrayList<>();

      // Sort
      for (Formula formula : formulas) {
        checkArgument(SyntacticFragments.isGfCoSafety(formula), formula);

        Formula unwrapped = Util.unwrap(Util.unwrap(formula));

        if (generalized && SyntacticFragment.SINGLE_STEP.contains(unwrapped)) {
          singletonAutomata.add(unwrapped);
        } else {
          automata.add(new FOperator(unwrapped));
        }
      }

      singletonAutomata.sort(Comparator.naturalOrder());

      // Ensure that there is at least one automaton.
      if (automata.isEmpty()) {
        automata.add(new FOperator(singletonAutomata.remove(0)));
      } else {
        automata.sort(Comparator.naturalOrder());
      }

      // Iteratively build common edge-tree.
      var initialStatesSuccessorTreeTemp
          = MtBdd.of(List.<RoundRobinState<EquivalenceClass>>of());

      for (int i = 0; i < automata.size(); i++) {
        int j = i;
        var initialState = initialStateInternal(factory.of(automata.get(j)));
        var initialStateSuccessorTree = initialState.temporalStepTree()
            .map(x -> transformSet(x, y -> RoundRobinState.of(j, y.unfold())));
        initialStatesSuccessorTreeTemp = cartesianProduct(
            initialStatesSuccessorTreeTemp,
            initialStateSuccessorTree,
            Collections3::add);
      }

      var initialStatesSuccessorTree = cartesianProduct(
          initialStatesSuccessorTreeTemp,
          Util.singleStepTree(singletonAutomata),
          (x, y) -> Pair.of(List.copyOf(x), y));

      var fallbackInitialState
          = RoundRobinState.of(0, initialStateInternal(factory.of(automata.get(0))));

      // We avoid (or at least reduce the chances for) an unreachable initial state by eagerly
      // performing a single step.
      var initialState = buildEdge(0,
          successorInternal(fallbackInitialState.state(), ImmutableBitSet.of()),
          initialStatesSuccessorTree.get(new BitSet()).iterator().next(),
          fallbackInitialState).successor();

      return new GfCoSafety(factories,
          initialState, fallbackInitialState,
          initialStatesSuccessorTree,
          GeneralizedBuchiAcceptance.of(singletonAutomata.size() + 1));
    }

    private static Edge<RoundRobinState<EquivalenceClass>> buildEdge(int index,
        EquivalenceClass successor,
        Pair<List<RoundRobinState<EquivalenceClass>>, ImmutableBitSet> initialStateSuccessors,
        RoundRobinState<EquivalenceClass> fallbackInitialState) {

      if (!successor.isTrue()) {
        return Edge.of(RoundRobinState.of(index, successor), initialStateSuccessors.snd());
      }

      // Look at automata after the index.
      int size = initialStateSuccessors.fst().size();
      var latterSuccessors = initialStateSuccessors.fst().subList(index + 1, size);
      for (RoundRobinState<EquivalenceClass> initialStateSuccessor : latterSuccessors) {
        if (!initialStateSuccessor.state().isTrue()) {
          return Edge.of(initialStateSuccessor, initialStateSuccessors.snd());
        }
      }

      // We finished all goals, thus we can mark the edge as accepting.
      BitSet acceptance = BitSet2.copyOf(initialStateSuccessors.snd());
      acceptance.set(0);

      // Look at automata before the index.
      var earlierSuccessors = initialStateSuccessors.fst().subList(0, index + 1);
      for (RoundRobinState<EquivalenceClass> initialStateSuccessor : earlierSuccessors) {
        if (!initialStateSuccessor.state().isTrue()) {
          return Edge.of(initialStateSuccessor, acceptance);
        }
      }

      // Everything was accepting. Just go to the initial state with index 0.
      return Edge.of(fallbackInitialState, acceptance);
    }

    @Override
    public final MtBdd<Edge<RoundRobinState<EquivalenceClass>>> edgeTreeImpl(
        RoundRobinState<EquivalenceClass> state) {
      var successorTree = successorTreeInternal(state.state());
      return cartesianProduct(successorTree, initialStatesSuccessorTree,
          (x, y) -> buildEdge(state.index(), x, y, fallbackInitialState));
    }

    @Override
    public final boolean is(Property property) {
      if (property == Property.COMPLETE) {
        return true;
      }

      return super.is(property);
    }
  }

  /**
   * Deterministic co-Büchi automaton for a co-safety-safety formula, i.e., one of the sigma-2
   * class of the Chrobak hierarchy.
   *
   * <p>The state pairs the active obligations with the safety obligations that the co-Büchi
   * condition watches, extracted from the active ones by keeping their safety subformulas. When
   * all watched obligations are satisfied or the run switches components, the watch restarts on an
   * edge carrying the rejecting color {@code 0}, and so do the edges that suspend a state blocked
   * by a co-safety formula or by a transient one.
   */
  public static final class CoSafetySafety
      extends Base<BreakpointStateAccepting, CoBuchiAcceptance> {

    private final SuspensionCheck suspensionCheck;
    private final boolean complete;

    private CoSafetySafety(
        Factories factories, BreakpointStateAccepting initialState, SuspensionCheck suspensionCheck,
        boolean complete) {

      super(factories, initialState, CoBuchiAcceptance.INSTANCE);
      this.suspensionCheck = suspensionCheck;
      this.complete = complete;
    }

    /**
     * Creates the deterministic co-Büchi automaton for a co-safety-safety formula.
     *
     * <p>Shorthand for {@link #of(Factories, Formula, boolean, boolean)} with both switches turned
     * off.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the co-safety-safety formula to translate
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a co-safety-safety formula
     */
    public static CoSafetySafety of(Factories factories, Formula formula) {
      return of(factories, formula, false, false);
    }

    /**
     * Creates the deterministic co-Büchi automaton for a co-safety-safety formula.
     *
     * <p>The X operators of the formula are pulled up and the operands of its singly occurring
     * {@code G} and {@code F} operators are merged before the initial state is built. The initial
     * state pairs the unfolding of the formula with the obligations the acceptance condition
     * watches, unless that unfolding is already blocked for one of the components, in which case
     * the initial state is suspended from the start.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the co-safety-safety formula to translate
     * @param complete
     *     whether to keep a rejecting sink for the classes implying {@code false} instead of
     *     omitting the edges into them
     * @param deactivateSuspensionCheckOnInitialFormula
     *     whether to drop the blocking obligations derived from the initial formula, so that only
     *     the structural checks on a class itself decide its suspension
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a co-safety-safety formula
     */
    public static CoSafetySafety of(Factories factories, Formula formula, boolean complete,
        boolean deactivateSuspensionCheckOnInitialFormula) {
      checkArgument(SyntacticFragments.isCoSafetySafety(formula));

      var formulaClass = factories.eqFactory.of(normalise(formula));
      var suspensionCheck = new SuspensionCheck(
          deactivateSuspensionCheckOnInitialFormula ? factories.eqFactory.of(true) : formulaClass);
      BreakpointStateAccepting initialState;

      if (suspensionCheck.isBlocked(formulaClass.unfold())) {
        initialState = BreakpointStateAccepting.of(formulaClass.unfold());
      } else {
        initialState = BreakpointStateAccepting.of(formulaClass.unfold(), accepting(formulaClass));
      }

      return new CoSafetySafety(factories, initialState, suspensionCheck, complete);
    }

    @Override
    public MtBdd<Edge<BreakpointStateAccepting>> edgeTreeImpl(BreakpointStateAccepting state) {

      return cartesianProduct(
          state.all().temporalStepTree(),
          state.accepting().temporalStepTree(),
          (all, accepting) -> edge(state.all(), all, accepting));
    }

    @Nullable
    private Edge<BreakpointStateAccepting> edge(
        EquivalenceClass previousAll, EquivalenceClass all, EquivalenceClass accepting) {

      // all over-approximates accepting or is suspended (true).
      assert DISABLE_EXPENSIVE_ASSERT || accepting.implies(all) || accepting.isTrue();

      var allUnfolded = all.unfold();

      if (allUnfolded.isFalse()) {
        return complete
            ? Edge.of(BreakpointStateAccepting.of(factory.of(false)), 0)
            : null;
      }

      if (allUnfolded.isTrue()) {
        return Edge.of(BreakpointStateAccepting.of(allUnfolded.factory().of(true)));
      }

      if (suspensionCheck.isBlockedBySafety(allUnfolded)) {
        return Edge.of(BreakpointStateAccepting.of(allUnfolded));
      }

      // true satisfies `SyntacticFragments.isSafety(all)` and thus all cannot be true.
      assert !allUnfolded.isTrue();

      if (suspensionCheck.isBlockedByCoSafety(allUnfolded)
          || suspensionCheck.isBlockedByTransient(allUnfolded)) {

        return Edge.of(BreakpointStateAccepting.of(allUnfolded), 0);
      }

      var acceptingUnfolded = accepting.unfold();

      // This state has been suspended, restart.
      if (acceptingUnfolded.isTrue()
          || BlockingElements.surelyContainedInDifferentSccs(previousAll, allUnfolded)) {
        return Edge.of(BreakpointStateAccepting.of(allUnfolded, accepting(all)), 0);
      }

      if (SyntacticFragments.isFinite(acceptingUnfolded)) {
        var nextAcceptingUnfolded = acceptingUnfolded.or(accepting(all));
        assert nextAcceptingUnfolded.unfold().equals(nextAcceptingUnfolded);
        return Edge.of(BreakpointStateAccepting.of(allUnfolded, nextAcceptingUnfolded), 0);
      }

      assert !allUnfolded.isFalse() && !acceptingUnfolded.isFalse();
      assert !allUnfolded.isTrue() && !acceptingUnfolded.isTrue();
      return Edge.of(BreakpointStateAccepting.of(allUnfolded, acceptingUnfolded));
    }

    // Extract from all runs the runs that are in the accepting part of the AWW[2,R].
    private static EquivalenceClass accepting(EquivalenceClass all) {
      var accepting = all.substitute(
          x -> isSafety(x) ? x : BooleanConstant.FALSE);

      assert isSafety(accepting);

      var xRemovedAccepting = accepting;

      // Iteratively runs that are transient and thus can be marked as rejecting.
      do {
        accepting = xRemovedAccepting;

        var protectedXOperators = new HashSet<XOperator>();

        for (Formula formula : accepting.support(false)) {
          if (!(formula instanceof XOperator)) {
            protectedXOperators.addAll(formula.subformulas(XOperator.class));
          }
        }

        xRemovedAccepting = accepting.substitute(x ->
            x instanceof XOperator && !protectedXOperators.contains(x) ? BooleanConstant.FALSE : x);
      } while (!accepting.equals(xRemovedAccepting));

      // The accepting runs are transient, retry.
      if (SyntacticFragments.isFinite(accepting.unfold()) && !all.equals(all.unfold())) {
        return accepting(all.unfold());
      }

      return accepting.unfold();
    }
  }

  /**
   * State of {@link CoSafetySafety}: the obligations that are still active and the safety
   * obligations that the acceptance condition watches.
   */
  @AutoValue
  public abstract static class BreakpointStateAccepting {

    /**
     * Returns the obligations of the formula that are still active.
     *
     * @return the obligations that are still active
     */
    public abstract EquivalenceClass all();

    /**
     * Returns the obligations whose fate the acceptance condition watches.
     *
     * <p>The class holds the safety subformulas extracted from the active obligations, and the
     * constant {@code true} means that this component was {@linkplain #suspend() dropped}, so the
     * state watches no obligations.
     *
     * @return the watched obligations, or {@code true} if this state is suspended
     */
    public abstract EquivalenceClass accepting();

    /**
     * Creates a suspended state with the given obligations.
     *
     * @param all
     *     the obligations that are still active
     * @return a state carrying {@code all} and no fulfilled obligations
     */
    public static BreakpointStateAccepting of(EquivalenceClass all) {
      return new AutoValue_DeterministicConstructions_BreakpointStateAccepting(
          all, all.factory().of(true));
    }

    /**
     * Creates a state with the given obligations.
     *
     * <p>A state whose active obligations are {@code true} has nothing left to do and is therefore
     * suspended, which this factory expresses by dropping the watched obligations.
     *
     * @param all
     *     the obligations that are still active
     * @param accepting
     *     the obligations whose fate the acceptance condition watches
     * @return a state carrying {@code all} and {@code accepting}
     * @throws IllegalArgumentException
     *     if {@code all} is {@code true} while {@code accepting} is not
     */
    public static BreakpointStateAccepting of(EquivalenceClass all, EquivalenceClass accepting) {
      if (all.isTrue()) {
        checkArgument(accepting.isTrue());
        return of(all.factory().of(true));
      }

      assert DISABLE_EXPENSIVE_ASSERT || accepting.implies(all);
      return new AutoValue_DeterministicConstructions_BreakpointStateAccepting(all, accepting);
    }

    /**
     * Returns this state with the fulfilled obligations forgotten.
     *
     * @return this state if it is already suspended, and otherwise a suspended state carrying the
     *     same active obligations
     */
    public final BreakpointStateAccepting suspend() {
      return accepting().isTrue() ? this : of(all());
    }

    /**
     * Returns a description naming the active and the fulfilled obligations.
     *
     * @return a description of the two components of this state, showing a suspended one as {@code
     *     [suspended]}
     */
    @Override
    public final String toString() {
      return String.format("BreakpointStateAccepting{all=%s, accepting=%s}",
          all(), accepting().isTrue() ? "[suspended]" : accepting());
    }
  }

  /**
   * Deterministic Büchi automaton for a safety-co-safety formula, i.e., one of the pi-2 class of
   * the Chrobak hierarchy.
   *
   * <p>Dual to {@link CoSafetySafety}: the state pairs the active obligations with the co-safety
   * obligations extracted from them by keeping their co-safety subformulas, whose repeated
   * satisfaction the Büchi condition watches. An edge on which the watched obligations are all
   * satisfied carries the accepting color {@code 0}, and so does an edge that suspends a state
   * blocked by a safety formula or by a transient one.
   */
  public static final class SafetyCoSafety extends Base<BreakpointStateRejecting, BuchiAcceptance> {

    /**
     * The check that decides which classes are blocked by one of the two components, and that
     * therefore prunes the states of this automaton.
     */
    public final SuspensionCheck suspensionCheck;
    private final boolean complete;

    private SafetyCoSafety(
        Factories factories,
        BreakpointStateRejecting initialState,
        SuspensionCheck suspensionCheck,
        boolean complete) {

      super(factories, initialState, BuchiAcceptance.INSTANCE);
      this.suspensionCheck = suspensionCheck;
      this.complete = complete;
    }

    /**
     * Creates the deterministic Büchi automaton for a safety-co-safety formula.
     *
     * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}.
     *
     * @param formula
     *     the safety-co-safety formula to translate
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a safety-co-safety formula
     */
    public static SafetyCoSafety of(LabelledFormula formula) {
      return of(
          FactorySupplier.defaultSupplier().getFactories(formula.atomicPropositions()),
          formula.formula());
    }

    /**
     * Creates the deterministic Büchi automaton for a safety-co-safety formula.
     *
     * <p>Shorthand for {@link #of(Factories, Formula, boolean, boolean)} with both switches turned
     * off.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the safety-co-safety formula to translate
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a safety-co-safety formula
     */
    public static SafetyCoSafety of(Factories factories, Formula formula) {
      return of(factories, formula, false, false);
    }

    /**
     * Creates the deterministic Büchi automaton for a safety-co-safety formula.
     *
     * <p>The X operators of the formula are pulled up and the operands of its singly occurring
     * {@code G} and {@code F} operators are merged before the initial state is built. The initial
     * state pairs the unfolding of the formula with the obligations whose satisfaction the
     * acceptance condition watches, unless that unfolding is already blocked for one of the
     * components, in which case the initial state is suspended from the start.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the safety-co-safety formula to translate
     * @param complete
     *     whether to keep a sink for the classes implying {@code false} instead of omitting the
     *     edges into them
     * @param deactivateSuspensionCheckOnInitialFormula
     *     whether to drop the blocking obligations derived from the initial formula, so that only
     *     the structural checks on a class itself decide its suspension
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if {@code formula} is not a safety-co-safety formula
     */
    public static SafetyCoSafety of(Factories factories, Formula formula, boolean complete,
        boolean deactivateSuspensionCheckOnInitialFormula) {

      checkArgument(SyntacticFragments.isSafetyCoSafety(formula));

      var formulaClass = factories.eqFactory.of(normalise(formula));
      var suspensionCheck = deactivateSuspensionCheckOnInitialFormula
          ? new SuspensionCheck()
          : new SuspensionCheck(formulaClass);

      return new SafetyCoSafety(
          factories, initialState(formulaClass, suspensionCheck), suspensionCheck, complete);
    }

    // TODO: this method violates the assumption of AbstractCachedStatesAutomaton
    /**
     * Returns the state the automaton starts in when it is to follow the given formula.
     *
     * <p>The resulting state is not a state of this automaton: it is neither cached by it nor
     * reported as an initial state.
     *
     * @param formula
     *     the formula the run has to satisfy
     * @return the breakpoint state of the class of {@code formula}, suspended if that class is
     *     blocked
     */
    public BreakpointStateRejecting initialState(Formula formula) {
      return initialState(factory.of(formula), suspensionCheck);
    }

    private static BreakpointStateRejecting initialState(
        EquivalenceClass formulaClass, SuspensionCheck suspensionCheck) {

      if (suspensionCheck.isBlocked(formulaClass.unfold())) {
        return BreakpointStateRejecting.of(formulaClass.unfold());
      } else {
        return BreakpointStateRejecting.of(formulaClass.unfold(), rejecting(formulaClass));
      }
    }

    @Override
    public MtBdd<Edge<BreakpointStateRejecting>> edgeTreeImpl(BreakpointStateRejecting state) {

      return cartesianProduct(
          state.all().temporalStepTree(),
          state.rejecting().temporalStepTree(),
          (all, rejecting) -> edge(state.all(), all, rejecting));
    }

    @Nullable
    private Edge<BreakpointStateRejecting> edge(
        EquivalenceClass previousAll, EquivalenceClass all, EquivalenceClass rejecting) {

      // all under-approximates rejecting or rejecting is set to false during suspension.
      // assert DISABLE_EXPENSIVE_ASSERT || all.implies(rejecting) || rejecting.isFalse();

      var allUnfolded = all.unfold();

      if (allUnfolded.isFalse()) {
        return complete
            ? Edge.of(BreakpointStateRejecting.of(factory.of(false)))
            : null;
      }

      if (allUnfolded.isTrue()) {
        return Edge.of(BreakpointStateRejecting.of(factory.of(true)), 0);
      }

      if (suspensionCheck.isBlockedBySafety(allUnfolded)) {
        return Edge.of(BreakpointStateRejecting.of(allUnfolded), 0);
      }

      // `true` satisfies `SyntacticFragments.isSafety(x)` and thus `x` cannot be true.
      assert !allUnfolded.isTrue();

      if (suspensionCheck.isBlockedByTransient(allUnfolded)
          || suspensionCheck.isBlockedByCoSafety(allUnfolded)) {

        return Edge.of(BreakpointStateRejecting.of(allUnfolded));
      }

      var rejectingUnfolded = rejecting.unfold();

      // We have been suspended or switched the SCC, reset the rejecting-field.
      if (rejectingUnfolded.isFalse()
          || BlockingElements.surelyContainedInDifferentSccs(previousAll, allUnfolded)) {
        return Edge.of(BreakpointStateRejecting.of(allUnfolded, rejecting(all)));
      }

      // The rejecting runs are transient, construct new set of rejecting runs.
      if (rejectingUnfolded.isTrue() || SyntacticFragments.isFinite(rejectingUnfolded)) {
        var nextRejectingUnfolded = rejectingUnfolded.and(rejecting(all));

        // nextRejectingUnfolded is already unfolded.
        assert nextRejectingUnfolded.unfold().equals(nextRejectingUnfolded);

        if (nextRejectingUnfolded.isFalse()) {
          return complete
              ? Edge.of(BreakpointStateRejecting.of(factory.of(false)))
              : null;
        }

        return Edge.of(BreakpointStateRejecting.of(allUnfolded, nextRejectingUnfolded), 0);
      }

      assert !allUnfolded.isFalse() && !rejectingUnfolded.isFalse();
      assert !allUnfolded.isTrue() && !rejectingUnfolded.isTrue();
      return Edge.of(BreakpointStateRejecting.of(allUnfolded, rejectingUnfolded));
    }

    // Extract from all runs the runs that are in the rejecting part of the AWW[2,A].
    private static EquivalenceClass rejecting(EquivalenceClass all) {
      var rejecting = all.substitute(
          x -> isCoSafety(x) ? x : BooleanConstant.TRUE);

      // The run is now in the rejecting part of the AWW[2,A].
      assert isCoSafety(rejecting);

      var xRemovedRejecting = rejecting;

      // Remove all transient states (X that are not within the scope of an F, U, or M) and thus
      // could also be marked accepting.
      do {
        rejecting = xRemovedRejecting;

        var protectedXOperators = new HashSet<XOperator>();

        for (Formula temporalOperator : rejecting.support(false)) {
          if (!(temporalOperator instanceof XOperator)) {
            protectedXOperators.addAll(temporalOperator.subformulas(XOperator.class));
          }
        }

        xRemovedRejecting = rejecting.substitute(x ->
            x instanceof XOperator && !protectedXOperators.contains(x) ? BooleanConstant.TRUE : x);
      } while (!rejecting.equals(xRemovedRejecting));

      // If the remaining rejecting runs are transient, repeat with an unfolded 'all'.
      if (SyntacticFragments.isFinite(rejecting.unfold()) && !all.equals(all.unfold())) {
        return rejecting(all.unfold());
      }

      return rejecting.unfold();
    }
  }

  /**
   * State of {@link SafetyCoSafety}: the obligations that are still active and the co-safety
   * obligations whose satisfaction the acceptance condition watches.
   */
  @AutoValue
  public abstract static class BreakpointStateRejecting {

    /**
     * Returns the obligations of the formula that are still active.
     *
     * @return the obligations that are still active
     */
    public abstract EquivalenceClass all();

    /**
     * Returns the obligations whose satisfaction the acceptance condition watches.
     *
     * <p>The class holds the co-safety subformulas extracted from the active obligations, and the
     * constant {@code false} means that this component was {@linkplain #suspend() dropped}, so the
     * state watches no obligations.
     *
     * @return the watched obligations, or {@code false} if this state is suspended
     */
    public abstract EquivalenceClass rejecting();

    /**
     * Creates a suspended state with the given obligations.
     *
     * @param all
     *     the obligations that are still active
     * @return a state carrying {@code all} and no violated obligations
     */
    public static BreakpointStateRejecting of(EquivalenceClass all) {
      return new AutoValue_DeterministicConstructions_BreakpointStateRejecting(
          all, all.factory().of(false));
    }

    /**
     * Creates a state with the given obligations.
     *
     * <p>A state whose active obligations are {@code false} cannot be satisfied any more and is
     * therefore suspended, which this factory expresses by dropping the watched obligations.
     *
     * @param all
     *     the obligations that are still active
     * @param rejecting
     *     the obligations whose satisfaction the acceptance condition watches
     * @return a state carrying {@code all} and {@code rejecting}
     * @throws IllegalArgumentException
     *     if {@code all} is {@code false} while {@code rejecting} is not
     */
    public static BreakpointStateRejecting of(EquivalenceClass all, EquivalenceClass rejecting) {
      if (all.isFalse()) {
        checkArgument(rejecting.isFalse());
        return of(all.factory().of(false));
      }

      assert DISABLE_EXPENSIVE_ASSERT || all.implies(rejecting);
      return new AutoValue_DeterministicConstructions_BreakpointStateRejecting(all, rejecting);
    }

    /**
     * Returns whether this state has forgotten its violated obligations.
     *
     * @return true if the violated obligations of this state are {@code false}
     */
    public final boolean isSuspended() {
      return rejecting().factory().of(false).equals(rejecting());
    }

    /**
     * Returns this state with the violated obligations forgotten.
     *
     * @return this state if it is already suspended, and otherwise a suspended state carrying the
     *     same active obligations
     */
    public final BreakpointStateRejecting suspend() {
      return rejecting().factory().of(false).equals(rejecting()) ? this : of(all());
    }

    /**
     * Returns a description naming the active and the violated obligations.
     *
     * @return a description of the two components of this state, showing a suspended one as {@code
     *     [suspended]}
     */
    @Override
    public final String toString() {
      return String.format("BreakpointStateRejecting{all=%s, rejecting=%s}",
          all(), isSuspended() ? "[suspended]" : rejecting());
    }
  }

  /**
   * Decides whether a class of the canonical limit construction is blocked by its transient, its
   * co-safety, or its safety component, which the breakpoint constructions use to suspend the
   * states they need not track any further.
   */
  public static final class SuspensionCheck {

    private final Set<TemporalOperator> blockingCoSafety;
    private final Set<TemporalOperator> blockingSafety;
    private final Map<EquivalenceClass, Boolean> transientBlocked = new HashMap<>();
    private final Map<EquivalenceClass, Boolean> safetyBlocked = new HashMap<>();
    private final Map<EquivalenceClass, Boolean> coSafetyBlocked = new HashMap<>();

    private SuspensionCheck() {
      blockingCoSafety = Set.of();
      blockingSafety = Set.of();
    }

    private SuspensionCheck(EquivalenceClass formulaClass) {
      blockingCoSafety = Set.copyOf(BlockingElements.blockingCoSafetyFormulas(formulaClass));
      blockingSafety = Set.copyOf(BlockingElements.blockingSafetyFormulas(formulaClass));
    }

    /**
     * Returns whether a class may not extend an obligation of any of the components.
     *
     * @param clazz
     *     the class to check, which is assumed to be unfolded
     * @return true if the class is blocked by the transient, the co-safety, or the safety component
     */
    public boolean isBlocked(EquivalenceClass clazz) {
      return isBlockedByTransient(clazz)
          || isBlockedByCoSafety(clazz)
          || isBlockedBySafety(clazz);
    }

    /**
     * Returns whether a class may not extend an obligation of the co-safety component.
     *
     * <p>This is the case if the class itself is a co-safety formula, if it mentions one of the
     * blocking obligations of the initial formula, or if every successor that stays in the same
     * strongly connected component carries a blocking co-safety formula in each clause of its
     * disjunctive normal form. The answer is remembered for every class this check was asked
     * about.
     *
     * @param clazz
     *     the class to check, which is assumed to be unfolded
     * @return true if the class is blocked by the co-safety component
     */
    public boolean isBlockedByCoSafety(EquivalenceClass clazz) {
      return coSafetyBlocked.computeIfAbsent(clazz,
          x -> !Collections.disjoint(x.temporalOperators(true), blockingCoSafety)
              || BlockingElements.isBlockedByCoSafety(x));
    }

    /**
     * Returns whether a class may not extend an obligation of the safety component.
     *
     * <p>This is the case if the class itself is a safety formula, if it mentions one of the
     * blocking obligations of the initial formula, or if every successor that stays in the same
     * strongly connected component carries a blocking safety formula in each clause of its
     * conjunctive normal form. The answer is remembered for every class this check was asked
     * about.
     *
     * @param clazz
     *     the class to check, which is assumed to be unfolded
     * @return true if the class is blocked by the safety component
     */
    public boolean isBlockedBySafety(EquivalenceClass clazz) {
      return safetyBlocked.computeIfAbsent(clazz,
          x -> !Collections.disjoint(x.temporalOperators(true), blockingSafety)
              || BlockingElements.isBlockedBySafety(x));
    }

    /**
     * Returns whether a class may not extend an obligation because it cannot be revisited.
     *
     * <p>This is the case if every successor of the class leaves its strongly connected component.
     * The answer is remembered for every class this check was asked about.
     *
     * @param clazz
     *     the class to check, which is assumed to be unfolded
     * @return true if the class is blocked by the transient component
     */
    public boolean isBlockedByTransient(EquivalenceClass clazz) {
      return transientBlocked.computeIfAbsent(clazz, BlockingElements::isBlockedByTransient);
    }
  }

  /**
   * Deterministic co-Büchi automaton for a co-safety-safety formula, scheduled round-robin.
   *
   * <p>Accepts the same language as {@link CoSafetySafety}, but keeps the obligations of both
   * components in a single class and lets the acceptance condition watch them one profile of
   * pending operators at a time, advancing to the next larger profile and wrapping around to the
   * smallest.
   */
  public static final class CoSafetySafetyRoundRobin
      extends Base<BreakpointStateAcceptingRoundRobin, CoBuchiAcceptance> {

    private static final PruneRejectingStates PRUNE_REJECTING_STATES = new PruneRejectingStates();

    private final SuspensionCheck suspensionCheck;
    private final boolean complete;
    private Map<EquivalenceClass, NavigableMap<Set<TemporalOperator>, EquivalenceClass>>
        profilesCache;

    private CoSafetySafetyRoundRobin(
        Factories factories,
        BreakpointStateAcceptingRoundRobin initialState,
        SuspensionCheck suspensionCheck,
        boolean complete, Map<EquivalenceClass,
        NavigableMap<Set<TemporalOperator>, EquivalenceClass>> profilesCache) {

      super(factories, initialState, CoBuchiAcceptance.INSTANCE);
      this.suspensionCheck = suspensionCheck;
      this.complete = complete;
      this.profilesCache = profilesCache;
    }

    /**
     * Creates the round-robin co-safety-safety automaton for a formula.
     *
     * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}
     * and use the separate encoding of the atomic propositions, which this construction requires.
     *
     * @param labelledFormula
     *     the co-safety-safety formula to translate
     * @return a freshly created automaton accepting the models of {@code labelledFormula}
     * @throws IllegalArgumentException
     *     if the formula is not a co-safety-safety formula
     */
    public static CoSafetySafetyRoundRobin of(LabelledFormula labelledFormula) {
      var factories = FactorySupplier.defaultSupplier().getFactories(
          labelledFormula.atomicPropositions(), AP_SEPARATE);
      return of(factories, labelledFormula.formula(), false, false);
    }

    /**
     * Creates the round-robin co-safety-safety automaton for a formula.
     *
     * <p>Unlike {@link CoSafetySafety}, this construction keeps the obligations of both components
     * in a single class and advances them in the order of the profile of pending operators, so it
     * does not normalise the formula.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the co-safety-safety formula to translate
     * @param complete
     *     whether to keep a rejecting sink for the classes implying {@code false} instead of
     *     omitting the edges into them
     * @param deactivateSuspensionCheckOnInitialFormula
     *     whether to derive the blocking obligations from {@code true} instead of from the formula,
     *     which leaves only the obligations the fragment imposes on every class
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if the factories do not use the separate encoding of the atomic propositions, or if
     *     {@code formula} is not a co-safety-safety formula
     */
    public static CoSafetySafetyRoundRobin of(
        Factories factories, Formula formula,
        boolean complete, boolean deactivateSuspensionCheckOnInitialFormula) {

      checkArgument(factories.eqFactory.defaultEncoding() == AP_SEPARATE);
      checkArgument(SyntacticFragments.isCoSafetySafety(formula));

      var formulaClass = factories.eqFactory.of(formula);
      var suspensionCheck = deactivateSuspensionCheckOnInitialFormula
          ? new SuspensionCheck()
          : new SuspensionCheck(formulaClass);
      BreakpointStateAcceptingRoundRobin initialState;

      Map<EquivalenceClass, NavigableMap<Set<TemporalOperator>, EquivalenceClass>>
          profilesCache = new IdentityHashMap<>();

      var allEdge = allOnly(formulaClass, suspensionCheck);

      if (allEdge == null) {
        initialState = nextAccepting(formulaClass, Set.of(), profilesCache);
      } else {
        initialState = BreakpointStateAcceptingRoundRobin.of(allEdge.successor());
      }

      return new CoSafetySafetyRoundRobin(
          factories, initialState, suspensionCheck, complete, profilesCache);
    }

    /**
     * Releases the caches this construction needed while it explored its states.
     *
     * <p>The partitions of the accepting runs and the caches of the equivalence-class factory are
     * dropped, so a query for the successors of a state that was not explored would fail: the
     * partition such a computation consults is gone. The transition trees of the explored states
     * remain memoized and keep answering queries.
     */
    @Override
    protected void explorationCompleted() {
      // Release cache for GC.
      this.profilesCache.clear();
      this.profilesCache = null;
      this.factory.clearCaches();
    }

    @Override
    public MtBdd<Edge<BreakpointStateAcceptingRoundRobin>> edgeTreeImpl(
        BreakpointStateAcceptingRoundRobin state) {

      return cartesianProduct(
          state.all().temporalStepTree(),
          state.accepting().temporalStepTree(),
          (all, accepting) -> edge(state.all(), all, accepting, state.profile()));
    }

    @Nullable
    private Edge<BreakpointStateAcceptingRoundRobin> edge(
        EquivalenceClass previousAll,
        EquivalenceClass all,
        EquivalenceClass accepting,
        Set<TemporalOperator> profile) {

      // all over-approximates accepting or is suspended (true).
      assert DISABLE_EXPENSIVE_ASSERT
          || accepting.isTrue() || accepting.implies(all.encode(AP_COMBINED));

      var allUnfoldedEdge = allOnly(all, suspensionCheck);

      if (allUnfoldedEdge != null) {
        if (!complete && allUnfoldedEdge.successor().isFalse()) {
          return null;
        }

        return allUnfoldedEdge.mapSuccessor(BreakpointStateAcceptingRoundRobin::of);
      }

      var nextAccepting = nextAccepting(all, profile, profilesCache);

      // This state has been suspended or we switched SCC.
      if (profile.isEmpty()
          || nextAccepting.profile().isEmpty()
          || BlockingElements.surelyContainedInDifferentSccs(previousAll, all.unfold())) {

        return Edge.of(nextAccepting, 0);
      }

      // Unfold accepting runs and filter runs that stay in the profile and unfold again.
      var acceptingUnfolded = unfoldAndFilterAndUnfold(accepting, profile);

      // No accepting runs are present, restart.
      if (acceptingUnfolded.isFalse()) {
        return Edge.of(nextAccepting, 0);
      }

      return Edge.of(
          BreakpointStateAcceptingRoundRobin.of(all.unfold(), acceptingUnfolded, profile));
    }

    @Nullable
    private static Edge<EquivalenceClass> allOnly(
        EquivalenceClass all, SuspensionCheck suspensionCheck) {

      var allUnfolded = all.unfold();
      var allUnfoldedWithCombinedAp = allUnfolded.encode(AP_COMBINED).unfold();
      var combinedApFactory = allUnfoldedWithCombinedAp.factory();

      // Terminal states.
      if (allUnfoldedWithCombinedAp.isTrue()) {
        return Edge.of(combinedApFactory.of(true));
      }

      if (allUnfoldedWithCombinedAp.isFalse()) {
        return Edge.of(combinedApFactory.of(false), 0);
      }

      // Transient states.
      if (suspensionCheck.isBlockedByTransient(allUnfolded)) {
        if (isSafety(allUnfoldedWithCombinedAp) || isCoSafety(allUnfoldedWithCombinedAp)) {
          return Edge.of(allUnfoldedWithCombinedAp, 0);
        }

        return Edge.of(allUnfolded, 0);
      }

      // Co-safety states.
      if (suspensionCheck.isBlockedByCoSafety(allUnfolded)) {
        if (isCoSafety(allUnfoldedWithCombinedAp)) {
          return Edge.of(allUnfoldedWithCombinedAp, 0);
        }

        return Edge.of(allUnfolded, 0);
      }

      // Safety states.
      if (suspensionCheck.isBlockedBySafety(allUnfolded)) {
        if (isSafety(allUnfoldedWithCombinedAp)) {
          return Edge.of(allUnfoldedWithCombinedAp);
        }

        return Edge.of(allUnfolded);
      }

      return null;
    }

    private static EquivalenceClass unfoldAndFilterAndUnfold(
        EquivalenceClass accepting, Set<TemporalOperator> profile) {

      return accepting.factory().of(Disjunction.of(
              accepting.unfold()
                  .disjunctiveNormalForm()
                  .stream()
                  .filter(clause -> clause.containsAll(profile))
                  .map(Conjunction::of)))
          .unfold();
    }

    private static BreakpointStateAcceptingRoundRobin nextAccepting(
        EquivalenceClass all,
        Set<TemporalOperator> currentProfile,
        Map<EquivalenceClass, NavigableMap<Set<TemporalOperator>, EquivalenceClass>>
            acceptingRunsCache) {

      var acceptingRuns = acceptingRunsCache.computeIfAbsent(
          extractRunsInAcceptingStates(all), CoSafetySafetyRoundRobin::partitionAcceptingRuns);

      var tailEntry = acceptingRuns.higherEntry(currentProfile);

      if (tailEntry != null) {
        return BreakpointStateAcceptingRoundRobin.of(
            all.unfold(), tailEntry.getValue(), tailEntry.getKey());
      }

      var headEntry = acceptingRuns.headMap(currentProfile, true).firstEntry();

      if (headEntry != null) {
        return BreakpointStateAcceptingRoundRobin.of(
            all.unfold(), headEntry.getValue(), headEntry.getKey());
      }

      // There is no place to go and thus we suspend.
      return BreakpointStateAcceptingRoundRobin.of(all.unfold());
    }

    // Extract from all runs the runs that are in the accepting part of the AWW[2,R].
    private static EquivalenceClass extractRunsInAcceptingStates(EquivalenceClass all) {

      var accepting = all.substitute(PRUNE_REJECTING_STATES);
      assert isSafety(accepting);

      // Remove all X that are not in the scope of a G,W, or R.
      var xRemovedAccepting = accepting;

      do {
        accepting = xRemovedAccepting;

        var protectedXOperators = new HashSet<XOperator>();

        for (Formula formula : accepting.support(false)) {
          if (!(formula instanceof XOperator)) {
            assert formula instanceof Literal
                || formula instanceof GOperator
                || formula instanceof WOperator
                || formula instanceof ROperator;

            protectedXOperators.addAll(formula.subformulas(XOperator.class));
          }
        }

        xRemovedAccepting = accepting.substitute(x -> {
          if (x instanceof XOperator && !protectedXOperators.contains(x)) {
            return BooleanConstant.FALSE;
          }

          return x;
        });

      } while (!accepting.equals(xRemovedAccepting));

      return xRemovedAccepting.unfold();
    }

    private static NavigableMap<Set<TemporalOperator>, EquivalenceClass>
    partitionAcceptingRuns(EquivalenceClass accepting) {

      var partition
          = new TreeMap<Set<TemporalOperator>, EquivalenceClass>(Formulas::compare);

      // Check that encodings are correct.
      // Without separate encoding the DNF computation is buggy.
      var factory = accepting.factory();
      checkState(factory.defaultEncoding() == AP_SEPARATE);
      var combinedFactory = factory.withDefaultEncoding(AP_COMBINED);
      checkState(combinedFactory.defaultEncoding() == AP_COMBINED);

      outer:
      for (Set<Formula> clause : accepting.disjunctiveNormalForm()) {

        List<TemporalOperator> newProfile = new ArrayList<>();

        for (Formula maximalElement : maximalElements(clause, (x, y) -> y.anyMatch(x::equals))) {
          // This is a transient accepting run, because it contains an unguarded element.
          if (maximalElement instanceof Literal || maximalElement instanceof XOperator) {
            continue outer;
          }

          assert maximalElement instanceof GOperator
              || maximalElement instanceof ROperator
              || maximalElement instanceof WOperator
              : "DNF contained an unexpected element: " + maximalElement;

          newProfile.add((TemporalOperator) maximalElement);
        }

        // This is a transient accepting run, because the profile is empty.
        if (newProfile.isEmpty()) {
          continue;
        }

        partition.compute(
            Set.copyOf(newProfile),
            (key, oldValue) -> {
              var newValue = combinedFactory.of(Conjunction.of(clause));
              return oldValue == null ? newValue : oldValue.or(newValue);
            });
      }

      var entryIterator = partition.entrySet().iterator();

      while (entryIterator.hasNext()) {
        var entry = entryIterator.next();
        entry.setValue(unfoldAndFilterAndUnfold(entry.getValue(), entry.getKey()));

        if (entry.getValue().isFalse()) {
          entryIterator.remove();
        }
      }

      return partition;
    }

    private static class PruneRejectingStates extends Converter {

      private PruneRejectingStates() {
        super(SyntacticFragment.NNF);
      }

      @Override
      public Formula visit(FOperator fOperator) {
        if (isCoSafety(fOperator)) {
          return BooleanConstant.FALSE;
        }

        return fOperator.operand().accept(this);
      }

      @Override
      public Formula visit(GOperator gOperator) {
        assert isSafety(gOperator);
        return gOperator;
      }

      @Override
      public Formula visit(MOperator mOperator) {
        return Conjunction.of(
            mOperator.leftOperand().accept(this),
            mOperator.rightOperand().accept(this));
      }

      @Override
      public Formula visit(ROperator rOperator) {
        assert isSafety(rOperator);
        return rOperator;
      }

      @Override
      public Formula visit(UOperator uOperator) {
        return uOperator.rightOperand().accept(this);
      }

      @Override
      public Formula visit(WOperator wOperator) {
        assert isSafety(wOperator);
        return wOperator;
      }

      @Override
      public Formula visit(XOperator xOperator) {
        if (isSafety(xOperator)) {
          return xOperator;
        }

        return BooleanConstant.FALSE;
      }
    }
  }

  /**
   * State of {@link CoSafetySafetyRoundRobin}: active obligations, fulfilled obligations, and the
   * profile of the temporal operators that still have to be unfolded.
   */
  @AutoValue
  public abstract static class BreakpointStateAcceptingRoundRobin {

    /**
     * Returns the obligations of the formula that are still active.
     *
     * <p>The class is unfolded and, unless the state is suspended, uses the separate encoding of
     * the atomic propositions and is neither a safety nor a co-safety formula.
     *
     * @return the obligations that are still active
     */
    public abstract EquivalenceClass all();

    /**
     * Returns the obligations whose fate the acceptance condition watches.
     *
     * <p>The class is a safety formula over the combined encoding of the atomic propositions, and
     * {@code true} means that this component was {@linkplain #suspend() dropped}, so the state
     * watches no obligations.
     *
     * @return the watched obligations, or {@code true} if this state is suspended
     */
    public abstract EquivalenceClass accepting();

    /**
     * Returns the greatest-fixpoint operators whose runs this state follows.
     *
     * <p>The profile is empty exactly while the state is suspended.
     *
     * @return the operators whose runs are being followed, in the order the state advances them
     */
    public abstract Set<TemporalOperator> profile();

    /**
     * Creates a suspended state with the given obligations.
     *
     * <p>The fulfilled obligations and the profile of followed operators are both emptied, which is
     * how this construction suspends a state whose remaining obligation needs no tracking.
     *
     * @param all
     *     the unfolded obligations that are still active
     * @return a state carrying {@code all} and nothing else
     * @throws IllegalArgumentException
     *     if {@code all} is not unfolded, or if it is encoded jointly and is a safety or a
     *     co-safety formula
     */
    public static BreakpointStateAcceptingRoundRobin of(
        EquivalenceClass all) {

      checkArgument(all == all.unfold());
      checkArgument(all.encoding() == AP_COMBINED
          || (!isSafety(all.encode(AP_COMBINED)) && !isCoSafety(all.encode(AP_COMBINED))));

      var accepting = all.factory().withDefaultEncoding(AP_COMBINED).of(true);
      return new AutoValue_DeterministicConstructions_BreakpointStateAcceptingRoundRobin(
          all, accepting, Set.of());
    }

    /**
     * Creates a state with the given obligations and the given profile of followed operators.
     *
     * @param all
     *     the unfolded obligations that are still active, encoded separately
     * @param accepting
     *     the unfolded safety formula describing the fulfilled obligations, encoded jointly
     * @param profile
     *     the operators whose runs are being followed, all of which must occur in {@code accepting}
     * @return a state carrying the three given components
     * @throws IllegalArgumentException
     *     if one of the classes is not unfolded, if either uses the wrong encoding, if {@code all}
     *     is a safety or a co-safety formula, if {@code accepting} is not a safety formula, if
     *     {@code profile} is empty, or if {@code accepting} does not contain every operator of
     *     {@code profile}
     */
    public static BreakpointStateAcceptingRoundRobin of(
        EquivalenceClass all, EquivalenceClass accepting, Set<TemporalOperator> profile) {

      checkArgument(all == all.unfold());
      checkArgument(accepting == accepting.unfold());

      checkArgument(all.encoding() == AP_SEPARATE);
      checkArgument(!isCoSafety(all.encode(AP_COMBINED)));
      checkArgument(!isSafety(all.encode(AP_COMBINED)));

      checkArgument(accepting.encoding() == AP_COMBINED);
      checkArgument(isSafety(accepting));
      checkArgument(!accepting.isTrue() || !accepting.isFalse(), "Use of(EquivalenceClass all)");
      checkArgument(!profile.isEmpty(), "Use of(EquivalenceClass all)");
      checkArgument(accepting.support(false).containsAll(profile));

      assert DISABLE_EXPENSIVE_ASSERT || accepting.implies(all.encode(AP_COMBINED));
      return new AutoValue_DeterministicConstructions_BreakpointStateAcceptingRoundRobin(
          all, accepting, Set.copyOf(profile));
    }

    /**
     * Returns this state with the fulfilled obligations and the pending profile forgotten.
     *
     * @return this state if it is already suspended, and otherwise a suspended state carrying the
     *     same active obligations
     */
    public final BreakpointStateAcceptingRoundRobin suspend() {
      return accepting().isTrue() ? this : of(all());
    }

    /**
     * Returns a description naming the active obligations, the fulfilled ones, and the profile.
     *
     * @return a description of the two components of this state, showing a suspended one as {@code
     *     [suspended]}
     */
    @Override
    public final String toString() {
      return String.format("BSARR{all=%s, accepting=%s, profile=%s}",
          all().disjunctiveNormalForm(),
          accepting().isTrue() ? "[suspended]" : accepting().disjunctiveNormalForm(),
          profile().isEmpty() ? "[suspended]" : profile());
    }
  }

  /**
   * Deterministic Büchi automaton for a safety-co-safety formula, scheduled round-robin.
   *
   * <p>Dual to {@link CoSafetySafetyRoundRobin}.
   */
  public static final class SafetyCoSafetyRoundRobin
      extends Base<BreakpointStateRejectingRoundRobin, BuchiAcceptance> {

    private static final PruneAcceptingStates PRUNE_ACCEPTING_STATES = new PruneAcceptingStates();

    private final SuspensionCheck suspensionCheck;
    private final boolean complete;
    private Map<EquivalenceClass, NavigableMap<Set<TemporalOperator>, EquivalenceClass>>
        profilesCache;

    private SafetyCoSafetyRoundRobin(
        Factories factories,
        BreakpointStateRejectingRoundRobin initialState,
        SuspensionCheck suspensionCheck,
        boolean complete, Map<EquivalenceClass,
        NavigableMap<Set<TemporalOperator>, EquivalenceClass>> profilesCache) {

      super(factories, initialState, BuchiAcceptance.INSTANCE);
      this.suspensionCheck = suspensionCheck;
      this.complete = complete;
      this.profilesCache = profilesCache;
    }

    /**
     * Creates the round-robin safety-co-safety automaton for a formula.
     *
     * <p>The factories of the automaton are taken from {@link FactorySupplier#defaultSupplier()}
     * and use the separate encoding of the atomic propositions, which this construction requires.
     *
     * @param labelledFormula
     *     the safety-co-safety formula to translate
     * @return a freshly created automaton accepting the models of {@code labelledFormula}
     * @throws IllegalArgumentException
     *     if the formula is not a safety-co-safety formula
     */
    public static SafetyCoSafetyRoundRobin of(LabelledFormula labelledFormula) {
      var factories = FactorySupplier.defaultSupplier().getFactories(
          labelledFormula.atomicPropositions(), AP_SEPARATE);
      return of(factories, labelledFormula.formula(), false, false);
    }

    /**
     * Creates the round-robin safety-co-safety automaton for a formula.
     *
     * <p>Unlike {@link SafetyCoSafety}, this construction keeps the obligations of both components
     * in a single class and advances them in the order of the profile of pending operators, so it
     * does not normalise the formula.
     *
     * @param factories
     *     the equivalence-class and valuation factories to build the automaton on
     * @param formula
     *     the safety-co-safety formula to translate
     * @param complete
     *     whether to keep a sink for the classes implying {@code false} instead of omitting the
     *     edges into them
     * @param deactivateSuspensionCheckOnInitialFormula
     *     whether to derive the blocking obligations from {@code true} instead of from the formula,
     *     which leaves only the obligations the fragment imposes on every class
     * @return a freshly created automaton accepting the models of {@code formula}
     * @throws IllegalArgumentException
     *     if the factories do not use the separate encoding of the atomic propositions, or if
     *     {@code formula} is not a safety-co-safety formula
     */
    public static SafetyCoSafetyRoundRobin of(
        Factories factories, Formula formula,
        boolean complete, boolean deactivateSuspensionCheckOnInitialFormula) {

      checkArgument(factories.eqFactory.defaultEncoding() == AP_SEPARATE);
      checkArgument(SyntacticFragments.isSafetyCoSafety(formula));

      var formulaClass = factories.eqFactory.of(formula);
      var suspensionCheck = deactivateSuspensionCheckOnInitialFormula
          ? new SuspensionCheck()
          : new SuspensionCheck(formulaClass);
      BreakpointStateRejectingRoundRobin initialState;

      Map<EquivalenceClass, NavigableMap<Set<TemporalOperator>, EquivalenceClass>>
          profilesCache = new IdentityHashMap<>();

      var allEdge = allOnly(formulaClass, suspensionCheck);

      if (allEdge == null) {
        initialState = nextRejecting(formulaClass, Set.of(), profilesCache);
      } else {
        initialState = BreakpointStateRejectingRoundRobin.of(allEdge.successor());
      }

      return new SafetyCoSafetyRoundRobin(
          factories, initialState, suspensionCheck, complete, profilesCache);
    }

    /**
     * Releases the caches this construction needed while it explored its states.
     *
     * <p>The partitions of the rejecting runs and the caches of the equivalence-class factory are
     * dropped, so a query for the successors of a state that was not explored would fail: the
     * partition such a computation consults is gone. The transition trees of the explored states
     * remain memoized and keep answering queries.
     */
    @Override
    protected void explorationCompleted() {
      // Release cache for GC.
      this.profilesCache.clear();
      this.profilesCache = null;
      this.factory.clearCaches();
    }

    @Override
    public MtBdd<Edge<BreakpointStateRejectingRoundRobin>> edgeTreeImpl(
        BreakpointStateRejectingRoundRobin state) {

      return cartesianProduct(
          state.all().temporalStepTree(),
          state.rejecting().temporalStepTree(),
          (all, rejecting) -> edge(state.all(), all, rejecting, state.profile()));
    }

    @Nullable
    private Edge<BreakpointStateRejectingRoundRobin> edge(
        EquivalenceClass previousAll,
        EquivalenceClass all,
        EquivalenceClass rejecting,
        Set<TemporalOperator> profile) {

      // all over-approximates rejecting or is suspended (true).
      assert DISABLE_EXPENSIVE_ASSERT
          || rejecting.isFalse() || all.encode(AP_COMBINED).implies(rejecting);

      var allUnfoldedEdge = allOnly(all, suspensionCheck);

      if (allUnfoldedEdge != null) {
        if (!complete && allUnfoldedEdge.successor().isFalse()) {
          return null;
        }

        return allUnfoldedEdge.mapSuccessor(BreakpointStateRejectingRoundRobin::of);
      }

      var nextRejecting = nextRejecting(all, profile, profilesCache);

      // There are rejecting runs at the moment.
      if (nextRejecting.profile().isEmpty()) {
        return Edge.of(nextRejecting, 0);
      }

      // This state has been suspended or we switched SCC.
      if (profile.isEmpty()
          || BlockingElements.surelyContainedInDifferentSccs(previousAll, all.unfold())) {

        return Edge.of(nextRejecting);
      }

      // Unfold rejecting runs and filter runs that stay in the profile and unfold again.
      var rejectingUnfolded = unfoldAndFilterAndUnfold(rejecting, profile);

      // No rejecting runs are present, restart.
      if (rejectingUnfolded.isTrue()) {
        return Edge.of(nextRejecting, 0);
      }

      return Edge.of(
          BreakpointStateRejectingRoundRobin.of(all.unfold(), rejectingUnfolded, profile));
    }

    @Nullable
    private static Edge<EquivalenceClass> allOnly(
        EquivalenceClass all, SuspensionCheck suspensionCheck) {

      var allUnfolded = all.unfold();
      var allUnfoldedWithCombinedAp = allUnfolded.encode(AP_COMBINED).unfold();
      var combinedApFactory = allUnfoldedWithCombinedAp.factory();

      // Terminal states.
      if (allUnfoldedWithCombinedAp.isTrue()) {
        return Edge.of(combinedApFactory.of(true), 0);
      }

      if (allUnfoldedWithCombinedAp.isFalse()) {
        return Edge.of(combinedApFactory.of(false));
      }

      // Transient states.
      if (suspensionCheck.isBlockedByTransient(allUnfolded)) {
        if (isSafety(allUnfoldedWithCombinedAp) || isCoSafety(allUnfoldedWithCombinedAp)) {
          return Edge.of(allUnfoldedWithCombinedAp);
        }

        return Edge.of(allUnfolded);
      }

      // Co-safety states.
      if (suspensionCheck.isBlockedByCoSafety(allUnfolded)) {
        if (isCoSafety(allUnfoldedWithCombinedAp)) {
          return Edge.of(allUnfoldedWithCombinedAp);
        }

        return Edge.of(allUnfolded);
      }

      // Safety states.
      if (suspensionCheck.isBlockedBySafety(allUnfolded)) {
        if (isSafety(allUnfoldedWithCombinedAp)) {
          return Edge.of(allUnfoldedWithCombinedAp, 0);
        }

        return Edge.of(allUnfolded, 0);
      }

      return null;
    }

    private static EquivalenceClass unfoldAndFilterAndUnfold(
        EquivalenceClass rejecting, Set<TemporalOperator> profile) {

      return rejecting.factory().of(Conjunction.of(
              rejecting.unfold()
                  .conjunctiveNormalForm()
                  .stream()
                  .filter(clause -> clause.containsAll(profile))
                  .map(Disjunction::of)))
          .unfold();
    }

    private static BreakpointStateRejectingRoundRobin nextRejecting(
        EquivalenceClass all,
        Set<TemporalOperator> currentProfile,
        Map<EquivalenceClass, NavigableMap<Set<TemporalOperator>, EquivalenceClass>>
            rejectingRunsCache) {

      var rejectingRuns = rejectingRunsCache.computeIfAbsent(
          extractRunsInRejectingStates(all), SafetyCoSafetyRoundRobin::partitionRejectingRuns);

      var tailEntry = rejectingRuns.higherEntry(currentProfile);

      if (tailEntry != null) {
        return BreakpointStateRejectingRoundRobin.of(
            all.unfold(), tailEntry.getValue(), tailEntry.getKey());
      }

      var headEntry = rejectingRuns.headMap(currentProfile, true).firstEntry();

      if (headEntry != null) {
        return BreakpointStateRejectingRoundRobin.of(
            all.unfold(), headEntry.getValue(), headEntry.getKey());
      }

      // There is no place to go and thus we suspend.
      return BreakpointStateRejectingRoundRobin.of(all.unfold());
    }

    // Extract from all runs the runs that are in the accepting part of the AWW[2,R].
    private static EquivalenceClass extractRunsInRejectingStates(EquivalenceClass all) {

      var rejecting = all.substitute(PRUNE_ACCEPTING_STATES);
      assert isCoSafety(rejecting);

      // Remove all X that are not in the scope of an F,U, or M.
      var xRemovedRejecting = rejecting;

      do {
        rejecting = xRemovedRejecting;

        var protectedXOperators = new HashSet<XOperator>();

        for (Formula formula : rejecting.support(false)) {
          if (!(formula instanceof XOperator)) {
            assert formula instanceof Literal
                || formula instanceof FOperator
                || formula instanceof UOperator
                || formula instanceof MOperator;

            protectedXOperators.addAll(formula.subformulas(XOperator.class));
          }
        }

        xRemovedRejecting = rejecting.substitute(x -> {
          if (x instanceof XOperator && !protectedXOperators.contains(x)) {
            return BooleanConstant.TRUE;
          }

          return x;
        });

      } while (!rejecting.equals(xRemovedRejecting));

      return xRemovedRejecting.unfold();
    }

    private static NavigableMap<Set<TemporalOperator>, EquivalenceClass>
    partitionRejectingRuns(EquivalenceClass rejecting) {

      var partition
          = new TreeMap<Set<TemporalOperator>, EquivalenceClass>(Formulas::compare);

      // Check that encodings are correct.
      // Without separate encoding the DNF computation is buggy.
      var factory = rejecting.factory();
      checkState(factory.defaultEncoding() == AP_SEPARATE);
      var combinedFactory = factory.withDefaultEncoding(AP_COMBINED);
      checkState(combinedFactory.defaultEncoding() == AP_COMBINED);

      outer:
      for (Set<Formula> clause : rejecting.conjunctiveNormalForm()) {

        List<TemporalOperator> newProfile = new ArrayList<>();

        for (Formula maximalElement : maximalElements(clause, (x, y) -> y.anyMatch(x::equals))) {
          // This is a transient rejecting run, because it contains an unguarded element.
          if (maximalElement instanceof Literal || maximalElement instanceof XOperator) {
            continue outer;
          }

          assert maximalElement instanceof FOperator
              || maximalElement instanceof UOperator
              || maximalElement instanceof MOperator
              : "CNF contained an unexpected element: " + maximalElement;

          newProfile.add((TemporalOperator) maximalElement);
        }

        // This is a transient rejecting run, because the profile is empty.
        if (newProfile.isEmpty()) {
          continue;
        }

        partition.compute(
            Set.copyOf(newProfile),
            (key, oldValue) -> {
              var newValue = combinedFactory.of(Disjunction.of(clause));
              return oldValue == null ? newValue : oldValue.and(newValue);
            });
      }

      var entryIterator = partition.entrySet().iterator();

      while (entryIterator.hasNext()) {
        var entry = entryIterator.next();
        entry.setValue(unfoldAndFilterAndUnfold(entry.getValue(), entry.getKey()));

        if (entry.getValue().isTrue()) {
          entryIterator.remove();
        }
      }

      return partition;
    }

    private static class PruneAcceptingStates extends Converter {

      private PruneAcceptingStates() {
        super(SyntacticFragment.NNF);
      }

      @Override
      public Formula visit(FOperator fOperator) {
        assert isCoSafety(fOperator);
        return fOperator;
      }

      @Override
      public Formula visit(GOperator gOperator) {
        if (isSafety(gOperator)) {
          return BooleanConstant.TRUE;
        }

        return gOperator.operand().accept(this);
      }

      @Override
      public Formula visit(MOperator mOperator) {
        assert isCoSafety(mOperator);
        return mOperator;
      }

      @Override
      public Formula visit(ROperator rOperator) {
        return rOperator.rightOperand().accept(this);
      }

      @Override
      public Formula visit(UOperator uOperator) {
        assert isCoSafety(uOperator);
        return uOperator;
      }

      @Override
      public Formula visit(WOperator wOperator) {
        return Disjunction.of(
            wOperator.leftOperand().accept(this),
            wOperator.rightOperand().accept(this));
      }

      @Override
      public Formula visit(XOperator xOperator) {
        if (isCoSafety(xOperator)) {
          return xOperator;
        }

        return BooleanConstant.TRUE;
      }
    }
  }

  /**
   * State of {@link SafetyCoSafetyRoundRobin}: active obligations, violated obligations, and the
   * profile of the temporal operators that still have to be unfolded.
   */
  @AutoValue
  public abstract static class BreakpointStateRejectingRoundRobin {

    /**
     * Returns the obligations of the formula that are still active.
     *
     * <p>The class is unfolded and, unless the state is suspended, uses the separate encoding of
     * the atomic propositions and is neither a safety nor a co-safety formula.
     *
     * @return the obligations that are still active
     */
    public abstract EquivalenceClass all();

    /**
     * Returns the obligations whose satisfaction the acceptance condition watches.
     *
     * <p>The class is a co-safety formula over the combined encoding of the atomic propositions,
     * and {@code false} means that this component was {@linkplain #suspend() dropped}, so the
     * state watches no obligations.
     *
     * @return the watched obligations, or {@code false} if this state is suspended
     */
    public abstract EquivalenceClass rejecting();

    /**
     * Returns the least-fixpoint operators whose runs this state follows.
     *
     * <p>The profile is empty exactly while the state is suspended.
     *
     * @return the operators whose runs are being followed, in the order the state advances them
     */
    public abstract Set<TemporalOperator> profile();

    /**
     * Creates a suspended state with the given obligations.
     *
     * <p>The violated obligations and the profile of followed operators are both emptied, which is
     * how this construction suspends a state whose remaining obligation needs no tracking.
     *
     * @param all
     *     the unfolded obligations that are still active
     * @return a state carrying {@code all} and nothing else
     * @throws IllegalArgumentException
     *     if {@code all} is not unfolded, or if it is encoded jointly and is a safety or a
     *     co-safety formula
     */
    public static BreakpointStateRejectingRoundRobin of(
        EquivalenceClass all) {

      checkArgument(all == all.unfold());
      checkArgument(all.encoding() == AP_COMBINED
          || (!isSafety(all.encode(AP_COMBINED)) && !isCoSafety(all.encode(AP_COMBINED))));

      var accepting = all.factory().withDefaultEncoding(AP_COMBINED).of(false);
      return new AutoValue_DeterministicConstructions_BreakpointStateRejectingRoundRobin(
          all, accepting, Set.of());
    }

    /**
     * Creates a state with the given obligations and the given profile of followed operators.
     *
     * @param all
     *     the unfolded obligations that are still active, encoded separately
     * @param rejecting
     *     the unfolded co-safety formula describing the violated obligations, encoded jointly
     * @param profile
     *     the operators whose runs are being followed, all of which must occur in {@code rejecting}
     * @return a state carrying the three given components
     * @throws IllegalArgumentException
     *     if one of the classes is not unfolded, if either uses the wrong encoding, if {@code all}
     *     is a safety or a co-safety formula, if {@code rejecting} is not a co-safety formula, if
     *     {@code profile} is empty, or if {@code rejecting} does not contain every operator of
     *     {@code profile}
     */
    public static BreakpointStateRejectingRoundRobin of(
        EquivalenceClass all, EquivalenceClass rejecting, Set<TemporalOperator> profile) {

      checkArgument(all == all.unfold());
      checkArgument(rejecting == rejecting.unfold());

      checkArgument(all.encoding() == AP_SEPARATE);
      checkArgument(!isCoSafety(all.encode(AP_COMBINED)));
      checkArgument(!isSafety(all.encode(AP_COMBINED)));

      checkArgument(rejecting.encoding() == AP_COMBINED);
      checkArgument(isCoSafety(rejecting));
      checkArgument(!rejecting.isTrue() || !rejecting.isFalse(), "Use of(EquivalenceClass all)");
      checkArgument(!profile.isEmpty(), "Use of(EquivalenceClass all)");
      checkArgument(rejecting.support(false).containsAll(profile));

      assert DISABLE_EXPENSIVE_ASSERT || rejecting.implies(all.encode(AP_COMBINED));
      return new AutoValue_DeterministicConstructions_BreakpointStateRejectingRoundRobin(
          all, rejecting, Set.copyOf(profile));
    }

    /**
     * Returns this state with the violated obligations and the pending profile forgotten.
     *
     * @return this state if it is already suspended, and otherwise a suspended state carrying the
     *     same active obligations
     */
    public final BreakpointStateRejectingRoundRobin suspend() {
      return rejecting().isFalse() ? this : of(all());
    }

    /**
     * Returns a description naming the active obligations, the violated ones, and the profile.
     *
     * @return a description of the two components of this state, showing a suspended one as {@code
     *     [suspended]}
     */
    @Override
    public final String toString() {
      return String.format("BSRRR{all=%s, rejecting=%s, profile=%s}",
          all().conjunctiveNormalForm(),
          rejecting().isFalse() ? "[suspended]" : rejecting().conjunctiveNormalForm(),
          profile().isEmpty() ? "[suspended]" : profile());
    }
  }


}
