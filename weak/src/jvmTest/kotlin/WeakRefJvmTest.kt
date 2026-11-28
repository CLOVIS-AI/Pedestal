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

@file:OptIn(ExperimentalWeakApi::class)

package opensavvy.pedestal.weak

import opensavvy.prepared.runner.testballoon.preparedSuite
import java.lang.ref.SoftReference
import java.lang.ref.WeakReference

val WeakRefJvmTest by preparedSuite {

	suite("fromJava") {
		test("WeakReference is cleared in both Java reference and WeakRef wrapper") {
			val obj = Any()
			val javaRef = WeakReference(obj)
			val weakRef = WeakRef.fromJava(javaRef)

			check(weakRef.read() === obj)
			check(javaRef.get() === obj)

			weakRef.clear()

			check(weakRef.read() == null)
			check(javaRef.get() == null)
			check(weakRef.isEmpty())
		}

		test("SoftReference is cleared in both Java reference and WeakRef wrapper") {
			val obj = Any()
			val javaRef = SoftReference(obj)
			val weakRef = WeakRef.fromJava(javaRef)

			check(weakRef.read() === obj)
			check(javaRef.get() === obj)

			weakRef.clear()

			check(weakRef.read() == null)
			check(javaRef.get() == null)
			check(weakRef.isEmpty())
		}
	}
}
