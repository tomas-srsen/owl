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

package owl.automaton.acceptance.optimization;

import com.google.common.base.Preconditions;
import com.google.common.collect.Iterables;
import com.google.common.collect.Multimap;
import com.google.common.collect.Sets;
import com.google.common.collect.SortedSetMultimap;
import com.google.common.collect.TreeMultimap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.PrimitiveIterator;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.IntConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javax.annotation.Nonnegative;
import owl.automaton.AutomatonUtil;
import owl.automaton.MutableAutomaton;
import owl.automaton.acceptance.GeneralizedRabinAcceptance;
import owl.automaton.acceptance.GeneralizedRabinAcceptance.RabinPair;
import owl.automaton.algorithm.SccDecomposition;
import owl.automaton.edge.Edge;
import owl.collections.BitSet2;
import owl.collections.ImmutableBitSet;

/**
 * Provides the optimizations that remove redundant colors, pairs and implications from an automaton
 * with a (generalized) Rabin acceptance condition.
 *
 * <p>Every method rewrites the given automaton in place, and all but {@link #minimizeOverlap}
 * update the acceptance condition besides the colors of the edges. Most of them inspect only the
 * non-transient transitions of the automaton, so that the automaton should be cleared of dead
 * states beforehand; {@link AcceptanceOptimizations#transform} performs that step. The class is
 * not instantiable.
 */
public final class GeneralizedRabinAcceptanceOptimizations {
  private static final Logger logger = Logger.getLogger(GeneralizedRabinAcceptance.class.getName());

  private GeneralizedRabinAcceptanceOptimizations() {}

  /**
   * Removes the {@code Inf} sets that occur on every non-transient transition exactly when the
   * {@code Fin} set of their pair does not.
   *
   * <p>A run respecting the {@code Fin} constraint of the pair sees such an {@code Inf} set on all
   * but finitely many transitions, so the constraint it imposes is redundant.
   */
  public static <S> void removeComplementaryInfSets(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    GeneralizedRabinAcceptance acceptance = automaton.acceptance();

    var pairs = acceptance.pairs().stream()
      .filter(RabinPair::hasInfSet)
      .collect(Collectors.toCollection(ArrayList::new));
    var pairComplementaryInfSets = new ArrayList<BitSet>(pairs.size());

    for (RabinPair pair : pairs) {
      BitSet pairInfSets = new BitSet();
      pair.forEachInfSet(pairInfSets::set);
      pairComplementaryInfSets.add(pairInfSets);
    }

    AutomatonUtil.forEachNonTransientEdge(automaton, (state, edge) -> {
      ListIterator<RabinPair> iterator = pairs.listIterator();
      while (iterator.hasNext()) {
        int pairIndex = iterator.nextIndex();
        RabinPair pair = iterator.next();

        BitSet pairComplementary = pairComplementaryInfSets.get(pairIndex);
        assert !pairComplementary.isEmpty();
        boolean finEdge = edge.colours().contains(pair.finSet());

        for (int i = pairComplementary.nextSetBit(0); i >= 0;
             i = pairComplementary.nextSetBit(i + 1)) {
          if (finEdge == edge.colours().contains(i)) {
            pairComplementary.clear(i);
          }
        }

        if (pairComplementary.isEmpty()) {
          iterator.remove();
          pairComplementaryInfSets.remove(pairIndex);
        }
      }
    });

    BitSet indicesToRemove = new BitSet();
    pairComplementaryInfSets.forEach(indicesToRemove::or);

    if (indicesToRemove.isEmpty()) {
      return;
    }

    logger.log(Level.FINER, "Removing complementary indices {0}", indicesToRemove);

    AcceptanceOptimizations.removeAndRemapIndices(automaton, indicesToRemove);
    automaton.acceptance(acceptance.filter(indicesToRemove::get));
    assert automaton.acceptance().isWellFormedAutomaton(automaton);
  }

