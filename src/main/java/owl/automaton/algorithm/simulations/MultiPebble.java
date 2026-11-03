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

package owl.automaton.algorithm.simulations;

import com.google.auto.value.AutoValue;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;

/**
 * Multiple pebbles controlled by Duplicator in a multipebble simulation game.
 *
 * <p>Besides the pebbles it currently consists of, a multipebble carries the number of pebbles
 * Duplicator may control, which fixes the size of its successors.
 *
 * @param <S>
 *     the type of state of the underlying automaton
 */
@AutoValue
public abstract class MultiPebble<S> {
  /**
   * Construction method for a multipebble.
   *
   * @param pebbles
   *     the list of pebbles that forms the multipebble
   * @param pebbleCount
   *     the number of pebbles the multipebble and its successors may hold
   * @param <S>
   *     the type of state of the underlying automaton
   * @return a multipebble consisting of the given pebbles with the given limit size
   */
  static <S> MultiPebble<S> of(List<Pebble<S>> pebbles, int pebbleCount) {
    return new AutoValue_MultiPebble<>(pebbleCount, pebbles);
  }

  static <S> MultiPebble<S> of(S state, boolean flag, int pebbleCount) {
    return new AutoValue_MultiPebble<>(pebbleCount, List.of(Pebble.of(state, flag)));
  }

  private static <S> List<List<Pebble<S>>> kMultiplex(Set<Pebble<S>> succ, int k) {
    // Use google implementation of cartesian product to compute all possible combinations of
    // pebbles taken from succ with size at most k
    List<List<Pebble<S>>> basis = new ArrayList<>();
    for (int i = 1; i <= k; i++) {
      basis.add(List.copyOf(succ));
    }
    return Lists.cartesianProduct(basis);
  }

  /**
   * Builds all multipebbles of exactly {@code k} pebbles over the given set of states, where a
   * multipebble may place several of its pebbles on the same state and flag.
   *
   * @param possibleValues
   *     the state space of the underlying automaton
   * @param k
   *     the number of pebbles of each multipebble
   * @param <S>
   *     the type of state of the underlying automaton
   * @return the set of all possible multipebbles of {@code k} pebbles over the given state space
   */
  public static <S> Set<MultiPebble<S>> universe(Set<S> possibleValues, int k) {
    var pV = possibleValues
      .stream()
      .map(Pebble::universe)
      .flatMap(Collection::stream)
      .collect(Collectors.toSet());

    // todo: test and decide if this is the better version
    return kMultiplex(pV, k)
      .stream()
      .map(peb -> MultiPebble.of(peb, k))
      .collect(Collectors.toSet());
  }

  /**
   * Builds all multipebbles of exactly {@code k} pebbles over the states of the given automaton.
   *
   * @param aut
   *     the automaton the pebbles are placed on
   * @param k
   *     the number of pebbles per multipebble
   * @return the set of all multipebbles of {@code k} pebbles over the states of the automaton
   */
  public static <S> Set<MultiPebble<S>> universe(Automaton<S, BuchiAcceptance> aut, int k) {
    return universe(aut.states(), k);
  }

  /**
   * Returns the maximal number of pebbles this multipebble and its successors may hold.
   */
  public abstract int size();

  /**
   * Returns the pebbles this multipebble currently consists of.
   */
  public abstract List<Pebble<S>> pebbles();

  /**
   * Sets the flag of all contained pebbles.
   *
   * @param b
   *     the value to set all flags to
   * @return a multipebble where all pebbles have their flag set to {@code b}
   */
  public MultiPebble<S> setFlag(boolean b) {
    return MultiPebble.of(
      pebbles()
        .stream()
        .map(p -> p.withFlag(b))
        .toList(),
      size()
    );
  }

  /**
   * Prints the pebbles of this multipebble in their order.
   *
   * @return this multipebble as a string
   */
  @Override
  public String toString() {
    return pebbles().toString();
  }

  /**
   * Computes the 'combined' flag of a multipebble.
   *
   * @return true if all pebbles have their flag set to true
   */
  public boolean flag() {
    return pebbles()
      .stream()
      .allMatch(Pebble::flag);
  }

  /**
   * Computes the set of possible successor multipebbles for a given valuation and automaton.
   *
   * <p>The successors of all pebbles are collected into one set from which the successor
   * multipebbles are drawn as all tuples of the fixed size, so the pebbles of a successor need not
   * line up with the pebbles of this multipebble.
   *
   * @param aut
   *     the automaton to use as basis
   * @param val
   *     the valuation along which the multipebble should be advanced
   * @return the successor multipebbles for the given valuation
   */
  public Set<MultiPebble<S>> successors(Automaton<S, ? extends BuchiAcceptance> aut, BitSet val) {
    // first we collect the set of possible successors for each of the contained pebbles
    Set<Pebble<S>> successors = pebbles()
      .stream()
      .map(p -> p.successors(aut, val))
      .flatMap(Collection::stream)
      .collect(Collectors.toSet());

    // then a helper function is used to compute all possible k-combinations
    return kMultiplex(successors, size())
      .stream()
      .map(peb -> MultiPebble.of(peb, size()))
      .collect(Collectors.toSet());
  }

  /**
   * Returns the multipebbles placing their pebbles on predecessors of the pebbles of this one.
   *
   * <p>Each pebble is moved back on its own and the union of the results is recombined into all
   * k-tuples, so the pebbles of a result need not line up with the pebbles of this multipebble.
   * Moving back is more expensive than moving on, since every state of the automaton is scanned.
   *
   * @param aut
   *     the automaton the pebbles lie on
   * @param val
   *     the valuation to move the pebbles back by
   * @return the multipebbles that can move onto the pebbles of this one
   */
  public Set<MultiPebble<S>> predecessors(Automaton<S, ? extends BuchiAcceptance> aut, BitSet val) {
    Set<Pebble<S>> predecessors = pebbles()
      .parallelStream()
      .flatMap(p -> p.predecessors(aut, val).stream())
      .collect(Collectors.toSet());

    return kMultiplex(predecessors, size())
      .stream()
      .map(peb -> MultiPebble.of(peb, size()))
      .collect(Collectors.toSet());
  }

  /**
   * Counts how many pebbles are contained.
   *
   * @return the number of pebbles contained, which can be smaller than {@link #size()}, the
   *     number of pebbles of this multipebble and of its successors
   */
  public int count() {
    return pebbles().size();
  }

  /**
   * Grabs the only contained state.
   *
   * @return the state of the first of the pebbles, which is the state of all of them exactly if
   *     this multipebble is a {@link #isSingleton() singleton}
   */
  public S onlyState() {
    return pebbles().iterator().next().state();
  }

  /**
   * Tests whether all contained pebbles sit on the same state of the automaton.
   *
   * @return true if the pebbles occupy exactly one state
   */
  public boolean isSingleton() {
    return Set.of(pebbles().stream().map(Pebble::state)).size() == 1;
  }
}
