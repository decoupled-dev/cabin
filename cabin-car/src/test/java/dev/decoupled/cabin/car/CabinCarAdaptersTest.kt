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

import android.car.CarOccupantZoneManager
import android.car.VehicleAreaSeat
import android.car.VehiclePropertyIds
import android.car.VehicleUnit
import android.car.hardware.CarPropertyValue
import android.media.AudioAttributes
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.CabinOccupantZone
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Runs on the JVM with no car library: every Car constant used here is inlined. */
class CabinCarAdaptersTest {

    private val driver = VehicleAreaSeat.SEAT_ROW_1_LEFT
    private val passenger = VehicleAreaSeat.SEAT_ROW_1_RIGHT
    private val rear = VehicleAreaSeat.SEAT_ROW_2_LEFT or VehicleAreaSeat.SEAT_ROW_2_CENTER or
        VehicleAreaSeat.SEAT_ROW_2_RIGHT

    // ---------------------------------------------------------------- signals

    @Test
    fun status_mapsToSignal_neverToADefault() {
        assertEquals(
            Signal.Value(3, 9_000L),
            CarPropertySignals.toSignal(CarPropertyValue.STATUS_AVAILABLE, 3, 2_000_000_000L, 3_000_000_000L, 10_000L),
        )
        assertEquals(
            Signal.Unavailable,
            CarPropertySignals.toSignal(CarPropertyValue.STATUS_UNAVAILABLE, 3, 0L, 0L, 0L),
        )
        assertEquals(
            Signal.Fault(CarPropertySignals.FAULT_ERROR),
            CarPropertySignals.toSignal(CarPropertyValue.STATUS_ERROR, 3, 0L, 0L, 0L),
        )
        assertEquals(
            Signal.Unavailable,
            CarPropertySignals.toSignal<Int>(CarPropertyValue.STATUS_AVAILABLE, null, 0, 0, 0),
        )
    }

    @Test
    fun readAs_wrongTypeIsAFault() {
        val car = FakeVehicle().set(VehiclePropertyIds.RANGE_REMAINING, "far")
        assertEquals(
            Signal.Fault(CarPropertySignals.FAULT_TYPE),
            car.readAs<Float>(VehiclePropertyIds.RANGE_REMAINING),
        )
    }

    // ---------------------------------------------------------------- units

    @Test
    fun units_settingListsTheConfiguredUnitsAndTheCurrentOne() {
        val car = FakeVehicle().set(
            VehiclePropertyIds.DISTANCE_DISPLAY_UNITS,
            VehicleUnit.MILE,
            config = listOf(VehicleUnit.KILOMETER, VehicleUnit.MILE),
        )
        val setting = CabinCarUnits.setting(car, CabinUnitProperty.Distance) { it.id.uppercase() }!!
        assertEquals(listOf("km", "mi"), setting.options.map { it.id })
        assertEquals("KM", setting.options.first().label)
        assertEquals("mi", setting.selectedId)
        assertNull(CabinCarUnits.setting(car, CabinUnitProperty.TirePressure) { it.id })
    }

    @Test
    fun units_selectWritesTheVehicleUnitOrTheConsumptionFlag() {
        val car = FakeVehicle()
        assertTrue(CabinCarUnits.select(car, CabinUnitProperty.Distance, "km"))
        assertTrue(CabinCarUnits.select(car, CabinUnitProperty.FuelConsumption, "volume_over_distance"))
        assertFalse(CabinCarUnits.select(car, CabinUnitProperty.Distance, "parsecs"))
        assertEquals(
            listOf(
                Triple(VehiclePropertyIds.DISTANCE_DISPLAY_UNITS, 0, VehicleUnit.KILOMETER as Any),
                Triple(VehiclePropertyIds.FUEL_CONSUMPTION_UNITS_DISTANCE_OVER_VOLUME, 0, false as Any),
            ),
            car.writes,
        )
    }

    // ---------------------------------------------------------------- climate

