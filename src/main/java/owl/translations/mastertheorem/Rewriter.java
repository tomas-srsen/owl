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

package owl.translations.mastertheorem;

import java.util.HashSet;
import java.util.Set;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.FOperator;
import owl.ltl.Fixpoint;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.Literal;
import owl.ltl.MOperator;
import owl.ltl.ROperator;
import owl.ltl.SyntacticFragments;
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;
import owl.ltl.visitors.Visitor;

/**
 * Rewrites a formula relative to a fixpoint selection into the formula describing one side of the
 * master-theorem construction.
 *
 * <p>{@link ToCoSafety} rewrites the formula into its co-safety side: every selected greatest
 * fixpoint is replaced by {@code true} and every unselected weak release by its strong
 * counterpart, while an unselected {@code G} operator blocks the branch it occurs in. {@link
 * ToSafety} dually rewrites the formula into its safety side: a selected {@code F} operator is
 * replaced by {@code true}, a selected until or strong release by its weak counterpart, and an
 * unselected least fixpoint blocks the branch it occurs in. Both rebuild a node only when its
 * operands changed, instead of running a general converter over the whole formula — a general
 * rewrite would introduce fresh variables and blow up the BDDs of the subsequent construction.
 */
public class Rewriter {

  // Converter is rewriting too much and this causes a blow-up in the BDDs later, since new
  // variables are created. We only propagate constants and try to minimise the context-dependent
  // creation of new variables.
  private static class ConstantPropagatingConverter implements Visitor<Formula> {
    @Override
    public Formula visit(BooleanConstant booleanConstant) {
      return booleanConstant;
    }

    @Override
    public Formula visit(Conjunction conjunction) {
      return Conjunction.of(conjunction.map(x -> x.accept(this)));
    }

    @Override
    public Formula visit(Disjunction disjunction) {
      return Disjunction.of(disjunction.map(x -> x.accept(this)));
    }

    @Override
    public Formula visit(Literal literal) {
      return literal;
    }

    @Override
    public Formula visit(XOperator xOperator) {
      var operand = xOperator.operand().accept(this);
      return operand instanceof BooleanConstant ? operand : new XOperator(operand);
    }
  }

  /**
   * Rewrites a formula into the co-safety side of the master-theorem construction for the given
   * greatest fixpoints.
   *
   * <p>A selected {@code G}, {@code R}, or {@code W} operator is replaced by {@code true}, an
   * unselected {@code a R b} by {@code a M b} and an unselected {@code a W b} by {@code a U b},
   * and an unselected {@code G} blocks the branch it occurs in; {@code F} operators are kept.
   * The result is a co-safety formula.
   */
  public static final class ToCoSafety extends ConstantPropagatingConverter {
    private final Set<GOperator> gOperators;
    private final Set<ROperator> rOperators;
    private final Set<WOperator> wOperators;

    /**
     * Prepares the rewriter for the greatest fixpoints of the given selection.
     *
     * @param fixpoints
     *     the selection whose greatest fixpoints are rewritten into co-safety formulas
     */
    public ToCoSafety(Fixpoints fixpoints) {
      this(fixpoints.greatestFixpoints());
    }

    /**
     * Prepares the rewriter for the given greatest fixpoints.
     *
     * @param y
     *     the fixpoints to rewrite into co-safety formulas
     */
    public ToCoSafety(Iterable<? extends Fixpoint.GreatestFixpoint> y) {
      Set<GOperator> gOperators = new HashSet<>();
      Set<ROperator> rOperators = new HashSet<>();
      Set<WOperator> wOperators = new HashSet<>();

      y.forEach(formula -> {
        if (formula instanceof GOperator) {
          gOperators.add((GOperator) formula);
        } else if (formula instanceof ROperator) {
          rOperators.add((ROperator) formula);
        } else if (formula instanceof WOperator) {
          wOperators.add((WOperator) formula);
        } else {
          throw new IllegalArgumentException(
            formula + " is not a greatest fixpoint modal operator.");
        }
      });

      this.gOperators = Set.of(gOperators.toArray(GOperator[]::new));
      this.rOperators = Set.of(rOperators.toArray(ROperator[]::new));
      this.wOperators = Set.of(wOperators.toArray(WOperator[]::new));
    }

