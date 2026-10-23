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

package owl.translations.ltl2ldba;

import com.google.common.collect.Lists;
import com.google.common.collect.MultimapBuilder;
import com.google.common.collect.SetMultimap;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.Automaton;
import owl.automaton.HashMapAutomaton;
import owl.automaton.MutableAutomaton;
import owl.automaton.acceptance.AllAcceptance;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.acceptance.optimization.AcceptanceOptimizations;
import owl.automaton.algorithm.SccDecomposition;
import owl.automaton.edge.Edge;
import owl.bdd.BddSetFactory;
import owl.bdd.MtBdd;
import owl.collections.Either;
import owl.ltl.EquivalenceClass;
import owl.ltl.LtlLanguageExpressible;
import owl.ltl.SyntacticFragments;

/**
 * Translation-specific internal representation of a limit-deterministic automaton: an initial
 * component, the accepting component its states jump into, and the annotation a construction needs
 * in order to continue from either of them.
 *
 * <p>Due to visibility constraints, implementation-private members are public. They are meant for
 * the constructions of {@code owl.translations} that build on this class; the only member intended
 * for other code is {@link #copyAsMutable()}.
 */
public final class AnnotatedLDBA<S, T extends LtlLanguageExpressible,
  B extends GeneralizedBuchiAcceptance, X, Y> {

  private final MutableAutomaton<S, AllAcceptance> initialComponent;
  private final SetMultimap<S, T> epsilonJumps;
  private final MutableAutomaton<T, B> acceptingComponent;

  private final X annotation;
  private final Y stateAnnotation;

  private final Function<S, EquivalenceClass> languageFunction;

  private AnnotatedLDBA(MutableAutomaton<S, AllAcceptance> initialComponent,
    MutableAutomaton<T, B> acceptingComponent,
    SetMultimap<S, T> epsilonJumps,
    Function<S, EquivalenceClass> languageFunction,
    X annotation,
    Y stateAnnotation) {
    this.initialComponent = initialComponent;
    this.epsilonJumps = epsilonJumps;
    this.acceptingComponent = acceptingComponent;

    this.languageFunction = languageFunction;

    this.annotation = annotation;
    this.stateAnnotation = stateAnnotation;

    assert this.acceptingComponent.is(Automaton.Property.SEMI_DETERMINISTIC);
  }

  static <S, T extends LtlLanguageExpressible, Acc extends GeneralizedBuchiAcceptance, X, Y>
  AnnotatedLDBA<S, T, Acc, X, Y> build(
    MutableAutomaton<S, AllAcceptance> initialComponent,
    AcceptingComponentBuilder<T, Acc> acceptingComponentBuilder,
    Function<? super S, ? extends Set<T>> jumps,
    Function<S, EquivalenceClass> languageFunction,
    X annotation,
    Y stateAnnotation) {

    SetMultimap<S, T> epsilonJumps = MultimapBuilder.hashKeys().hashSetValues().build();

    for (Set<S> scc : SccDecomposition.of(initialComponent).sccsWithoutTransient()) {
      for (S state : scc) {
        var targets = jumps.apply(state);
        acceptingComponentBuilder.addInitialStates(targets);
        epsilonJumps.putAll(state, targets);
      }
    }

    MutableAutomaton<T, Acc> acceptingComponent = acceptingComponentBuilder.build();

    // Preprocess:
    // Remove dead states in the accepting component. Note that the .values() collection is backed
    // by the internal map of the epsilonJumps, hence removal is forwarded.
    AcceptanceOptimizations.removeDeadStates(acceptingComponent);
    epsilonJumps.values().retainAll(acceptingComponent.states());

    for (Set<S> scc : Lists.reverse(SccDecomposition.of(initialComponent).sccs())) {
      if (scc.stream().noneMatch(x -> epsilonJumps.keySet().contains(x)
        || SyntacticFragments.isSafety(languageFunction.apply(x)))
        && scc.stream().allMatch(s -> scc.containsAll(initialComponent.successors(s)))) {
        // The is a BSCC without protected states. Safe to remove.
        initialComponent.removeStateIf(scc::contains);
        initialComponent.trim();
      }
    }

    return new AnnotatedLDBA<>(initialComponent, acceptingComponent, epsilonJumps,
      languageFunction, annotation, stateAnnotation);
  }

  /**
   * Returns the acceptance condition of the accepting component.
   *
   * @return the acceptance condition of {@link #acceptingComponent()}
   */
  public B acceptance() {
    return acceptingComponent.acceptance();
  }

  /**
   * Returns the accepting component, i.e., the automaton checking the guessed fixpoint operators.
   *
   * <p>A run of the translated automaton enters it through an epsilon-jump from {@link
   * #initialComponent()}.
   *
   * @return the accepting component
   */
  public Automaton<T, B> acceptingComponent() {
    return acceptingComponent;
  }

  /**
   * Returns the annotation the construction attached to this automaton.
   *
   * <p>The construction that built the automaton decides what the annotation holds; the
   * deterministic constructions keep the guessed sets of fixpoint operators in it.
   *
   * @return the annotation of this automaton
   */
  public X annotation() {
    return annotation;
  }

  /**
   * Materializes the two components and their epsilon-jumps into a single mutable automaton and
   * removes its dead states.
   *
   * @return a mutable limit-deterministic automaton whose states are either initial-component or
   *     accepting-component states
   */
  public MutableAutomaton<Either<S, T>, B> copyAsMutable() {
    var mutableAutomaton = HashMapAutomaton.copyOf(new AutomatonView());
    AcceptanceOptimizations.removeDeadStates(mutableAutomaton);
    return mutableAutomaton;
  }

  /**
   * Returns the factory the accepting component was built with.
   *
   * @return the factory of {@link #acceptingComponent()}
   */
  public BddSetFactory factory() {
    return acceptingComponent.factory();
  }

  /**
   * Returns the initial component, i.e., the automaton tracking the left derivative of the
   * translated formula.
   *
   * <p>Its acceptance is vacuous, so a run only becomes accepting once it jumps into {@link
   * #acceptingComponent()}.
   *
   * @return the initial component
   */
  public Automaton<S, AllAcceptance> initialComponent() {
    return initialComponent;
  }

  /**
   * Returns the per-state annotation the construction attached to this automaton.
   *
   * <p>The construction that built the automaton decides what it holds; in the limit-deterministic
   * constructions it yields the accepting-component states that an initial-component state jumps
   * into.
   *
   * @return the state annotation of this automaton
   */
  public Y stateAnnotation() {
    return stateAnnotation;
  }

  private class AutomatonView extends
    AbstractMemoizingAutomaton.PartitionedEdgeTreeImplementation<S, T, B> {

    private AutomatonView() {
      super(
        acceptingComponent.atomicPropositions(),
        acceptingComponent.factory(),
        initialComponent.initialStates(),
        Set.of(),
        acceptingComponent.acceptance());
    }

    @Override
    protected MtBdd<Edge<S>> edgeTreeImplA(S state) {
      return initialComponent.edgeTree(state);
    }

    @Override
    protected MtBdd<Edge<T>> edgeTreeImplB(T state) {
      return acceptingComponent.edgeTree(state);
    }

    @Override
    protected Set<T> moveAtoB(S state) {
      return Collections.unmodifiableSet(epsilonJumps.get(state));
    }

    @Override
    protected Set<Edge<Either<S, T>>> deduplicate(Set<Edge<Either<S, T>>> edges) {
      Edge<Either<S, T>> initialComponentEdge = null;
      Set<Edge<Either<S, T>>> acceptingComponentEdges = new HashSet<>();

      for (var edge : edges) {
        if (edge.successor().type() == Either.Type.LEFT) {
          assert initialComponentEdge == null;
          initialComponentEdge = edge;
        } else {
          acceptingComponentEdges.add(edge);
        }
      }

      if (initialComponentEdge == null) {
        return edges;
      }

      var initialComponentLanguage = languageFunction
        .apply(initialComponentEdge.successor().left());

      if (SyntacticFragments.isSafety(initialComponentLanguage)) {
        acceptingComponentEdges.removeIf(x ->
          initialComponentLanguage.equals(x.successor().right().language()));
      }

      if (acceptingComponentEdges.size() == edges.size() - 1) {
        return edges;
      }

      acceptingComponentEdges.add(initialComponentEdge);
      return acceptingComponentEdges;
    }
  }

  interface AcceptingComponentBuilder<S, B extends GeneralizedBuchiAcceptance> {
    void addInitialStates(Collection<? extends S> initialStates);

    MutableAutomaton<S, B> build();
  }
}