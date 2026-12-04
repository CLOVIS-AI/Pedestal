/*
 * Copyright (c) 2025-2026, OpenSavvy and contributors.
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

@file:OptIn(ExperimentalEnumSetApi::class)

package opensavvy.enumset.datatypes

import com.benwoodworth.parameterize.parameterOf
import com.benwoodworth.parameterize.parameterize
import opensavvy.enumset.BitSet
import opensavvy.enumset.BitSet32
import opensavvy.enumset.ExperimentalEnumSetApi
import opensavvy.enumset.MutableBitSet32
import opensavvy.prepared.suite.Prepared
import opensavvy.prepared.suite.SuiteDsl
import opensavvy.prepared.suite.TestDsl
import opensavvy.prepared.suite.assertions.checkThrows
import opensavvy.prepared.suite.assertions.log
import opensavvy.prepared.suite.prepared
import opensavvy.prepared.suite.random.nextInt
import opensavvy.prepared.suite.random.random
import opensavvy.prepared.suite.random.randomInt

fun SuiteDsl.testSetValidity(
	name: String,
	maxSize: Int,
	create: (Array<Int>) -> Set<Int>,
) = suite("Set $name") {
	run {
		val set by prepared {
			create(emptyArray())
		}

		testEmptySetValidity(name, maxSize, set)
	}

	suite("One element") {
		val value by randomInt(0, maxSize)
		val set by prepared {
			create(arrayOf(value()))
		}

		test("isEmpty() should be false") {
			check(!set().isEmpty())
		}

		test("size should be 1") {
			check(set().size == 1)
		}

		test("toString() should be [x]") {
			check(set().toString() == "[${value()}]")
		}

		test("Iterator should have size 1") {
			val iter = set().iterator()
			check(iter.hasNext())
			check(iter.next() == value())
			check(!iter.hasNext())
		}

		test("The element should be contained") {
			check(value() in set())
		}

		test("Other elements should not be contained") {
			val value = value()
			val elements = (0..<maxSize)
				.filter { it != value }

			for (element in elements) {
				check(element !in set())
			}
		}

		test("Creation with an element out of range fails") {
			checkThrows<IllegalArgumentException> {
				create(arrayOf(maxSize))
			}
		}

		test("Creation with duplicates ignores them") {
			val value = value()
			val set = create(arrayOf(value, value))
			println("Creating a set which contains the value $value twice")

			check(value in set)

			for (element in 0..<maxSize) {
				if (element != value) {
					check(element !in set)
				}
			}
		}
	}

	suite("Multiple elements") {
		val targetSize by randomInt(1, maxSize - 1)
		val values by prepared {
			buildSetOfSize(targetSize(), maxSize)
		}
		val set by prepared {
			create(values().toTypedArray())
		}

		test("isEmpty() should be false") {
			check(!set().isEmpty())
		}

		test("size should be correct") {
			check(set().size == targetSize())
		}

		test("toString should mention exactly all elements, in order") {
			check(set().toString() == values().sorted().joinToString(", ", prefix = "[", postfix = "]"))
		}

		test("The iterator's size should be correct") {
			val iter = set().iterator()

			repeat(targetSize()) {
				check(iter.hasNext())
				iter.next()
			}

			check(!iter.hasNext())
		}

		test("next() should return sparse elements without hasNext()") {
			val iter = create(arrayOf(5, 7)).iterator()

			check(iter.next() == 5)
			check(iter.next() == 7)
		}

		test("All the elements should be contained") {
			for (element in values()) {
				check(element in set())
			}
		}

		test("Other elements should be not contained") {
			val targetValues = values()
			val otherValues = (0..<maxSize)
				.filter { it !in targetValues }

			for (otherValue in otherValues) {
				check(otherValue !in set())
			}
		}
	}

	suite("Full") {
		val set by prepared {
			create(Array(maxSize) { it })
		}
		testFullSetValidity(name, 32, set)
	}

	suite("Equals and hashCode") {
		parameterize {
			val itemCount by parameterOf(0, 1, 2, maxSize / 2, maxSize)

			/**
			 * A set of size `itemCount` with random items.
			 *
			 * This is a standard set, used as a control for this test.
			 */
			val hashSet by prepared {
				val allItems = (0..<maxSize).toMutableList()
				random.use { allItems.shuffle() }

				val items = HashSet<Int>()
				repeat(itemCount) {
					items.add(allItems.removeLast())
				}

				items
			}

			/**
			 * The test implementation we want to test, with the same content as `hashSet`.
			 */
			val testedSet by prepared {
				create(hashSet().toTypedArray())
			}

			test("Equals") {
				check(hashSet() == testedSet())
				check(testedSet() == hashSet())
				check(testedSet() == hashSet().toSet())
			}

			test("Equals: fast-paths") {
				check(testedSet() == testedSet())
				check(testedSet() == create(hashSet().toTypedArray()))
				check(testedSet() == BitSet32.of(hashSet()))
				check(testedSet() == MutableBitSet32(hashSet()))
				check(!testedSet().equals(null))
				check(!testedSet().equals(Any()))
				check(!testedSet().equals("not a set"))
			}

			test("HashCode") {
				check(hashSet().hashCode() == testedSet().hashCode())
			}

			if (itemCount > 0) {
				test("Inequality: different sizes") {
					val smallerSet = hashSet().toMutableSet()
					val removed = smallerSet.first()
					smallerSet.remove(removed)

					check(testedSet() != smallerSet)
					check(smallerSet != testedSet())
				}

				test("Inequality: non-Int elements") {
					val stringSet = hashSet().map { it.toString() }.toSet()
					check(testedSet() != stringSet)
					check(stringSet != testedSet())
				}
			}

			if (itemCount in 1..<maxSize) {
				test("Inequality: same size, different elements") {
					val allItems = (0..<maxSize).toSet()
					val available = allItems - hashSet()
					val modifiedSet = hashSet().toMutableSet()
					val removed = modifiedSet.first()
					modifiedSet.remove(removed)
					modifiedSet.add(available.first())

					check(testedSet() != modifiedSet)
					check(modifiedSet != testedSet())
				}
			}
		}
	}
}