    /**
     * Applies the rewrite to the given formula and returns the resulting co-safety formula.
     */
    @Override
    public Formula apply(Formula formula) {
      var coSafety = formula.accept(this);
      assert SyntacticFragments.isCoSafety(coSafety) : formula + " -> " + coSafety;
      return coSafety;
    }

    @Override
    public Formula visit(FOperator fOperator) {
      return fOperator(fOperator.operand().accept(this));
    }

    @Override
    public Formula visit(GOperator gOperator) {
      return BooleanConstant.of(gOperators.contains(gOperator));
    }

    @Override
    public Formula visit(MOperator mOperator) {
      return mOperator(mOperator.leftOperand().accept(this), mOperator.rightOperand().accept(this));
    }

    @Override
    public Formula visit(ROperator rOperator) {
      if (rOperators.contains(rOperator) || gOperators.contains(new GOperator(
        rOperator.rightOperand()))) {
        return BooleanConstant.TRUE;
      }

      return mOperator(rOperator.leftOperand().accept(this), rOperator.rightOperand().accept(this));
    }

    @Override
    public Formula visit(UOperator uOperator) {
      return uOperator(uOperator.leftOperand().accept(this), uOperator.rightOperand().accept(this));
    }

    @Override
    public Formula visit(WOperator wOperator) {
      if (wOperators.contains(wOperator) || gOperators.contains(new GOperator(
        wOperator.leftOperand()))) {
        return BooleanConstant.TRUE;
      }

      return uOperator(wOperator.leftOperand().accept(this), wOperator.rightOperand().accept(this));
    }

    private static Formula fOperator(Formula operand) {
      if (operand instanceof BooleanConstant || operand instanceof FOperator) {
        return operand;
      }

      if (operand instanceof Disjunction) {
        return Disjunction.of(((Disjunction) operand).map(ToCoSafety::fOperator));
      }

      return new FOperator(operand);
    }

    private static Formula mOperator(Formula leftOperand, Formula rightOperand) {
      if (leftOperand instanceof BooleanConstant
        || leftOperand instanceof FOperator
        || leftOperand.equals(rightOperand)
        || rightOperand.equals(BooleanConstant.FALSE)) {
        return Conjunction.of(leftOperand, rightOperand);
      }

      if (rightOperand.equals(BooleanConstant.TRUE)) {
        return fOperator(leftOperand);
      }

      return new MOperator(leftOperand, rightOperand);
    }

    private static Formula uOperator(Formula leftOperand, Formula rightOperand) {
      if (rightOperand instanceof BooleanConstant
        || rightOperand instanceof FOperator
        || leftOperand.equals(rightOperand)
        || leftOperand.equals(BooleanConstant.FALSE)) {
        return rightOperand;
      }

      if (leftOperand.equals(BooleanConstant.TRUE)) {
        return fOperator(rightOperand);
      }

      return new UOperator(leftOperand, rightOperand);
    }
  }

  /**
   * Rewrites a formula into the safety side of the master-theorem construction for the given
   * least fixpoints.
   *
   * <p>A selected {@code F} operator is replaced by {@code true}, a selected {@code a U b} by
   * {@code a W b} and a selected {@code a M b} by {@code a R b}, and an unselected least fixpoint
   * blocks the branch it occurs in; {@code G} operators are kept. The result is a safety
   * formula.
   */
  public static final class ToSafety extends ConstantPropagatingConverter {
    private final Set<FOperator> fOperators;
    private final Set<MOperator> mOperators;
    private final Set<UOperator> uOperators;

    /**
     * Prepares the rewriter for the least fixpoints of the given selection.
     *
     * @param fixpoints
     *     the selection whose least fixpoints are rewritten into safety formulas
     */
    public ToSafety(Fixpoints fixpoints) {
      this(fixpoints.leastFixpoints());
    }

