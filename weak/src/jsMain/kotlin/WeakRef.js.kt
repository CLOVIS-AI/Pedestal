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

package opensavvy.pedestal.weak

import opensavvy.pedestal.weak.algorithms.EmptyWeakRef

private class JsWeakRef<T : Any>(
	value: T
) : WeakRef<T> {

	private var reference: js.memory.WeakRef<T>? = js.memory.WeakRef(value)

	override fun read(): T? =
		reference?.deref()
			.takeIf { it != undefined }

	@ExperimentalWeakApi
	override fun clear() {
		reference = null
	}

	override fun toString(): String =
		reference?.toString() ?: "[object WeakRef]"
}

/**
 * Implementation of [WeakRef] backed by a JS [WeakRef][js.memory.WeakRef].
 *
 * JS doesn't make a difference between weak and soft references.
 */
actual fun <T> WeakRef(value: T): WeakRef<T> =
	if (value == null) EmptyWeakRef()
	else JsWeakRef(value)

/**
 * Implementation of [WeakRef] backed by a JS [WeakRef][js.memory.WeakRef].
 *
 * JS doesn't make a difference between weak and soft references.
 */
@Suppress("FunctionName")
actual fun <T> SoftRef(value: T): WeakRef<T> =
	WeakRef(value)
