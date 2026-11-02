/*
 * Copyright (C) 2021, 2022  (Salomon Sickert)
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

package owl.automaton.acceptance.transformer;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import owl.collections.ImmutableBitSet;
import owl.logic.propositional.PropositionalFormula;
import owl.logic.propositional.sat.Solver;

/**
 * Builds the Zielonka tree of an acceptance condition as a lazily expanded, shared directed acyclic
 * graph.
 *
 * <p>A node is a set of colors. The children of a node are the maximal models of the condition, or
 * of its negation once the node satisfies it, restricted to the colors of the node, which yields
 * the alternation between accepting and rejecting levels of the tree.
 *
 * <p>Nodes are sorted lexicographically so that the same condition always produces the same graph,
 * and every computed node is cached.
 */
public final class ZielonkaDag {

  private final PropositionalFormula<Integer> alpha;
  private final Map<ImmutableBitSet, List<ImmutableBitSet>> dag;

  /**
   * Creates the DAG for the given acceptance expression.
   *
   * @param alpha
   *     the Boolean expression over the acceptance set indices, typically {@link
   *     owl.automaton.acceptance.EmersonLeiAcceptance#booleanExpression()}
   */
  public ZielonkaDag(PropositionalFormula<Integer> alpha) {
    this.alpha = alpha;
    this.dag = new HashMap<>();
    this.dag.put(ImmutableBitSet.of(), List.of());
  }

  /**
   * Returns the acceptance expression the DAG was created for.
   *
   * @return the expression of the condition
   */
  public PropositionalFormula<Integer> alpha() {
    return alpha;
  }

  /**
   * Returns the children of the given node, computing and caching them on the first request.
   *
   * <p>The children are the maximal models of the condition or of its negation, according to
   * whether the node itself satisfies the condition, restricted to the colors of the node and
   * sorted lexicographically.
   *
   * @param node
   *     a set of acceptance set indices
   * @return the children of the node, each of which evaluates the condition opposite to the node;
   *     the empty set of colors has no children
   */
  public List<ImmutableBitSet> children(ImmutableBitSet node) {
    var children = dag.get(node);

    if (children != null) {
      return children;
    }

    // Invert acceptance condition (alpha) in order to obtain alternation in DAG.
    var maximalModels = Solver.DEFAULT_MAXIMAL_MODELS.maximalModels(
        alpha.evaluate(node) ? PropositionalFormula.Negation.of(alpha) : alpha, node);
    var maximalModelsAsImmutableBitSets = new ImmutableBitSet[maximalModels.size()];

    for (int i = 0, s = maximalModels.size(); i < s; i++) {
      maximalModelsAsImmutableBitSets[i] = ImmutableBitSet.copyOf(maximalModels.get(i));
    }

    assert Stream.of(maximalModelsAsImmutableBitSets)
        .allMatch(successor -> alpha.evaluate(node) != alpha.evaluate(successor));

    // Sort colour sets lexicographically. This ensures that we always compute
    // the same Zielonka dag for a given acceptance condition.
    Arrays.sort(maximalModelsAsImmutableBitSets);

    // Make immutable copy.
    var successors = List.of(maximalModelsAsImmutableBitSets);

    dag.put(node, successors);
    return successors;
  }
}
