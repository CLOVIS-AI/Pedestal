/*
 * Copyright (c) 2024-2026, OpenSavvy and contributors.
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

@file:OptIn(ExperimentalWeakApi::class, ExperimentalNativeApi::class)

package opensavvy.pedestal.weak

import opensavvy.pedestal.weak.algorithms.EmptyWeakRef
import opensavvy.pedestal.weak.algorithms.FakeWeakRef
import opensavvy.prepared.runner.testballoon.preparedSuite
import opensavvy.prepared.suite.SuiteDsl
import kotlin.experimental.ExperimentalNativeApi

private fun SuiteDsl.verifyRef(
	name: String,
	createRef: (Any?) -> WeakRef<Any?>,
) = suite(name) {
	test("Value is accessible initially") {
		val obj = Any()
		val ref = createRef(obj)

		check(ref.read() === obj)
		check(!ref.isEmpty())
		check(ref.isNotEmpty())
	}

	test("Clearing removes the reference") {
		val obj = Any()
		val ref = createRef(obj)

		ref.clear()

		check(ref.read() == null)
		check(ref.isEmpty())
		check(!ref.isNotEmpty())
	}

	test("Clearing multiple times is allowed") {
		val obj = Any()
		val ref = createRef(obj)

		ref.clear()
		ref.clear()

		check(ref.read() == null)
		check(ref.isEmpty())
		check(!ref.isNotEmpty())
	}

	test("null value can be cleared") {
		val ref = createRef(null)

		check(ref.read() == null)
		check(ref.isEmpty())

		ref.clear()

		check(ref.read() == null)
		check(ref.isEmpty())
	}
}

val WeakRefTest by preparedSuite {

	verifyRef("WeakRef", ::WeakRef)
	verifyRef("SoftRef", ::SoftRef)
	verifyRef("FakeWeakRef", ::FakeWeakRef)

	suite("EmptyWeakRef") {
		test("Is always empty and can be cleared") {
			val ref = EmptyWeakRef()

			check(ref.read() == null)
			check(ref.isEmpty())
			check(!ref.isNotEmpty())

			ref.clear()

			check(ref.read() == null)
			check(ref.isEmpty())
			check(!ref.isNotEmpty())
		}
	}
}
