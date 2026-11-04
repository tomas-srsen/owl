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

import com.google.auto.value.AutoValue;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import owl.automaton.acceptance.ParityAcceptance;
import owl.automaton.edge.Edge;
import owl.collections.BitSet2;
import owl.collections.Numbering;
import owl.collections.Pair;

/**
 * State of the deterministic parity automaton produced by {@link NbaDet}: the states of the input
 * automaton the macro state currently tracks, split into the components the modular construction of
 * {@link owl.Bibliography#ATVA_19} keeps apart.
 *
 * <p>The parts follow the switches of the run: the states lying in a rejecting component, a
 * breakpoint construction over the accepting ones, and a ranked slice per deterministic and per
 * remaining component. The states are held as bits of the numbering of the input automaton, which
 * the determinized automaton does not carry, so the package-private {@code states} field keeps that
 * numbering for the sake of {@link #toString()}.
 */
@AutoValue
@SuppressWarnings("PMD.LooseCoupling")
public abstract class NbaDetState<S> {
  //not handled by AutoValue, just carried around for meaningful toString function
  @Nullable
  Numbering<S> states;

  // --------

  /**
   * Returns every state of the input automaton this macro state tracks, regardless of which
   * component holds it.
   *
   * @return the tracked states
   */
  public abstract BitSet powerSet();

  /**
   * Returns the tracked states that lie in a rejecting component of the input automaton, which the
   * run tracks only when it separates the rejecting components.
   *
   * @return the tracked states of the rejecting components
   */
  public abstract BitSet rSccs();

  /**
   * Returns the tracked states of the accepting components that the breakpoint construction
   * currently keeps inactive, which the run tracks only when it separates the accepting
   * components.
   *
   * @return the inactive states of the breakpoint construction
   */
  public abstract BitSet aSccsBuffer();

  /**
   * Returns the active states of the breakpoint construction over the accepting components
   * together with their rank, if there are any.
   *
   * @return the active states of the breakpoint construction and their rank
   */
  public abstract Optional<Pair<BitSet,Integer>> aSccs();

  /**
   * Returns the ranked slices over the deterministic components of the input automaton, which the
   * run tracks only when it separates the deterministic components.
   *
   * @return one ranked slice per deterministic component
   */
  public abstract ArrayList<RankedSlice> dSccs();

  /**
   * Returns the ranked slices over the strongly connected components no other part claims.
   *
   * @return one ranked slice per remaining component
   */
  public abstract ArrayList<RankedSlice> mSccs();

  // --------

  /**
   * Creates the state tracking the given set of states of the input automaton, which the initial
   * state of the determinized automaton is built from. The states are distributed into the
   * components of the configuration.
   *
   * @param <S>
   *     the type of the states of the input automaton
   * @param conf
   *     the configuration whose components the set is split into
   * @param initialSet
   *     the states of the input automaton the state tracks
   * @return the state tracking {@code initialSet}
   */
  public static <S> NbaDetState<S> of(NbaDetConf<S> conf, Set<S> initialSet) {
    return of(conf, BitSet2.copyOf(initialSet, conf.aut().stateMap()::lookup));
  }

  /**
   * Distributes the states of the given set into the determinization components of the
   * configuration.
   *
   * <p>Every component the set meets starts out with a single ranked set holding its states and a
   * fresh rank, and the breakpoint construction over the accepting states starts out with all of
   * them inactive.
   *
   * @param conf
   *     the configuration whose components the set is split into
   * @param nbaSet
   *     the states of the input automaton the state tracks
   * @return the state tracking {@code nbaSet}
   */
  public static <S> NbaDetState<S> of(NbaDetConf<S> conf, BitSet nbaSet) {
    final var rank = NbaDetStateFactory.RankGen.from(0);

    final BitSet rSccs = BitSet2.intersection(nbaSet, conf.sets().rsccStates());

    final BitSet aSccsBuf = BitSet2.intersection(nbaSet, conf.sets().asccStates());

    final var dSccs = new ArrayList<RankedSlice>();
    for (var s : conf.sets().dsccsStates()) {
      var tmp = BitSet2.intersection(nbaSet, s);
      if (tmp.isEmpty()) {
        dSccs.add(RankedSlice.empty());
      } else {
        dSccs.add(RankedSlice.singleton(Pair.of(tmp, rank.fresh())));
      }
    }

    final var mSccs = new ArrayList<RankedSlice>();
    for (BitSet s : conf.sets().msccsStates()) {
      var tmp = BitSet2.intersection(nbaSet, s);
      if (tmp.isEmpty()) {
        mSccs.add(RankedSlice.empty());
      } else {
        mSccs.add(RankedSlice.singleton(Pair.of(tmp, rank.fresh())));
      }
    }

    NbaDetState<S> ret
      = new AutoValue_NbaDetState<>(nbaSet, rSccs, aSccsBuf, Optional.empty(), dSccs, mSccs);
    ret.states = conf.aut().stateMap();
    return ret;
  }

  /**
   * Returns the edge leading from this state under the given valuation.
   *
   * <p>The priorities carried by the edge are the events the transition caused on the ranks of the
   * ranked slices.
   *
   * @param conf
   *     the configuration to compute the successor with
   * @param val
   *     the valuation the taken transition is labelled with
   * @return the edge leading to the successor of this state
   */
  public Edge<NbaDetState<S>> successor(NbaDetConf<S> conf, BitSet val) {
    return NbaDetStateFactory.successor(this, conf, val);
  }

