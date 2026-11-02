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

package owl.automaton.acceptance.degeneralization;

import com.google.auto.value.AutoValue;
import com.google.common.base.Preconditions;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.AnnotatedState;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.acceptance.GeneralizedBuchiAcceptance;
import owl.automaton.edge.Edge;
import owl.bdd.MtBdd;
import owl.collections.Collections3;

/**
 * Provides a conversion from generalized Büchi automata into Büchi automata. The conversion
 * preserves determinism.
 */
public final class BuchiDegeneralization {

  private BuchiDegeneralization() {}

  /**
   * Degeneralizes the given generalized Büchi automaton.
   *
   * <p>The returned automaton is generated on the fly and assumes that the given automaton is not
   * modified after this call. A state of the result annotates a state of the given automaton with
   * the index of the acceptance set the conversion currently awaits, and an edge is accepting
   * exactly when it completes a round through all acceptance sets.
   *
   * @param automaton
   *     the automaton to degeneralize
   * @param <S>
   *     the state type
   * @return an on-the-fly generated Büchi automaton
   */
  public static <S> Automaton<IndexedState<S>, BuchiAcceptance> degeneralize(
    Automaton<S, ? extends GeneralizedBuchiAcceptance> automaton) {

    // Compute the set of initial states.
    var initialStates = Collections3.transformSet(automaton.initialStates(), IndexedState::of);

    return new AbstractMemoizingAutomaton.EdgeTreeImplementation<>(
      automaton.atomicPropositions(),
      automaton.factory(),
      initialStates,
      BuchiAcceptance.INSTANCE) {

      private final Automaton<S, ? extends GeneralizedBuchiAcceptance> backingAutomaton = automaton;
      private final int sets = backingAutomaton.acceptance().acceptanceSets();

      // All possible edges are encoded in a binary decision diagram with multiple terminals.
      @Override
      public MtBdd<Edge<IndexedState<S>>> edgeTreeImpl(IndexedState<S> state) {
        return backingAutomaton.edgeTree(state.state())
          .map(edges -> Collections3.transformSet(edges,
            edge -> transformEdge(edge, state.index())));
      }

      private Edge<IndexedState<S>> transformEdge(Edge<? extends S> edge, int currentIndex) {
        int nextIndex = currentIndex;

        while (nextIndex < sets && edge.colours().contains(nextIndex)) {
          nextIndex++;
        }

        boolean accepting = nextIndex == sets;

        while (nextIndex < currentIndex && edge.colours().contains(nextIndex)) {
          nextIndex++;
        }

        if (accepting) {
          return Edge.of(IndexedState.of(edge.successor()), 0);
        }

        return Edge.of(IndexedState.of(edge.successor(), nextIndex));
      }
    };
  }

  // We use @AutoValue to automatically generate implementations. This is going to be replaced by
  // records once they are available in Java.
  /**
   * A state of the degeneralized automaton, consisting of a state of the original automaton and the
   * index of the acceptance set whose {@code Inf} constraint the degeneralization currently awaits
   * in the round-robin order.
   *
   * <p>Instances are immutable value types.
   */
  @AutoValue
  public abstract static class IndexedState<S> implements AnnotatedState<S> {
    @Override
    public abstract S state();

    /**
     * Returns the index of the acceptance set whose visit the degeneralization awaits next in the
     * round-robin order.
     *
     * @return the awaited acceptance set index
     */
    public abstract int index();

    /**
     * Creates the annotated state awaiting the first acceptance set.
     *
     * @param state
     *     the state of the backing automaton
     * @return an annotated state with index zero
     */
    public static <S> IndexedState<S> of(S state) {
      return of(state, 0);
    }

    /**
     * Creates the annotated state awaiting the given acceptance set.
     *
     * @param state
     *     the state of the backing automaton
     * @param index
     *     the awaited acceptance set index
     * @return an annotated state with the given index
     * @throws IllegalArgumentException
     *     if {@code index} is negative
     */
    public static <S> IndexedState<S> of(S state, int index) {
      Preconditions.checkArgument(index >= 0);
      return new AutoValue_BuchiDegeneralization_IndexedState<>(state, index);
    }
  }
}
