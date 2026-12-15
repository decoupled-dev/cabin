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

package dev.decoupled.cabin.compose.kit

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Seat ventilation, steering-wheel heat and airflow presets. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinSeatClimateKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val zone = CabinClimateZone(
        "driver",
        "Driver",
        temperatureC = Signal.Value(21f, 0L),
        seatHeatLevel = Signal.Value(0, 0L),
        seatVentLevel = Signal.Value(2, 0L),
    )

    private val state = CabinClimateState(
        zones = listOf(zone),
        fanLevel = Signal.Value(2, 0L),
        fanAuto = Signal.Value(false, 0L),
        acOn = Signal.Value(true, 0L),
        recirculationOn = Signal.Value(false, 0L),
        frontDefrostOn = Signal.Value(false, 0L),
        rearDefrostOn = Signal.Value(false, 0L),
        zonesSynced = Signal.Value(false, 0L),
        airflow = CabinAirflow.Face,
        airflowOptions = listOf(CabinAirflow.Face, CabinAirflow.Floor, CabinAirflow.Windshield),
    )

    @Test
    fun seatControl_cyclesVentAndTogglesSteeringHeatWhileMoving() {
        val actions = mutableListOf<CabinClimateAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSeatClimateControl(zone, { actions += it }, steeringHeatOn = Signal.Value(false, 0L))
            }
        }
        composeRule.onNodeWithContentDescription("Driver seat ventilation, level 2 of 3").performClick()
        composeRule.onNodeWithContentDescription("Heated steering wheel").performClick()
        assertEquals(
            listOf(CabinClimateAction.SeatVentCycle("driver"), CabinClimateAction.ToggleSteeringHeat),
            actions,
        )
    }

    @Test
    fun airflow_isHeldWhileMovingAndSetsWhenParked() {
        val actions = mutableListOf<CabinClimateAction>()
        composeRule.setContent {
            Column {
                CabinTheme(vehicleState = VehicleUiState.moving()) { CabinAirflowSelector(state, { actions += it }) }
                CabinTheme(vehicleState = VehicleUiState.parked()) {
                    val parked = state.copy(airflowOptions = listOf(CabinAirflow.FaceAndFloor))
                    CabinAirflowSelector(parked, { actions += it })
                }
            }
        }
        composeRule.onNodeWithText("Feet").assertIsNotEnabled()
        composeRule.onNodeWithText("Face and feet").performClick()
        assertEquals(listOf(CabinClimateAction.SetAirflow(CabinAirflow.FaceAndFloor)), actions)
    }
}
