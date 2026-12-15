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

import android.car.hardware.CarPropertyValue
import dev.decoupled.cabin.compliance.Signal

/**
 * Read access to vehicle properties, as the Cabin adapters need it.
 * [CarPropertySource] implements it over `CarPropertyManager`; tests use a
 * fake. Every answer is explicit: an unsupported property has no area IDs
 * and reads as [Signal.Unavailable], an error or a missing permission
 * reads as [Signal.Fault]. Nothing is ever a default value (ADR 0008).
 */
interface CabinPropertyReader {

    /** The value of [propertyId] in [areaId]. */
    fun read(propertyId: Int, areaId: Int = GLOBAL_AREA): Signal<Any>

    /** Area IDs the vehicle supports for [propertyId]; empty when unsupported or not permitted. */
    fun areaIds(propertyId: Int): IntArray

    /** The property's config array; empty when it has none. */
    fun configArray(propertyId: Int): List<Int>

    /** Lowest value allowed in [areaId], or null when the vehicle states none. */
    fun minValue(propertyId: Int, areaId: Int): Number?

    /** Highest value allowed in [areaId], or null when the vehicle states none. */
    fun maxValue(propertyId: Int, areaId: Int): Number?

    companion object {
        /** Area ID of global (not zoned) properties. */
        const val GLOBAL_AREA: Int = 0
    }
}

/** Write access to vehicle properties. Writes fail quietly when unsupported or not permitted. */
fun interface CabinPropertyWriter {

    /**
     * Sets [propertyId] in [areaId] to [value] (a `Boolean`, `Int` or
     * `Float`). Returns false when the write could not be sent.
     */
    fun write(propertyId: Int, areaId: Int, value: Any): Boolean
}

/** Whether the vehicle supports [propertyId] at all. */
fun CabinPropertyReader.supports(propertyId: Int): Boolean = areaIds(propertyId).isNotEmpty()

/**
 * [read] as a [T]; a value of another type is a fault
 * ([CarPropertySignals.FAULT_TYPE]), never a cast failure.
 */
inline fun <reified T : Any> CabinPropertyReader.readAs(
    propertyId: Int,
    areaId: Int = CabinPropertyReader.GLOBAL_AREA,
): Signal<T> = when (val signal = read(propertyId, areaId)) {
    is Signal.Value -> (signal.value as? T)?.let { Signal.Value(it, signal.atMillis) }
        ?: Signal.Fault(CarPropertySignals.FAULT_TYPE)
    is Signal.Stale -> (signal.last as? T)?.let { Signal.Stale(it, signal.atMillis) }
        ?: Signal.Fault(CarPropertySignals.FAULT_TYPE)
    Signal.Unavailable -> Signal.Unavailable
    is Signal.Fault -> signal
}

/**
 * Maps `CarPropertyValue` status and timing to [Signal], without touching
 * Car classes at run time (the status constants are inlined).
 */
object CarPropertySignals {
    /** The property reported an error. */
    const val FAULT_ERROR: String = "car_property_error"

    /** The app lacks the permission the property needs. */
    const val FAULT_PERMISSION: String = "car_property_permission"

    /** The value had an unexpected type. */
    const val FAULT_TYPE: String = "car_property_type"

    /** Reading failed in the car service. */
    const val FAULT_READ: String = "car_property_read"

    /** A value needed to derive this one (a capacity, say) was zero or negative. */
    const val FAULT_RANGE: String = "car_property_range"

    /**
     * @param status `CarPropertyValue.getStatus()`
     * @param timestampNanos `CarPropertyValue.getTimestamp()`, elapsed-realtime nanoseconds
     * @param nowElapsedNanos elapsed realtime now, in nanoseconds
     * @param nowEpochMillis wall clock now, to turn [timestampNanos] into epoch millis
     */
    @JvmStatic
    fun <T : Any> toSignal(
        status: Int,
        value: T?,
        timestampNanos: Long,
        nowElapsedNanos: Long,
        nowEpochMillis: Long,
    ): Signal<T> = when (status) {
        CarPropertyValue.STATUS_AVAILABLE -> if (value == null) {
            Signal.Unavailable
        } else {
            Signal.Value(value, epochMillis(timestampNanos, nowElapsedNanos, nowEpochMillis))
        }
        CarPropertyValue.STATUS_UNAVAILABLE -> Signal.Unavailable
        else -> Signal.Fault(FAULT_ERROR)
    }

    /** Wall-clock millis of an elapsed-realtime [timestampNanos]. */
    @JvmStatic
    fun epochMillis(timestampNanos: Long, nowElapsedNanos: Long, nowEpochMillis: Long): Long =
        nowEpochMillis - (nowElapsedNanos - timestampNanos) / NanosPerMilli

    private const val NanosPerMilli = 1_000_000L
}

/** [Signal] with its value mapped; the other states pass through. */
internal inline fun <T, R> Signal<T>.mapValue(transform: (T) -> R): Signal<R> = when (this) {
    is Signal.Value -> Signal.Value(transform(value), atMillis)
    is Signal.Stale -> Signal.Stale(transform(last), atMillis)
    Signal.Unavailable -> Signal.Unavailable
    is Signal.Fault -> this
}

/**
 * Two signals combined: a fault wins, then unavailable, then stale; the
 * result's time is the older of the two.
 */
internal fun <A, B, R> combine(a: Signal<A>, b: Signal<B>, transform: (A, B) -> Signal<R>): Signal<R> {
    val av = a.known()
    val bv = b.known()
    return when {
        a is Signal.Fault -> a
        b is Signal.Fault -> b
        av == null || bv == null -> Signal.Unavailable
        else -> stamp(transform(av, bv), stale = a is Signal.Stale || b is Signal.Stale, at = minOf(a.time(), b.time()))
    }
}

/** A combined value, re-timed to [at] and marked stale when an input was. */
private fun <R> stamp(result: Signal<R>, stale: Boolean, at: Long): Signal<R> = when {
    result !is Signal.Value -> result
    stale -> Signal.Stale(result.value, at)
    else -> Signal.Value(result.value, at)
}

/** The value or last known value, or null when there is none. */
internal fun <T> Signal<T>.known(): T? = when (this) {
    is Signal.Value -> value
    is Signal.Stale -> last
    else -> null
}

private fun Signal<*>.time(): Long = when (this) {
    is Signal.Value -> atMillis
    is Signal.Stale -> atMillis
    else -> 0L
}
