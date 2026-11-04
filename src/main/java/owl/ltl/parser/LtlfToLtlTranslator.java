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

package owl.ltl.parser;

import java.util.stream.Collectors;
import java.util.stream.Stream;
import owl.ltl.Biconditional;
import owl.ltl.BooleanConstant;
import owl.ltl.Conjunction;
import owl.ltl.Disjunction;
import owl.ltl.FOperator;
import owl.ltl.Formula;
import owl.ltl.GOperator;
import owl.ltl.Literal;
import owl.ltl.MOperator;
import owl.ltl.Negation;
import owl.ltl.ROperator;
import owl.ltl.UOperator;
import owl.ltl.WOperator;
import owl.ltl.XOperator;
import owl.ltl.visitors.Visitor;

/**
 * Rewrites a formula read over finite words into a formula over infinite words.
 *
 * <p>The translation is driven by a fresh proposition {@code tail} that marks the positions of the
 * finite run: the result is the conjunction of the translated formula with the axiom {@code tail &&
 * (tail W G !tail) && F !tail}, which requires {@code tail} to hold on a finite prefix of the word
 * that contains the first position. Every temporal operator of the input is relativized to that
 * prefix, so that the positions outside of the prefix satisfy the formula irrespective of their
 * valuation: {@code F phi} becomes {@code F (phi && tail)}, {@code G phi} becomes {@code phi U
 * !tail} and {@code X phi} becomes {@code X (phi && tail)}, each over the translated operand, and
 * the binary operators are rewritten as {@code a U b} into {@code a U (b && tail)}, {@code a W b}
 * into {@code a U (b || !tail)}, {@code a M b} into {@code (a && tail) M b} and {@code a R b} into
 * {@code (a || X !tail) M b}, each over the translated operands.
 *
 * <p>Where the shape of a subformula allows it, the visitor uses further rewritings: adjacent
 * occurrences of {@code F} and of {@code G} are contracted, a subformula of the shape {@code F G
 * phi} or {@code G F phi} is shifted to the last position of the run as {@code F (tail && X !tail
 * && phi)}, {@code G X phi} becomes unsatisfiable and {@code F !X phi} becomes valid, and a
 * negated {@code X} is read as a weak next by adding {@code !tail} to the operand.
 */
public final class LtlfToLtlTranslator {

  private LtlfToLtlTranslator() {}

  /**
   * Rewrites the given formula over finite words into a formula over infinite words in which the
   * proposition with the given index plays the role of the marker of the finite run.
   *
   * @param in
   *     the formula over finite words to translate
   * @param tailAtomicProposition
   *     the index of the proposition that is true exactly on the positions of the finite run
   * @return the conjunction of the axiom on the tail proposition and the translated formula
   */
  public static Formula translate(Formula in, int tailAtomicProposition) {
    Literal tail = Literal.of(tailAtomicProposition);
    LtlfToLtlVisitor bou = new LtlfToLtlVisitor(tail);
    PreprocessorVisitor p = new PreprocessorVisitor();
    // tail & (tail W (G !tail)) & (F !tail) & bou(in)
    // |______Safety____________|  |____Co-Safety____|
    return Conjunction.of(
      tail,
      Conjunction.of(
        WOperator.of(
          tail,
          GOperator.of(tail.not())),
        Conjunction.of(
          FOperator.of(tail.not()),
          bou.apply(p.apply(in)))));
  }

  /**
   * Recursively rewrites every subformula of a formula over finite words into a formula over
   * infinite words that relativizes its temporal operators to the finite prefix marked by the tail
   * proposition.
   *
   * <p>The cases of the rewritings are given in the documentation of the {@code visit} methods of
   * this class. The propositional operators are translated componentwise. The biconditional is
   * expected to have been eliminated beforehand by {@link PreprocessorVisitor}, which {@link
   * #translate} does; a biconditional handed to this visitor directly is nevertheless translated
   * componentwise like the other propositional operators.
   */
  public static class LtlfToLtlVisitor implements Visitor<Formula> {

    private final Literal tail;

    /**
     * Creates the visitor that uses the given literal as the marker of the finite run.
     *
     * @param tail
     *     the literal that is true exactly on the positions of the finite run
     */
    public LtlfToLtlVisitor(Literal tail) {
      this.tail = tail;
    }

    /**
     * Translates the biconditional componentwise over the translated operands.
     *
     * @return the translated biconditional
     */
    @Override
    public Formula visit(Biconditional biconditional) {
      return Biconditional.of(
        biconditional.leftOperand().accept(this), biconditional.rightOperand().accept(this));
    }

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

