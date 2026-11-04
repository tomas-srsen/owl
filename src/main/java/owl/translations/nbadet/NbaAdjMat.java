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

package owl.translations.nbadet;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Set;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.collections.BitSet2;
import owl.collections.Numbering;
import owl.collections.Pair;

/**
 * Adjacency-matrix representation of a Büchi automaton over a fixed numbering of its states.
 *
 * <p>For every valuation of the atomic propositions and every state, the set of successors and the
 * subset of them reached along an accepting transition are precomputed as bit sets, which turns the
 * inner loops of the subset-construction-based determinization into bit operations.
 */
@SuppressWarnings("PMD.LooseCoupling")
public final class NbaAdjMat<S> {

  private final Automaton<S, ? extends BuchiAcceptance> aut;
  private final Numbering<S> stateMap;

  //those are used for optimization of the successor sets
  @Nullable private final BitSet aSinks;
  @Nullable private final SubsumedStatesMap usedLangIncl;

  //precomputed successors as bitset
  private final ArrayList<ArrayList<Pair<BitSet,BitSet>>> mat;

  //underlying NBA
  /**
   * Returns the automaton this matrix was built from.
   *
   * @return the underlying automaton
   */
  public Automaton<S, ? extends BuchiAcceptance> original() {
    return this.aut;
  }

  //bijection between bits and states
  /**
   * Returns the bijection between states and the bit indices used by the matrix.
   *
   * @return the numbering of the states of the underlying automaton
   */
  public Numbering<S> stateMap() {
    return this.stateMap;
  }

  //returns map from sym -> state -> (allSuccs, accSuccs)
  /**
   * Precomputes the successor sets of the given automaton.
   *
   * @param automaton
   *     the automaton to represent
   * @param sMap
   *     numbering of its states used as bit indices
   * @param aSinks
   *     states that are absorbing for the purpose of the optimization, may be empty
   * @param extIncl
   *     language-inclusion information gathered so far, may be empty
   */
  public NbaAdjMat(
    Automaton<S, ? extends BuchiAcceptance> automaton,
    Numbering<S> sMap,
    Set<S> aSinks,
    SubsumedStatesMap extIncl) {

    this.aut = automaton;
    this.stateMap = sMap;


    //possible optimizations that might be active
    this.aSinks = aSinks.isEmpty() ? null : BitSet2.copyOf(aSinks, stateMap::lookup);
    this.usedLangIncl = extIncl.isEmpty() ? null : extIncl;

    //compute the matrix
    this.mat = new ArrayList<>();
    IntStream.range(0, 1 << aut.atomicPropositions().size()).forEach(i -> {
      BitSet sym = BitSet.valueOf(new long[]{i});
      var symmat = new ArrayList<Pair<BitSet,BitSet>>();

      IntStream.range(0, aut.states().size()).forEach(st -> {
        var allSucc = new BitSet();  //all successors on i from st
        var accSucc = new BitSet();  //those which passed an acc. edge

        aut.edges(sMap.lookup(st), sym).forEach(e -> {
          allSucc.set(sMap.lookup(e.successor()));
          if (aut.acceptance().isAcceptingEdge(e)) {
            accSucc.set(sMap.lookup(e.successor()));
          }
        });

        symmat.add(Pair.of(allSucc,accSucc));
      });

      this.mat.add(symmat);
    });
  }

  /**
   * Returns the successors of a single state under a single valuation.
   *
   * @param st
   *     the index of the state
   * @param sym
   *     the valuation encoded as an integer
   * @return the set of all successors and the subset of them reached acceptingly
   */
  public Pair<BitSet,BitSet> succ(int st, int sym) {
    return mat.get(sym).get(st);
  }

  /**
   * Returns the successors of a whole set of states under one valuation, shrunk by the
   * optimizations this matrix was built with.
   *
   * <p>If the set reaches an accepting pseudo-sink, the pseudo-sinks are returned as both the
   * successors and the accepting ones. Otherwise every successor whose language is contained in
   * the language of another successor is dropped, which is only sound because the given inclusions
   * form a partial order.
   *
   * @param state
   *     the set of states to take the successors of
   * @param valuation
   *     the valuation the taken transitions are labelled with
   * @return the set of all successors and the subset of them reached along an accepting transition
   */
  public Pair<BitSet,BitSet> powerSucc(BitSet state, BitSet valuation) {
    final var sym = BitSet2.toInt(valuation); //numeric value of transition valuation

    //collect all successors and those reached by acc. edges
    final var allSuccs = new BitSet();
    final var accSuccs = new BitSet();
    state.stream().forEach(st -> {
      var sucs = succ(st, sym);
      allSuccs.or(sucs.fst());
      accSuccs.or(sucs.snd());
    });

    //if one accepting sink is reached, we replace state with accepting sink
    if (aSinks != null && allSuccs.intersects(aSinks)) {
      return Pair.of(aSinks, aSinks);
    }

    //if a map with language inclusions in provided, use it to remove subsumed states
    //here we need that the relation is a partial order (otherwise we can kill too many states)
    if (usedLangIncl != null) {
      BitSet maskedAllSuccs = (BitSet)allSuccs.clone();
      allSuccs.stream().forEach(i -> usedLangIncl.removeSubsumed(i, maskedAllSuccs));
      return Pair.of(maskedAllSuccs, BitSet2.intersection(accSuccs, maskedAllSuccs));
    }
    //otherwise return unmasked
    return Pair.of(allSuccs, accSuccs);
  }

  private String toString(int st, int sym) {
    var succs = succ(st, sym);
    var aSuccs = BitSet2.asSet(succs.snd(), stateMap::lookup);
    var nSuccs = BitSet2.asSet(BitSet2.without(succs.fst(), succs.snd()), stateMap::lookup);
    var symStr = aut.factory()
      .of(BitSet2.fromInt(sym), aut.atomicPropositions().size()).toString();

    if (aSuccs.isEmpty() && nSuccs.isEmpty()) {
      return "";
    }
    return stateMap.lookup(st) + "\t-[" + symStr + "]>\t" + aSuccs + ", " + nSuccs + '\n';
  }

  /**
   * Prints one line per state and valuation, holding the acceptingly and the non-acceptingly
   * reached successors of that state, and skips the pairs without any successor.
   *
   * @return the whole matrix as a string
   */
  @Override
  public String toString() {
    return IntStream.range(0, aut.states().size()).mapToObj(st ->
      IntStream.range(0, mat.size()).mapToObj(sym -> toString(st, sym))
                                    .reduce((a,b) -> a + b).orElse(""))
                                    .reduce((a,b) -> a + b).orElse("");
  }
}
