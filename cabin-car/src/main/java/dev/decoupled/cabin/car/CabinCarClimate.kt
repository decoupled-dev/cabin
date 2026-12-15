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

import android.car.VehicleAreaSeat
import android.car.VehiclePropertyIds
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone

/**
 * Builds [CabinClimateState] from the HVAC properties and applies
 * [CabinClimateAction]s back to them.
 *
 * Zones are the area IDs of `HVAC_TEMPERATURE_SET`, front row first, left
 * to right; a zone's ID is its area ID. Set points are in °C (the property
 * is always Celsius); the range and step come from its config array.
 * Seat heat and ventilation come from the seat in the zone's front-most
 * row. Optional features the vehicle lacks are null in the state.
 *
 * Known gap: [CabinClimateState] holds AC, auto, recirculation, the
 * defrosts and sync as plain booleans, so an unknown one reads as off
 * (docs/plan/cabin-car.md).
 */
object CabinCarClimate {

    /** `VehicleAreaWindow.FRONT_WINDSHIELD` from the VHAL AIDL (not in the public car API). */
    const val WINDOW_FRONT_WINDSHIELD: Int = 0x1

    /** `VehicleAreaWindow.REAR_WINDSHIELD` from the VHAL AIDL (not in the public car API). */
    const val WINDOW_REAR_WINDSHIELD: Int = 0x2

    // VehicleHvacFanDirection from the VHAL AIDL (not in the public car API).
    internal const val FAN_FACE: Int = 0x1
    internal const val FAN_FLOOR: Int = 0x2
    internal const val FAN_FACE_AND_FLOOR: Int = 0x3
    internal const val FAN_DEFROST: Int = 0x4
    internal const val FAN_DEFROST_AND_FLOOR: Int = 0x6

    private const val TenthsPerDegree = 10f
    private const val ConfigMinIndex = 0
    private const val ConfigMaxIndex = 1
    private const val ConfigStepIndex = 2
    private const val DefaultSeatLevelMax = 3
    private const val DefaultFanMax = 5

    // The CabinClimateState defaults, used when the vehicle states no range.
    private const val DefaultMinC = 16f
    private const val DefaultMaxC = 28f
    private const val DefaultStepC = 0.5f

    private val RowLeft = VehicleAreaSeat.SEAT_ROW_1_LEFT or VehicleAreaSeat.SEAT_ROW_2_LEFT or
        VehicleAreaSeat.SEAT_ROW_3_LEFT
    private val RowCenter = VehicleAreaSeat.SEAT_ROW_1_CENTER or VehicleAreaSeat.SEAT_ROW_2_CENTER or
        VehicleAreaSeat.SEAT_ROW_3_CENTER
    private val Row1 = VehicleAreaSeat.SEAT_ROW_1_LEFT or VehicleAreaSeat.SEAT_ROW_1_CENTER or
        VehicleAreaSeat.SEAT_ROW_1_RIGHT
    private val Row2 = VehicleAreaSeat.SEAT_ROW_2_LEFT or VehicleAreaSeat.SEAT_ROW_2_CENTER or
        VehicleAreaSeat.SEAT_ROW_2_RIGHT

