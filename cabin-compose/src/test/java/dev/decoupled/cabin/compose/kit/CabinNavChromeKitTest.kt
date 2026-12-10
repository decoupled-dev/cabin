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
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.maps.CabinLane
import dev.decoupled.cabin.foundation.maps.CabinLaneDirection
import dev.decoupled.cabin.foundation.maps.CabinPlace
import dev.decoupled.cabin.foundation.maps.CabinPlaceAction
import dev.decoupled.cabin.foundation.maps.CabinPoiCategory
import dev.decoupled.cabin.foundation.maps.CabinRouteAction
import dev.decoupled.cabin.foundation.maps.CabinRouteOption
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimit
import dev.decoupled.cabin.foundation.maps.CabinTripSummaryState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Navigation chrome: lanes, speed limit, routes, trip, places, POI chips, widget, map frame. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinNavChromeKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lanesAndSpeedLimit_areSpoken() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinLaneGuidance(
                        listOf(
                            CabinLane(setOf(CabinLaneDirection.Left)),
                            CabinLane(setOf(CabinLaneDirection.Straight), recommended = true),
                            CabinLane(setOf(CabinLaneDirection.Straight, CabinLaneDirection.Right), recommended = true),
                        ),
                    )
                    CabinSpeedLimitBadge(CabinSpeedLimit(80, "km/h", exceeded = true))
                }
            }
        }
        composeRule.onNodeWithContentDescription("Recommended lanes: 2, 3 of 3").assertExists()
        composeRule.onNodeWithContentDescription("Speed limit 80 km/h, over the limit").assertExists()
    }

    @Test
    fun routeCard_capsAtThreeAndStarts() {
        val actions = mutableListOf<CabinRouteAction>()
        val options = (1..4).map { CabinRouteOption("r$it", "${20 + it} min", "${10 + it} km") }
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinRouteCard(options, "r1", { actions += it }) }
        }
        composeRule.onAllNodesWithText("24 min", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithText("22 min", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Start").performClick()
        assertEquals(listOf(CabinRouteAction.Select("r2"), CabinRouteAction.Start), actions)
    }

    @Test
    fun placeCard_callOnlyWithPhone_andPoiChipsToggle() {
        val actions = mutableListOf<CabinPlaceAction>()
        val picked = mutableListOf<String?>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    val cafe = CabinPlace("p1", "Harbor Cafe", "1 Pier Rd", "2 km", phone = "555")
                    CabinPlaceCard(cafe, { actions += it })
                    val categories = listOf(CabinPoiCategory("ev", "Charging"), CabinPoiCategory("food", "Food"))
                    CabinPoiChips(categories, "ev", { picked += it })
                    CabinTripSummary(CabinTripSummaryState("14:32", "24 min", "18 km", "42%"))
                }
            }
        }
        composeRule.onNodeWithText("Go").performClick()
        composeRule.onNodeWithText("Call").performClick()
        composeRule.onNodeWithText("Charging", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Food", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Battery at arrival", useUnmergedTree = true).assertExists()
        assertEquals(listOf(CabinPlaceAction.Navigate("p1"), CabinPlaceAction.Call("p1")), actions)
        assertEquals(listOf(null, "food"), picked)
    }

    @Test
    fun navWidget_shortcutsWithoutGuidance_andMapSlots() {
        val places = mutableListOf<String>()
        val saved = listOf(CabinPlace("h", "Home"), CabinPlace("w", "Work"), CabinPlace("g", "Gym"))
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinMapContainer(
                    map = { Text("Map") },
                    topStart = {
                        CabinNavWidget(
                            onOpen = {},
                            shortcuts = saved,
                            onPlace = { places += it.id },
                        )
                    },
                )
            }
        }
        composeRule.onNodeWithText("Map").assertExists()
        composeRule.onNodeWithText("Where to?", useUnmergedTree = true).assertExists()
        composeRule.onAllNodesWithText("Gym", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithText("Work", useUnmergedTree = true).performClick()
        assertEquals(listOf("w"), places)
    }
}
