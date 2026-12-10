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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinChargingStation
import dev.decoupled.cabin.foundation.ev.CabinChargingStop
import dev.decoupled.cabin.foundation.ev.CabinConnector
import dev.decoupled.cabin.foundation.ev.CabinTripChargePlan
import dev.decoupled.cabin.foundation.hvac.CabinAirQuality
import dev.decoupled.cabin.foundation.hvac.CabinAirQualityState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Charging stations, stops, trip plans and air quality. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinTripKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val stop = CabinChargingStop("Harbor Plaza", 12, 80, "25 min", etaText = "14:20")

    @Test
    fun stationAndPlan_readAndAct() {
        val events = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    CabinChargingStationCard(
                        CabinChargingStation(
                            "s1",
                            "Harbor Plaza",
                            "2.1 km",
                            listOf(CabinConnector("CCS", "150 kW", 0, 4), CabinConnector("Type 2", "22 kW")),
                        ),
                        { events += "open" },
                    )
                    CabinTripChargePlanner(
                        CabinTripChargePlan("Lakeside", listOf(stop), Signal.Value(18, 0L), "3 h 10 min"),
                        { events += "start" },
                    )
                }
            }
        }
        composeRule.onNodeWithText("CCS 150 kW, 0 of 4 free", substring = true, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Arrive with 18% · 3 h 10 min · 1 charging stop").assertExists()
        composeRule.onNodeWithContentDescription(
            "Charging stop: Harbor Plaza, Arrive 12%, leave 80% · Charge 25 min · 14:20",
        ).assertExists()
        composeRule.onNodeWithText("Start").performClick()
        assertEquals(listOf("start"), events)
    }

    @Test
    fun airQuality_offersRecirculationWhenOutsideIsWorse() {
        var recirculated = false
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinAirQualityCard(
                    CabinAirQualityState(
                        Signal.Value(CabinAirQuality.Good, 0L),
                        Signal.Value(CabinAirQuality.Poor, 0L),
                        Signal.Value("55 µg/m³", 0L),
                        suggestRecirculation = true,
                    ),
                    onRecirculate = { recirculated = true },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Outside: Poor").assertExists()
        composeRule.onNodeWithText("Recirculate").performClick()
        assertEquals(true, recirculated)
    }
}
