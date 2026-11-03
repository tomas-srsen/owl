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

import static com.google.common.base.Preconditions.checkArgument;
import static owl.automaton.symbolic.SymbolicAutomaton.VariableType.ATOMIC_PROPOSITION;
import static owl.automaton.symbolic.SymbolicAutomaton.VariableType.COLOUR;
import static owl.automaton.symbolic.SymbolicAutomaton.VariableType.STATE;
import static owl.automaton.symbolic.SymbolicAutomaton.VariableType.SUCCESSOR_STATE;

import com.google.auto.value.AutoValue;
import com.google.auto.value.extension.memoized.Memoized;
import com.google.common.collect.Streams;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import owl.automaton.AbstractMemoizingAutomaton;
import owl.automaton.Automaton;
import owl.automaton.acceptance.EmersonLeiAcceptance;
import owl.automaton.edge.Edge;
import owl.bdd.BddSet;
import owl.bdd.BddSetFactory;
import owl.bdd.FactorySupplier;
import owl.bdd.MtBdd;
import owl.collections.ImmutableBitSet;

/**
 * An omega-automaton whose initial states and transition relation are stored as binary decision
 * diagrams.
 *
 * <p>A state is encoded as a bit vector over the state variables. The variables are partitioned
 * into the state, the successor state, the atomic proposition, and the color variables, and the
 * concrete numbering is described by a {@link SymbolicAutomaton.VariableAllocation}; since the
 * initial states and the transition relation are binary decision diagrams, each of them may stand
 * for exponentially many explicit states or edges.
 *
 * <p>Instances are immutable and are built from an explicit automaton by {@link #of(Automaton)}, or
 * directly by the package-private factories.
 *
 * <p>Encoding an automaton and reading it back as an explicit one:
 * <pre>{@code
 * SymbolicAutomaton<?> symbolic = SymbolicAutomaton.of(automaton);
 * Automaton<ImmutableBitSet, ?> decoded = symbolic.toAutomaton();
 * }</pre>
 */
@AutoValue
public abstract class SymbolicAutomaton<A extends EmersonLeiAcceptance> {

  /**
   * Returns the atomic propositions of this automaton, whose index is the position of the
   * corresponding variable.
   */
  public abstract List<String> atomicPropositions();

  /**
   * Returns the initial states as a set that only constrains the state variables, leaving the
   * color variables unrestricted.
   */
  public abstract BddSet initialStates();

  /**
   * Returns the transition relation as a set over the atomic proposition, the state, the successor
   * state, and the color variables.
   */
  public abstract BddSet transitionRelation();

  /**
   * Returns the acceptance condition of this automaton.
   */
  public abstract A acceptance();

  /**
   * Returns the allocation that maps the variables of this automaton to their kinds and back.
   */
  public abstract VariableAllocation variableAllocation();

  /**
   * Returns the properties that were recorded for this automaton when it was created.
   */
  public abstract Set<Automaton.Property> properties();

  /**
   * Returns the index of the first color of this automaton within the color variables, which is
   * nonzero only for an automaton that reuses the variables of another one.
   */
  public abstract int colourOffset();

  /**
   * Computes the successors of the given states under the given valuations by intersecting them
   * with the transition relation and relabelling the successor state variables into state
   * variables.
   *
   * @param statesAndValuation
   *     a set assigning the state and the atomic proposition variables
   * @return the successors as a set over the state and the color variables
   * @throws IllegalArgumentException
   *     if the given set was created by a different factory
   */
  public BddSet successors(BddSet statesAndValuation) {
    checkArgument(statesAndValuation.factory() == factory());
    ImmutableBitSet quantifyOver = variableAllocation().variables(STATE, ATOMIC_PROPOSITION);
    ImmutableBitSet states = variableAllocation().variables(STATE);
    ImmutableBitSet successorStates = variableAllocation().variables(SUCCESSOR_STATE);
    return transitionRelation()
      .intersection(statesAndValuation
        .project(variableAllocation().variables(COLOUR))
      )
      .project(quantifyOver)
      .relabel(variable -> {
        if (states.contains(variable)) {
          return variableAllocation()
            .localToGlobal(variableAllocation().globalToLocal(variable, STATE), SUCCESSOR_STATE);
        } else if (successorStates.contains(variable)) {
          return variableAllocation()
            .localToGlobal(variableAllocation().globalToLocal(variable, SUCCESSOR_STATE), STATE);
        } else {
          return variable;
        }
      });
  }

