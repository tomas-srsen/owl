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

/**
 * Contains general-purpose collections and utility classes that extend the Java standard library
 * and are independent of the rest of the library.
 *
 * <p>Most notably, {@link owl.collections.Numbering} establishes a bijection between objects and
 * consecutive integers, {@link owl.collections.Pair} and {@link owl.collections.Either} provide
 * simple product and sum types, and {@link owl.collections.ImmutableBitSet} is a hashable,
 * immutable alternative to {@link java.util.BitSet}. The prefix trees {@link
 * owl.collections.HashTrieMap} and {@link owl.collections.HashTrieSet} store their keys, lists of
 * elements, node by node, which makes prefix queries cheap; the nbadet determinization uses them
 * to look up already-constructed states by their encoding word. {@link
 * owl.collections.UpwardClosedSet} is an immutable set of bit sets closed under taking supersets,
 * and {@link owl.collections.BitSet2} and {@link owl.collections.Collections3} hold static
 * utilities for bit sets and collections.
 */
@EverythingIsNonnullByDefault
package owl.collections;

import owl.util.annotation.EverythingIsNonnullByDefault;
