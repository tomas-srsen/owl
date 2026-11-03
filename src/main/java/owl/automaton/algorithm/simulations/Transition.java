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
import com.google.common.collect.Streams;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.collections.BitSet2;

/**
 * A single step of the lookahead direct simulation game: a transition of the automaton together
 * with the valuation it is taken under and a flag recording whether the edge is accepting.
 */
@AutoValue
public abstract class Transition<S> {
  abstract int valuation();

  abstract S target();

  abstract boolean flag();

  static <S> Transition<S> of(int valuation, S target, boolean flag) {
    return new AutoValue_Transition<>(valuation, target, flag);
  }

  static <S> Transition<S> of(BitSet valuation, S target, boolean flag) {
    return of(BitSet2.toInt(valuation), target, flag);
  }

  static <S> Set<List<Transition<S>>> universe(
    S state,
    Automaton<S, ? extends BuchiAcceptance> aut,
    int k) {

    var out2 = new HashSet<Transition<S>>();
    aut.edgeMap(state).forEach((edge1, valSet1) -> {
      valSet1.iterator(aut.atomicPropositions().size()).forEachRemaining(val1 -> {
        out2.add(Transition.of(
          val1, edge1.successor(), aut.acceptance().isAcceptingEdge(edge1)
        ));
      });
    });

    Set<List<Transition<S>>> out = out2.stream().map(List::of).collect(Collectors.toSet());

    for (int i = 1; i < k; i++) {
      HashSet<List<Transition<S>>> toAdd = new HashSet<>();
      out.forEach(t -> {
        var last = t.get(t.size() - 1);
        var out1 = new HashSet<Transition<S>>();
        aut.edgeMap(last.target()).forEach((edge, valSet) -> {
          valSet.iterator(aut.atomicPropositions().size()).forEachRemaining(val -> {
            out1.add(Transition.of(
              val, edge.successor(), aut.acceptance().isAcceptingEdge(edge)
            ));
          });
        });

        out1.forEach(tt -> {
          List<Transition<S>> concat = new ArrayList<>(t.size() + 1);
          concat.addAll(t);
          concat.add(tt);
          toAdd.add(List.copyOf(concat));
        });
      });

      out.addAll(toAdd);
    }

    return out;
  }

  private static <S> boolean directMatching(
    List<Transition<S>> original,
    List<Transition<S>> candidate
  ) {
    return Streams.zip(
      original.stream(),
      candidate.stream(),
      (t1, t2) -> (!t1.flag() || t2.flag()) && (t1.valuation() == t2.valuation())
    ).allMatch(b -> b);
  }

  static <S> Set<List<Transition<S>>> directMatching(
    S state,
    Automaton<S, ? extends BuchiAcceptance> aut,
    List<Transition<S>> moves
  ) {
    var possible = Transition.universe(state, aut, moves.size());
    return possible.stream()
      .filter(p -> Transition.directMatching(moves, p))
      .collect(Collectors.toSet());
  }

  /**
   * Returns the state the given sequence of moves ends in.
   *
   * @param moves
   *     the sequence of moves
   * @return the target of the last move of the sequence
   */
  public static <S> S end(List<Transition<S>> moves) {
    return at(moves, moves.size());
  }

  /**
   * Returns the state the given sequence of moves is in after {@code pos} steps.
   *
   * @param moves
   *     the sequence of moves
   * @param pos
   *     the number of steps to take
   * @return the target of the move at position {@code pos - 1}
   * @throws IndexOutOfBoundsException
   *     if the position is not valid in the sequence
   */
  public static <S> S at(List<Transition<S>> moves, int pos) {
    return moves.get(pos - 1).target();
  }

  /**
   * Prints the move as an arrow to its target, doubling the arrow when the transition is accepting.
   *
   * @return this transition as a string
   */
  @Override
  public String toString() {
    return '-' + (flag() ? ">>" : ">") + target();
  }

  /**
   * Tests whether this transition is an edge of the given automaton leading from the base state to
   * this target under this valuation and with this acceptance flag.
   *
   * <p>The acceptance is not decided per edge to the target: the recorded flag is compared with the
   * existence of an accepting edge from the base state under the recorded valuation, whichever its
   * target is. If the base state has both an accepting and a non-accepting edge under that
   * valuation, every transition under it is classified by the accepting one.
   *
   * @param base
   *     the state the transition starts in
   * @param aut
   *     the automaton to check against
   * @return true if the target is reachable from the base state under the recorded valuation and
   *     the existence of an accepting edge from the base state under that valuation coincides with
   *     the recorded flag
   */
  public boolean isValid(S base, Automaton<S, BuchiAcceptance> aut) {
    return aut.successors(base, BitSet2.fromInt(valuation())).contains(target())
      && aut.edges(base, BitSet2.fromInt(valuation()))
      .stream()
      .anyMatch(e -> aut.acceptance().isAcceptingEdge(e)) == flag();
  }
}