  /**
   * Computes the predecessors of the given states under the given valuations by intersecting their
   * relabelling with the transition relation.
   *
   * @param statesAndValuation
   *     a set denoting the successor states through the successor state and the atomic proposition
   *     variables
   * @return the predecessors as a set over the state variables
   * @throws IllegalArgumentException
   *     if the given set was created by a different factory
   */
  public BddSet predecessors(BddSet statesAndValuation) {
    checkArgument(statesAndValuation.factory() == factory());
    ImmutableBitSet quantifyOver = variableAllocation().variables(
      SUCCESSOR_STATE,
      ATOMIC_PROPOSITION,
      COLOUR
    );
    ImmutableBitSet successorStates = variableAllocation().variables(SUCCESSOR_STATE);
    ImmutableBitSet states = variableAllocation().variables(STATE);
    return transitionRelation()
      .intersection(statesAndValuation
        .relabel(variable -> {
          if (successorStates.contains(variable)) {
            return variableAllocation()
              .localToGlobal(variableAllocation().globalToLocal(variable, SUCCESSOR_STATE), STATE);
          } else if (states.contains(variable)) {
            return variableAllocation()
              .localToGlobal(variableAllocation().globalToLocal(variable, STATE), SUCCESSOR_STATE);
          } else {
            return variable;
          }
        })
      )
      .project(quantifyOver);
  }

  /**
   * Computes the states reachable from the initial states as a least fixpoint over the symbolic
   * transition relation.
   *
   * @return the set of reachable states
   */
  @Memoized
  public BddSet reachableStates() {
    BddSet previousStates = initialStates().factory().of(false);
    BddSet currentStates = initialStates().intersection(
      initialStates().factory().of(new BitSet(),
        variableAllocation().variables(COLOUR).copyInto(new BitSet()))
    );
    while (!previousStates.equals(currentStates)) {
      previousStates = currentStates;
      currentStates = currentStates.union(successors(currentStates));
    }
    return currentStates;
  }

  /**
   * Tests whether the given property was recorded for this automaton.
   *
   * <p>The property is read from the stored set and never checked against the transition relation,
   * so a symbolic automaton reports exactly what its creator claimed.
   *
   * @param property
   *     the property to test
   * @return true if the property was recorded for this automaton
   */
  public boolean is(Automaton.Property property) {
    return properties().contains(property);
  }

  /**
   * Returns the backing engine of the binary decision diagrams of this automaton.
   */
  public BddSetFactory factory() {
    return transitionRelation().factory();
  }

  /**
   * Creates a symbolic automaton from the given components. This factory is package-private, so
   * that only trusted code of this package builds instances directly.
   */
  static <A extends EmersonLeiAcceptance> SymbolicAutomaton<A> of(
    List<String> atomicPropositions,
    BddSet initialStates,
    BddSet transitionRelation,
    A acceptance,
    VariableAllocation variableAllocation,
    Set<Automaton.Property> properties) {

    checkArgument(initialStates.factory().equals(transitionRelation.factory()));

    return of(
      List.copyOf(atomicPropositions),
      initialStates,
      transitionRelation,
      acceptance,
      variableAllocation,
      Set.copyOf(properties),
      0
    );
  }

  static <A extends EmersonLeiAcceptance> SymbolicAutomaton<A> of(
    List<String> atomicPropositions,
    BddSet initialStates,
    BddSet transitionRelation,
    A acceptance,
    VariableAllocation variableAllocation,
    Set<Automaton.Property> properties,
    int colourOffset
  ) {
    return new AutoValue_SymbolicAutomaton<>(
      List.copyOf(atomicPropositions),
      initialStates,
      transitionRelation,
      acceptance,
      variableAllocation,
      Set.copyOf(properties),
      colourOffset
    );
  }

  /**
   * Creates a symbolic automaton for the given explicit automaton, using the default factory and
   * the atomic propositions of the automaton.
   *
   * @param automaton
   *     the automaton to encode
   * @return a symbolic automaton equivalent to the given one
   */
  public static <S, A extends EmersonLeiAcceptance> SymbolicAutomaton<A> of(
    Automaton<S, ? extends A> automaton
  ) {
    return of(
      automaton,
      FactorySupplier.defaultSupplier().getBddSetFactory(),
      automaton.atomicPropositions()
    );
  }

