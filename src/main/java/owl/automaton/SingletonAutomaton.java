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

package owl.automaton;

import com.google.common.base.Preconditions;
import java.util.BitSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.edge.Edge;
import owl.bdd.BddSetFactory;
import owl.bdd.FactorySupplier;
import owl.bdd.MtBdd;
import owl.collections.ImmutableBitSet;

/**
 * An automaton consisting of a single initial state, used as the smallest form of a safety or
 * liveness automaton.
 *
 * <p>Six factories {@code of} create the automaton, with or without an acceptance marking on the
 * outgoing transition of the state, either on top of a default {@link BddSetFactory} or of a given
 * one. Without a marking the state has no outgoing transition at all; with a marking it gains a
 * loop onto itself that is taken under every valuation and that carries the given acceptance sets.
 */
public final class SingletonAutomaton<S, A extends EmersonLeiAcceptance>
    extends AbstractMemoizingAutomaton.EdgeTreeImplementation<S, A> {

  private final MtBdd<Edge<S>> selfLoopEdges;

  private SingletonAutomaton(
      List<String> atomicPropositions,
      S singletonState,
      BddSetFactory factory,
      @Nullable ImmutableBitSet acceptanceSets,
      A acceptance) {

    super(atomicPropositions, factory, Set.of(singletonState), acceptance);
    this.selfLoopEdges = acceptanceSets == null
        ? MtBdd.of()
        : MtBdd.of(Edge.of(singletonState, acceptanceSets));
  }

  /**
   * Creates, on top of the default {@link BddSetFactory}, an automaton whose single state has no
   * outgoing transition at all.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param state
   *     the state that becomes the initial state of the automaton
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return an automaton consisting of {@code state} alone
   */
  public static <S, A extends EmersonLeiAcceptance> Automaton<S, A> of(
      List<String> atomicPropositions, S state, A acceptance) {

    return new SingletonAutomaton<>(
        atomicPropositions,
        state,
        FactorySupplier.defaultSupplier().getBddSetFactory(),
        null,
        acceptance);
  }

  /**
   * Creates, on top of a given {@link BddSetFactory}, an automaton whose single state has no
   * outgoing transition at all.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param factory
   *     the factory the sets of valuations of the automaton belong to
   * @param state
   *     the state that becomes the initial state of the automaton
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return an automaton consisting of {@code state} alone
   */
  public static <S, A extends EmersonLeiAcceptance> Automaton<S, A> of(
      List<String> atomicPropositions, BddSetFactory factory, S state, A acceptance) {

    return new SingletonAutomaton<>(
        atomicPropositions,
        state,
        factory,
        null,
        acceptance);
  }

  /**
   * Creates, on top of the default {@link BddSetFactory}, an automaton whose single state loops
   * back to itself under every valuation.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param state
   *     the state that becomes the initial state of the automaton
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param acceptanceSet
   *     the acceptance sets marking the self-loop, which may be none
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return an automaton consisting of {@code state} and its self-loop
   */
  public static <S, A extends EmersonLeiAcceptance> Automaton<S, A> of(
      List<String> atomicPropositions,
      S state,
      A acceptance,
      Set<Integer> acceptanceSet) {

    return new SingletonAutomaton<>(
        atomicPropositions,
        state,
        FactorySupplier.defaultSupplier().getBddSetFactory(),
        ImmutableBitSet.copyOf(acceptanceSet),
        acceptance);
  }

  /**
   * Creates, on top of a given {@link BddSetFactory}, an automaton whose single state loops back to
   * itself under every valuation.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param factory
   *     the factory the sets of valuations of the automaton belong to
   * @param state
   *     the state that becomes the initial state of the automaton
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param acceptanceSet
   *     the acceptance sets marking the self-loop, which may be none
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return an automaton consisting of {@code state} and its self-loop
   */
  public static <S, A extends EmersonLeiAcceptance> Automaton<S, A> of(
      List<String> atomicPropositions,
      BddSetFactory factory,
      S state,
      A acceptance,
      Set<Integer> acceptanceSet) {

    return new SingletonAutomaton<>(
        atomicPropositions,
        state,
        factory,
        ImmutableBitSet.copyOf(acceptanceSet),
        acceptance);
  }

  /**
   * Creates, on top of the default {@link BddSetFactory}, an automaton whose single state loops
   * back to itself under every valuation.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param state
   *     the state that becomes the initial state of the automaton
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param acceptanceSet
   *     the acceptance sets marking the self-loop, which may be none
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return an automaton consisting of {@code state} and its self-loop
   */
  public static <S, A extends EmersonLeiAcceptance> Automaton<S, A> of(
      List<String> atomicPropositions,
      S state,
      A acceptance,
      BitSet acceptanceSet) {

    return new SingletonAutomaton<>(
        atomicPropositions,
        state,
        FactorySupplier.defaultSupplier().getBddSetFactory(),
        ImmutableBitSet.copyOf(acceptanceSet),
        acceptance);
  }

  /**
   * Creates, on top of a given {@link BddSetFactory}, an automaton whose single state loops back to
   * itself under every valuation.
   *
   * @param atomicPropositions
   *     the atomic propositions the valuations of the transitions are over
   * @param factory
   *     the factory the sets of valuations of the automaton belong to
   * @param state
   *     the state that becomes the initial state of the automaton
   * @param acceptance
   *     the acceptance condition of the automaton
   * @param acceptanceSet
   *     the acceptance sets marking the self-loop, which may be none
   * @param <S>
   *     the type of the states
   * @param <A>
   *     the type of the acceptance condition
   * @return an automaton consisting of {@code state} and its self-loop
   */
  public static <S, A extends EmersonLeiAcceptance> Automaton<S, A> of(
      List<String> atomicPropositions,
      BddSetFactory factory,
      S state,
      A acceptance,
      BitSet acceptanceSet) {

    return new SingletonAutomaton<>(
        atomicPropositions,
        state,
        factory,
        ImmutableBitSet.copyOf(acceptanceSet),
        acceptance);
  }

  /**
   * @throws IllegalArgumentException
   *     if the state is not one of the initial states of the automaton
   */
  @Override
  protected MtBdd<Edge<S>> edgeTreeImpl(S state) {
    Preconditions.checkArgument(initialStates.contains(state),
        "This state is not in the automaton");
    return selfLoopEdges;
  }
}
