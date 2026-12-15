/*
 * Copyright (C) 2026 The Cabin Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.decoupled.cabin.car

import dev.decoupled.cabin.compliance.Signal

/**
 * A vehicle signal with no public property ID (drive modes, ambient
 * light, sunroof …), which the OEM implements over its vendor properties.
 * `cabin-car` ships no vendor IDs (ADR 0008).
 */
interface CabinVendorSource<T> {

    /** The value now; [Signal.Unavailable] or [Signal.Fault] rather than a guess. */
    fun current(): Signal<T>

    /** Calls [listener] on every change until the returned handle is closed. */
    fun observe(listener: (Signal<T>) -> Unit): AutoCloseable
}