  /**
   * Creates a symbolic automaton for the given explicit automaton, encoding its edges over the
   * given atomic propositions.
   *
   * <p>The states are numbered by their position in the iteration order of the state set of the
   * automaton, and the variables are allocated in contiguous blocks in the order of the atomic
   * propositions, the state, the color and the successor state variables.
   *
   * @param automaton
   *     the automaton to encode
   * @param factory
   *     the factory the binary decision diagrams of the result are built by
   * @param atomicPropositions
   *     the atomic propositions to encode, starting with the ones of the given automaton
   * @return a symbolic automaton equivalent to the given one
   * @throws IllegalArgumentException
   *     if the given list does not start with the atomic propositions of the automaton
   */
  public static <S, A extends EmersonLeiAcceptance> SymbolicAutomaton<A> of(
    Automaton<S, ? extends A> automaton, BddSetFactory factory, List<String> atomicPropositions) {

    checkArgument(
      Collections.indexOfSubList(atomicPropositions, automaton.atomicPropositions()) == 0);

    return of(
      automaton,
      atomicPropositions,
      factory,
      NumberingStateEncoderFactory.INSTANCE,
      new RangedVariableAllocator(
        ATOMIC_PROPOSITION,
        STATE,
        COLOUR,
        SUCCESSOR_STATE));
  }

  private static <S, A extends EmersonLeiAcceptance> SymbolicAutomaton<A> of(
    Automaton<S, ? extends A> automaton,
    List<String> atomicPropositions,
    BddSetFactory factory,
    StateEncoderFactory encoderFactory,
    VariableAllocator allocator) {

    List<String> atomicPropositionsCopy = List.copyOf(atomicPropositions);
    StateEncoder<S> stateEncoder = encoderFactory.create(automaton);
    VariableAllocation allocation = allocator.allocate(
      stateEncoder.stateVariables(),
      atomicPropositionsCopy.size(),
      automaton.acceptance().acceptanceSets());

    BddSet initialStates = factory.of(false);

    // Work-list algorithm.
    Deque<S> workList = new ArrayDeque<>();
    Set<S> exploredStates = new HashSet<>();

    for (S initialState : automaton.initialStates()) {
      BitSet stateEncoding = stateEncoder.encode(initialState);
      initialStates = initialStates.union(
        factory.of(allocation.localToGlobal(stateEncoding, STATE),
          allocation.variables(STATE).copyInto(new BitSet())));

      workList.add(initialState);
      exploredStates.add(initialState);
    }

    BddSet transitionRelation = factory.of(false);

    while (!workList.isEmpty()) {
      S state = workList.remove();
      MtBdd<Edge<S>> edgeTree = automaton.edgeTree(state);

      BitSet stateEncoding = stateEncoder.encode(state);
      BddSet stateValuationSet = factory.of(
        allocation.localToGlobal(stateEncoding, STATE),
        allocation.variables(STATE).copyInto(new BitSet()));
      transitionRelation = transitionRelation.union(
        stateValuationSet.intersection(
          encodeEdgeTree(factory, edgeTree, stateEncoder, allocation)));

      for (Edge<S> edge : edgeTree.flatValues()) {
        if (exploredStates.add(edge.successor())) {
          workList.add(edge.successor());
        }
      }
    }

    var properties = Arrays.stream(Automaton.Property.values())
      .filter(automaton::is)
      .collect(Collectors.toUnmodifiableSet());

    return of(atomicPropositionsCopy,
      initialStates,
      transitionRelation,
      automaton.acceptance(),
      allocation,
      properties);
  }

  // TODO: add memoization for ValuationTrees.
  private static <S> BddSet encodeEdgeTree(
    BddSetFactory factory,
    MtBdd<Edge<S>> edgeTree,
    StateEncoder<S> encoder,
    VariableAllocation allocation) {

    if (edgeTree instanceof MtBdd.Leaf<Edge<S>> leaf) {
      BddSet edges = factory.of(false);

      for (Edge<S> edge : leaf.value) {
        BitSet successorEncoding
          = allocation.localToGlobal(encoder.encode(edge.successor()), SUCCESSOR_STATE);
        BitSet coloursEncoding
          = allocation.localToGlobal(edge.colours().copyInto(new BitSet()), COLOUR);
        successorEncoding.or(coloursEncoding);

        ImmutableBitSet mask = allocation.variables(SUCCESSOR_STATE, COLOUR);
        edges = edges.union(factory.of(successorEncoding, mask));
      }

      return edges;
    } else {
      var node = (MtBdd.Node<Edge<S>>) edgeTree;

      var trueEdges = encodeEdgeTree(factory, node.trueChild, encoder, allocation);
      var falseEdges = encodeEdgeTree(factory, node.falseChild, encoder, allocation);
      var atomicProposition
        = factory.of(allocation.localToGlobal(node.variable, ATOMIC_PROPOSITION));

      return trueEdges.intersection(atomicProposition).union(
        falseEdges.intersection(atomicProposition.complement()));
    }
  }

