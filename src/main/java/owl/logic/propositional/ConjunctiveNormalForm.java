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

package owl.logic.propositional;

import static owl.logic.propositional.PropositionalFormula.Conjunction;
import static owl.logic.propositional.PropositionalFormula.Disjunction;
import static owl.logic.propositional.PropositionalFormula.Negation;
import static owl.logic.propositional.PropositionalFormula.Variable;

import com.google.common.collect.ImmutableBiMap;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Clause form of a propositional formula, prepared for submission to a SAT solver.
 *
 * <p>The encoding is the structure-preserving one of Plaisted and Greenbaum: each conjunction and
 * disjunction of the negation normal form gets its own auxiliary variable, yielding a CNF that is
 * equisatisfiable with the original formula rather than equivalent to it. Original variables are
 * numbered {@code 1..n} according to {@link #variableMapping}, auxiliary variables occupy the range
 * described by {@link #tsetinVariablesLowerBound} and {@link #tsetinVariablesUpperBound}.
 */
public final class ConjunctiveNormalForm<V> {

  /**
   * Clause representation of the formula, holding one array of literals per clause.
   *
   * <p>A literal {@code i} denotes the variable with index {@code i} and a negative literal denotes
   * the negation of its absolute value. The original variables are numbered from {@code 1}
   * according to {@link #variableMapping} and the auxiliary variables lie in the range delimited by
   * {@link #tsetinVariablesLowerBound} and {@link #tsetinVariablesUpperBound}.
   *
   * <p>Unlike in the DIMACS format, the literals of a clause are not terminated by {@code 0}; the
   * split into clauses is carried by the enclosing list.
   */
  public final List<int[]> clauses;
  /**
   * Bijection between the variables of the encoded formula and the indices used in {@link
   * #clauses}.
   */
  public final ImmutableBiMap<V, Integer> variableMapping;
  /**
   * Inclusive lower bound of the indices of the auxiliary variables introduced by the encoding.
   */
  public final int tsetinVariablesLowerBound; // inclusive
  /**
   * Exclusive upper bound of the indices of the auxiliary variables introduced by the encoding.
   */
  public final int tsetinVariablesUpperBound; // exclusive

  /**
   * Constructs the clause form of the given formula, rewriting it into negation normal form
   * first.
   *
   * @param formula
   *     the formula to encode
   */
  public ConjunctiveNormalForm(PropositionalFormula<V> formula) {
    var temporaryMapping = new VariableMappingBuilder<>(formula);
    tsetinVariablesLowerBound = temporaryMapping.nextFreeVariable;
    clauses = encodeFormula(formula, temporaryMapping);
    tsetinVariablesUpperBound = temporaryMapping.nextFreeVariable;
    variableMapping = temporaryMapping.variables;
  }

  /**
   * Checks whether every clause is satisfied by the given assignment.
   *
   * <p>The bit at index {@code i-1} holds the value of the variable with index {@code i}, so the
   * assignment covers original as well as auxiliary variables.
   *
   * @return true if all clauses contain a literal that is satisfied
   */
  public boolean evaluate(BitSet assignment) {
    for (int[] clause : clauses) {
      boolean clauseValue = false;

      for (int literal : clause) {
        if (literal > 0) {
          clauseValue = assignment.get(literal - 1);
        } else {
          clauseValue = !assignment.get((-literal) - 1);
        }

        if (clauseValue) {
          break;
        }
      }

      if (!clauseValue) {
        return false;
      }
    }

    return true;
  }

  // Called T in source material.
  // Plaisted, D.A., Greenbaum, S.:
  // A structure-preserving clause form translation. J.Symb. Comput. 2(3), 293–304 (1986)
  private static <V> List<int[]> encodeFormula(
    PropositionalFormula<V> formula, VariableMappingBuilder<V> variableMapping) {

    var nnfFormula = formula.nnf();
    var cnfBuilder = new ArrayList<int[]>();

    if (nnfFormula instanceof Variable) {
      cnfBuilder.add(new int[]{ variableMapping.lookup(nnfFormula) });
    } else if (nnfFormula instanceof Negation<V> negation) {
      var variable = (Variable<V>) negation.operand();
      cnfBuilder.add(new int[]{ -variableMapping.lookup(variable) });
    } else if (nnfFormula instanceof Conjunction || nnfFormula instanceof Disjunction) {
      cnfBuilder.add(new int[]{ variableMapping.lookup(nnfFormula) });
      encodeFormula(nnfFormula, variableMapping, cnfBuilder);
    } else {
      assert false : "Unreachable.";
    }

    return List.copyOf(cnfBuilder);
  }

  // Called T_1 in source material.
  private static <V> void encodeFormula(
    PropositionalFormula<V> formula, VariableMappingBuilder<V> variableMapping, List<int[]> cnf) {

    if (formula instanceof Variable || formula instanceof Negation) {
      return;
    }

    // T_1_def
    if (formula instanceof Conjunction<V> conjunction) {
      int conjunctionVariable = variableMapping.lookup(conjunction);

      for (var conjunct : conjunction.conjuncts()) {
        cnf.add(new int[] { -conjunctionVariable, variableMapping.lookup(conjunct) });
      }

      for (var conjunct : conjunction.conjuncts()) {
        encodeFormula(conjunct, variableMapping, cnf);
      }
    } else {
      var disjunction = (Disjunction<V>) formula;
      int disjunctionVariable = variableMapping.lookup(disjunction);

      int s = disjunction.disjuncts().size();
      int[] clause = new int[s + 1];
      clause[0] = -disjunctionVariable;

      for (int i = 0; i < s; i++) {
        clause[i + 1] = variableMapping.lookup(disjunction.disjuncts().get(i));
      }

      cnf.add(clause);

      for (var disjunct : disjunction.disjuncts()) {
        encodeFormula(disjunct, variableMapping, cnf);
      }
    }
  }

  private static class VariableMappingBuilder<V> {

    private final ImmutableBiMap<V, Integer> variables;
    private final Map<Conjunction<V>, Integer> tseitinConjunctionVariables = new HashMap<>();
    private final Map<Disjunction<V>, Integer> tseitinDisjunctionVariables = new HashMap<>();

    private int nextFreeVariable;

    private VariableMappingBuilder(PropositionalFormula<V> formula) {
      var variables = new HashMap<V, Integer>();

      // Assign [v1, v2, ..., vn] -> [1, 2, ... n]
      formula.variables().forEach(variable -> {
        variables.put(variable, variables.size() + 1);
      });

      this.variables = ImmutableBiMap.copyOf(variables);
      nextFreeVariable = this.variables.size() + 1;
    }

    int lookup(PropositionalFormula<V> nnfFormula) {

      if (nnfFormula instanceof Conjunction<V> conjunction) {
        Integer oldVariable = tseitinConjunctionVariables
          .putIfAbsent(conjunction, nextFreeVariable);

        if (oldVariable == null) {
          int variable = nextFreeVariable;
          nextFreeVariable++;
          return variable;
        } else {
          return oldVariable;
        }
      }

      if (nnfFormula instanceof Disjunction<V> disjunction) {
        Integer oldVariable = tseitinDisjunctionVariables
          .putIfAbsent(disjunction, nextFreeVariable);

        if (oldVariable == null) {
          int variable = nextFreeVariable;
          nextFreeVariable++;
          return variable;
        } else {
          return oldVariable;
        }
      }

      Variable<V> variable = nnfFormula instanceof Negation<V> negation
        ? (Variable<V>) negation.operand()
        : (Variable<V>) nnfFormula;

      int variableId = variables.get(variable.variable());
      return nnfFormula instanceof Negation ? -variableId : variableId;
    }
  }

  /**
   * Prints the clauses and the variable mapping of this form under their names.
   *
   * @return this form as a string
   */
  @Override
  public String toString() {
    return "ConjunctiveNormalForm{clauses=" + clauses
      + ", variableMapping=" + variableMapping + '}';
  }
}
