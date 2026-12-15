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

import android.car.VehiclePropertyIds
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.ev.CabinFuelState
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import kotlin.math.roundToInt

/**
 * Battery, fuel and range from the energy properties: level over capacity
 * as a percent, `RANGE_REMAINING` in meters, and charging from a positive
 * `EV_BATTERY_INSTANTANEOUS_CHARGE_RATE`. Range text comes from the host,
 * which formats meters in the distance display unit.
 */
object CabinCarEnergy {

    /** Battery charge, 0 to 100, from `EV_BATTERY_LEVEL` over `INFO_EV_BATTERY_CAPACITY` (both Wh). */
    @JvmStatic
    fun batteryPercent(reader: CabinPropertyReader): Signal<Int> =
        percent(reader, VehiclePropertyIds.EV_BATTERY_LEVEL, VehiclePropertyIds.INFO_EV_BATTERY_CAPACITY)

    /** Fuel, 0 to 100, from `FUEL_LEVEL` over `INFO_FUEL_CAPACITY` (both mL). */
    @JvmStatic
    fun fuelPercent(reader: CabinPropertyReader): Signal<Int> =
        percent(reader, VehiclePropertyIds.FUEL_LEVEL, VehiclePropertyIds.INFO_FUEL_CAPACITY)

    /** Remaining range in meters. */
    @JvmStatic
    fun rangeMeters(reader: CabinPropertyReader): Signal<Float> =
        reader.readAs<Float>(VehiclePropertyIds.RANGE_REMAINING)

    /** Whether the battery is taking charge now; null when unknown. */
    @JvmStatic
    fun charging(reader: CabinPropertyReader): Boolean? =
        reader.readAs<Float>(VehiclePropertyIds.EV_BATTERY_INSTANTANEOUS_CHARGE_RATE).known()?.let { it > 0f }

    /**
     * The home energy card's state.
     *
     * @param formatRange range text for meters in the distance display unit (null when unknown)
     */
    @JvmStatic
    @JvmOverloads
    fun energyState(
        reader: CabinPropertyReader,
        formatRange: (meters: Float, unit: CabinCarUnit?) -> String,
        note: String? = null,
    ): CabinEnergyState = CabinEnergyState(
        batteryPercent = batteryPercent(reader),
        rangeText = rangeText(reader, formatRange),
        note = note,
        charging = charging(reader) ?: false,
    )

    /**
     * Fuel level and range.
     *
     * @param electricRangeText hybrids only, from the host
     */
    @JvmStatic
    @JvmOverloads
    fun fuelState(
        reader: CabinPropertyReader,
        formatRange: (meters: Float, unit: CabinCarUnit?) -> String,
        electricRangeText: Signal<String>? = null,
    ): CabinFuelState = CabinFuelState(
        percent = fuelPercent(reader),
        rangeText = rangeText(reader, formatRange),
        electricRangeText = electricRangeText,
    )

    private fun rangeText(
        reader: CabinPropertyReader,
        formatRange: (meters: Float, unit: CabinCarUnit?) -> String,
    ): Signal<String> {
        val unit = CabinCarUnits.current(reader, CabinUnitProperty.Distance).known()
        return rangeMeters(reader).mapValue { formatRange(it, unit) }
    }

    private fun percent(reader: CabinPropertyReader, levelId: Int, capacityId: Int): Signal<Int> =
        combine(reader.readAs<Float>(levelId), reader.readAs<Float>(capacityId)) { level, capacity ->
            if (capacity <= 0f) {
                Signal.Fault(CarPropertySignals.FAULT_RANGE)
            } else {
                Signal.Value((level / capacity * PercentScale).roundToInt().coerceIn(0, PercentScale), 0L)
            }
        }

    private const val PercentScale = 100
}