    /**
     * The current climate state.
     *
     * @param zoneLabel the localized label for a zone's seat area ("Driver", "Rear" …)
     */
    @JvmStatic
    fun state(reader: CabinPropertyReader, zoneLabel: (seatArea: Int) -> String): CabinClimateState {
        val tempAreas = reader.areaIds(VehiclePropertyIds.HVAC_TEMPERATURE_SET).sortedWith(seatOrder)
        val range = temperatureRange(reader, tempAreas.firstOrNull())
        val fanArea = firstArea(reader, VehiclePropertyIds.HVAC_FAN_SPEED)
        val directionArea = firstArea(reader, VehiclePropertyIds.HVAC_FAN_DIRECTION)
        return CabinClimateState(
            zones = tempAreas.map { zone(reader, it, zoneLabel(it)) },
            fanLevel = fanArea?.let { reader.readAs<Int>(VehiclePropertyIds.HVAC_FAN_SPEED, it) } ?: Signal.Unavailable,
            fanMax = fanArea?.let { reader.maxValue(VehiclePropertyIds.HVAC_FAN_SPEED, it)?.toInt() }
                ?.takeIf { it > 0 } ?: DefaultFanMax,
            fanAuto = switchOf(reader, VehiclePropertyIds.HVAC_AUTO_ON) ?: Signal.Unavailable,
            acOn = switchOf(reader, VehiclePropertyIds.HVAC_AC_ON) ?: Signal.Unavailable,
            recirculationOn = switchOf(reader, VehiclePropertyIds.HVAC_RECIRC_ON) ?: Signal.Unavailable,
            frontDefrostOn = defrosterOf(reader, WINDOW_FRONT_WINDSHIELD) ?: Signal.Unavailable,
            rearDefrostOn = defrosterOf(reader, WINDOW_REAR_WINDSHIELD) ?: Signal.Unavailable,
            zonesSynced = switchOf(reader, VehiclePropertyIds.HVAC_DUAL_ON) ?: Signal.Unavailable,
            temperatureStepC = range.step,
            temperatureMinC = range.min,
            temperatureMaxC = range.max,
            maxDefrostOn = switchOf(reader, VehiclePropertyIds.HVAC_MAX_DEFROST_ON),
            mirrorHeatOn = heatOf(reader, VehiclePropertyIds.HVAC_SIDE_MIRROR_HEAT),
            steeringHeatOn = heatOf(reader, VehiclePropertyIds.HVAC_STEERING_WHEEL_HEAT),
            airflow = directionArea?.let {
                reader.readAs<Int>(VehiclePropertyIds.HVAC_FAN_DIRECTION, it).known()?.let(::airflowOf)
            },
            airflowOptions = directionArea?.let { airflowOptions(reader, it) }.orEmpty(),
        )
    }

    /**
     * Applies [action]. Returns false when the vehicle lacks the property,
     * its current value is unknown (so a toggle would be a guess), or the
     * write could not be sent.
     */
    @JvmStatic
    @Suppress("CyclomaticComplexMethod")
    fun apply(reader: CabinPropertyReader, writer: CabinPropertyWriter, action: CabinClimateAction): Boolean =
        when (action) {
            is CabinClimateAction.TemperatureStep -> stepTemperature(reader, writer, action.zoneId, action.steps)
            is CabinClimateAction.SeatHeatCycle ->
                cycleSeat(reader, writer, VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, action.zoneId)
            is CabinClimateAction.SeatVentCycle ->
                cycleSeat(reader, writer, VehiclePropertyIds.HVAC_SEAT_VENTILATION, action.zoneId)
            is CabinClimateAction.SetFanLevel -> firstArea(reader, VehiclePropertyIds.HVAC_FAN_SPEED)
                ?.let { writer.write(VehiclePropertyIds.HVAC_FAN_SPEED, it, action.level) } ?: false
            CabinClimateAction.SetFanAuto -> firstArea(reader, VehiclePropertyIds.HVAC_AUTO_ON)
                ?.let { writer.write(VehiclePropertyIds.HVAC_AUTO_ON, it, true) } ?: false
            CabinClimateAction.ToggleAc -> toggle(reader, writer, VehiclePropertyIds.HVAC_AC_ON)
            CabinClimateAction.ToggleRecirculation -> toggle(reader, writer, VehiclePropertyIds.HVAC_RECIRC_ON)
            CabinClimateAction.ToggleSync -> toggle(reader, writer, VehiclePropertyIds.HVAC_DUAL_ON)
            CabinClimateAction.ToggleMaxDefrost -> toggle(reader, writer, VehiclePropertyIds.HVAC_MAX_DEFROST_ON)
            CabinClimateAction.ToggleFrontDefrost ->
                toggle(reader, writer, VehiclePropertyIds.HVAC_DEFROSTER, WINDOW_FRONT_WINDSHIELD)
            CabinClimateAction.ToggleRearDefrost ->
                toggle(reader, writer, VehiclePropertyIds.HVAC_DEFROSTER, WINDOW_REAR_WINDSHIELD)
            CabinClimateAction.ToggleMirrorHeat -> toggleLevel(reader, writer, VehiclePropertyIds.HVAC_SIDE_MIRROR_HEAT)
            CabinClimateAction.ToggleSteeringHeat ->
                toggleLevel(reader, writer, VehiclePropertyIds.HVAC_STEERING_WHEEL_HEAT)
            is CabinClimateAction.SetAirflow -> firstArea(reader, VehiclePropertyIds.HVAC_FAN_DIRECTION)
                ?.let { writer.write(VehiclePropertyIds.HVAC_FAN_DIRECTION, it, directionOf(action.airflow)) } ?: false
        }

