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
import android.car.VehicleUnit
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.kit.CabinUnitOption
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import dev.decoupled.cabin.foundation.kit.CabinUnitSetting

/**
 * A display unit the vehicle can report. [vehicleUnit] is the
 * `VehicleUnit` value; the two fuel consumption entries stand for the
 * boolean `FUEL_CONSUMPTION_UNITS_DISTANCE_OVER_VOLUME` and have none.
 * [id] is stable and is the option ID in [CabinUnitSetting].
 */
enum class CabinCarUnit(val id: String, val vehicleUnit: Int?) {
    Meter("m", VehicleUnit.METER),
    Kilometer("km", VehicleUnit.KILOMETER),
    Mile("mi", VehicleUnit.MILE),
    MetersPerSecond("m_s", VehicleUnit.METER_PER_SEC),
    KilometersPerHour("km_h", VehicleUnit.KILOMETERS_PER_HOUR),
    MilesPerHour("mph", VehicleUnit.MILES_PER_HOUR),
    Celsius("celsius", VehicleUnit.CELSIUS),
    Fahrenheit("fahrenheit", VehicleUnit.FAHRENHEIT),
    Kelvin("kelvin", VehicleUnit.KELVIN),
    Milliliter("ml", VehicleUnit.MILLILITER),
    Liter("l", VehicleUnit.LITER),
    UsGallon("us_gal", VehicleUnit.US_GALLON),
    ImperialGallon("imp_gal", VehicleUnit.IMPERIAL_GALLON),
    Kilopascal("kpa", VehicleUnit.KILOPASCAL),
    Psi("psi", VehicleUnit.PSI),
    Bar("bar", VehicleUnit.BAR),
    WattHour("wh", VehicleUnit.WATT_HOUR),
    KilowattHour("kwh", VehicleUnit.KILOWATT_HOUR),
    AmpereHour("ah", VehicleUnit.AMPERE_HOURS),

    /** Distance per volume, such as mpg or km/L. */
    DistanceOverVolume("distance_over_volume", null),

    /** Volume per distance, such as L/100 km. */
    VolumeOverDistance("volume_over_distance", null),
    ;

    companion object {
        /** The unit for a `VehicleUnit` value, or null for one Cabin does not know. */
        @JvmStatic
        fun of(vehicleUnit: Int): CabinCarUnit? = entries.firstOrNull { it.vehicleUnit == vehicleUnit }
    }
}

/**
 * The seven display-unit properties as [CabinUnitSetting]s for the units
 * settings page, and their current units for formatting.
 */
object CabinCarUnits {

    /** The vehicle property behind [property]. */
    @JvmStatic
    fun propertyId(property: CabinUnitProperty): Int = when (property) {
        CabinUnitProperty.Distance -> VehiclePropertyIds.DISTANCE_DISPLAY_UNITS
        CabinUnitProperty.Speed -> VehiclePropertyIds.VEHICLE_SPEED_DISPLAY_UNITS
        CabinUnitProperty.Temperature -> VehiclePropertyIds.HVAC_TEMPERATURE_DISPLAY_UNITS
        CabinUnitProperty.FuelVolume -> VehiclePropertyIds.FUEL_VOLUME_DISPLAY_UNITS
        CabinUnitProperty.FuelConsumption -> VehiclePropertyIds.FUEL_CONSUMPTION_UNITS_DISTANCE_OVER_VOLUME
        CabinUnitProperty.TirePressure -> VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS
        CabinUnitProperty.EvBattery -> VehiclePropertyIds.EV_BATTERY_DISPLAY_UNITS
    }

    /** The unit [property] is shown in now. */
    @JvmStatic
    fun current(reader: CabinPropertyReader, property: CabinUnitProperty): Signal<CabinCarUnit> {
        val id = propertyId(property)
        if (property == CabinUnitProperty.FuelConsumption) {
            return reader.readAs<Boolean>(id).mapValue {
                if (it) CabinCarUnit.DistanceOverVolume else CabinCarUnit.VolumeOverDistance
            }
        }
        return when (val raw = reader.readAs<Int>(id)) {
            is Signal.Value -> CabinCarUnit.of(raw.value)?.let { Signal.Value(it, raw.atMillis) }
                ?: Signal.Fault(CarPropertySignals.FAULT_TYPE)
            is Signal.Stale -> CabinCarUnit.of(raw.last)?.let { Signal.Stale(it, raw.atMillis) }
                ?: Signal.Fault(CarPropertySignals.FAULT_TYPE)
            Signal.Unavailable -> Signal.Unavailable
            is Signal.Fault -> raw
        }
    }

    /**
     * [property] as a setting: the units the vehicle offers (its config
     * array) and the one in use. Null when the vehicle does not support
     * the property, so the page leaves the row out.
     *
     * @param label the localized label for a unit ("km", "Miles" …)
     */
    @JvmStatic
    fun setting(
        reader: CabinPropertyReader,
        property: CabinUnitProperty,
        label: (CabinCarUnit) -> String,
    ): CabinUnitSetting? {
        val id = propertyId(property)
        if (!reader.supports(id)) return null
        val units = if (property == CabinUnitProperty.FuelConsumption) {
            listOf(CabinCarUnit.DistanceOverVolume, CabinCarUnit.VolumeOverDistance)
        } else {
            reader.configArray(id).mapNotNull(CabinCarUnit::of).distinct()
        }
        if (units.isEmpty()) return null
        val selected = current(reader, property).known()?.takeIf { it in units }
        return CabinUnitSetting(property, units.map { CabinUnitOption(it.id, label(it)) }, selected?.id)
    }

    /** Applies the option [optionId] chosen for [property]; false when it is not a unit Cabin knows. */
    @JvmStatic
    fun select(writer: CabinPropertyWriter, property: CabinUnitProperty, optionId: String): Boolean {
        val unit = CabinCarUnit.entries.firstOrNull { it.id == optionId } ?: return false
        val id = propertyId(property)
        return when {
            property == CabinUnitProperty.FuelConsumption -> when (unit) {
                CabinCarUnit.DistanceOverVolume -> writer.write(id, CabinPropertyReader.GLOBAL_AREA, true)
                CabinCarUnit.VolumeOverDistance -> writer.write(id, CabinPropertyReader.GLOBAL_AREA, false)
                else -> false
            }
            unit.vehicleUnit != null -> writer.write(id, CabinPropertyReader.GLOBAL_AREA, unit.vehicleUnit)
            else -> false
        }
    }
}
