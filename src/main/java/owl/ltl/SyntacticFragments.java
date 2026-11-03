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

package owl.ltl;

import com.google.auto.value.AutoValue;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Classifies a formula according to its position in the Chrobak hierarchy and recognizes the
 * syntactic patterns that admit a cheaper translation.
 *
 * <p>A {@link FormulaClass} is a pair of a {@link Type} and a level. The operators {@code F},
 * {@code M}, and {@code U} preserve a sigma class and otherwise yield the sigma class of the next
 * level; dually, {@code G}, {@code R}, and {@code W} preserve a pi class and otherwise yield the pi
 * class of the next level. Boolean operators, literals, and the next-time operator yield the least
 * upper bound of the classes of their operands. Classification requires negation normal form, and
 * {@link FormulaClass#classify} rejects every other input.
 */
public final class SyntacticFragments {

  // Safety-, CoSafety-, and derived LTL fragments

  /**
   * The delta-0 class, i.e., the formulas built from literals, Boolean operators, and the next-time
   * operator; their truth value is determined by a finite prefix.
   */
  public static final FormulaClass DELTA_0 = FormulaClass.of(Type.DELTA, 0);

  /**
   * The sigma-1 class, i.e., the co-safety formulas.
   */
  public static final FormulaClass SIGMA_1 = FormulaClass.of(Type.SIGMA, 1);

  /**
   * The pi-1 class, i.e., the safety formulas.
   */
  public static final FormulaClass PI_1 = FormulaClass.of(Type.PI, 1);

  /**
   * The delta-1 class, i.e., the least class containing both the sigma-1 and the pi-1 class.
   */
  public static final FormulaClass DELTA_1 = FormulaClass.of(Type.DELTA, 1);

  /**
   * The sigma-2 class, i.e., the class a formula reaches when the classification according to
   * {@link FormulaClass#classify} ends at a sigma class of level two, for example {@code F (G a |
   * F b)}. The dual example, {@code G (F a & G b)}, lies in the {@link #PI_2 pi-2} class.
   */
  public static final FormulaClass SIGMA_2 = FormulaClass.of(Type.SIGMA, 2);

  /**
   * The pi-2 class, i.e., the class a formula reaches when the classification according to
   * {@link FormulaClass#classify} ends at a pi class of level two, for example {@code G (F a &
   * G b)}. The dual example, {@code F (G a | F b)}, lies in the {@link #SIGMA_2 sigma-2} class.
   */
  public static final FormulaClass PI_2 = FormulaClass.of(Type.PI, 2);

  /**
   * The delta-2 class, i.e., the least class containing both the sigma-2 and the pi-2 class.
   */
  public static final FormulaClass DELTA_2 = FormulaClass.of(Type.DELTA, 2);

  private SyntacticFragments() {}

  /**
   * Tests whether the formula is finite and contains no {@code X} operator, i.e., whether its truth
   * value is determined by a single position.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula is a single-step formula
   */
  public static boolean isSingleStep(Formula formula) {
    return isFinite(formula) && formula.subformulas(XOperator.class).isEmpty();
  }

  /**
   * Tests whether the formula is finite, i.e., whether it lies in the delta-0 class and is
   * therefore determined by a finite prefix.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula is finite
   */
  public static boolean isFinite(Formula formula) {
    return DELTA_0.contains(formula);
  }

  /**
   * Tests whether every formula in the support of the given equivalence class is finite.
   *
   * @param clazz
   *     the equivalence class to test
   * @return true if every formula in the support of the class is finite
   */
  public static boolean isFinite(EquivalenceClass clazz) {
    for (var formula : clazz.support(false)) {
      if (formula instanceof Literal) {
        continue;
      }

      assert formula instanceof Formula.TemporalOperator;
      if (!isFinite(formula)) {
        return false;
      }
    }

    return true;
  }

  /**
   * Tests whether the formula is co-safety, i.e., whether it lies in the sigma-1 class.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula is co-safety
   */
  public static boolean isCoSafety(Formula formula) {
    return SIGMA_1.contains(formula);
  }

  /**
   * Tests whether every formula in the support of the given equivalence class is co-safety.
   *
   * @param clazz
   *     the equivalence class to test
   * @return true if every formula in the support of the class is co-safety
   */
  public static boolean isCoSafety(EquivalenceClass clazz) {
    for (var formula : clazz.support(false)) {
      if (formula instanceof Literal) {
        continue;
      }

      assert formula instanceof Formula.TemporalOperator;
      if (!isCoSafety(formula)) {
        return false;
      }
    }

    return true;
  }

  /**
   * Tests whether the formula is safety, i.e., whether it lies in the pi-1 class.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula is safety
   */
  public static boolean isSafety(Formula formula) {
    return PI_1.contains(formula);
  }

  /**
   * Tests whether every formula in the support of the given equivalence class is safety.
   *
   * @param clazz
   *     the equivalence class to test
   * @return true if every formula in the support of the class is safety
   */
  public static boolean isSafety(EquivalenceClass clazz) {
    for (var formula : clazz.support(false)) {
      if (formula instanceof Literal) {
        continue;
      }

      assert formula instanceof Formula.TemporalOperator;
      if (!isSafety(formula)) {
        return false;
      }
    }

    return true;
  }

  /**
   * Tests whether the formula is of the form {@code G F phi} such that {@code F phi} is co-safety,
   * for example {@code G F a}.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula matches the pattern
   */
  public static boolean isGfCoSafety(Formula formula) {
    if (formula instanceof GOperator) {
      Formula unwrapped = ((GOperator) formula).operand();
      return unwrapped instanceof FOperator && isCoSafety(unwrapped);
    }

    return false;
  }

  /**
   * Tests whether the formula is of the form {@code G phi} with a co-safety formula {@code phi}.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula matches the pattern
   */
  public static boolean isGCoSafety(Formula formula) {
    if (formula instanceof GOperator) {
      Formula unwrapped = ((GOperator) formula).operand();
      return isCoSafety(unwrapped);
    }

    return false;
  }

  /**
   * Tests whether the formula is of the form {@code F G phi} such that {@code G phi} is safety, for
   * example {@code F G a}.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula matches the pattern
   */
  public static boolean isFgSafety(Formula formula) {
    if (formula instanceof FOperator) {
      Formula unwrapped = ((FOperator) formula).operand();
      return unwrapped instanceof GOperator && isSafety(unwrapped);
    }

    return false;
  }

  /**
   * Tests whether the formula is of the form {@code F phi} with a safety formula {@code phi}.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula matches the pattern
   */
  public static boolean isFSafety(Formula formula) {
    if (formula instanceof FOperator) {
      Formula unwrapped = ((FOperator) formula).operand();
      return isSafety(unwrapped);
    }

    return false;
  }

  /**
   * Tests whether the formula lies in the {@link #SIGMA_2 sigma-2} class.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula lies in the sigma-2 class
   */
  public static boolean isCoSafetySafety(Formula formula) {
    return SIGMA_2.contains(formula);
  }

  /**
   * Tests whether the formula lies in the {@link #PI_2 pi-2} class.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula lies in the pi-2 class
   */
  public static boolean isSafetyCoSafety(Formula formula) {
    return PI_2.contains(formula);
  }

  /**
   * The kind of a class in the Chrobak hierarchy. The sigma classes are closed under the least
   * fixpoint operators, the pi classes under the greatest fixpoint operators, and the delta class
   * of a level is the least class containing the sigma and the pi class of that level.
   */
  public enum Type {
    /**
     * The kind of the classes closed under the least fixpoint operators.
     */
    SIGMA,

    /**
     * The kind of the classes combining the sigma and the pi class of one level.
     */
    DELTA,

    /**
     * The kind of the classes closed under the greatest fixpoint operators.
     */
    PI
  }

  /**
   * A class of the Chrobak hierarchy, given by its type and its level. The classes are ordered by
   * {@link #lessOrEquals}: a class contains every formula whose own class is smaller.
   */
  @AutoValue
  public abstract static class FormulaClass {
    /**
     * Returns the kind of this class.
     *
     * @return the sigma, delta, or pi kind of this class
     */
    public abstract Type type();

    /**
     * Returns the level of this class in the Chrobak hierarchy.
     *
     * @return the level of this class, starting at zero
     */
    public abstract int level();

    /**
     * Creates the class of the given kind and level.
     *
     * @param type
     *     the kind of the class
     * @param level
     *     the level in the hierarchy
     * @return the class of the given kind and level
     */
    public static FormulaClass of(Type type, int level) {
      return new AutoValue_SyntacticFragments_FormulaClass(type, level);
    }

    /**
     * Computes the smallest class containing the given formula.
     *
     * @param formula
     *     the formula to classify, in negation normal form
     * @return the class of the formula
     * @throws IllegalArgumentException
     *     if the formula contains a {@link Biconditional} or a {@link Negation} and is therefore
     *     not in negation normal form
     */
    public static FormulaClass classify(Formula formula) {
      if (formula instanceof Biconditional || formula instanceof Negation) {
        throw new IllegalArgumentException("Formula not in negation normal form.");
      }

      var childrenClass = leastUpperBound(formula.operands.stream()
        .map(FormulaClass::classify)
        .collect(Collectors.toList()));

      if (formula instanceof FOperator
        || formula instanceof MOperator
        || formula instanceof UOperator) {

        if (childrenClass.type() == Type.SIGMA) {
          return childrenClass;
        }

        return of(Type.SIGMA, childrenClass.level() + 1);
      }

      if (formula instanceof GOperator
        || formula instanceof ROperator
        || formula instanceof WOperator) {

        if (childrenClass.type() == Type.PI) {
          return childrenClass;
        }

        return of(Type.PI, childrenClass.level() + 1);
      }

      assert formula instanceof BooleanConstant
        || formula instanceof Conjunction
        || formula instanceof Disjunction
        || formula instanceof Literal
        || formula instanceof XOperator;

      return childrenClass;
    }

    /**
     * Computes the least class containing all the given classes.
     *
     * @param list
     *     the classes to combine
     * @return the least upper bound, or {@link #DELTA_0} for an empty list
     */
    public static FormulaClass leastUpperBound(List<FormulaClass> list) {
      switch (list.size()) {
        case 0:
          return DELTA_0;

        case 1:
          return list.get(0);

        default:
          var lub = DELTA_0;

          for (var element : list) {
            lub = lub.leastUpperBound(element);
          }

          return lub;
      }
    }

    /**
     * Tests whether the given formula lies in this class.
     *
     * @param formula
     *     the formula to test
     * @return true if the formula lies in this class, false if it lies above it or is not in
     *     negation normal form
     */
    public boolean contains(Formula formula) {
      try {
        return FormulaClass.classify(formula).lessOrEquals(this);
      } catch (IllegalArgumentException ex) {
        return false;
      }
    }

    /**
     * Tests whether the formula of the given input lies in this class.
     *
     * @param formula
     *     the input to test
     * @return true if the formula lies in this class
     */
    public boolean contains(LabelledFormula formula) {
      return contains(formula.formula());
    }

    /**
     * Computes the least class containing this class and the given one. The sigma and the pi class
     * of the same level combine into the delta class of that level.
     *
     * @param that
     *     the class to combine with
     * @return the least upper bound of the two classes
     */
    public FormulaClass leastUpperBound(FormulaClass that) {
      if (this.lessOrEquals(that)) {
        return that;
      }

      if (that.lessOrEquals(this)) {
        return this;
      }

      assert this.level() == that.level();
      assert this.type() != that.type();
      assert this.type() != Type.DELTA;
      assert that.type() != Type.DELTA;

      return FormulaClass.of(Type.DELTA, this.level());
    }

    /**
     * Tests whether this class is contained in the given one. A class of a lower level is always
     * contained, and a class of the same level is contained in the delta class of that level.
     *
     * @param that
     *     the class to compare to
     * @return true if this class is smaller than or equal to the given class
     */
    public boolean lessOrEquals(FormulaClass that) {
      if (this.level() < that.level()) {
        return true;
      }

      if (this.level() == that.level()) {
        return that.type() == Type.DELTA || this.type() == that.type();
      }

      return false;
    }
  }

  // Simple syntactic patterns

  /**
   * Tests whether the formula is of the form {@code F G phi}, which requires {@code phi} to hold at
   * all but finitely many positions.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula matches the pattern
   */
  public static boolean isAlmostAll(Formula formula) {
    return formula instanceof FOperator && ((FOperator) formula).operand() instanceof GOperator;
  }

  /**
   * Tests whether the formula is of the form {@code G F phi}, which requires {@code phi} to hold at
   * infinitely many positions.
   *
   * @param formula
   *     the formula to test
   * @return true if the formula matches the pattern
   */
  public static boolean isInfinitelyOften(Formula formula) {
    return formula instanceof GOperator && ((GOperator) formula).operand() instanceof FOperator;
  }
}
