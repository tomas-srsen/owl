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
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import owl.automaton.Automaton;
import owl.automaton.acceptance.BuchiAcceptance;
import owl.automaton.algorithm.SccDecomposition;
import owl.collections.BitSet2;
import owl.collections.Numbering;
import owl.collections.Pair;
import owl.command.AutomatonConversionCommands;

/**
 * The configuration of one run of the {@link NbaDet} determinization: the input automaton as an
 * adjacency matrix, the switches of the {@code nba2dpa} command controlling the construction, and
 * the state sets the optimizations work on.
 *
 * <p>Instances are immutable and are assembled from an input automaton, its known language
 * inclusions, and the command-line arguments by {@link #prepare}. {@link
 * #withUpdateMode(UpdateMode)} derives a configuration that differs only in the merge mode.
 */
@AutoValue
public abstract class NbaDetConf<S> {
  /**
   * Selects how the determinization reacts when a component of a ranked slice saturates, and how
   * far it collapses the ranks once the update is complete.
   */
  public enum UpdateMode {
    /**
     * Moves the states of the rightmost non-empty child of a saturated component into that
     * component.
     */
    MUELLER_SCHUPP,
    /**
     * Collects the states of the whole subtree below a saturated component and moves them into that
     * component.
     */
    SAFRA,
    /**
     * Merges nothing when a component saturates; once the update is complete, every run of
     * components that starts above the dominating rank and continues over the ones at least at it
     * is collapsed into a single component keeping all their states and their smallest rank.
     */
    MAX_MERGE
  }

  private static final Logger logger = Logger.getLogger(NbaDet.class.getName());

  // mandatory infos that are used with various heuristics
  /**
   * Returns the switches of the {@code nba2dpa} command, including the merge mode of the
   * construction.
   *
   * @return the flags controlling this run
   */
  public abstract AutomatonConversionCommands.Nba2DpaCommand args();  //contains various flags

  /**
   * Returns the adjacency matrix of the input automaton.
   *
   * @return the input automaton as an adjacency matrix
   */
  public abstract NbaAdjMat<S> aut();          //computed adj matrix of NBA

  //heuristics and optimisations:
  /**
   * Returns the accepting pseudo-sinks of the input automaton, i.e., the states with an accepting
   * loop for every symbol, which are therefore universally accepting.
   *
   * <p>If the set is not empty, the construction exploits it to stop early.
   *
   * @return the accepting pseudo-sinks of the input automaton
   */
  public abstract BitSet accSinks();           //if non-empty, will be used to stop early

  /**
   * Returns the language inclusions the construction uses to cut the tracked state sets, namely
   * the inclusions between states of different strongly connected components in which the state
   * doing the subsuming does not reach the one it subsumes.
   *
   * <p>The map is empty unless {@code --use-sim-external} is set. The option is hidden and off by
   * default; the {@code nba2dpa} command describes the optimization as broken.
   *
   * @return the inclusions usable on the tracked state sets
   */
  public abstract SubsumedStatesMap extMask();  //stores inclusions used for powersets

  /**
   * Returns the language inclusions the construction uses inside the determinized states, namely
   * the inclusions whose two states lie in the same strongly connected component.
   *
   * <p>The map is empty unless {@code --use-sim-internal} is set.
   *
   * @return the inclusions usable inside the determinized states
   */
  public abstract SubsumedStatesMap intMask();  //stores inclusions used in detstates

  //precomputed BitSets for various SCCs and their unions used for optimizations
  /**
   * Returns the state sets the determinization components are built from: the rejecting states, the
   * accepting states, and the groups of accepting, deterministic, and remaining strongly connected
   * components.
   *
   * @return the state sets of the determinization components
   */
  public abstract NbaDetConfSets sets();

  //modded version with different update mode
  /**
   * Returns a configuration equal to this one except for the merge mode of the construction.
   *
   * @param mode
   *     the merge mode to use instead
   * @return a configuration using {@code mode}
   */
  public NbaDetConf<S> withUpdateMode(UpdateMode mode) {
    return new AutoValue_NbaDetConf<>(
      new AutomatonConversionCommands.Nba2DpaCommand(args(), mode),
        aut(), accSinks(), extMask(), intMask(), sets());
  }


  /**
   * Returns the inclusions the pruning inside a determinization state may use.
   *
   * <p>These are the inclusions between two distinct states that lie in the same strongly connected
   * component of the input automaton.
   *
   * @param incl
   *     the language inclusions between the states of the input automaton
   * @param scci
   *     the strongly connected components of the input automaton
   * @return the inclusions whose two states lie in one component
   */
  public static <S> Set<Pair<S,S>> filterInternalIncl(
    Set<? extends Pair<S, S>> incl, SccDecomposition<? super S> scci) {

    return incl.stream()
      .filter(p -> !p.fst().equals(p.snd()) // not equal, but in same SCC
            && scci.index(p.fst()) == scci.index(p.snd()))
      .collect(Collectors.toUnmodifiableSet());

    //NOTE: in principle, this can be made slightly more general, by keeping pairs p <= q if
    //both same SCC || (different SCCs in same comp. && every path from q to p stays in that comp.)
    //where second option is the same as:
    // every SCC between scc(p) and scc(q) is also included in same determinization component
    //the between-SCCs can be computed using the SCC graph,
    //and also the DetConfSet partition is required for the check
  }

