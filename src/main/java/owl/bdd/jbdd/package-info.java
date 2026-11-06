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
 * Contains the implementation of the binary-decision-diagram interfaces in {@link owl.bdd} on top
 * of the bundled jbdd library. The factories here reconcile the manual memory management of the
 * underlying imperative library with the Java garbage collector, so that the wrapper objects of
 * this package can be used like any other Java object.
 */
@EverythingIsNonnullByDefault
package owl.bdd.jbdd;

import owl.util.annotation.EverythingIsNonnullByDefault;