fun SuiteDsl.testEmptySetValidity(
	name: String,
	maxSize: Int,
	create: Prepared<Set<Int>>,
) = suite("Empty $name") {
	val set by prepared {
		create()
	}

	test("isEmpty() should be true") {
		check(set().isEmpty())
	}

	@Suppress("ReplaceSizeZeroCheckWithIsEmpty")
	test("size should be 0") {
		check(set().size == 0)
	}

	test("toString() should be []") {
		check(set().toString() == "[]")
	}

	test("Iterator should be empty") {
		check(!set().iterator().hasNext())

		checkThrows<NoSuchElementException> {
			set().iterator().next()
		}
	}

	test("No element should be contained") {
		for (i in 0..<maxSize) {
			check(i !in set())
		}
	}

	test("Elements out of bound should not be contained") {
		check(-1 !in set())
		check(-100 !in set())
		check(maxSize !in set())
		check(maxSize + 1 !in set())
		check(maxSize + 2 !in set())
	}
}

fun SuiteDsl.testFullSetValidity(
	name: String,
	maxSize: Int,
	create: Prepared<Set<Int>>,
) = suite("Full $name") {
	val set by prepared {
		create()
	}

	test("isEmpty() should be false") {
		check(!set().isEmpty())
	}

	test("size should be $maxSize") {
		check(set().size == maxSize)
	}

	test("toString() should be [0, 1, 2, 3, …$maxSize]") {
		check(set().toString() == (0..<maxSize).joinToString(", ", "[", "]"))
	}

	test("Iterator should have size $maxSize") {
		check(set().toList().size == maxSize)
	}

	test("All elements should be contained") {
		for (i in 0..<maxSize) {
			check(i in set())
		}
	}

	test("All elements should be contained, using .containAll()") {
		check(set().containsAll((0..<maxSize).toList()))
	}

	test("Elements out of bound should not be contained") {
		check(-1 !in set())
		check(-100 !in set())
		check(maxSize !in set())
		check(maxSize + 1 !in set())
		check(maxSize + 2 !in set())
	}
}

