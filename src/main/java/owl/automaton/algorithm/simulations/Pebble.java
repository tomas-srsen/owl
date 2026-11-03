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
import java.util.BitSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.bdd.BddSet;

/**
 * A single pebble in a multipebble simulation game: a state of an automaton together with a flag
 * recording whether an accepting edge has been traversed since the flag was last reset.
 *
 * @param <S>
 *     the type of state of the underlying automaton
 */
@AutoValue
public abstract class Pebble<S> {
  /**
   * Constructs a pebble on the given state with the given flag.
   */
  static <S> Pebble<S> of(S state, boolean flag) {
    return new AutoValue_Pebble<>(state, flag);
  }

  /**
   * Computes the set of all possible pebbles for a given state.
   *
   * @param state
   *     a state in an automaton
   * @param <S>
   *     the type of the state
   * @return the set of the two possible pebbles on this state, i.e. with flag set to true and
   *     set to false
   */
  public static <S> Set<Pebble<S>> universe(S state) {
    return Set.of(Pebble.of(state, false), Pebble.of(state, true));
  }

  /**
   * Computes the set of all possible pebbles for an automaton.
   *
   * @param aut
   *     the automaton the pebbles should be on
   * @param <S>
   *     the type of state of the automaton
   * @return the set of all possible pebbles on all states with both flag values
   */
  public static <S> Set<Pebble<S>> universe(Automaton<S, BuchiAcceptance> aut) {
    return aut.states()
      .stream()
      .map(Pebble::universe)
      .flatMap(Collection::stream)
      .collect(Collectors.toSet());
  }

  /**
   * Returns the state of the automaton this pebble sits on.
   */
  public abstract S state();

  /**
   * Returns the flag of this pebble, which the simulation games use to record that an accepting
   * edge was traversed since the flag was last reset.
   */
  public abstract boolean flag();

  /**
   * Sets the flag of a pebble.
   *
   * @param b
   *     the value the flag should be set to
   * @return a pebble on the same state with its flag set to the argument
   */
  public Pebble<S> withFlag(boolean b) {
    return Pebble.of(state(), b);
  }

  /**
   * Prints the flag of this pebble as {@code T} or {@code F} in front of the state it stands on.
   *
   * @return this pebble as a string
   */
  @Override
  public String toString() {
    return (flag() ? "T" : "F") + state();
  }

  /**
   * Computes the set of successor pebbles for a set of valuations.
   *
   * @param aut
   *     the automaton the pebble is placed on
   * @param valSet
   *     the set of valuations to advance the pebble by
   * @return the set of possible successor pebbles for the given valuation set
   */
  public Set<Pebble<S>> successors(Automaton<S, ? extends BuchiAcceptance> aut, BddSet valSet) {
    Set<Pebble<S>> out = new HashSet<>();
    valSet.iterator(aut.atomicPropositions().size()).forEachRemaining(
      val -> out.addAll(successors(aut, val)));
    return out;
  }

  /**
   * Computes the set of predecessor pebbles for a set of valuations.
   *
   * @param aut
   *     the automaton the pebble is placed on
   * @param valSet
   *     the set of valuations to move the pebble back by
   * @return the set of possible predecessor pebbles for the given valuations
   */
  public Set<Pebble<S>> predecessors(Automaton<S, ? extends BuchiAcceptance> aut, BddSet valSet) {
    Set<Pebble<S>> out = new HashSet<>();
    valSet.iterator(aut.atomicPropositions().size()).forEachRemaining(
      val -> out.addAll(predecessors(aut, val)));
    return out;
  }

  /**
   * Computes the set of successor pebbles for a single valuation.
   *
   * <p>A successor pebble sits on a successor of the current state, and its flag is set if the
   * traversed edge is accepting or if the current flag is set.
   *
   * @param aut
   *     the automaton to advance the pebble in
   * @param val
   *     the valuation to advance the pebble by
   * @return the set of possible successor pebbles
   */
  public Set<Pebble<S>> successors(Automaton<S, ? extends BuchiAcceptance> aut, BitSet val) {
    return aut.edges(state(), val)
      .stream()
      .map(s -> Pebble.of(s.successor(), aut.acceptance().isAcceptingEdge(s) || flag()))
      .collect(Collectors.toSet());
  }

  /**
   * Computes the set of predecessor pebbles for a single valuation.
   *
   * <p>The flag of a predecessor is read from an arbitrarily chosen edge leading to the state of
   * this pebble, and the method scans every state of the automaton, which makes it considerably
   * more expensive than the successor computation.
   *
   * @param aut
   *     the automaton the pebble is placed on
   * @param val
   *     the valuation to move the pebble back by
   * @return the set of possible predecessor pebbles for the given valuation
   */
  public Set<Pebble<S>> predecessors(Automaton<S, ? extends BuchiAcceptance> aut, BitSet val) {
    return aut.states()
      .stream()
      // we are only interested in states that are predecessors
      .filter(s -> aut.successors(s, val).contains(state()))
      .map(s -> Pebble.of(s, aut.acceptance().isAcceptingEdge(aut
        .edges(s, val)
        .stream()
        .filter(e -> e.successor().equals(state()))
        .findFirst()
        .orElseThrow())
      )).collect(Collectors.toSet());
  }
}
