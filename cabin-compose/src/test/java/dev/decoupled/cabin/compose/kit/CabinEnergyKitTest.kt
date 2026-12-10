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
import dev.decoupled.cabin.foundation.ev.CabinChargeLimitState
import dev.decoupled.cabin.foundation.ev.CabinChargePortAction
import dev.decoupled.cabin.foundation.ev.CabinChargePortState
import dev.decoupled.cabin.foundation.ev.CabinChargeSessionState
import dev.decoupled.cabin.foundation.ev.CabinConsumptionPoint
import dev.decoupled.cabin.foundation.ev.CabinEnergyFlow
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.ev.CabinFuelState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Range, fuel, charging and energy charts. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinEnergyKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun readouts_speakWhatTheyShow() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinRangeDisplay(CabinEnergyState(Signal.Value(82, 0L), Signal.Value("340 km", 0L)))
                    CabinFuelLevel(
                        CabinFuelState(Signal.Value(10, 0L), Signal.Value("80 km", 0L), Signal.Value("30 km", 0L)),
                    )
                    CabinChargeSessionCard(
                        CabinChargeSessionState(
                            Signal.Value(62, 0L),
                            Signal.Value("50 kW", 0L),
                            Signal.Unavailable,
                            limitPercent = 80,
                            charging = true,
                        ),
                    )
                    CabinEnergyFlowDiagram(CabinEnergyFlow.Regenerating)
                    CabinSparkline(listOf(1f, 3f, 2f), "Range, rising")
                    val week = listOf(CabinConsumptionPoint("Mon", 14f))
                    CabinConsumptionChart(week, "Consumption this week", averageText = "15 kWh")
                }
            }
        }
        composeRule.onNodeWithContentDescription("Battery 82%, range 340 km").assertExists()
        composeRule.onNodeWithContentDescription("Fuel low, Fuel 10%, range 80 km, Electric 30 km").assertExists()
        composeRule.onNodeWithText("Limit 80%").assertExists()
        composeRule.onNodeWithContentDescription("Time left: Unavailable").assertExists()
        composeRule.onNodeWithContentDescription("Wheels charging the battery").assertExists()
        composeRule.onNodeWithContentDescription("Range, rising").assertExists()
        composeRule.onNodeWithContentDescription("Consumption this week").assertExists()
    }

    @Test
    fun limitAndPort_areHeldWhileMovingAndWorkParked() {
        val events = mutableListOf<Any>()
        composeRule.setContent {
            Column {
                CabinTheme(vehicleState = VehicleUiState.moving()) {
                    CabinChargeLimitControl(CabinChargeLimitState(80), { events += it })
                }
                CabinTheme(vehicleState = VehicleUiState.parked()) {
                    CabinChargePortControl(
                        CabinChargePortState(
                            Signal.Value(true, 0L),
                            cableConnected = true,
                            cableLocked = Signal.Value(true, 0L),
                        ),
                        { events += it },
                    )
                }
            }
        }
        composeRule.onNodeWithText("90%").assertIsNotEnabled()
        composeRule.onNodeWithText("Close port", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Release cable", useUnmergedTree = true).performClick()
        assertEquals(listOf<Any>(CabinChargePortAction.SetOpen(false), CabinChargePortAction.ReleaseCable), events)
    }
}
