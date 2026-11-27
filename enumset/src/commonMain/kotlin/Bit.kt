/*
 * Copyright (c) 2026, OpenSavvy and contributors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package opensavvy.enumset

/**
 * A set that contains integers stored as bitfields.
 *
 * Bit sets are typically not ordered.
 *
 * @see [BitSet32] Immutable, stores integers `0..31`.
 * @see [MutableBitSet32] Mutable, stores integers `0..31`.
 */
interface BitSet : Set<Int> {

	/**
	 * Returns a set containing all elements of the original set and the given [other] collection,
	 * which aren't already in this set.
	 *
	 * The returned set does not guarantee any specific iteration order.
	 */
	operator fun plus(other: Iterable<Int>): Set<Int>

	/**
	 * Returns a set containing all elements of the original set except the elements contained in the given [other] collection.
	 *
	 * The returned set does not guarantee any specific iteration order.
	 */
	operator fun minus(other: Iterable<Int>): BitSet

	/**
	 * Returns a set containing elements of this collection that are also contained in the specified [other] collection.
	 *
	 * The returned set does not guarantee any specific iteration order.
	 */
	infix fun intersect(other: Iterable<Int>): BitSet

	/**
	 * Returns a set containing all distinct elements from both collections.
	 *
	 * The returned set does not guarantee any specific iteration order.
	 */
	infix fun union(other: Iterable<Int>): Set<Int>

}