  /**
   * Removes the {@code Inf} sets that are implied by another {@code Inf} index of the same pair,
   * i.e., that occur on every non-transient transition on which that other index occurs.
   *
   * <p>A run that sees the implying index infinitely often also sees the implied one infinitely
   * often, so the implied constraint adds nothing to the pair.
   */
  public static <S> void minimizeEdgeImplications(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    GeneralizedRabinAcceptance acceptance = automaton.acceptance();
    int acceptanceSets = acceptance.acceptanceSets();

    // For each index, store which indices are implied by this index. First, we assume that
    // all pairs imply each other and successively refine this.
    BitSet defaultConsequent = new BitSet(acceptanceSets);
    defaultConsequent.set(0, acceptanceSets);
    BitSet[] impliesMap = new BitSet[acceptanceSets];
    Arrays.setAll(impliesMap, i -> BitSet2.copyOf(defaultConsequent));

    AutomatonUtil.forEachNonTransientEdge(automaton, (state, edge) -> edge.colours().forEach(
      (int index) -> {
        BitSet consequences = impliesMap[index];

        for (int i = consequences.nextSetBit(0);
             i >= 0;
             i = consequences.nextSetBit(i + 1)) {

          if (!edge.colours().contains(i)) {
            consequences.clear(i);
          }
        }
      }));

    if (logger.isLoggable(Level.FINER)) {
      StringBuilder builder = new StringBuilder(30 * impliesMap.length);
      builder.append("Implication map:");

      for (int index = 0; index < acceptanceSets; index++) {
        builder.append("\n  ").append(index).append(" => ");
        BitSet antecedent = impliesMap[index];
        for (int i = antecedent.nextSetBit(0); i >= 0; i = antecedent.nextSetBit(i + 1)) {
          if (index != i) {
            builder.append(i).append(' ');
          }
        }
      }

      logger.log(Level.FINER, builder.toString());
    }

    BitSet indicesToRemove = new BitSet();

    for (RabinPair pair : acceptance.pairs()) {
      pair.forEachInfSet(index -> {
        if (indicesToRemove.get(index)) {
          // Avoid removing both sides of a bi-implication
          return;
        }

        BitSet consequences = impliesMap[index];
        for (int consequenceIndex = consequences.nextSetBit(0); consequenceIndex >= 0;
             consequenceIndex = consequences.nextSetBit(consequenceIndex + 1)) {
          if (consequenceIndex != index && !indicesToRemove.get(consequenceIndex) && pair
            .isInfinite(consequenceIndex)) {
            indicesToRemove.set(consequenceIndex);
          }
        }
      });
    }

    logger.log(Level.FINEST, "Implication removal: {0}", indicesToRemove);

    AcceptanceOptimizations.removeAndRemapIndices(automaton, indicesToRemove);
    automaton.acceptance(acceptance.filter(indicesToRemove::get));
    assert automaton.acceptance().isWellFormedAutomaton(automaton);
  }