    private fun climateCar() = FakeVehicle()
        .set(VehiclePropertyIds.HVAC_TEMPERATURE_SET, 21.5f, rear, config = listOf(160, 280, 5))
        .set(VehiclePropertyIds.HVAC_TEMPERATURE_SET, 22f, passenger)
        .set(VehiclePropertyIds.HVAC_TEMPERATURE_SET, 20f, driver)
        .set(VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, -2, driver, max = 3)
        .set(VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, 3, passenger, max = 3)
        .set(VehiclePropertyIds.HVAC_FAN_SPEED, 4, rear or driver or passenger, max = 7)
        .set(VehiclePropertyIds.HVAC_AC_ON, true, driver or passenger)
        .signal(VehiclePropertyIds.HVAC_RECIRC_ON, Signal.Fault("x"), driver or passenger)
        .set(VehiclePropertyIds.HVAC_DEFROSTER, true, CabinCarClimate.WINDOW_FRONT_WINDSHIELD)
        .set(VehiclePropertyIds.HVAC_DEFROSTER, false, CabinCarClimate.WINDOW_REAR_WINDSHIELD)
        .set(VehiclePropertyIds.HVAC_FAN_DIRECTION, CabinCarClimate.FAN_FACE_AND_FLOOR, driver)
        .set(VehiclePropertyIds.HVAC_FAN_DIRECTION_AVAILABLE, arrayOf(1, 3, 2, 6, 99), driver)
        .set(VehiclePropertyIds.HVAC_STEERING_WHEEL_HEAT, 0, max = 2)

    @Test
    fun climate_buildsZonesInSeatOrderWithRangeAndFeatures() {
        val state = CabinCarClimate.state(climateCar()) { "seat $it" }
        assertEquals(listOf(driver, passenger, rear).map(Int::toString), state.zones.map { it.id })
        assertEquals("seat $driver", state.zones.first().label)
        assertEquals(Signal.Value(20f, FakeVehicle.AtMillis), state.zones.first().temperatureC)
        // A cooling seat reads as heat off.
        assertEquals(Signal.Value(0, FakeVehicle.AtMillis), state.zones.first().seatHeatLevel)
        assertEquals(Signal.Unavailable, state.zones.last().seatHeatLevel)
        assertNull(state.zones.first().seatVentLevel)
        assertEquals(16f, state.temperatureMinC, 0f)
        assertEquals(28f, state.temperatureMaxC, 0f)
        assertEquals(0.5f, state.temperatureStepC, 0f)
        assertEquals(7, state.fanMax)
        assertEquals(Signal.Value(true, FakeVehicle.AtMillis), state.acOn)
        // A faulted switch stays a fault: it no longer reads as off.
        assertEquals(Signal.Fault("x"), state.recirculationOn)
        assertEquals(Signal.Unavailable, state.fanAuto)
        assertEquals(Signal.Value(true, FakeVehicle.AtMillis), state.frontDefrostOn)
        assertNull(state.maxDefrostOn)
        assertEquals(Signal.Value(false, FakeVehicle.AtMillis), state.steeringHeatOn)
        assertEquals(CabinAirflow.FaceAndFloor, state.airflow)
        assertEquals(
            listOf(CabinAirflow.Face, CabinAirflow.FaceAndFloor, CabinAirflow.Floor, CabinAirflow.FloorAndWindshield),
            state.airflowOptions,
        )
    }

    @Test
    fun climate_actionsWriteTheRightAreaAndRefuseGuesses() {
        val car = climateCar()
        assertTrue(CabinCarClimate.apply(car, car, CabinClimateAction.TemperatureStep(driver.toString(), -9)))
        assertTrue(CabinCarClimate.apply(car, car, CabinClimateAction.SeatHeatCycle(passenger.toString())))
        assertTrue(CabinCarClimate.apply(car, car, CabinClimateAction.ToggleRearDefrost))
        assertTrue(CabinCarClimate.apply(car, car, CabinClimateAction.ToggleSteeringHeat))
        assertTrue(CabinCarClimate.apply(car, car, CabinClimateAction.SetAirflow(CabinAirflow.Windshield)))
        // Unknown current value, unsupported property, unknown zone: nothing is written.
        assertFalse(CabinCarClimate.apply(car, car, CabinClimateAction.ToggleRecirculation))
        assertFalse(CabinCarClimate.apply(car, car, CabinClimateAction.ToggleMaxDefrost))
        assertFalse(CabinCarClimate.apply(car, car, CabinClimateAction.SeatHeatCycle("nope")))
        assertEquals(
            listOf(
                Triple(VehiclePropertyIds.HVAC_TEMPERATURE_SET, driver, 16f as Any),
                Triple(VehiclePropertyIds.HVAC_SEAT_TEMPERATURE, passenger, 0 as Any),
                Triple(VehiclePropertyIds.HVAC_DEFROSTER, CabinCarClimate.WINDOW_REAR_WINDSHIELD, true as Any),
                Triple(VehiclePropertyIds.HVAC_STEERING_WHEEL_HEAT, 0, 2 as Any),
                Triple(VehiclePropertyIds.HVAC_FAN_DIRECTION, driver, CabinCarClimate.FAN_DEFROST as Any),
            ),
            car.writes,
        )
    }

