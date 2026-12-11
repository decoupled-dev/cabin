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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinWallpaper
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.vehicle.CabinValetAction
import dev.decoupled.cabin.foundation.vehicle.CabinValetState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Video, valet and wallpaper only act while parked. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinParkedKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun moving_removesTheVideoPicture() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinVideoPlayerChrome(CabinMediaNowPlayingState.empty(), {}) { Text("Picture") }
            }
        }
        composeRule.onNodeWithText("Picture").assertDoesNotExist()
        composeRule.onNodeWithText("Video is available when parked").assertExists()
    }

    @Test
    fun parked_showsTheVideoPicture() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinVideoPlayerChrome(CabinMediaNowPlayingState.empty(), {}) { Text("Picture") }
            }
        }
        composeRule.onNodeWithText("Picture").assertExists()
    }

    @Test
    fun parked_valetAndWallpaperAct_movingHoldsThem() {
        val events = mutableListOf<Any>()
        composeRule.setContent {
            Column {
                CabinTheme(vehicleState = VehicleUiState.parked()) {
                    Column {
                        CabinValetModeFlow(CabinValetState(false, listOf("Glovebox locked")), { events += it })
                        CabinWallpaperPicker(
                            listOf(CabinWallpaper("dunes", "Dunes"), CabinWallpaper("night", "Night")),
                            "dunes",
                            { events += it },
                        ) {}
                    }
                }
                CabinTheme(vehicleState = VehicleUiState.moving()) {
                    CabinValetModeFlow(CabinValetState(true, emptyList()), {})
                }
            }
        }
        composeRule.onNodeWithText("Turn on valet mode").performClick()
        composeRule.onNodeWithText("Night", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Turn off").assertIsNotEnabled()
        assertEquals(listOf<Any>(CabinValetAction.Enable, "night"), events)
    }
}