  /**
   * Merges the pairs with {@code Inf} sets that are active in disjoint strongly connected
   * components, remapping the colors of the merged pairs onto those of a representative pair with
   * at least as many {@code Inf} sets.
   *
   * <p>Since no component sees colors of two merged pairs, they never constrain the same run and
   * may share the colors of the representative. The merged pairs remain in the acceptance
   * condition, with indices that no transition uses anymore; the later optimizations of the
   * default schedule remove them.
   */
  public static <S> void minimizeMergePairs(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    List<RabinPair> pairs = automaton.acceptance().pairs().stream()
      .filter(RabinPair::hasInfSet)
      .toList();

    if (pairs.isEmpty()) {
      return;
    }

    SortedMap<RabinPair, BitSet> pairActiveSccs = new TreeMap<>();
    List<Set<S>> elements = SccDecomposition.of(automaton).sccsWithoutTransient();

    for (int i = 0, s = elements.size(); i < s; i++) {
      ImmutableBitSet indices = AutomatonUtil.getAcceptanceSets(automaton, elements.get(i));
      for (RabinPair pair : pairs) {
        if (pair.contains(indices)) {
          pairActiveSccs.computeIfAbsent(pair, k -> new BitSet()).set(i);
        }
      }
    }

    List<MergeClass> mergeClasses = new ArrayList<>(pairs.size());
    pairActiveSccs.forEach((pair, activeSccs) ->
      mergeClasses.add(new MergeClass(pair, activeSccs)));

    while (true) {
      boolean someMerge = false;
      for (MergeClass mergeClass : mergeClasses) {
        someMerge = mergeClasses.removeIf(mergeClass::tryMerge);

        // Modification to list - restart
        if (someMerge) {
          break;
        }
      }

      if (!someMerge) {
        break;
      }
    }

    Map<Integer, BitSet> remapping = new HashMap<>();

    for (MergeClass aClass : mergeClasses) {
      if (aClass.pairs.size() == 1) {
        Iterables.getOnlyElement(aClass.pairs).forEachIndex(index ->
          remapping.put(index, BitSet2.of(index)));
      }

      @Nonnegative
      int representativeFin = aClass.representativeFin;
      BitSet representativeInf = aClass.representativeInf;
      int representativeInfCount = representativeInf.cardinality();

      for (RabinPair mergedPair : aClass.pairs) {
        assert mergedPair.hasInfSet();
        remapping.put(mergedPair.finSet(), BitSet2.of(representativeFin));

        int mergedInfiniteCount = mergedPair.infSetCount();
        assert mergedInfiniteCount <= representativeInfCount;
        PrimitiveIterator.OfInt infIterator = representativeInf.stream().iterator();

        for (int infiniteNumber = 0; infiniteNumber < mergedInfiniteCount - 1; infiniteNumber++) {
          remapping.put(mergedPair.infSet(infiniteNumber),
            BitSet2.of(infIterator.nextInt()));
        }

        int finalIndex = mergedPair.infSet(mergedInfiniteCount - 1);
        BitSet finalSet = new BitSet();
        infIterator.forEachRemaining((IntConsumer) finalSet::set);
        assert !finalSet.isEmpty();
        remapping.put(finalIndex, finalSet);
      }
    }

    if (logger.isLoggable(Level.FINER)) {
      logger.log(Level.FINER, "Merge classes {0}, indices {1}",
        new Object[] {mergeClasses.stream()
          .filter(mergeClass -> mergeClass.pairs.size() > 1)
          .toList(), remapping});
    }

    automaton.updateEdges((state, edge) -> {
      BitSet newAcceptance = new BitSet();

      edge.colours().forEach((int index) -> {
        BitSet indexRemapping = remapping.get(index);
        if (indexRemapping == null) {
          newAcceptance.set(index);
        } else {
          newAcceptance.or(indexRemapping);
        }
      });

      return Edge.of(edge.successor(), newAcceptance);
    });

    // Delete the now superfluous indices
    BitSet indicesToRemove = new BitSet();
    remapping.values().forEach(indicesToRemove::andNot);
    AcceptanceOptimizations.removeAndRemapIndices(automaton, indicesToRemove);
    automaton.acceptance(automaton.acceptance().filter(indicesToRemove::get));
    assert automaton.acceptance().isWellFormedAutomaton(automaton);
  }

