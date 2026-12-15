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

/** In-memory vehicle for tests: properties by ID, each with areas, values and limits. */
class FakeVehicle : CabinPropertyReader, CabinPropertyWriter {

    class Property(
        val areas: MutableMap<Int, Signal<Any>> = mutableMapOf(),
        val config: List<Int> = emptyList(),
        val min: Map<Int, Number> = emptyMap(),
        val max: Map<Int, Number> = emptyMap(),
    )

    val properties = mutableMapOf<Int, Property>()
    val writes = mutableListOf<Triple<Int, Int, Any>>()

    fun set(
        id: Int,
        value: Any?,
        area: Int = CabinPropertyReader.GLOBAL_AREA,
        config: List<Int> = emptyList(),
        max: Number? = null,
        min: Number? = null,
    ): FakeVehicle {
        val p = properties.getOrPut(id) {
            Property(
                config = config,
                min = min?.let { mapOf(area to it) }.orEmpty(),
                max = max?.let { mapOf(area to it) }.orEmpty(),
            )
        }
        p.areas[area] = if (value == null) Signal.Unavailable else Signal.Value(value, AtMillis)
        return this
    }

    fun signal(id: Int, signal: Signal<Any>, area: Int = CabinPropertyReader.GLOBAL_AREA): FakeVehicle {
        properties.getOrPut(id) { Property() }.areas[area] = signal
        return this
    }

    override fun read(propertyId: Int, areaId: Int): Signal<Any> =
        properties[propertyId]?.areas?.get(areaId) ?: Signal.Unavailable

    override fun areaIds(propertyId: Int): IntArray = properties[propertyId]?.areas?.keys?.toIntArray() ?: IntArray(0)

    override fun configArray(propertyId: Int): List<Int> = properties[propertyId]?.config.orEmpty()

    override fun minValue(propertyId: Int, areaId: Int): Number? = properties[propertyId]?.min?.get(areaId)

    override fun maxValue(propertyId: Int, areaId: Int): Number? = properties[propertyId]?.max?.get(areaId)

    override fun write(propertyId: Int, areaId: Int, value: Any): Boolean {
        writes += Triple(propertyId, areaId, value)
        return true
    }

    companion object {
        const val AtMillis = 1_000L
    }
}