    /**
     * Prepares the rewriter for the given least fixpoints.
     *
     * @param x
     *     the fixpoints to rewrite into safety formulas
     */
    public ToSafety(Iterable<? extends Fixpoint.LeastFixpoint> x) {
      Set<FOperator> fOperators = new HashSet<>();
      Set<MOperator> mOperators = new HashSet<>();
      Set<UOperator> uOperators = new HashSet<>();

      x.forEach(formula -> {
        if (formula instanceof FOperator) {
          fOperators.add((FOperator) formula);
        } else if (formula instanceof MOperator) {
          mOperators.add((MOperator) formula);
        } else if (formula instanceof UOperator) {
          uOperators.add((UOperator) formula);
        } else {
          throw new IllegalArgumentException(formula + " is not a least fixpoint modal operator.");
        }
      });

      this.fOperators = Set.of(fOperators.toArray(FOperator[]::new));
      this.mOperators = Set.of(mOperators.toArray(MOperator[]::new));
      this.uOperators = Set.of(uOperators.toArray(UOperator[]::new));
    }

    @Override
    public Formula apply(Formula formula) {
      var safety = formula.accept(this);
      assert SyntacticFragments.isSafety(safety) : formula + " -> " + safety;
      return safety;
    }

    @Override
    public Formula visit(FOperator fOperator) {
      return BooleanConstant.of(fOperators.contains(fOperator));
    }

    @Override
    public Formula visit(GOperator gOperator) {
      return gOperator(gOperator.operand().accept(this));
    }

    @Override
    public Formula visit(MOperator mOperator) {
      if (mOperators.contains(mOperator) || fOperators.contains(new FOperator(
        mOperator.leftOperand()))) {
        return rOperator(mOperator.leftOperand().accept(this),
          mOperator.rightOperand().accept(this));
      }

      return BooleanConstant.FALSE;
    }

    @Override
    public Formula visit(ROperator rOperator) {
      return rOperator(rOperator.leftOperand().accept(this), rOperator.rightOperand().accept(this));
    }

    @Override
    public Formula visit(UOperator uOperator) {
      if (uOperators.contains(uOperator) || fOperators.contains(new FOperator(
        uOperator.rightOperand()))) {
        return wOperator(uOperator.leftOperand().accept(this),
          uOperator.rightOperand().accept(this));
      }

      return BooleanConstant.FALSE;
    }

    @Override
    public Formula visit(WOperator wOperator) {
      return wOperator(wOperator.leftOperand().accept(this), wOperator.rightOperand().accept(this));
    }

    private static Formula gOperator(Formula operand) {
      if (operand instanceof BooleanConstant || operand instanceof GOperator) {
        return operand;
      }

      if (operand instanceof Conjunction) {
        return Conjunction.of(((Conjunction) operand).map(ToSafety::gOperator));
      }

      return new GOperator(operand);
    }

    private static Formula rOperator(Formula leftOperand, Formula rightOperand) {
      if (rightOperand instanceof BooleanConstant
        || rightOperand instanceof GOperator
        || leftOperand.equals(rightOperand)
        || leftOperand.equals(BooleanConstant.TRUE)) {
        return rightOperand;
      }

      if (leftOperand.equals(BooleanConstant.FALSE)) {
        return gOperator(rightOperand);
      }

      return new ROperator(leftOperand, rightOperand);
    }

    private static Formula wOperator(Formula leftOperand, Formula rightOperand) {
      if (leftOperand instanceof BooleanConstant
        || leftOperand instanceof GOperator
        || leftOperand.equals(rightOperand)
        || rightOperand.equals(BooleanConstant.TRUE)) {
        return Disjunction.of(leftOperand, rightOperand);
      }

      if (rightOperand.equals(BooleanConstant.FALSE)) {
        return gOperator(leftOperand);
      }

      return new WOperator(leftOperand, rightOperand);
    }
  }
}