  /**
   * Removes the {@code Inf} colors of a pair from every transition that also carries its {@code
   * Fin} color.
   *
   * <p>A run visiting such a transition infinitely often violates the {@code Fin} constraint of
   * the pair anyway, so the {@code Inf} marks on these transitions are irrelevant.
   */
  public static <S> void minimizeOverlap(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    GeneralizedRabinAcceptance acceptance = automaton.acceptance();
    List<RabinPair> pairs = acceptance.pairs().stream()
      .filter(RabinPair::hasInfSet).toList();

    if (pairs.isEmpty()) {
      return;
    }

    automaton.updateEdges((state, edge) -> {
      if (edge.colours().isEmpty()) {
        return edge;
      }

      int overlapIndex = -1;
      for (int index = 0; index < pairs.size(); index++) {
        RabinPair pair = pairs.get(index);
        if (edge.colours().contains(pair.finSet()) && pair.containsInfinite(edge)) {
          overlapIndex = index;
          break;
        }
      }

      if (overlapIndex == -1) {
        return edge;
      }

      BitSet modifiedAcceptance = BitSet2.copyOf(edge.colours());
      pairs.get(overlapIndex).forEachInfSet(modifiedAcceptance::clear);

      for (int index = overlapIndex + 1; index < pairs.size(); index++) {
        RabinPair pair = pairs.get(index);
        if (edge.colours().contains(pair.finSet()) && pair.containsInfinite(edge)) {
          pair.forEachInfSet(modifiedAcceptance::clear);
        }
      }

      return Edge.of(edge.successor(), modifiedAcceptance);
    });
  }

