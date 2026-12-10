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

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.comms.CabinProjectionAction
import dev.decoupled.cabin.foundation.comms.CabinProjectionState
import dev.decoupled.cabin.foundation.comms.CabinProjectionStatus
import dev.decoupled.cabin.foundation.maps.CabinPlace
import dev.decoupled.cabin.foundation.maps.CabinPlaceAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Destination search and the projection card. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinNavSearchKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val home = CabinPlace("home", "Home", address = "12 Elm St", distanceText = "4 km")

    @Test
    fun emptyQuery_offersVoiceAndRecentsWhileMoving() {
        val actions = mutableListOf<CabinPlaceAction>()
        var voice = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinNavSearch(
                    "",
                    {},
                    emptyList(),
                    { actions += it },
                    recents = listOf(home),
                    onVoiceRequest = { voice++ },
                )
            }
        }
        composeRule.onNodeWithText("Say a destination", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Recent").assertExists()
        composeRule.onNodeWithText("4 km · 12 Elm St", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Home", useUnmergedTree = true).performClick()
        assertEquals(1, voice)
        assertEquals(listOf(CabinPlaceAction.Navigate("home")), actions)
    }

    @Test
    fun queryWithoutHits_saysSo() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinNavSearch("zzz", {}, emptyList(), {}, recents = listOf(home))
            }
        }
        composeRule.onNodeWithText("No places found").assertExists()
        composeRule.onNodeWithText("Home", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun projectionCard_opensWhenConnectedAndReconnectsAfterFailure() {
        val actions = mutableListOf<CabinProjectionAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                androidx.compose.foundation.layout.Column {
                    CabinProjectionCard(
                        CabinProjectionState("Phone link", "Pixel", CabinProjectionStatus.Connected),
                        { actions += it },
                    ) { Text("Projected") }
                    val failed = CabinProjectionState("Phone link", "Pixel", CabinProjectionStatus.Failed)
                    CabinProjectionCard(failed, { actions += it })
                }
            }
        }
        composeRule.onNodeWithText("Projected", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Couldn't connect to Pixel").assertExists()
        composeRule.onNodeWithText("Reconnect", useUnmergedTree = true).performClick()
        assertEquals(listOf(CabinProjectionAction.Open, CabinProjectionAction.Reconnect), actions)
    }
}