    @Test
    fun climate_withoutHvacHasNoZonesAndUnknownFan() {
        val state = CabinCarClimate.state(FakeVehicle()) { "" }
        assertTrue(state.zones.isEmpty())
        assertEquals(Signal.Unavailable, state.fanLevel)
        assertTrue(state.airflowOptions.isEmpty())
    }

    // ---------------------------------------------------------------- energy

    @Test
    fun energy_percentRangeAndCharging() {
        val car = FakeVehicle()
            .set(VehiclePropertyIds.EV_BATTERY_LEVEL, 30_000f)
            .set(VehiclePropertyIds.INFO_EV_BATTERY_CAPACITY, 80_000f)
            .set(VehiclePropertyIds.RANGE_REMAINING, 150_000f)
            .set(VehiclePropertyIds.DISTANCE_DISPLAY_UNITS, VehicleUnit.KILOMETER)
            .set(VehiclePropertyIds.EV_BATTERY_INSTANTANEOUS_CHARGE_RATE, 7_000_000f)
        val state = CabinCarEnergy.energyState(car, { m, unit -> "${(m / 1000).toInt()} ${unit?.id}" })
        assertEquals(Signal.Value(38, FakeVehicle.AtMillis), state.batteryPercent)
        assertEquals(Signal.Value("150 km", FakeVehicle.AtMillis), state.rangeText)
        assertTrue(state.charging)
    }

    @Test
    fun energy_failuresStayExplicit() {
        val car = FakeVehicle()
            .set(VehiclePropertyIds.FUEL_LEVEL, 10_000f)
            .set(VehiclePropertyIds.INFO_FUEL_CAPACITY, 0f)
        assertEquals(Signal.Fault(CarPropertySignals.FAULT_RANGE), CabinCarEnergy.fuelPercent(car))
        assertEquals(Signal.Unavailable, CabinCarEnergy.batteryPercent(car))
        val fuel = CabinCarEnergy.fuelState(car, { _, _ -> "x" })
        assertEquals(Signal.Unavailable, fuel.rangeText)
        assertNull(CabinCarEnergy.charging(car))
    }

    // ---------------------------------------------------------------- occupants and audio

    @Test
    fun occupants_mapTypeAndSeat() {
        assertEquals(
            CabinOccupantZone.Driver,
            CabinCarOccupants.zoneOf(CarOccupantZoneManager.OCCUPANT_TYPE_DRIVER, driver),
        )
        assertEquals(
            CabinOccupantZone.RearRight,
            CabinCarOccupants.zoneOf(
                CarOccupantZoneManager.OCCUPANT_TYPE_REAR_PASSENGER,
                VehicleAreaSeat.SEAT_ROW_2_RIGHT,
            ),
        )
        assertEquals(
            CabinOccupantZone.Unspecified,
            CabinCarOccupants.zoneOf(
                CarOccupantZoneManager.OCCUPANT_TYPE_REAR_PASSENGER,
                VehicleAreaSeat.SEAT_ROW_2_CENTER,
            ),
        )
    }

    @Test
    fun audio_kindFromUsagesAndGroupClamps() {
        assertEquals(
            CabinVolumeGroupKind.Navigation,
            CabinCarAudio.kindOf(intArrayOf(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)),
        )
        assertEquals(
            CabinVolumeGroupKind.Call,
            CabinCarAudio.kindOf(intArrayOf(AudioAttributes.USAGE_NOTIFICATION_RINGTONE, AudioAttributes.USAGE_ALARM)),
        )
        assertEquals(CabinVolumeGroupKind.Alert, CabinCarAudio.kindOf(intArrayOf(AudioAttributes.USAGE_ALARM)))
        val group = CabinCarAudio.group(2, "Calls", level = 40, max = 30, muted = true, usages = intArrayOf())!!
        assertEquals(30, group.level)
        assertEquals("2", group.id)
        assertNull(CabinCarAudio.group(1, "Broken", 0, 0, false, intArrayOf()))
    }
}
