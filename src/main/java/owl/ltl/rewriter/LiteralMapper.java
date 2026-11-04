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

package owl.ltl.rewriter;

import com.google.common.primitives.ImmutableIntArray;
import java.util.ArrayList;
import owl.ltl.Formula;
import owl.ltl.LabelledFormula;
import owl.ltl.Literal;
import owl.ltl.SyntacticFragment;
import owl.ltl.visitors.Converter;

/**
 * Shifts the atomic propositions of a formula to a contiguous range of indices.
 *
 * <p>An index the formula does not use is dropped. The mapping records, for every index up to and
 * including the highest one the formula uses, the new index, or {@link #UNDEFINED} if the formula
 * does not use that particular index; indices beyond the highest used one are not recorded.
 */
public final class LiteralMapper {
  /**
   * The value recorded for an atomic proposition that does not occur in the formula.
   */
  public static final int UNDEFINED = -1;

  private LiteralMapper() {}

  // TODO: move this to LabelledFormula.
  /**
   * Renumbers the atomic propositions of the given input so that they form a contiguous range.
   *
   * @param labelledFormula
   *     the input to renumber
   * @return the renumbered input together with the mapping from old to new indices
   */
  public static ShiftedLabelledFormula shiftLiterals(LabelledFormula labelledFormula) {
    var formula = labelledFormula.formula();
    var atomicPropositions = labelledFormula.atomicPropositions();

    var usedAtomicPropositions = formula.atomicPropositions(true);
    int size = usedAtomicPropositions.length();

    var mappingBuilder = ImmutableIntArray.builder(size);
    var mappedAtomicPropositions = new ArrayList<String>(size);

    for (int i = 0; i < size; i++) {
      if (usedAtomicPropositions.get(i)) {
        mappingBuilder.add(mappedAtomicPropositions.size());
        mappedAtomicPropositions.add(atomicPropositions.get(i));
      } else {
        mappingBuilder.add(UNDEFINED);
      }
    }

    var mapping = mappingBuilder.build();

    class LiteralShifter extends Converter {
      private LiteralShifter() {
        super(SyntacticFragment.ALL);
      }

      @Override
      public Formula visit(Literal literal) {
        int mappedAtom = mapping.get(literal.getAtom());
        assert mappedAtom != UNDEFINED;
        assert mappedAtom <= literal.getAtom();
        return Literal.of(mappedAtom, literal.isNegated());
      }
    }

    var shiftedLabelledFormula
      = LabelledFormula.of(formula.accept(new LiteralShifter()), mappedAtomicPropositions);

    return new ShiftedLabelledFormula(shiftedLabelledFormula, mapping);
  }

  /**
   * A labelled formula whose atomic propositions have been renumbered, together with the mapping
   * recording the renumbering.
   */
  public static final class ShiftedLabelledFormula {
    /**
     * The input formula with its atomic propositions renumbered to a contiguous range, labelled
     * with the atomic propositions it uses.
     */
    public final LabelledFormula formula;
    /**
     * Mapping from an index of the input to the index the proposition received in {@link #formula},
     * or {@link LiteralMapper#UNDEFINED} for an index below the highest used one that no
     * proposition of the formula uses; indices beyond the highest used one are not recorded.
     */
    public final ImmutableIntArray mapping;

    private ShiftedLabelledFormula(LabelledFormula formula, ImmutableIntArray mapping) {
      this.formula = formula;
      this.mapping = mapping;
    }
  }
}