  /**
   * Removes the pairs that only accept when another pair of the condition accepts as well.
   *
   * <p>Within a single strongly connected component, where two pairs may imply each other without
   * either being redundant, only the {@code Inf} colors of such a pair are removed from the
   * transitions.
   */
  public static <S> void minimizePairImplications(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    GeneralizedRabinAcceptance acceptance = automaton.acceptance();
    int acceptanceSets = acceptance.acceptanceSets();
    List<RabinPair> pairs = new ArrayList<>(acceptance.pairs());
    List<Set<S>> sccs = SccDecomposition.of(automaton).sccsWithoutTransient();
    List<SortedSetMultimap<RabinPair, RabinPair>> sccImplicationList = new ArrayList<>(sccs.size());

    StringBuilder logBuilder = logger.isLoggable(Level.FINEST)
      ? new StringBuilder(200 + sccs.size() * 50) : null;
    if (logBuilder != null) {
      logBuilder.append("Implications:");
    }

    BitSet defaultConsequent = new BitSet(acceptanceSets);
    defaultConsequent.set(0, acceptanceSets);
    BitSet[] impliesMap = new BitSet[acceptanceSets];

    for (int sccIndex = 0; sccIndex < sccs.size(); sccIndex++) {
      Set<S> scc = sccs.get(sccIndex);
      Arrays.setAll(impliesMap, i -> BitSet2.copyOf(defaultConsequent));

      // Build implication matrix on this SCC, including vacuous implications (!)
      for (S state : scc) {
        for (Edge<S> edge : automaton.edges(state)) {
          if (!scc.contains(edge.successor())) {
            continue;
          }

          edge.colours().forEach((int index) -> {
            var consequent = impliesMap[index];

            for (int i = consequent.nextSetBit(0);
                 i >= 0;
                 i = consequent.nextSetBit(i + 1)) {

              if (!edge.colours().contains(i)) {
                consequent.clear(i);
              }
            }
          });
        }
      }

      SortedSetMultimap<RabinPair, RabinPair> sccImplications = TreeMultimap.create();

      // Search for pairs where one implies the other (in terms of acceptance)
      for (RabinPair antecedent : pairs) {
        for (RabinPair consequent : pairs) {
          if (antecedent.equals(consequent)) {
            continue;
          }

          // The consequent's Fin set has to be smaller than the antecedents, i.e. it has
          // to be implied by the antecedent's Fin set.
          if (!impliesMap[consequent.finSet()].get(antecedent.finSet())) {
            continue;
          }

          boolean infImplied = true;
          if (consequent.hasInfSet()) {
            // For each Inf set of the consequent, we have to find a corresponding Inf set in the
            // antecedent.
            int consequentInfIndices = consequent.infSetCount();
            int antecedentInfIndices = antecedent.infSetCount();
            for (int consequentNumber = 0; consequentNumber < consequentInfIndices;
                 consequentNumber++) {
              boolean foundImplication = false;
              int consequentIndex = consequent.infSet(consequentNumber);
              for (int antecedentNumber = 0; antecedentNumber < antecedentInfIndices;
                   antecedentNumber++) {
                int antecedentIndex = antecedent.infSet(antecedentNumber);
                if (impliesMap[antecedentIndex].get(consequentIndex)) {
                  foundImplication = true;
                  break;
                }
              }
              if (!foundImplication) {
                infImplied = false;
                break;
              }
            }
          } else {
            // If the consequent has no Inf set but the antecedent has some, there can be no
            // implication
            infImplied = !antecedent.hasInfSet();
          }
          if (infImplied) {
            sccImplications.put(antecedent, consequent);
          }
        }
      }
      sccImplicationList.add(sccImplications);

      if (logBuilder != null) {
        logBuilder.append("\n ").append(sccIndex).append(" - ").append(sccs.get(sccIndex))
          .append("\n  Indices:");

        for (int i = 0; i < acceptanceSets; i++) {
          int index = i;
          logBuilder.append("\n   ").append(index).append(" => ");
          impliesMap[index].stream().forEach(otherIndex -> {
            if (index != otherIndex) {
              logBuilder.append(otherIndex).append(' ');
            }
          });
        }

        logBuilder.append("\n  Pairs:");
        if (sccImplications.isEmpty()) {
          logBuilder.append("\n   ").append("None");
        } else {
          sccImplications.asMap().forEach((pair, consequences) ->
            logBuilder.append("\n   ").append(pair).append(" => ").append(consequences));
        }
      }
    }

    Set<RabinPair> toRemove = new HashSet<>();

    // See if we can find for each SCC a pair which is implied by this one - then this pair is
    // completely superfluous
    pairs.stream()
      .filter(pair -> sccImplicationList.stream()
        .allMatch(sccImplications -> sccImplications.get(pair)
          .stream().anyMatch(consequent -> !toRemove.contains(consequent))))
      .forEach(toRemove::add);

    List<Set<RabinPair>> pairsToRemoveInSccs = new ArrayList<>(sccs.size());
    for (int sccIndex = 0; sccIndex < sccs.size(); sccIndex++) {
      Multimap<RabinPair, RabinPair> sccImplications =
        sccImplicationList.get(sccIndex);
      Set<RabinPair> toRemoveInScc =
        new HashSet<>(sccImplications.keySet().size());

      // Find pairs to remove in this SCC
      sccImplications.forEach((antecedent, consequent) -> {
        // See if we find any pair which accepts more than this pair
        if (!toRemove.contains(antecedent) && !toRemove.contains(consequent)
          && !toRemoveInScc.contains(consequent)) {
          toRemoveInScc.add(antecedent);
        }
      });

      pairsToRemoveInSccs.add(toRemoveInScc);
    }

    if (logBuilder != null) {
      logBuilder.append("\nRemovals:\n  Global: ").append(toRemove);
      for (int sccIndex = 0; sccIndex < sccs.size(); sccIndex++) {
        logBuilder.append("\n  ").append(sccIndex).append(": ")
          .append(pairsToRemoveInSccs.get(sccIndex));
      }
      logger.log(Level.FINEST, logBuilder.toString());
    }

    for (int sccIndex = 0; sccIndex < sccs.size(); sccIndex++) {
      Set<S> scc = sccs.get(sccIndex);
      Set<RabinPair> pairsToRemoveInScc = pairsToRemoveInSccs.get(sccIndex);
      if (pairsToRemoveInScc.isEmpty()) {
        continue;
      }
      // In the case of SCC implication, we can only remove the Inf sets. Consider, for example,
      // a single state SCC with a single transition and acceptance Fin(0) | Fin(1). Even though
      // the pairs (trivially) imply each other on this SCC, we can't remove either index.
      BitSet indicesToRemoveInScc = new BitSet();
      pairsToRemoveInScc.forEach(pair -> pair.forEachInfSet(indicesToRemoveInScc::set));
      AcceptanceOptimizations.removeIndices(automaton, scc, indicesToRemoveInScc);
    }

    BitSet indicesToRemove = new BitSet();
    toRemove.forEach(pair -> pair.forEachIndex(indicesToRemove::set));

    AcceptanceOptimizations.removeAndRemapIndices(automaton, indicesToRemove);
    automaton.acceptance(acceptance.filter(indicesToRemove::get));
    assert automaton.acceptance().isWellFormedAutomaton(automaton);
  }

