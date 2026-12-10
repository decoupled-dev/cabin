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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientColor
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientLightAction
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientLightState
import dev.decoupled.cabin.foundation.vehicle.CabinHotspot
import dev.decoupled.cabin.foundation.vehicle.CabinOpening
import dev.decoupled.cabin.foundation.vehicle.CabinPressureUnit
import dev.decoupled.cabin.foundation.vehicle.CabinTire
import dev.decoupled.cabin.foundation.vehicle.CabinTirePosition
import dev.decoupled.cabin.foundation.vehicle.CabinTripStat
import dev.decoupled.cabin.foundation.vehicle.CabinVehicleWarning
import dev.decoupled.cabin.foundation.vehicle.cabinFormatPressure
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tire pressure, openings, warnings, trip, vehicle view and ambient light. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinVehicleStatusKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pressure_formatsPerUnit() {
        assertEquals("230", cabinFormatPressure(230f, CabinPressureUnit.Kpa))
        assertEquals("33", cabinFormatPressure(230f, CabinPressureUnit.Psi))
        assertEquals("2.3", cabinFormatPressure(230f, CabinPressureUnit.Bar))
    }

    @Test
    fun statusCards_sayWhatTheVehicleReports() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinTirePressureCard(
                        listOf(
                            CabinTire(CabinTirePosition.FrontLeft, Signal.Value(180f, 0L), low = true),
                            CabinTire(CabinTirePosition.FrontRight, Signal.Value(230f, 0L)),
                        ),
                        CabinPressureUnit.Kpa,
                    )
                    CabinVehicleStatusCard(
                        listOf(
                            CabinOpening("trunk", "Trunk", Signal.Value(true, 0L)),
                            CabinOpening("hood", "Hood", Signal.Unavailable),
                            CabinOpening("door", "Driver door", Signal.Value(false, 0L)),
                        ),
                    )
                    CabinWarningList(
                        listOf(
                            CabinVehicleWarning("oil", "Oil change due", service = true, severity = CabinSeverity.Info),
                            CabinVehicleWarning("brake", "Brake fault", severity = CabinSeverity.Error),
                        ),
                    )
                    CabinTripComputerCard("Trip A", listOf(CabinTripStat("Distance", Signal.Value("124 km", 0L))))
                }
            }
        }
        composeRule.onNodeWithContentDescription("Front left: 180 kPa, Low").assertExists()
        composeRule.onNodeWithText("Trunk open").assertExists()
        composeRule.onNodeWithText("Hood: —").assertExists()
        composeRule.onAllNodesWithText("Driver door open").assertCountEquals(0)
        composeRule.onNodeWithText("Brake fault", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Distance: 124 km").assertExists()
    }

    @Test
    fun hotspotsAndAmbient_areGated() {
        val taps = mutableListOf<Any>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinVehicleModelSlot(
                        overlay = {
                            CabinVehicleHotspots(
                                listOf(
                                    CabinHotspot("lock", "Lock", 0.2f, 0.5f, CabinInteraction.VehicleQuick),
                                    CabinHotspot("trunk", "Trunk", 0.9f, 0.5f, CabinInteraction.VehicleAdjust),
                                ),
                                { taps += it },
                            )
                        },
                    )
                    CabinAmbientLightCard(
                        CabinAmbientLightState(true, listOf(CabinAmbientColor("blue", "Blue", BLUE)), "blue", 50),
                        { taps += it },
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription("Lock").performClick()
        composeRule.onNodeWithContentDescription("Trunk").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Blue light").assertIsNotEnabled()
        assertEquals(listOf<Any>("lock"), taps)
    }

    @Test
    fun ambient_selectsWhenParked() {
        val actions = mutableListOf<CabinAmbientLightAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinAmbientLightCard(
                    CabinAmbientLightState(true, listOf(CabinAmbientColor("blue", "Blue", BLUE)), null, 50),
                    { actions += it },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Blue light").performClick()
        assertEquals(listOf<CabinAmbientLightAction>(CabinAmbientLightAction.Select("blue")), actions)
    }

    private companion object {
        // Test fixture; real values come from the vehicle.
        const val BLUE = 0xFF2266CC.toInt()
    }
}
