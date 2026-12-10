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

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinDriverSide
import dev.decoupled.cabin.foundation.maps.CabinManeuver
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Driving zone, calm mode and entity header. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinZoneKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun drivingZone_speaksSpeedAndHostsSlots() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Row {
                    CabinDrivingZone(
                        "52",
                        "km/h",
                        driverSide = CabinDriverSide.Right,
                        warning = { Text("Tire pressure low") },
                        assistance = { Text("Lane keeping on") },
                    )
                    CabinEntityHeader("Pixel", subtitle = "Connected")
                }
            }
        }
        composeRule.onNodeWithContentDescription("Speed 52 km/h").assertExists()
        composeRule.onNodeWithText("Tire pressure low").assertExists()
        composeRule.onNodeWithText("Lane keeping on").assertExists()
        composeRule.onNodeWithText("Pixel", useUnmergedTree = true).assertExists()
    }

    @Test
    fun calmMode_showsTimeMediaAndTurn() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinCalmMode(
                    "14:05",
                    mediaLine = "Night Drive · Cabin Radio",
                    nextTurn = CabinNextTurnState("300 m", "Main St", CabinManeuver.TurnLeft),
                )
            }
        }
        composeRule.onNodeWithText("14:05").assertExists()
        composeRule.onNodeWithText("Night Drive · Cabin Radio").assertExists()
        composeRule.onNodeWithText("300 m · Main St", useUnmergedTree = true).assertExists()
    }

    @Test
    fun homeScaffold_keepsZoneOnDriverSideAndSlotsStable() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CabinTheme(vehicleState = VehicleUiState.moving()) {
                    CabinHomeScaffold(
                        primary = { Text("Map") },
                        card = { index -> if (index == 1) Text("Media") },
                        driverSide = CabinDriverSide.Left,
                        drivingZone = { Text("Zone") },
                    )
                }
            }
        }
        val zone = composeRule.onNodeWithText("Zone").fetchSemanticsNode().boundsInRoot
        val map = composeRule.onNodeWithText("Map").fetchSemanticsNode().boundsInRoot
        val media = composeRule.onNodeWithText("Media").fetchSemanticsNode().boundsInRoot
        assertTrue("zone left of map even in RTL", zone.right <= map.left)
        assertTrue("empty first slot keeps media in the lower half", media.top > map.top + map.height / 3)
    }
}