    /** Front row first, then left to right (left, center, right). */
    internal val seatOrder: Comparator<Int> = compareBy<Int>({ rowOf(it) }, { sideOf(it) })

    /** 0 for the front row, 1 for the second, 2 for anything behind. */
    private fun rowOf(area: Int): Int = when {
        area and Row1 != 0 -> 0
        area and Row2 != 0 -> 1
        else -> 2
    }

    private fun sideOf(area: Int): Int = when {
        area and RowLeft != 0 -> 0
        area and RowCenter != 0 -> 1
        else -> 2
    }

    internal fun airflowOf(direction: Int): CabinAirflow? = when (direction) {
        FAN_FACE -> CabinAirflow.Face
        FAN_FACE_AND_FLOOR -> CabinAirflow.FaceAndFloor
        FAN_FLOOR -> CabinAirflow.Floor
        FAN_DEFROST_AND_FLOOR -> CabinAirflow.FloorAndWindshield
        FAN_DEFROST -> CabinAirflow.Windshield
        else -> null
    }

    internal fun directionOf(airflow: CabinAirflow): Int = when (airflow) {
        CabinAirflow.Face -> FAN_FACE
        CabinAirflow.FaceAndFloor -> FAN_FACE_AND_FLOOR
        CabinAirflow.Floor -> FAN_FLOOR
        CabinAirflow.FloorAndWindshield -> FAN_DEFROST_AND_FLOOR
        CabinAirflow.Windshield -> FAN_DEFROST
    }

    private fun zone(reader: CabinPropertyReader, area: Int, label: String): CabinClimateZone {
        val heatArea = seatAreaIn(reader, VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, area)
        val ventArea = seatAreaIn(reader, VehiclePropertyIds.HVAC_SEAT_VENTILATION, area)
        return CabinClimateZone(
            id = area.toString(),
            label = label,
            temperatureC = reader.readAs<Float>(VehiclePropertyIds.HVAC_TEMPERATURE_SET, area),
            seatHeatLevel = heatArea?.let {
                reader.readAs<Int>(VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, it).mapValue { v -> v.coerceAtLeast(0) }
            } ?: Signal.Unavailable,
            seatHeatMax = heatArea?.let { seatMax(reader, VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, it) }
                ?: DefaultSeatLevelMax,
            seatVentLevel = ventArea?.let {
                reader.readAs<Int>(VehiclePropertyIds.HVAC_SEAT_VENTILATION, it).mapValue { v -> v.coerceAtLeast(0) }
            },
            seatVentMax = ventArea?.let { seatMax(reader, VehiclePropertyIds.HVAC_SEAT_VENTILATION, it) }
                ?: DefaultSeatLevelMax,
        )
    }

    /** The seat area of [propertyId] inside [zoneArea], front-most row first. */
    private fun seatAreaIn(reader: CabinPropertyReader, propertyId: Int, zoneArea: Int): Int? =
        reader.areaIds(propertyId).filter { it and zoneArea != 0 }.minWithOrNull(seatOrder)

    private fun seatMax(reader: CabinPropertyReader, propertyId: Int, area: Int): Int =
        reader.maxValue(propertyId, area)?.toInt()?.takeIf { it > 0 } ?: DefaultSeatLevelMax

    private class TemperatureRange(val min: Float, val max: Float, val step: Float)

    private fun temperatureRange(reader: CabinPropertyReader, area: Int?): TemperatureRange {
        val config = reader.configArray(VehiclePropertyIds.HVAC_TEMPERATURE_SET)
        if (config.size > ConfigStepIndex && config[ConfigStepIndex] > 0) {
            return TemperatureRange(
                config[ConfigMinIndex] / TenthsPerDegree,
                config[ConfigMaxIndex] / TenthsPerDegree,
                config[ConfigStepIndex] / TenthsPerDegree,
            )
        }
        val min = area?.let { reader.minValue(VehiclePropertyIds.HVAC_TEMPERATURE_SET, it)?.toFloat() }
        val max = area?.let { reader.maxValue(VehiclePropertyIds.HVAC_TEMPERATURE_SET, it)?.toFloat() }
        return TemperatureRange(
            min ?: DefaultMinC,
            max?.takeIf { it > (min ?: DefaultMinC) } ?: DefaultMaxC,
            DefaultStepC,
        )
    }

