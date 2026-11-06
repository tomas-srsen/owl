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

package owl.bdd;

import java.util.Collection;
import java.util.List;
import owl.ltl.BooleanConstant;
import owl.ltl.EquivalenceClass;
import owl.ltl.Formula;

/**
 * A factory for creating propositional equivalence classes for LTL formulas.
 *
 * <p>Since the set of atomic propositions is fixed at creation time, only formulas over these
 * atomic propositions can be converted. Obtain an instance through {@link
 * FactorySupplier#getEquivalenceClassFactory(java.util.List, Encoding)} or via {@link
 * Factories#eqFactory}. For example:
 *
 * <pre>{@code
 * EquivalenceClassFactory factory = FactorySupplier.defaultSupplier()
 *     .getEquivalenceClassFactory(List.of("p", "q"));
 * EquivalenceClass clazz = factory.of(LtlParser.parse("p U q", List.of("p", "q")).formula());
 * }</pre>
 */
public interface EquivalenceClassFactory {

  /**
   * Returns the atomic propositions that the formulas created by this factory may use.
   *
   * @return the atomic propositions of this factory
   */
  List<String> atomicPropositions();

  /**
   * Returns the equivalence class containing the given formula, creating it if it is not known yet.
   *
   * <p>The formula is expected to be in negation normal form, since negations are not translated:
   * only constants, literals, conjunctions, disjunctions and temporal operators are read. Temporal
   * operators that the factory has not seen yet are registered as further variables on demand.
   *
   * @param formula
   *     the formula to obtain the class of
   * @return the class containing {@code formula}
   */
  EquivalenceClass of(Formula formula);

  /**
   * Returns the equivalence class containing the given Boolean constant.
   *
   * @param value
   *     the truth value of the constant
   * @return the equivalence class of {@code true} or of {@code false}
   */
  default EquivalenceClass of(boolean value) {
    return of(BooleanConstant.of(value));
  }

  /**
   * Returns the equivalence class of the conjunction of the given classes; the conjunction of no
   * classes is {@code true}.
   *
   * @param classes
   *     the classes to conjoin
   * @return the class of the conjunction over {@code classes}
   * @throws IllegalArgumentException
   *     if one of the classes was created by a different factory
   */
  EquivalenceClass and(Collection<? extends EquivalenceClass> classes);

  /**
   * Returns the equivalence class of the disjunction of the given classes; the disjunction of no
   * classes is {@code false}.
   *
   * @param classes
   *     the classes to disjoin
   * @return the class of the disjunction over {@code classes}
   * @throws IllegalArgumentException
   *     if one of the classes was created by a different factory
   */
  EquivalenceClass or(Collection<? extends EquivalenceClass> classes);

  /**
   * Returns the encoding in which this factory represents the variables of the classes created by
   * {@link #of(owl.ltl.Formula)}.
   *
   * @return the encoding used by default
   */
  Encoding defaultEncoding();

  /**
   * Returns a factory whose classes use the given encoding by default.
   *
   * @param encoding
   *     the encoding the returned factory should use by default
   * @return a factory using {@code encoding} by default, which is this factory itself if it already
   *     does
   * @throws IllegalArgumentException
   *     if this factory uses {@link Encoding#AP_COMBINED} and {@code encoding} is {@link
   *     Encoding#AP_SEPARATE}, since a single-variable representation cannot be turned into one
   *     with separate variables
   */
  EquivalenceClassFactory withDefaultEncoding(Encoding encoding);

  /**
   * Specifies how the literals over the atomic propositions of an {@link EquivalenceClassFactory}
   * are turned into propositional variables.
   *
   * <p>Only the polarity of an atomic proposition is treated differently: {@link #AP_COMBINED}
   * represents an atomic proposition by a single variable and obtains the negated literal by
   * complementing the diagram, whereas {@link #AP_SEPARATE} gives both polarities a variable of
   * their own and can therefore no longer express that a literal and its negation exclude each
   * other. The temporal operators receive one variable each in both encodings. A class using
   * {@link #AP_SEPARATE} can be translated into {@link #AP_COMBINED} by {@link
   * owl.ltl.EquivalenceClass#encode}, the converse is impossible.
   */
  enum Encoding {
    /**
     * Encodes both polarities of a literal by a single variable, so that the diagram expresses
     * that a literal and its negation exclude each other.
     */
    AP_COMBINED,

    /**
     * Encodes both polarities of a literal by a variable of their own, so that the diagram treats
     * a variable and the variable of the negated literal as independent.
     */
    AP_SEPARATE
  }

  /**
   * Discards the caches of this factory that map formulas onto classes in order to release memory.
   *
   * <p>All classes handed out before remain valid, and so do the caches attached to them.
   */
  void clearCaches();
}