  /**
   * Returns an explicit view of this automaton whose states are the bit vectors encoding the state
   * variables.
   *
   * <p>The view is memoizing and obtains the edges of a state under a valuation by intersecting the
   * encodings of both with the transition relation; the colors of an edge are restricted to the
   * colors of the acceptance condition.
   *
   * @return a memoizing automaton over the encoded states
   */
  @Memoized
  public Automaton<ImmutableBitSet, A> toAutomaton() {

    VariableAllocation allocation = variableAllocation();
    Set<ImmutableBitSet> initialStates = Streams
      .stream(initialStates().iterator(allocation.variables(STATE)))
      .map(x -> allocation.globalToLocal(x, STATE))
      .collect(Collectors.toUnmodifiableSet());

    // TODO: Use AbstractMemoizingAutomaton.EdgeTreeImplementation for faster computation.
    return new AbstractMemoizingAutomaton.EdgesImplementation<>(
      atomicPropositions(),
      factory(),
      initialStates,
      acceptance()) {

      @Override
      protected Set<Edge<ImmutableBitSet>> edgesImpl(ImmutableBitSet state, BitSet valuation) {
        BddSet stateSingletonSet = factory.of(
          allocation.localToGlobal(state.copyInto(new BitSet()), STATE),
          allocation.variables(STATE).copyInto(new BitSet()));

        BddSet atomicPropositionsSingletonSet = factory.of(
          allocation.localToGlobal(valuation, ATOMIC_PROPOSITION),
          allocation.variables(ATOMIC_PROPOSITION).copyInto(new BitSet()));

        BddSet edgesSet = stateSingletonSet
          .intersection(atomicPropositionsSingletonSet)
          .intersection(transitionRelation());

        // TODO: replace this rough over-approximation by a more precise check.
        return Streams.stream(edgesSet.iterator(allocation.numberOfVariables()))
          .map((BitSet edge) -> {
            assert state.equals(allocation.globalToLocal(edge, STATE));
            // assert valuation.equals(allocation.globalToLocal(edge, ATOMIC_PROPOSITION));

            return Edge.of(
              allocation.globalToLocal(edge, SUCCESSOR_STATE),
              allocation.globalToLocal(edge, COLOUR).copyInto(new BitSet())
                .get(colourOffset(), colourOffset() + acceptance().acceptanceSets()));
          })
          .collect(Collectors.toUnmodifiableSet());
      }
    };
  }

  /**
   * Creates the encodings that map the states of an automaton onto bit vectors.
   */
  public interface StateEncoderFactory {

    /**
     * Creates an encoder for the states of the given automaton.
     *
     * @param automaton
     *     the automaton whose states are to be encoded
     * @param <S>
     *     the type of the states of the automaton
     * @return an encoder assigning a bit vector to every state of the automaton
     */
    <S> StateEncoder<S> create(Automaton<? extends S, ?> automaton);

  }

  /**
   * Assigns a bit vector to every state of one automaton.
   */
  public interface StateEncoder<S> {

    /**
     * Returns the number of binary variables an encoding of a state needs.
     */
    int stateVariables();

    /**
     * Encodes the given state as a bit vector over the state variables.
     *
     * @param state
     *     the state to encode
     * @return the encoding of the state
     * @throws NullPointerException
     *     if the state is unknown to this encoder
     */
    BitSet encode(S state);

  }

  /**
   * Chooses the numbering of the variables of a symbolic automaton.
   */
  public interface VariableAllocator {

    /**
     * Allocates a variable for every state bit, atomic proposition, and color, together with the
     * matching successor state bits.
     *
     * @param stateVariables
     *     the number of variables encoding a state
     * @param atomicPropositions
     *     the number of atomic propositions
     * @param colours
     *     the number of colors of the acceptance condition
     * @return the allocation of the requested variables
     */
    VariableAllocation allocate(int stateVariables, int atomicPropositions, int colours);

  }

  /**
   * The kind of a binary variable of a symbolic automaton.
   */
  enum VariableType {
    STATE, COLOUR, ATOMIC_PROPOSITION, SUCCESSOR_STATE
  }

  /**
   * The numbering of the binary variables of a symbolic automaton.
   *
   * <p>Every variable has a kind given by {@link VariableType} and is addressed either by its
   * global index or by its position within its own kind.
   */
  public interface VariableAllocation {

    /**
     * Returns the variables of the given kinds.
     *
     * @param type
     *     the kinds to collect
     * @return the set of global variable indices belonging to one of the given kinds
     */
    ImmutableBitSet variables(VariableType... type);

    /**
     * Returns the total number of variables of this allocation.
     */
    default int numberOfVariables() {
      return variables(VariableType.values()).size();
    }