  /**
   * Removes the colors that are irrelevant on the strongly connected components that cannot
   * satisfy them, and the pairs that cannot accept at all.
   *
   * <p>Within a component, the colors of a pair are dropped when the component is missing one of
   * its {@code Inf} sets, and its {@code Fin} color on the components that contain one of its
   * {@code Inf} sets but not its {@code Fin} set. A component that trivially accepts, because it
   * never sees the {@code Fin} set of a pair without {@code Inf} sets, has all its other colors
   * removed. A pair whose {@code Fin} set occurs on every non-transient transition, or of which an
   * {@code Inf} set never occurs, is removed from the condition.
   */
  public static <S> void minimizeSccIrrelevant(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    var acceptance = automaton.acceptance();
    var finOnlyPairs = acceptance.pairs().stream()
      .filter(x -> !x.hasInfSet()).toList();

    for (Set<S> scc : SccDecomposition.of(automaton).sccsWithoutTransient()) {
      ImmutableBitSet indicesInScc = AutomatonUtil.getAcceptanceSets(automaton, scc);
      BitSet indicesToRemove = new BitSet();

      for (RabinPair pair : acceptance.pairs()) {
        boolean finOccurring = indicesInScc.contains(pair.finSet());
        boolean infOccurring = false;
        boolean impossibleIndexFound = false;

        for (int number = 0; number < pair.infSetCount()
          && !(impossibleIndexFound && infOccurring); number++) {
          if (indicesInScc.contains(pair.infSet(number))) {
            infOccurring = true;
          } else {
            impossibleIndexFound = true;
          }
        }

        if (infOccurring || finOccurring) {
          if (impossibleIndexFound) {
            pair.forEachIndex(indicesToRemove::set);
          }

          if (!finOccurring) {
            indicesToRemove.set(pair.finSet());
          }
        }
      }

      BitSet indicesInSccBitSet = indicesInScc.copyInto(new BitSet());

      finOnlyPairs.stream()
        .filter(pair -> !indicesInScc.contains(pair.finSet()))
        .findAny()
        .ifPresent(pair -> {
          indicesInSccBitSet.clear(pair.finSet());
          AcceptanceOptimizations.removeIndices(automaton, scc, indicesInSccBitSet);
        });

      AcceptanceOptimizations.removeIndices(automaton, scc, indicesToRemove);
    }

    BitSet indicesOnEveryEdge = new BitSet();
    indicesOnEveryEdge.set(0, acceptance.acceptanceSets());
    BitSet occurringIndices = new BitSet();

    AutomatonUtil.forEachNonTransientEdge(automaton, (state, edge) -> {
      edge.colours().copyInto(occurringIndices);
      indicesOnEveryEdge.and(edge.colours().copyInto(new BitSet()));
    });

    Set<RabinPair> impossiblePairs = new HashSet<>();

    for (RabinPair pair : acceptance.pairs()) {
      if (indicesOnEveryEdge.get(pair.finSet())) {
        impossiblePairs.add(pair);
        continue;
      }

      boolean anyInfOccurring = false;
      boolean impossibleInfFound = false;

      for (int i = 0; i < pair.infSetCount() && (!anyInfOccurring || !impossibleInfFound); i++) {
        int infiniteIndex = pair.infSet(i);
        if (occurringIndices.get(infiniteIndex)) {
          anyInfOccurring = true;
        } else {
          impossibleInfFound = true;
          impossiblePairs.add(pair);
        }
      }
    }

    logger.log(Level.FINER, "Removing impossible pairs {0}", new Object[] {impossiblePairs});

    BitSet indicesToRemove = new BitSet();
    impossiblePairs.forEach(pair -> pair.forEachIndex(indicesToRemove::set));

    AcceptanceOptimizations.removeAndRemapIndices(automaton, indicesToRemove);
    automaton.updateAcceptance(x -> x.filter(indicesToRemove::get));
    assert automaton.acceptance().isWellFormedAutomaton(automaton);
  }