    /**
     * Translates {@code F phi} into {@code F (phi && tail)} over the translated operand, with the
     * following rewritings: a subformula of the shape {@code F G phi} or {@code F !F phi} is
     * shifted to the last position of the run as {@code F (tail && X !tail && phi)} over the
     * translated operand, a tower of {@code F} operators is contracted to its innermost one, and
     * {@code F !X phi} is valid over finite words and becomes the constant {@code true}.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(FOperator fOperator) {
      if (fOperator.operand() instanceof GOperator gOperand) {
        //"Persistence" property --> "last"- optimization
        // since we transform the formula to Co-Safety we always take the "last"-optimization:
        // FG a --> F (tail & X !tail & a)
        return FOperator.of(
          Conjunction.of(
            tail,
            XOperator.of(tail.not()),
            gOperand.operand().accept(this)));
      }
      // filter out cases of FF a
      if (fOperator.operand() instanceof FOperator) {
        return fOperator.operand().accept(this);
      }
      if (fOperator.operand() instanceof Negation negOperand) {
        //  detect "hidden" last-optimizations e.g. F!F a  == FG !a
        if (negOperand.operand() instanceof FOperator fOperand) {
          return FOperator.of(
            Conjunction.of(
              tail,
              XOperator.of(tail.not()),
              new Negation(fOperand.operand()).accept(this)));
        }
        // F !X something is a Tautology in LTLf
        if (negOperand.operand() instanceof XOperator) {
          return BooleanConstant.TRUE;
        }
      }
      return FOperator.of(Conjunction.of(fOperator.operand().accept(this), tail));
    }


    /**
     * Translates {@code G phi} into {@code phi U !tail} over the translated operand, with the
     * following rewritings: a subformula of the shape {@code G F phi} or {@code G !G phi} is
     * shifted to the last position of the run as {@code F (tail && X !tail && phi)} over the
     * translated operand, a tower of {@code G} operators is contracted to its innermost one, and
     * {@code G X phi} is unsatisfiable over finite words and becomes the constant {@code false}.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(GOperator gOperator) {
      if (gOperator.operand() instanceof FOperator fOperand) {
        //"Response" property --> "last"- optimization
        // since we transform the formula to Co-Safety we always take the "last"-optimization:
        // GF a --> F (tail & X !tail & a)
        return FOperator.of(
          Conjunction.of(
            tail,
            XOperator.of(tail.not()),
            fOperand.operand().accept(this)));
      }
      // filter out cases of GG a
      if (gOperator.operand() instanceof GOperator) {
        return (gOperator.operand()).accept(this);
      }
      if (gOperator.operand() instanceof Negation NegOperand) {
        //  detect "hidden" last-optimizations e.g. G!G a  == GF !a
        if (NegOperand.operand() instanceof GOperator GOperand) {
          return FOperator.of(
            Conjunction.of(
              tail,
              XOperator.of(tail.not()),
              new Negation(GOperand.operand()).accept(this)));
        }
      }
      // G X something is always unsatisfiable in LTLf
      if (gOperator.operand() instanceof XOperator) {
        return BooleanConstant.FALSE;
      }
      // G a --> a U !tail transformation to co-Safety
      return UOperator.of((gOperator.operand()).accept(this), tail.not());
    }

    @Override
    public Formula visit(Literal literal) {
      return literal;
    }

    /**
     * Translates {@code a M b} into {@code (a && tail) M b} over the translated operands, so that
     * the position discharging the strong release lies within the finite run.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(MOperator mOperator) {
      return MOperator.of(Conjunction.of(tail, mOperator.leftOperand().accept(this)),
        mOperator.rightOperand().accept(this));
    }

    /**
     * Translates {@code a R b} into {@code (a || X !tail) M b} over the translated operands: the
     * weak release turns into a strong one, whose discharge point either satisfies the translated
     * {@code a} or lies at or after the last position of the run, which the disjunct {@code X
     * !tail} witnesses.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(ROperator rOperator) {
      // t(a R b) --> (t(a)|X(!tail)) M (t(b)) transformation to co-Safety
      return MOperator
        .of(Disjunction.of(XOperator.of(tail.not()), rOperator.leftOperand().accept(this)),
          rOperator.rightOperand().accept(this));
    }

    /**
     * Translates {@code a U b} into {@code a U (b && tail)} over the translated operands, so that
     * the until is discharged within the finite run.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(UOperator uOperator) {
      return UOperator.of(uOperator.leftOperand().accept(this),
        Conjunction.of(tail, uOperator.rightOperand().accept(this)));
    }

    /**
     * Translates {@code a W b} into {@code a U (b || !tail)} over the translated operands: the
     * weak until is discharged by the translated {@code b} or at a position outside of the run.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(WOperator wOperator) {
      // t(a W b) --> (t(a)) U (t(b)|!tail) transformation to co-Safety
      return UOperator.of(wOperator.leftOperand().accept(this),
        Disjunction.of(tail.not(), wOperator.rightOperand().accept(this)));
    }

    /**
     * Translates {@code X phi} into {@code X (phi && tail)}, which requires the successor position
     * to lie inside the finite run as well.
     *
     * <p>In a tower of {@code X} operators, only the innermost one adds the conjunct {@code tail}.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(XOperator xOperator) {
      if (xOperator.operand() instanceof XOperator) { // optimization for X towers
        return XOperator.of(xOperator.operand().accept(this));
      }
      return XOperator.of(Conjunction.of(tail, xOperator.operand().accept(this)));
    }

    /**
     * Translates a negation by case on the negated operator: {@code !X phi} is read as the weak
     * next {@code X (!phi || !tail)}, which also holds at the last position of the run, where
     * there is no successor to evaluate {@code phi} on; a negation in front of a tower of {@code
     * X} operators keeps the tower and leaves the addition of {@code !tail} to its innermost
     * position; every other negation is pushed one operator down by {@link
     * PushNegOneDownVisitor} and the translation recurses.
     *
     * @return the translated formula
     */
    @Override
    public Formula visit(Negation negation) {
      // if operand is X, read it as weak next, so either operand is false or tail is not true.
      // if operand is not X, we can propagate the negation before the translation.
      if (negation.operand() instanceof XOperator) {
        Formula operatorOfX = new Negation(((XOperator) negation.operand()).operand());
        /*
        since the "carefull-negation propagation" misses X-tower optimizations,
         they have to be added here
         !X(X(X(a))) -> X(X(X(!tail | !a)))
         this works since !tail -> X(!tail)
         if we encounter a case of !X(X(phi)) we just skip the addition of !tail
         and wait for the latter X-Operand to add it
        */
        if (((XOperator) negation.operand()).operand() instanceof XOperator) {
          return XOperator.of(operatorOfX.accept(this));
        }
        return XOperator.of(Disjunction.of(operatorOfX.accept(this), tail.not()));
      }
      //else handle the negation with visitor and go on with the translation
      PushNegOneDownVisitor n = new PushNegOneDownVisitor();
      return n.apply(negation.operand()).accept(this);
    }

