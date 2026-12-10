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
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.adas.CabinAdasFeature
import dev.decoupled.cabin.foundation.adas.CabinAdasSetting
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.adas.CabinAttentionStage
import dev.decoupled.cabin.foundation.adas.CabinAutomationState
import dev.decoupled.cabin.foundation.adas.CabinCamera
import dev.decoupled.cabin.foundation.adas.CabinCameraState
import dev.decoupled.cabin.foundation.adas.CabinCruiseState
import dev.decoupled.cabin.foundation.adas.CabinParkingSensorState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Assistance status, automation bar, settings, attention alert and cruise. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinAdasKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun barAndReadouts_useTheSharedVocabulary() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinAutomationStateBar(
                        CabinAutomationState(
                            listOf(
                                CabinAdasFeature("lka", "Lane keeping", CabinAdasState.Active),
                                CabinAdasFeature("bsm", "Blind spot", CabinAdasState.Off),
                                CabinAdasFeature("acc", "Adaptive cruise", CabinAdasState.DriverOverride),
                            ),
                            handsOnRequired = true,
                        ),
                    )
                    CabinCruiseStatus(CabinCruiseState(CabinAdasState.Active, Signal.Value("110 km/h", 0L), gap = 2))
                    CabinDriverAttentionAlert(CabinAttentionStage.Audible, "Eyes on the road")
                    CabinDriverAttentionAlert(CabinAttentionStage.None, "Hidden")
                }
            }
        }
        composeRule.onNodeWithContentDescription("Lane keeping: Active").assertExists()
        composeRule.onNodeWithContentDescription("Adaptive cruise: Override").assertExists()
        composeRule.onNodeWithContentDescription("Blind spot: Off").assertDoesNotExist()
        composeRule.onNodeWithText("Hands on the wheel").assertExists()
        composeRule.onNodeWithContentDescription("Cruise: Active, 110 km/h, Gap 2 of 4").assertExists()
        composeRule.onNodeWithText("Watch the road", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Hidden", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun settings_areHeldWhileMoving() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinAdasSettingsList(
                    listOf(
                        CabinAdasSetting("lka", "Lane keeping", true, CabinAdasState.Enabled),
                        CabinAdasSetting(
                            "fcw",
                            "Forward collision warning",
                            null,
                            CabinAdasState.Error,
                            warning = "Camera blocked",
                        ),
                    ),
                    { _, _ -> },
                    onApplyProfile = {},
                )
            }
        }
        composeRule.onNodeWithText("Lane keeping", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Fault · Camera blocked", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Apply my assistance settings").assertIsNotEnabled()
    }

    @Test
    fun camera_switchesWhileMovingAndSensorsSpeakTheNearest() {
        val picked = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinCameraView(
                        CabinCameraState(listOf(CabinCamera("rear", "Rear"), CabinCamera("top", "Top")), "rear"),
                        { picked += it },
                        Modifier.height(CabinKitMetrics.control * 4),
                    ) {}
                    CabinParkingSensorOverlay(
                        CabinParkingSensorState(listOf(0, 1), listOf(3, null), Signal.Value("30 cm", 0L)),
                    )
                }
            }
        }
        composeRule.onNodeWithText("Top").performClick()
        assertEquals(listOf("top"), picked)
        composeRule.onNodeWithContentDescription("Nearest obstacle 30 cm").assertExists()
    }
}