  /**
   * Merges the Büchi-type pairs of the condition, i.e., the pairs with a single {@code Inf} set
   * whose {@code Fin} set no transition uses, into one of them.
   *
   * <p>Such a pair amounts to a Büchi condition on its {@code Inf} set, so several of them may
   * share a single color: the {@code Inf} colors of the merged pairs are remapped onto the one of
   * the representative pair, and the merged pairs are removed from the acceptance condition.
   *
   * @param automaton
   *     the automaton to optimize
   */
  public static <S> void mergeBuchiTypePairs(
    MutableAutomaton<S, GeneralizedRabinAcceptance> automaton) {
    ImmutableBitSet colours = AutomatonUtil.getAcceptanceSets(automaton);
    List<RabinPair> buchiTypePairs = automaton.acceptance().pairs().stream()
      .filter(x -> x.infSetCount() == 1 && !colours.contains(x.finSet()))
      .toList();

    if (buchiTypePairs.size() < 2) {
      return;
    }

    // Select one Rabin pair and mark everything else to be removed.
    var pairsIterator = buchiTypePairs.iterator();
    var representativePair = pairsIterator.next();
    var indicesToRemoveFin = new BitSet();
    var indicesToRemoveInf = new BitSet();

    pairsIterator.forEachRemaining(x -> {
      indicesToRemoveFin.set(x.finSet());
      indicesToRemoveInf.set(x.infSet());
    });

    // Remap Rabin pairs to be removed to the representativePair.
    automaton.updateEdges((state, edge) ->
      edge.mapAcceptance(x -> {
        Preconditions.checkState(!indicesToRemoveFin.get(x));
        return indicesToRemoveInf.get(x) ? representativePair.infSet() : x;
      }));

    // Remap and update acceptance condition.
    var indicesToRemove = new BitSet();
    indicesToRemoveFin.stream().forEach(indicesToRemove::set);
    indicesToRemoveInf.stream().forEach(indicesToRemove::set);
    AcceptanceOptimizations.removeAndRemapIndices(automaton, indicesToRemove);
    automaton.updateAcceptance(x -> x.filter(indicesToRemove::get));
    assert automaton.acceptance().isWellFormedAutomaton(automaton);
  }

  private static final class MergeClass {
    final BitSet activeSccIndices;
    final SortedSet<RabinPair> pairs;

    @Nonnegative
    final int representativeFin;
    final BitSet representativeInf;

    MergeClass(RabinPair pair, BitSet activeIndices) {
      this.pairs = new TreeSet<>();
      this.pairs.add(pair);
      this.activeSccIndices = BitSet2.copyOf(activeIndices);
      representativeFin = pair.finSet();
      representativeInf = new BitSet();
      pair.forEachInfSet(representativeInf::set);
    }

    @Override
    public String toString() {
      return String.format("%s (%s)", pairs, activeSccIndices);
    }

    boolean tryMerge(MergeClass other) {
      if (this.equals(other)) {
        return false;
      }

      assert Sets.intersection(pairs, other.pairs).isEmpty();

      if (activeSccIndices.intersects(other.activeSccIndices)) {
        return false;
      }

      if (representativeInf.cardinality() < other.representativeInf.cardinality()) {
        return false;
      }

      assert other.pairs.stream().allMatch(pair ->
        pair.infSetCount() <= representativeInf.cardinality());

      this.activeSccIndices.or(other.activeSccIndices);
      this.pairs.addAll(other.pairs);
      return true;
    }
  }
}
