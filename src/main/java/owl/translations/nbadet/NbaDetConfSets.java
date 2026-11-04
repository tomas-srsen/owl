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
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import owl.automaton.algorithm.SccDecomposition;
import owl.collections.BitSet2;
import owl.collections.Numbering;
import owl.command.AutomatonConversionCommands;

/**
 * The state sets the components of a {@link NbaDetState} are built from: the states of the
 * rejecting components, the states of the accepting ones, and one set per deterministic and per
 * remaining strongly connected component of the input automaton.
 *
 * <p>Every strongly connected component contributes to exactly one of these parts, so the
 * components of a determinization state partition the states it tracks. Whether a component is
 * kept apart from its kind or merged with it follows from the switches of the {@code nba2dpa}
 * command.
 */
@AutoValue
@SuppressWarnings("PMD.LooseCoupling")
public abstract class NbaDetConfSets {
  /* Properties:
   * nscc_states + ascc_states + dscc_states + mscc_states = aut_states
   * nscc_states , ascc_states , dscc_states , mscc_states all pw. disj.
   * union of asccs_states = ascc_states
   * asccs_states pw. disj.
   * msccs_states pw. disj.
   */

  /**
   * The states of the rejecting strongly connected components of the input automaton.
   *
   * <p>The set is empty unless {@code --sep-rej} is set.
   */
  public abstract BitSet rsccStates();

  /**
   * The union of the states of the accepting strongly connected components of the input automaton.
   *
   * <p>The set is empty unless {@code --sep-acc} is set.
   */
  public abstract BitSet asccStates();

  //those are being cycled through if accSepCyc enabled
  /**
   * The states of the accepting strongly connected components, one set per component.
   *
   * <p>The list is empty unless {@code --sep-acc} is set, and it holds a single set with all
   * accepting states unless {@code --sep-acc-cycle} asks for one set per component, which the
   * breakpoint construction then visits in rotation.
   */
  public abstract List<BitSet> asccsStates();

  /**
   * The states of the deterministic strongly connected components that no other part claims, one
   * set per component.
   *
   * <p>The list is empty unless {@code --sep-det} is set. These components are never merged with
   * one another because the construction handles each of them on its own.
   */
  public abstract List<BitSet> dsccsStates();

  /**
   * The states of the strongly connected components no other part claims, one set per component.
   *
   * <p>The list holds a single set with all of them unless {@code --sep-sccs} asks for the
   * components to be kept apart.
   */
  public abstract List<BitSet> msccsStates();

  /**
   * Splits the states of the input automaton into the sets the determinization components are built
   * from.
   *
   * <p>A rejecting, accepting or deterministic component is claimed by its part only when the
   * matching switch is set, and every component none of them claims becomes a mixed one. The
   * claimed rejecting components always end up in a single merged set, the deterministic part holds
   * one set per component, and the accepting and the mixed parts hold one set per component or a
   * single merged set where the switches ask for less separation.
   *
   * @param args
   *     the switches selecting which components are handled separately
   * @param scci
   *     the strongly connected components of the input automaton
   * @param stateMap
   *     the bijection between the states and the bit indices the returned sets use
   * @return the state sets of the determinization components
   */
  public static <S> NbaDetConfSets of(
    AutomatonConversionCommands.Nba2DpaCommand args,
    SccDecomposition<? extends S> scci,
    Numbering<S> stateMap) {

    var handled = new HashSet<Integer>(); //keep track of already handled SCCs

    var rejStatesBS = new BitSet();
    if (args.sepRej()) {
      //collect all rejecting SCCs into a single buffer set
      Set<S> rejStates = scci.rejectingSccs().stream()
        .flatMap(i -> scci.sccs().get(i).stream())
        .collect(Collectors.toUnmodifiableSet());
      rejStatesBS = BitSet2.copyOf(rejStates, stateMap::lookup);

      handled.addAll(scci.rejectingSccs());
    }

    var accStatesBS = new BitSet();
    var asccs = new ArrayList<BitSet>();
    if (args.sepAcc()) {
      //collect the accepting SCCs
      var accSccs = scci.acceptingSccs().stream().map(i -> scci.sccs().get(i)).toList();
      //and also their union
      var accStates = accSccs.stream().flatMap(Collection::stream)
                                      .collect(Collectors.toUnmodifiableSet());

      accStatesBS = BitSet2.copyOf(accStates, stateMap::lookup);
      accSccs.forEach(s -> asccs.add(BitSet2.copyOf(s, stateMap::lookup)));

      if (!args.sepAccCyc()) {
        //if not requested to separate, put all ASCCs in single determinisation tuple component
        final var merged = asccs.stream().reduce(BitSet2::union).orElse(new BitSet());
        asccs.clear();
        asccs.add(merged);
      }

      handled.addAll(scci.acceptingSccs());
    }

    var dsccs = new ArrayList<BitSet>();
    if (args.sepDet()) {
      //collect deterministic SCCs (that are not already handled as acc./rej.)
      var unhDetSccs = scci.deterministicSccs().stream()
        .filter(i -> !handled.contains(i)).toList();

      var expDetSccs = unhDetSccs.stream().map(i -> scci.sccs().get(i)).toList();


      //those must always be separate to work correctly
      expDetSccs.forEach(s -> dsccs.add(BitSet2.copyOf(s, stateMap::lookup)));

      handled.addAll(unhDetSccs);
    }

    //SCCs which are not handled specially yet are treated as mixed (generic determinization)
    var msccs = new ArrayList<BitSet>();
    IntStream.range(0, scci.sccs().size()).filter(i -> !handled.contains(i)).forEach(
      i -> msccs.add(BitSet2.copyOf(scci.sccs().get(i), stateMap::lookup)));

    if (!args.sepMix()) {
      //if not requested to separate, put all states in single determinisation tuple component
      final var merged = msccs.stream().reduce(BitSet2::union).orElse(new BitSet());
      msccs.clear();
      if (!merged.isEmpty()) {
        msccs.add(merged);
      }
    }

    return new AutoValue_NbaDetConfSets(rejStatesBS, accStatesBS,
      List.copyOf(asccs), List.copyOf(dsccs), List.copyOf(msccs));
  }
}