    /**
     * Returns the kind of the given variable.
     *
     * @param variable
     *     the global index of the variable
     * @return the kind of the variable
     * @throws IllegalArgumentException
     *     if the index is not a variable of this allocation; the range-checking implementations
     *     of this interface report an out-of-range index with an {@link IndexOutOfBoundsException}
     *     instead
     */
    default VariableType typeOf(int variable) {
      for (var type : VariableType.values()) {
        if (variables(type).contains(variable)) {
          return type;
        }
      }
      throw new IllegalArgumentException(variable + " is not a variable!");
    }

    /**
     * Returns a name for every variable of this allocation, indexed by its global index.
     */
    List<String> variableNames();

    /**
     * Translates the position of a variable within its kind into the global index.
     *
     * @param variable
     *     the index of the variable relative to its kind
     * @param type
     *     the kind of the variable
     * @return the global index of the variable
     */
    int localToGlobal(int variable, VariableType type);

    /**
     * Translates the global index of a variable into its position within its kind.
     *
     * @param variable
     *     the global index of the variable
     * @param type
     *     the kind of the variable
     * @return the index of the variable relative to its kind
     */
    int globalToLocal(int variable, VariableType type);

    /**
     * Translates a set of variables given relative to a single kind into global indices.
     *
     * @param bitSet
     *     the variables relative to their kind
     * @param type
     *     the kind of the variables
     * @return the set of global indices
     */
    default BitSet localToGlobal(BitSet bitSet, VariableType type) {
      BitSet result = new BitSet();
      for (int i = bitSet.nextSetBit(0); i >= 0; i = bitSet.nextSetBit(i + 1)) {
        result.set(localToGlobal(i, type));
      }
      return result;
    }

    /**
     * Translates a set of global variables into indices relative to the given kind, dropping every
     * variable of another kind.
     *
     * @param bitSet
     *     the variables given by their global indices
     * @param type
     *     the kind to translate to
     * @return the set of indices relative to the given kind
     */
    default ImmutableBitSet globalToLocal(BitSet bitSet, VariableType type) {
      BitSet result = new BitSet();
      ImmutableBitSet variables = variables(type);
      for (int i = bitSet.nextSetBit(0); i >= 0; i = bitSet.nextSetBit(i + 1)) {
        if (variables.contains(i)) {
          result.set(globalToLocal(i, type));
        }
      }
      return ImmutableBitSet.copyOf(result);
    }
  }

  /**
   * The numbering obtained by placing several allocations next to each other.
   *
   * <p>Variables of the combined numbering are addressed either globally or by their position
   * within one of the summed allocations, which the two translations convert between. The only
   * implementation does not support the direction from global indices into a component allocation
   * and throws an {@link UnsupportedOperationException} there.
   */
  interface AllocationCombiner extends VariableAllocation {

    /**
     * Translates the position of a variable within the given allocation into a global index.
     *
     * @param variable
     *     the index of the variable relative to the given allocation
     * @param allocation
     *     the allocation the variable is indexed by
     * @return the global index of the variable
     */
    int localToGlobal(int variable, VariableAllocation allocation);

    /**
     * Translates the global index of a variable into its position within the given allocation.
     *
     * @param variable
     *     the global index of the variable
     * @param allocation
     *     the allocation the variable is translated into
     * @return the index of the variable relative to the given allocation
     */
    int globalToLocal(int variable, VariableAllocation allocation);

    /**
     * Translates a set of variables given relative to the given allocation into global indices.
     *
     * @param bitSet
     *     the variables relative to the given allocation
     * @param allocation
     *     the allocation the variables are indexed by
     * @return the set of global indices
     */
    default BitSet localToGlobal(BitSet bitSet, VariableAllocation allocation) {
      BitSet result = new BitSet();
      for (int i = bitSet.nextSetBit(0); i >= 0; i = bitSet.nextSetBit(i + 1)) {
        result.set(localToGlobal(i, allocation));
      }
      return result;
    }

    /**
     * Translates a set of global variables into indices relative to the given allocation.
     *
     * @param bitSet
     *     the variables given by their global indices
     * @param allocation
     *     the allocation the variables are translated into
     * @return the set of indices relative to the given allocation
     */
    default BitSet globalToLocal(BitSet bitSet, VariableAllocation allocation) {
      BitSet result = new BitSet();
      for (int i = bitSet.nextSetBit(0); i >= 0; i = bitSet.nextSetBit(i + 1)) {
        result.set(globalToLocal(i, allocation));
      }
      return result;
    }
  }
}
