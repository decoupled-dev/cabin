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
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinUnitOption
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import dev.decoupled.cabin.foundation.kit.CabinUnitSetting
import dev.decoupled.cabin.foundation.maps.CabinWaypoint
import dev.decoupled.cabin.foundation.maps.CabinWaypointAction
import dev.decoupled.cabin.foundation.media.CabinAudioSettingsState
import dev.decoupled.cabin.foundation.media.CabinEqBand
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Units, audio settings and waypoints. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinSettingsPanelsKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val stops = listOf(
        CabinWaypoint("a", "Depot"),
        CabinWaypoint("b", "Supercharger", charging = true, etaText = "14:20"),
    )

    @Test
    fun parked_unitsAndWaypointsAct() {
        val events = mutableListOf<Any>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    CabinUnitsSettings(
                        listOf(
                            CabinUnitSetting(
                                CabinUnitProperty.Distance,
                                listOf(CabinUnitOption("km", "km"), CabinUnitOption("mi", "mi")),
                                "km",
                            ),
                            CabinUnitSetting(CabinUnitProperty.EvBattery, listOf(CabinUnitOption("kwh", "kWh")), "kwh"),
                        ),
                        { p, id -> events += p to id },
                    )
                    CabinWaypointList(stops, { events += it })
                }
            }
        }
        composeRule.onNodeWithText("Battery energy").assertDoesNotExist()
        composeRule.onNodeWithText("mi").performClick()
        composeRule.onNodeWithContentDescription("Move Supercharger up").performClick()
        composeRule.onNodeWithContentDescription("Move Depot up").assertDoesNotExist()
        composeRule.onNodeWithText("Charging stop · 14:20", useUnmergedTree = true).assertExists()
        assertEquals(listOf<Any>(CabinUnitProperty.Distance to "mi", CabinWaypointAction.Move("b", 0)), events)
    }

    @Test
    fun moving_holdsEditingButKeepsOpening() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinAudioSettingsPanel(
                        CabinAudioSettingsState(0f, 0f, listOf(CabinEqBand("Bass", 2))),
                        {},
                    )
                    CabinWaypointList(stops, {})
                }
            }
        }
        composeRule.onNodeWithText("Reset").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Remove Depot").assertIsNotEnabled()
        composeRule.onNodeWithText("1. Depot", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Fade, Front 50%, rear 50%").assertExists()
        composeRule.onNodeWithContentDescription("Bass, +2 dB").assertExists()
    }
}