    /**
     * Pushes a single negation one step through the top-most operator of a formula by applying De
     * Morgan's rules, without recursing further.
     *
     * <p>The rules are the classical ones, where {@code F} and {@code G}, and {@code U} and {@code
     * R}, and {@code W} and {@code M} are dual to each other, and where a double negation is
     * eliminated. The visitor is applied to the operand of a {@link owl.ltl.Negation} before the
     * translation pushes the resulting negation further down.
     */
    public static class PushNegOneDownVisitor implements Visitor<Formula> {

      @Override
      public Formula visit(Biconditional biconditional) {
        return new Biconditional(
          biconditional.leftOperand(), new Negation(biconditional.rightOperand()));
      }

      @Override
      public Formula visit(BooleanConstant booleanConstant) {
        return booleanConstant.not();
      }

      @Override
      public Formula visit(Conjunction conjunction) {

        return new Disjunction(((Stream<? extends Formula>) conjunction.operands
          .stream()
          .map(Negation::new)).collect(Collectors.toUnmodifiableSet()));
      }

      @Override
      public Formula visit(Disjunction disjunction) {


        return new Conjunction(((Stream<? extends Formula>) disjunction.operands
          .stream()
          .map(Negation::new)).collect(Collectors.toUnmodifiableSet()));
      }

      @Override
      public Formula visit(FOperator fOperator) {
        return new GOperator(new Negation(fOperator.operand()));
      }

      @Override
      public Formula visit(GOperator gOperator) {
        return new FOperator(new Negation(gOperator.operand()));
      }

      @Override
      public Formula visit(Literal literal) {
        return literal.not();
      }

      @Override
      public Formula visit(MOperator mOperator) {
        return new WOperator(new Negation(mOperator.leftOperand()), new Negation(
          mOperator.rightOperand()));
      }

      @Override
      public Formula visit(ROperator rOperator) {
        return new UOperator(new Negation(rOperator.leftOperand()), new Negation(
          rOperator.rightOperand()));
      }

      @Override
      public Formula visit(UOperator uOperator) {
        return new ROperator(new Negation(uOperator.leftOperand()), new Negation(
          uOperator.rightOperand()));
      }

      @Override
      public Formula visit(WOperator wOperator) {
        return new MOperator(new Negation(wOperator.leftOperand()), new Negation(
          wOperator.rightOperand()));
      }

      @Override
      public Formula visit(Negation negation) {
        return negation.operand();
      }
    }
  }
}
