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
 * owl.collections.HashTrieMap} and {@link owl.collections.HashTrieSet} map lists of keys to values
 * and are used to share states between automata during a construction.
 */
@EverythingIsNonnullByDefault
package owl.collections;

import owl.util.annotation.EverythingIsNonnullByDefault;
