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

package owl.automaton.symbolic;

import com.google.common.base.Preconditions;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import owl.automaton.Automaton;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.bdd.BddSet;
import owl.bdd.BddSetFactory;
import owl.logic.propositional.PropositionalFormula;

/**
 * Provides the Boolean operations on symbolic automata.
 *
 * <p>All of them are special cases of the deterministic product, which runs the operands
 * synchronously and combines their acceptance conditions by a propositional formula over their
 * indices. The counterpart on explicit automata is {@link owl.automaton.BooleanOperations}.
 */
public final class SymbolicBooleanOperations {

  private SymbolicBooleanOperations() {}

  /**
   * Computes the deterministic union of the given automata, whose acceptance condition is the
   * disjunction of the operands.
   *
   * @param automata
   *     the automata to combine, all complete and over the same atomic propositions
   * @return the deterministic union of the given automata
   * @throws IllegalArgumentException
   *     if an operand is not complete, if the operands disagree on the atomic propositions or on
   *     the factory, or if no automaton is given
   */
  public static SymbolicAutomaton<?> deterministicUnion(SymbolicAutomaton<?>... automata) {
    return deterministicUnion(List.of(automata));
  }

  /**
   * Computes the deterministic union of the given automata, whose acceptance condition is the
   * disjunction of the operands.
   *
   * @param automata
   *     the automata to combine, all complete and over the same atomic propositions
   * @return the deterministic union of the given automata
   * @throws IllegalArgumentException
   *     if an operand is not complete, if the operands disagree on the atomic propositions or on
   *     the factory, or if the list is empty
   */
  public static SymbolicAutomaton<?> deterministicUnion(
    List<? extends SymbolicAutomaton<?>> automata) {

    return deterministicProduct(
      PropositionalFormula.Disjunction.of(
        IntStream.range(0, automata.size())
          .mapToObj(PropositionalFormula.Variable::of)
          .toList()
      ), automata);
  }

  /**
   * Computes the intersection of the given automata, whose acceptance condition is the conjunction
   * of the operands.
   *
   * @param automata
   *     the automata to combine, all complete and over the same atomic propositions
   * @return the intersection of the given automata
   * @throws IllegalArgumentException
   *     if an operand is not complete, if the operands disagree on the atomic propositions or on
   *     the factory, or if no automaton is given
   */
  public static SymbolicAutomaton<?> intersection(SymbolicAutomaton<?>... automata) {
    return intersection(List.of(automata));
  }

  /**
   * Computes the intersection of the given automata, whose acceptance condition is the conjunction
   * of the operands.
   *
   * @param automata
   *     the automata to combine, all complete and over the same atomic propositions
   * @return the intersection of the given automata
   * @throws IllegalArgumentException
   *     if an operand is not complete, if the operands disagree on the atomic propositions or on
   *     the factory, or if the list is empty
   */
  public static SymbolicAutomaton<?> intersection(List<? extends SymbolicAutomaton<?>> automata) {
    return deterministicProduct(
      PropositionalFormula.Conjunction.of(
        IntStream.range(0, automata.size())
          .mapToObj(PropositionalFormula.Variable::of)
          .toList()
      ), automata);
  }

  /**
   * Computes the product of two automata that keeps the acceptance condition of the first one and
   * restricts its transitions by those of the second one.
   *
   * @param automaton1
   *     the automaton whose acceptance condition the product inherits
   * @param automaton2
   *     the automaton restricting the transitions of the first one
   * @return the structure product of the two automata
   * @throws IllegalArgumentException
   *     if an operand is not complete or if the operands disagree on the atomic propositions or on
   *     the factory
   */
  public static SymbolicAutomaton<?> deterministicStructureProduct(
    SymbolicAutomaton<?> automaton1, SymbolicAutomaton<?> automaton2
  ) {
    return deterministicProduct(
      PropositionalFormula.Variable.of(0),
      List.of(automaton1, automaton2)
    );
  }

  /**
   * Computes the product of the given automata that runs them synchronously and combines their
   * acceptance conditions by the given formula.
   *
   * <p>The variables of the formula refer to the operands by their position in the list, and the
   * colors of the operands are offset so that they stay disjoint in the product. The result is
   * only claimed to be deterministic when all of the operands are.
   *
   * @param automatonFormula
   *     the propositional formula combining the acceptance conditions of the operands
   * @param automata
   *     the automata to combine, all complete and over the same atomic propositions
   * @return the product of the given automata
   * @throws IllegalArgumentException
   *     if the formula refers to an operand that was not given, if the list is empty, if an operand
   *     is not complete, or if the operands disagree on the atomic propositions or on the factory
   */
  public static SymbolicAutomaton<?> deterministicProduct(
    PropositionalFormula<Integer> automatonFormula, List<? extends SymbolicAutomaton<?>> automata) {

    Preconditions.checkArgument(
      IntStream.range(0, automata.size())
        .boxed()
        .collect(Collectors.toSet())
        .containsAll(automatonFormula.variables())
    );

    Preconditions.checkArgument(!automata.isEmpty());

    for (SymbolicAutomaton<?> symbolicAutomaton : automata) {
      Preconditions.checkArgument(
        symbolicAutomaton.is(Automaton.Property.COMPLETE));
      Preconditions.checkArgument(
        symbolicAutomaton.atomicPropositions().equals(automata.get(0).atomicPropositions()));
      Preconditions.checkArgument(
        symbolicAutomaton.factory().equals(automata.get(0).factory()));
    }

    var allocationCombiner = new SequentialVariableAllocationCombiner(
      automata.stream().map(SymbolicAutomaton::variableAllocation).toList()
    );

    BddSetFactory bddSetFactory = automata.get(0).factory();

    BddSet productInitialStates = bddSetFactory.of(true);
    BddSet productTransitionRelation = bddSetFactory.of(true);

    for (SymbolicAutomaton<?> automaton : automata) {
      productInitialStates = productInitialStates.intersection(
        automaton.initialStates().relabel(
          i -> allocationCombiner.localToGlobal(i, automaton.variableAllocation())
        )
      );

      productTransitionRelation = productTransitionRelation.intersection(
        automaton.transitionRelation().relabel(
          i -> allocationCombiner.localToGlobal(i, automaton.variableAllocation())
        )
      );
    }

    var colourOffsets = new int[automata.size()];
    int currentOffset = 0;
    for (int i = 0; i < automata.size(); i++) {
      colourOffsets[i] = currentOffset;
      currentOffset += automata.get(i).acceptance().acceptanceSets();
    }
    var productAcceptance = EmersonLeiAcceptance.of(
      automatonFormula.substitute(
        automatonIndex -> automata.get(automatonIndex).acceptance().booleanExpression()
          .map(i -> colourOffsets[automatonIndex] + i)
      )
    );

    // TODO check semi-deterministic and limit-deterministic property
    Set<Automaton.Property> properties = EnumSet.of(Automaton.Property.COMPLETE);
    if (automata.stream().allMatch(automaton -> automaton.is(Automaton.Property.DETERMINISTIC))) {
      properties.add(Automaton.Property.DETERMINISTIC);
    }

    return SymbolicAutomaton.of(
      automata.get(0).atomicPropositions(),
      productInitialStates,
      productTransitionRelation,
      productAcceptance,
      allocationCombiner,
      properties
    );
  }
}