  /**
   * Returns the inclusions the pruning of the tracked state sets may use.
   *
   * <p>Read an inclusion {@code (a, b)} as "{@code a} may be dropped once {@code b} is tracked";
   * it is usable only if {@code b} does not reach {@code a} back. The states the remaining
   * inclusions make equivalent keep only the inclusions going from the smaller bit index to the
   * larger one, so that the relation stays a partial order.
   *
   * @param incl
   *     the language inclusions between the states of the input automaton
   * @param scci
   *     the strongly connected components of the input automaton
   * @param stm
   *     the bijection between the states and their bit indices, used to order the inclusions within
   *     an equivalence class
   * @return the inclusions usable on the tracked state sets
   */
  public static <S> Set<Pair<S, S>> filterExternalIncl(
    Set<? extends Pair<S, S>> incl,
    SccDecomposition<? super S> scci,
    Numbering<S> stm) {

    //can only use a < b if b -/> a
    var inclFilt = incl.stream()
      .filter(p -> !scci.pathExists(p.snd(), p.fst()))
      .collect(Collectors.toSet());

    //need to collapse remaining usable incl. to strict partial order and break symmetry inside
    //eq. classes for this, compute SCCs in graph induced by relation, each SCC is an eq. class
    var leq = new HashMap<S, Set<S>>();
    for (var p : inclFilt) {
      if (!leq.containsKey(p.fst())) {
        leq.put(p.fst(), new HashSet<>());
      }
      leq.get(p.fst()).add(p.snd());
    }
    var eqClass = new HashMap<S, Integer>();
    int i = 0;
    for (var eqcl : SccDecomposition.of(leq.keySet(), x -> leq.getOrDefault(x, Set.of())).sccs()) {
      for (var st : eqcl) {
        eqClass.put(st, i);
      }
      i++;
    }

    //exclude equivalences (keep one-sided relation, and without reflexive pairs)
    return inclFilt.stream()
      .filter(p -> !eqClass.get(p.fst()).equals(eqClass.get(p.snd()))
                   || stm.lookup(p.fst()) < stm.lookup(p.snd()))
      .collect(Collectors.toUnmodifiableSet());
  }

  /**
   * Assembles the configuration of one determinization run.
   *
   * <p>The strongly connected components of the input automaton and its accepting pseudo-sinks are
   * computed, the given inclusions are filtered down to the ones the two optimizations may use, and
   * the states are numbered for the adjacency matrix.
   *
   * @param <S>
   *     the type of the states of {@code aut}
   * @param aut
   *     the input automaton
   * @param incl
   *     the language inclusions between states of {@code aut}, typically obtained by simulating it
   * @param args
   *     the switches controlling the construction
   * @return the configuration to run the determinization with
   */
  public static <S> NbaDetConf<S> prepare(
      Automaton<S, ? extends BuchiAcceptance> aut,
      Set<Pair<S,S>> incl,
      AutomatonConversionCommands.Nba2DpaCommand args) {

    //compute SCCs
    var scci = SccDecomposition.of(aut);

    //fix a bijection between bit indices <-> original NBA states:
    var states = aut.states();
    //var states = new ArrayList<>(aut.states());
    //states.sort(Comparator.comparing(Object::toString)); //more predictable for debugging
    Numbering<S> stateMap = new Numbering<>(states.size());
    states.forEach(stateMap::lookup);

    var sccSets = NbaDetConfSets.of(args, scci, stateMap);

    //accepting (pseudo-)sinks
    var aSinks = NbaLangInclusions.getNbaAccPseudoSinks(aut);

    //get restricted inclusions for two kinds of optimizations
    var extIncl = filterExternalIncl(incl, scci, stateMap);
    var intIncl = filterInternalIncl(incl, scci);

    BitSet aSinksBS = BitSet2.copyOf(aSinks, stateMap::lookup);
    SubsumedStatesMap extMask = args.simExt()
        ? SubsumedStatesMap.of(stateMap, extIncl) : SubsumedStatesMap.empty();
    SubsumedStatesMap intMask = args.simInt()
        ? SubsumedStatesMap.of(stateMap, intIncl) : SubsumedStatesMap.empty();

    NbaAdjMat<S> adjMat = new NbaAdjMat<>(aut, stateMap, aSinks, extMask);

    NbaDetConf<S> ret = new AutoValue_NbaDetConf<>(
      args, adjMat, aSinksBS, extMask, intMask, sccSets);

    if (logger.getLevel() != null) {
      if (logger.getLevel().equals(Level.FINER)) {
        logger.log(Level.FINER, ret.toString());
      } else if (logger.getLevel().equals(Level.FINEST)) {
        logger.log(Level.FINEST, "NBA adj. mat. - state -> (accSucc, rejSucc)\n"
          + adjMat);
      }
    }

    return ret;
  }

  /**
   * Prints the numbering of the input automaton, its accepting pseudo-sinks, the two masks of
   * usable inclusions and the state sets of the determinization components, always as the states
   * they hold.
   *
   * @return this configuration as a string
   */
  @Override
  public String toString() {
    IntFunction<S> inv = aut().stateMap()::lookup;
    var sb = new StringBuilder(200);
    sb.append("assembled NBA determinization configuration:")
      .append("\nstate to bit mapping: ")
      .append(aut().stateMap().asMap())
      .append("\ndetected accepting pseudo-sinks: ")
      .append(BitSet2.asSet(accSinks(), inv))
      .append("\nused external language inclusions:\n").append(extMask().toString(inv))
      .append("used internal language inclusions:\n").append(intMask().toString(inv))
      .append("determinization components:")
      .append("\nrScc(s): ").append(BitSet2.asSet(sets().rsccStates(), inv));
    sets().asccsStates().forEach(s -> sb.append("\naScc: ").append(BitSet2.asSet(s, inv)));
    sets().dsccsStates().forEach(s -> sb.append("\ndScc: ").append(BitSet2.asSet(s, inv)));
    sets().msccsStates().forEach(s -> sb.append("\nmScc: ").append(BitSet2.asSet(s, inv)));
    return sb.toString();
  }

}