fun SuiteDsl.testBitSetValidity(
	name: String,
	maxSize: Int,
	create: (Array<Int>) -> BitSet,
) = suite("BitSet $name") {
	testSetValidity(name, maxSize, create)

	suite("plus operator (+)") {
		test("Disjoint sets union") {
			val a = create(arrayOf(0, 1))
			val b = create(arrayOf(2, maxSize - 1))
			val result = a + b
			check(result == create(arrayOf(0, 1, 2, maxSize - 1)))
			check(result.size == 4)
		}

		test("Overlapping sets union") {
			val a = create(arrayOf(0, maxSize / 4))
			val b = create(arrayOf(maxSize / 4, maxSize / 2))
			val result = a + b
			check(result == create(arrayOf(0, maxSize / 4, maxSize / 2)))
			check(result.size == 3)
		}

		test("Union with subset produces same set") {
			val a = create(arrayOf(0, maxSize / 4))
			val b = create(arrayOf(maxSize / 4))
			check(a + b == a)
		}

		test("Union with empty set") {
			val empty = create(emptyArray())
			val a = create(arrayOf(0, maxSize / 4))
			check(a + empty == a)
			check(empty + a == a)
			check(empty + empty == empty)
		}

		test("Union with full set") {
			val full = create(Array(maxSize) { it })
			val a = create(arrayOf(0, maxSize / 4))
			check(a + full == full)
			check(full + a == full)
			check(full + full == full)
		}

		test("Commutativity") {
			val a = create(arrayOf(1, maxSize / 4, maxSize / 2))
			val b = create(arrayOf(maxSize / 4, (maxSize * 3) / 4, maxSize - 1))
			check(a + b == b + a)
		}

		test("Self union (idempotence)") {
			val a = create(arrayOf(1, maxSize / 4, maxSize / 2))
			check(a + a == a)
		}

		test("Union with generic Set<Int>") {
			val a = create(arrayOf(0, 1))
			val b = setOf(2, maxSize - 1)
			check(a + b == setOf(0, 1, 2, maxSize - 1))
			check((a + b).size == 4)
		}

		parameterize {
			val currentSize by parameterOf(0, 1, 2, maxSize / 2, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val addingSize by parameterOf(0, 1, 4)

			val addingValues by prepared {
				buildSetOfSize(addingSize, maxSize)
			}

			val addingSet by parameterOf(
				prepared("set of any type") {
					addingValues()
				},
				prepared("set of same type") {
					create(addingValues().toTypedArray())
				}
			)

			test("Adding $addingSize elements to a set of size $currentSize (${addingSet.name})") {
				val set = set()
				val result = log(set + addingSet())
				val expected = log(set.toSet() + addingSet())

				check(result == expected)
				check(result.size == expected.size)
			}
		}
	}

	suite("minus operator (-)") {
		test("Disjoint sets difference") {
			val a = create(arrayOf(0, 1))
			val b = create(arrayOf(2, maxSize - 1))
			check(a - b == a)
		}

		test("Overlapping sets difference") {
			val a = create(arrayOf(0, maxSize / 4, maxSize - 1))
			val b = create(arrayOf(maxSize / 4, maxSize / 2))
			check(a - b == create(arrayOf(0, maxSize - 1)))
		}

		test("Subtracting identical set produces empty set") {
			val a = create(arrayOf(0, maxSize / 4, maxSize - 1))
			check(a - a == create(emptyArray()))
		}

		test("Subtracting from empty set produces empty set") {
			val empty = create(emptyArray())
			val a = create(arrayOf(0, maxSize / 4))
			check(empty - a == empty)
		}

		test("Subtracting empty set produces original set") {
			val empty = create(emptyArray())
			val a = create(arrayOf(0, maxSize / 4))
			check(a - empty == a)
		}

		test("Subtracting full set produces empty set") {
			val full = create(Array(maxSize) { it })
			val a = create(arrayOf(0, maxSize / 4))
			check(a - full == create(emptyArray()))
		}

		test("Subtracting from full set") {
			val full = create(Array(maxSize) { it })
			val result = full - create(arrayOf(0, maxSize - 1))
			check(result.size == maxSize - 2)
			check(0 !in result && (maxSize - 1) !in result)
			check(1 in result && (maxSize - 2) in result)
		}

		test("Subtracting generic Set with out-of-range elements") {
			val a = create(arrayOf(0, 1, 2))
			val result = a - setOf(1, -1, maxSize, 100)
			check(result == create(arrayOf(0, 2)))
		}

		parameterize {
			val currentSize by parameterOf(0, 1, 2, maxSize / 2, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val removingSize by parameterOf(0, 1, 4)

			val removingValues by prepared {
				buildSetOfSize(removingSize, maxSize)
			}

			val removingSet by parameterOf(
				prepared("set of any type") {
					removingValues()
				},
				prepared("set of same type") {
					create(removingValues().toTypedArray())
				}
			)

			test("Removing $removingSize elements from a set of size $currentSize (${removingSet.name})") {
				val set = set()
				val result = set - removingSet()
				val expected = set.toSet() - removingSet()

				check(result == expected)
				check(result.size == expected.size)
			}
		}
	}

	suite("intersect") {
		test("Disjoint sets intersection is empty") {
			val a = create(arrayOf(0, 1))
			val b = create(arrayOf(2, maxSize - 1))
			check((a intersect b) == create(emptyArray()))
		}

		test("Overlapping sets intersection") {
			val a = create(arrayOf(0, maxSize / 4, maxSize - 1))
			val b = create(arrayOf(maxSize / 4, maxSize / 2, maxSize - 1))
			check((a intersect b) == create(arrayOf(maxSize / 4, maxSize - 1)))
		}

		test("Intersecting superset produces original set") {
			val a = create(arrayOf(0, maxSize / 4))
			val b = create(arrayOf(0, maxSize / 4, maxSize / 2))
			check((a intersect b) == a)
		}

		test("Intersecting with empty set produces empty set") {
			val empty = create(emptyArray())
			val a = create(arrayOf(0, maxSize / 4))
			check((a intersect empty) == empty)
			check((empty intersect a) == empty)
			check((empty intersect empty) == empty)
		}

		test("Intersecting with full set produces original set") {
			val full = create(Array(maxSize) { it })
			val a = create(arrayOf(0, maxSize - 1))
			check((a intersect full) == a)
			check((full intersect a) == a)
			check((full intersect full) == full)
		}

		test("Commutativity") {
			val a = create(arrayOf(1, maxSize / 4, maxSize / 2))
			val b = create(arrayOf(maxSize / 4, (maxSize * 3) / 4, maxSize - 1))
			check((a intersect b) == (b intersect a))
		}

		test("Self intersection (idempotence)") {
			val a = create(arrayOf(1, maxSize / 4, maxSize / 2))
			check((a intersect a) == a)
		}

		test("Intersecting generic Set with out-of-range elements") {
			val a = create(arrayOf(0, 1, 2))
			val result = a intersect setOf(1, 2, -1, maxSize, 100)
			check(result == create(arrayOf(1, 2)))
		}

		parameterize {
			val currentSize by parameterOf(0, 1, 2, maxSize / 2, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val retainingSize by parameterOf(0, 1, 4)

			val retainingValues by prepared {
				buildSetOfSize(retainingSize, maxSize)
			}

			val retainingSet by parameterOf(
				prepared("set of any type") {
					retainingValues()
				},
				prepared("set of same type") {
					create(retainingValues().toTypedArray())
				}
			)

			test("Retaining $retainingSize elements in a set of size $currentSize (${retainingSet.name})") {
				val set = set()
				val result = set intersect retainingSet()
				val expected = set.toSet() intersect retainingSet()

				check(result == expected)
				check(result.size == expected.size)
			}
		}
	}

	suite("union") {
		test("Disjoint sets union") {
			val a = create(arrayOf(0, 1))
			val b = create(arrayOf(2, maxSize - 1))
			val result = a union b
			check(result == create(arrayOf(0, 1, 2, maxSize - 1)))
			check(result.size == 4)
		}

		test("Overlapping sets union") {
			val a = create(arrayOf(0, maxSize / 4))
			val b = create(arrayOf(maxSize / 4, maxSize / 2))
			val result = a union b
			check(result == create(arrayOf(0, maxSize / 4, maxSize / 2)))
			check(result.size == 3)
		}

		test("Union with subset produces same set") {
			val a = create(arrayOf(0, maxSize / 4))
			val b = create(arrayOf(maxSize / 4))
			check((a union b) == a)
		}

		test("Union with empty set") {
			val empty = create(emptyArray())
			val a = create(arrayOf(0, maxSize / 4))
			check((a union empty) == a)
			check((empty union a) == a)
			check((empty union empty) == empty)
		}

		test("Union with full set") {
			val full = create(Array(maxSize) { it })
			val a = create(arrayOf(0, maxSize / 4))
			check((a union full) == full)
			check((full union a) == full)
			check((full union full) == full)
		}

		test("Commutativity") {
			val a = create(arrayOf(1, maxSize / 4, maxSize / 2))
			val b = create(arrayOf(maxSize / 4, (maxSize * 3) / 4, maxSize - 1))
			check((a union b) == (b union a))
		}

		test("Self union (idempotence)") {
			val a = create(arrayOf(1, maxSize / 4, maxSize / 2))
			check((a union a) == a)
		}

		test("Union with generic Set<Int>") {
			val a = create(arrayOf(0, 1))
			val b = setOf(2, maxSize - 1)
			val result = a union b
			check(result == setOf(0, 1, 2, maxSize - 1))
			check(result.size == 4)
		}

		test("Union with generic Iterable with out-of-range elements") {
			val a = create(arrayOf(0, 1))
			val b = listOf(2, -1, maxSize, 100)
			val result = a union b
			check(result == setOf(0, 1, 2, -1, maxSize, 100))
			check(result.size == 6)
		}

		parameterize {
			val currentSize by parameterOf(0, 1, 2, maxSize / 2, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val addingSize by parameterOf(0, 1, 4)

			val addingValues by prepared {
				buildSetOfSize(addingSize, maxSize)
			}

			val addingSet by parameterOf(
				prepared("set of any type") {
					addingValues()
				},
				prepared("set of same type") {
					create(addingValues().toTypedArray())
				}
			)

			test("Adding $addingSize elements to a set of size $currentSize (${addingSet.name})") {
				val set = set()
				val result = set union addingSet()
				val expected = set.toSet() union addingSet()

				check(result == expected)
				check(result.size == expected.size)
			}
		}
	}
}

fun SuiteDsl.testMutableSetValidity(
	name: String,
	maxSize: Int,
	create: (Array<Int>) -> MutableSet<Int>,
) = suite("MutableSet $name") {
	testSetValidity(name, maxSize, create)

	suite("clear") {
		val clearedSet by prepared {
			val set = create(arrayOf(0, 12))
			set.clear()
			set
		}

		testEmptySetValidity(name, maxSize, clearedSet)
	}

	suite("add") {
		test("Add an element to the empty set") {
			val set = create(emptyArray())
			check(set.add(5))
			check(5 in set)
			check(set.size == 1)
		}

		test("Add an element to a non-empty set") {
			val set = create(arrayOf(0, 12))
			check(set.add(5))
			check(5 in set)
			check(0 in set)
			check(12 in set)
			check(set.size == 3)
		}

		test("Add an element that is already present") {
			val set = create(arrayOf(0, 12))
			check(!set.add(12))
			check(0 in set)
			check(12 in set)
			check(set.size == 2)
		}

		for (i in listOf(-1, maxSize, maxSize + 1, Int.MAX_VALUE, Int.MIN_VALUE)) {
			test("Add an element that is out of range fails: $i") {
				val set = create(emptyArray())
				checkThrows<IllegalArgumentException> {
					set.add(i)
				}
			}
		}
	}

	suite("addAll") {
		parameterize {
			val currentSize by parameterOf(0, 1, 2, 12, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val addingSize by parameterOf(0, 1, 4)

			val addingValues by prepared {
				buildSetOfSize(addingSize, maxSize)
			}

			val addingSet by parameterOf(
				prepared("set of any type") {
					addingValues()
				},
				prepared("set of same type") {
					create(addingValues().toTypedArray())
				}
			)

			test("Adding $addingSize elements to a set of size $currentSize (${addingSet.name})") {
				val set = set()

				val willBeAdded = addingSet().filter { it !in set }

				check(set.addAll(addingSet()) == willBeAdded.isNotEmpty())
				check(set.size == currentSize + willBeAdded.size)
			}
		}

		for (i in listOf(-1, maxSize, maxSize + 1, Int.MAX_VALUE, Int.MIN_VALUE)) {
			test("Add an element that is out of range fails: $i") {
				val set = create(emptyArray())
				checkThrows<IllegalArgumentException> {
					set.addAll(listOf(i))
				}
			}
		}

		test("Self operation: addAll(this) causes no change") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			check(!set.addAll(set))
			check(set.size == 3)
		}

		test("addAll with duplicates in collection") {
			val set = create(emptyArray())
			check(set.addAll(listOf(0, 0, maxSize - 1, maxSize - 1)))
			check(set.size == 2)
			check(0 in set && (maxSize - 1) in set)
		}
	}

	suite("remove") {
		test("Remove an element from the empty set") {
			val set = create(emptyArray())
			check(!set.remove(5))
			check(set.isEmpty())
		}

		test("Remove the only element in a set") {
			val set = create(arrayOf(5))
			check(set.remove(5))
			check(set.isEmpty())
		}

		test("Remove an element that is not contained in the set") {
			val set = create(arrayOf(4, 9))
			check(!set.remove(5))
			check(!set.isEmpty())
			check(set.size == 2)
		}

		test("Remove an element in a set with multiple elements") {
			val set = create(arrayOf(1, 9, 3))
			check(set.remove(3))
			check(!set.isEmpty())
			check(set.size == 2)
		}

		for (i in listOf(-1, maxSize, maxSize + 1, Int.MAX_VALUE, Int.MIN_VALUE)) {
			test("Remove an element that is out of range: $i") {
				val set = create(arrayOf(7, 6))
				check(!set.remove(i))
				check(!set.isEmpty())
				check(set.size == 2)
			}
		}
	}

	suite("removeAll") {
		parameterize {
			val currentSize by parameterOf(0, 1, 2, 12, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val removingSize by parameterOf(0, 1, 4)

			val removingValues by prepared {
				buildSetOfSize(removingSize, maxSize)
			}

			val removingSet by parameterOf(
				prepared("set of any type") {
					removingValues()
				},
				prepared("set of same type") {
					create(removingValues().toTypedArray())
				}
			)

			test("Removing $removingSize elements from a set of size $currentSize (${removingSet.name})") {
				val set = set()

				val willBeRemoved = removingSet().filter { it in set }

				check(set.removeAll(removingSet()) == willBeRemoved.isNotEmpty())
				check(set.size == currentSize - willBeRemoved.size)
			}
		}

		test("Self operation: removeAll(this) clears the set") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			check(set.removeAll(set))
			check(set.isEmpty())
			check(!set.removeAll(set))
		}

		test("removeAll with duplicates in collection") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			check(set.removeAll(listOf(0, 0, 0)))
			check(set.size == 2)
			check(0 !in set)
		}

		test("removeAll with elements out of range") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			check(!set.removeAll(listOf(-1, maxSize, maxSize + 100, Int.MIN_VALUE, Int.MAX_VALUE)))
			check(set.size == 3)
			check(0 in set && (maxSize / 2) in set && (maxSize - 1) in set)

			check(set.removeAll(listOf(0, -1, maxSize, 100)))
			check(set.size == 2)
			check(0 !in set)
			check((maxSize / 2) in set)
			check((maxSize - 1) in set)
		}
	}

	suite("Iterator") {
		test("Remove an item while iterating") {
			val set = create(arrayOf(5, 7, 9))
			println("Iterating through set $set")
			val iter = set.iterator()

			check(iter.hasNext())
			check(iter.next() == 5)

			check(iter.hasNext())
			iter.remove()

			// 'remove' deletes the last item returned by 'next', NOT the last item as seen by hasNext
			check(5 !in set)
			check(7 in set)
			check(9 in set)
			check(set.size == 2)

			check(iter.next() == 7)

			check(iter.hasNext())
			check(iter.next() == 9)
		}

		test("Cannot remove an item before reading the first element") {
			val set = create(arrayOf(5, 7, 9))
			val iter = set.iterator()
			check(iter.hasNext())
			checkThrows<IllegalStateException> {
				iter.remove()
			}
		}

		test("Cannot remove an item twice") {
			val set = create(arrayOf(5, 7, 9))
			println("Iterating through set $set")
			val iter = set.iterator()

			check(iter.hasNext())
			check(iter.next() == 5)
			iter.remove()

			checkThrows<IllegalStateException> {
				iter.remove()
			}
		}
	}

	suite("retainAll") {
		parameterize {
			val currentSize by parameterOf(0, 1, 2, 12, maxSize - 1)

			val set by prepared {
				create(buildSetOfSize(currentSize, maxSize).toTypedArray())
			}

			val retainingSize by parameterOf(0, 1, 4)

			val retainingValues by prepared {
				buildSetOfSize(retainingSize, maxSize)
			}

			val retainingSet by parameterOf(
				prepared("set of any type") {
					retainingValues()
				},
				prepared("set of same type") {
					create(retainingValues().toTypedArray())
				}
			)

			test("Retaining $retainingSize elements in a set of size $currentSize (${retainingSet.name})") {
				val set = set()

				val willBeRemoved = set.filter { it !in retainingSet() }

				check(set.retainAll(retainingSet()) == willBeRemoved.isNotEmpty())
				check(set.size == currentSize - willBeRemoved.size)
				for (element in set) {
					check(element in retainingSet())
				}
			}
		}

		test("Remove all elements") {
			val set = create(arrayOf(5, 7, 9))

			check(set.retainAll(emptySet()))
			check(set.isEmpty())
		}

		test("Remove a single element") {
			val set = create(arrayOf(5, 7, 9))

			check(set.retainAll(setOf(1, 5, 9)))
			check(!set.isEmpty())
			check(set.size == 2)
		}

		test("Remove no elements") {
			val set = create(arrayOf(5, 7, 9))

			check(!set.retainAll(setOf(5, 7, 9)))
			check(!set.isEmpty())
			check(set.size == 3)
		}

		test("Self operation: retainAll(this) causes no change") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			check(!set.retainAll(set))
			check(set.size == 3)
		}

		test("retainAll with duplicates in collection") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			check(set.retainAll(listOf(maxSize / 2, maxSize / 2)))
			check(set.size == 1)
			check((maxSize / 2) in set)
		}

		test("retainAll with elements out of range") {
			val set = create(arrayOf(0, maxSize / 2, maxSize - 1))
			// When out-of-range elements are passed along with a subset of valid elements, only the valid subset is retained
			check(set.retainAll(listOf(0, -1, maxSize, 100, Int.MIN_VALUE, Int.MAX_VALUE)))
			check(set.size == 1)
			check(0 in set)
			check((maxSize / 2) !in set)
			check((maxSize - 1) !in set)

			// When all elements of the set are present along with out-of-range elements, no modification occurs
			val set2 = create(arrayOf(0, maxSize - 1))
			check(!set2.retainAll(listOf(0, maxSize - 1, -1, maxSize, 100)))
			check(set2.size == 2)
			check(0 in set2 && (maxSize - 1) in set2)

			// When only out-of-range elements are passed, all elements are removed
			val set3 = create(arrayOf(0, maxSize - 1))
			check(set3.retainAll(listOf(-1, maxSize, maxSize + 100, Int.MIN_VALUE, Int.MAX_VALUE)))
			check(set3.isEmpty())
		}
	}

	suite("Mutation impact on equals and hashCode") {
		test("Add element changes equality and hashCode") {
			val mut = create(arrayOf(1, 2))
			val original = setOf(1, 2)
			val updated = setOf(1, 2, 3)

			check(mut == original)
			check(original == mut)
			check(mut.hashCode() == original.hashCode())

			mut.add(3)

			check(mut != original)
			check(original != mut)
			check(mut == updated)
			check(updated == mut)
			check(mut.hashCode() == updated.hashCode())
		}

		test("Remove element changes equality and hashCode") {
			val mut = create(arrayOf(1, 2, 3))
			val target = setOf(1, 3)

			mut.remove(2)

			check(mut == target)
			check(target == mut)
			check(mut.hashCode() == target.hashCode())
		}

		test("Clear resets equality and hashCode") {
			val mut = create(arrayOf(1, 2, 3))
			mut.clear()

			check(mut == emptySet<Int>())
			check(emptySet<Int>() == mut)
			check(mut.hashCode() == 0)
		}
	}
}

private suspend fun TestDsl.buildSetOfSize(
	size: Int,
	maxSize: Int,
): Set<Int> =
	buildSet {
		while (this.size < size) {
			add(random.nextInt(0, maxSize - 1))
		}
	}