    private fun firstArea(reader: CabinPropertyReader, propertyId: Int): Int? =
        reader.areaIds(propertyId).sortedWith(seatOrder).firstOrNull()

    /** A boolean property in its first area, or null when unsupported or unknown. */
    /** The switch's reading, or null when the vehicle lacks the property. */
    private fun switchOf(reader: CabinPropertyReader, propertyId: Int): Signal<Boolean>? =
        firstArea(reader, propertyId)?.let { reader.readAs<Boolean>(propertyId, it) }

    /** A heat level read as on (above 0), or null when the vehicle lacks it. */
    private fun heatOf(reader: CabinPropertyReader, propertyId: Int): Signal<Boolean>? =
        firstArea(reader, propertyId)?.let { area -> reader.readAs<Int>(propertyId, area).mapValue { it > 0 } }

    private fun defrosterOf(reader: CabinPropertyReader, window: Int): Signal<Boolean>? =
        window.takeIf { it in reader.areaIds(VehiclePropertyIds.HVAC_DEFROSTER) }
            ?.let { reader.readAs<Boolean>(VehiclePropertyIds.HVAC_DEFROSTER, it) }

    private fun airflowOptions(reader: CabinPropertyReader, area: Int): List<CabinAirflow> =
        reader.readAs<Array<*>>(VehiclePropertyIds.HVAC_FAN_DIRECTION_AVAILABLE, area).known()
            ?.mapNotNull { (it as? Int)?.let(::airflowOf) }?.distinct().orEmpty()

    private fun toggle(
        reader: CabinPropertyReader,
        writer: CabinPropertyWriter,
        propertyId: Int,
        area: Int? = firstArea(reader, propertyId),
    ): Boolean {
        if (area == null || area !in reader.areaIds(propertyId)) return false
        val now = reader.readAs<Boolean>(propertyId, area).known() ?: return false
        return writer.write(propertyId, area, !now)
    }

    /** Off goes to the highest level, any level goes off. */
    private fun toggleLevel(reader: CabinPropertyReader, writer: CabinPropertyWriter, propertyId: Int): Boolean {
        val area = firstArea(reader, propertyId) ?: return false
        val now = reader.readAs<Int>(propertyId, area).known() ?: return false
        val on = reader.maxValue(propertyId, area)?.toInt()?.takeIf { it > 0 } ?: 1
        return writer.write(propertyId, area, if (now > 0) 0 else on)
    }

    private fun stepTemperature(
        reader: CabinPropertyReader,
        writer: CabinPropertyWriter,
        zoneId: String,
        steps: Int,
    ): Boolean {
        val area = zoneId.toIntOrNull()?.takeIf { it in reader.areaIds(VehiclePropertyIds.HVAC_TEMPERATURE_SET) }
            ?: return false
        val now = reader.readAs<Float>(VehiclePropertyIds.HVAC_TEMPERATURE_SET, area).known() ?: return false
        val range = temperatureRange(reader, area)
        val next = (now + steps * range.step).coerceIn(range.min, range.max)
        return writer.write(VehiclePropertyIds.HVAC_TEMPERATURE_SET, area, next)
    }

    /** Next level up, wrapping from the highest to off; a cooling (negative) seat goes to off. */
    private fun cycleSeat(
        reader: CabinPropertyReader,
        writer: CabinPropertyWriter,
        propertyId: Int,
        zoneId: String,
    ): Boolean {
        val area = zoneId.toIntOrNull()?.let { seatAreaIn(reader, propertyId, it) } ?: return false
        val now = reader.readAs<Int>(propertyId, area).known() ?: return false
        val max = seatMax(reader, propertyId, area)
        val next = if (now < 0 || now >= max) 0 else now + 1
        return writer.write(propertyId, area, next)
    }
}