  /**
   * Returns the combined trie encoding of this state: the tracked set, the active states of the
   * breakpoint construction and the unpruned ranked slices of every component, sorted by rank.
   *
   * <p>Use {@link SmartSucc#toTrieEncoding(RankedSlice)} for the encoding of a single slice; this
   * method encodes the whole macro state, which is what the successor cache keys on.
   *
   * @return the encoding of this state as a word of bit sets
   */
  public List<BitSet> toTrieEncoding() {
    var unpruned = new ArrayList<Pair<BitSet,Integer>>();
    unpruned.add(Pair.of(this.powerSet(), -1));
    if (this.aSccs().isPresent()) {
      unpruned.add(this.aSccs().get());
    }
    for (var mscc : this.mSccs()) {
      unpruned.addAll(SmartSucc.unprune(mscc.slice()));
    }
    for (var dscc : this.dSccs()) {
      unpruned.addAll(SmartSucc.unprune(dscc.slice()));
    }
    unpruned.sort(Comparator.comparing(Pair::snd));
    return unpruned.stream().map(Pair::fst).collect(Collectors.toCollection(ArrayList::new));
  }

  /**
   * Tests whether this state refines the given one component by component, assuming both were
   * created with the same configuration: the tracked sets must agree, and every ranked slice must
   * refine the corresponding one.
   *
   * @param o
   *     the state this state is compared to
   * @return true if this state refines {@code o}
   */
  public boolean finerOrEqual(NbaDetState<S> o) {
    if (!powerSet().equals(o.powerSet())
      || !aSccs().equals(o.aSccs()) || !rSccs().equals(o.rSccs())) {
      return false;
    }
    if (mSccs().size() != o.mSccs().size() || dSccs().size() != o.dSccs().size()) {
      return false;
    }

    for (int i = 0; i < mSccs().size(); i++) {
      if (!SmartSucc.finerOrEqual(mSccs().get(i), o.mSccs().get(i))) {
        return false;
      }
    }
    for (int i = 0; i < dSccs().size(); i++) {
      if (!SmartSucc.finerOrEqual(dSccs().get(i), o.dSccs().get(i))) {
        return false;
      }
    }

    return true;
  }

  // --------

  /**
   * Prints the sets of the determinization components, with each bit set expanded into the states
   * of the underlying automaton.
   *
   * @return this state as a string
   */
  @Override
  public final String toString() {
    return "N:" + BitSet2.asSet(rSccs(), states::lookup)
      + "\tAB:" + BitSet2.asSet(aSccsBuffer(), states::lookup)
      + " AC: ("  + (aSccs().isPresent() ? BitSet2.asSet(aSccs().get().fst(), states::lookup)
      + "=" + aSccs().get().snd() : "")
      + ") D:(" + dSccs().stream().map(sl -> sl.toString(states::lookup))
                                .collect(Collectors.joining(" | "))
      + ") M:(" + mSccs().stream().map(sl -> sl.toString(states::lookup))
                                .collect(Collectors.joining(" | ")) + ')';
  }

  // --------

  /**
   * Returns the priority a good or bad event on the given rank yields in the min-even parity
   * condition of the determinization: a good event keeps the rank and yields the even priority
   * {@code 2 * rank + 2}, a bad one kills the rank and yields the odd priority
   * {@code 2 * rank + 1}.
   *
   * @param rank
   *     the rank the event happened on
   * @param isGood
   *     whether the event is good, i.e. whether the rank survives it
   * @return the priority of the event
   */
  public static int rankToPriority(int rank, boolean isGood) {
    return 2 * (rank + 1) - (isGood ? 0 : 1);
  }

  /**
   * Returns the rank and the goodness of the event the given priority encodes, inverting {@link
   * #rankToPriority(int, boolean)}.
   *
   * @param prio
   *     the priority of the event
   * @return the rank the event happened on and whether the rank survives it
   */
  public static Pair<Integer, Boolean> priorityToRank(int prio) {
    return Pair.of((prio + 1) / 2 - 1, prio % 2 == 0);
  }

  /**
   * Returns the number of states of the input automaton, which bounds the ranks a slice can use:
   * its sets are pairwise disjoint, so a slice holds at most as many non-empty sets as the input
   * automaton has states.
   *
   * @param <S>
   *     the type of the states of the input automaton
   * @param c
   *     the configuration of the determinization
   * @return the number of states of the input automaton
   */
  public static <S> int rankUpperBound(NbaDetConf<S> c) {
    return c.aut().original().states().size();
  }

  /**
   * Returns the priority of a bad event on a rank one above the upper bound, which is weaker than
   * the priority any real ranked set can cause.
   *
   * @param <S>
   *     the type of the states of the input automaton
   * @param c
   *     the configuration of the determinization
   * @return the weakest bad priority
   */
  public static <S> int weakestBadPrio(NbaDetConf<S> c) {
    return rankToPriority(rankUpperBound(c) + 1, false);
  }

  /**
   * Returns the min-even parity condition of the determinization, which allows every priority up
   * to the weakest bad one and thus every priority the construction can emit.
   *
   * @param <S>
   *     the type of the states of the input automaton
   * @param c
   *     the configuration of the determinization
   * @return the parity condition of the determinized automaton
   */
  public static <S> ParityAcceptance getAcceptance(NbaDetConf<S> c) {
    return new ParityAcceptance(weakestBadPrio(c) + 1, ParityAcceptance.Parity.MIN_EVEN);
  }
}
