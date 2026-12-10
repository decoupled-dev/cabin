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

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyFeedbackState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyKind
import dev.decoupled.cabin.foundation.controls.CabinQuickControl
import dev.decoupled.cabin.foundation.controls.CabinQuickControlAction
import dev.decoupled.cabin.foundation.controls.CabinQuickControlKind
import dev.decoupled.cabin.foundation.controls.CabinVolumeAction
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinSystemControlsKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun volume_muteWhileMoving() {
        val actions = mutableListOf<CabinVolumeAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinVolumeDialog(listOf(CabinVolumeGroup("media", "Media", level = 4, max = 10)), { actions += it })
            }
        }
        composeRule.onNodeWithText("4").assertExists()
        composeRule.onNodeWithContentDescription("Mute Media").performClick()
        assertEquals(listOf<CabinVolumeAction>(CabinVolumeAction.ToggleMute("media")), actions)
    }

    @Test
    fun brightness_autoToggle() {
        val actions = mutableListOf<CabinBrightnessAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinBrightnessControl(CabinBrightnessState(level = 3, max = 10, auto = true), { actions += it })
            }
        }
        composeRule.onNodeWithText("Auto").performClick()
        assertEquals(listOf<CabinBrightnessAction>(CabinBrightnessAction.ToggleAuto), actions)
    }

    @Test
    fun hardKey_showsLabelAndValue() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinHardKeyFeedback(CabinHardKeyFeedbackState(CabinHardKeyKind.Temperature, "Driver", "21.5°", 0.5f))
            }
        }
        composeRule.onNodeWithText("21.5°", useUnmergedTree = true).assertExists()
    }

    @Test
    fun inputLock_showsHoldToUnlock() {
        var unlocked = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinDisplayInputLock({ unlocked++ }) }
        }
        composeRule.onNodeWithText("Screen locked for cleaning").assertExists()
        composeRule.onNodeWithText("Hold to unlock", useUnmergedTree = true).assertExists()
        assertEquals(0, unlocked)
    }

    @Test
    fun voice_micAndIndicator() {
        var taps = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinVoiceMicButton(CabinVoicePhase.Idle, { taps++ })
                CabinListeningIndicator(CabinVoicePhase.Thinking)
            }
        }
        composeRule.onNodeWithContentDescription("Voice assistant").performClick()
        composeRule.onNodeWithContentDescription("Thinking").assertExists()
        assertEquals(1, taps)
    }

    @Test
    fun privacyChip_onlyWhileInUse() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinPrivacyChip(microphone = false, camera = false, onClick = {})
                CabinPrivacyChip(microphone = false, camera = true, onClick = { opened++ })
            }
        }
        composeRule.onNodeWithContentDescription("Camera in use").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun privacyChip_staysVisibleButHeldWhileMoving() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinPrivacyChip(microphone = true, camera = false, onClick = { opened++ })
            }
        }
        composeRule.onNodeWithContentDescription("Microphone in use").assertIsNotEnabled().performClick()
        assertEquals(0, opened)
    }

    @Test
    fun quickControls_eachRowFollowsItsOwnGate() {
        val actions = mutableListOf<CabinQuickControlAction>()
        val quick = listOf(
            CabinQuickControl("wifi", "Wi-Fi", CabinQuickControlKind.Toggle(false), CabinInteraction.NavigateSimple),
            CabinQuickControl("setup", "Set up a phone", CabinQuickControlKind.Action, CabinInteraction.ParkedOnly),
        )
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinQuickControls(quick, { actions += it }) }
        }
        composeRule.onNodeWithText("Wi-Fi").performClick()
        composeRule.onNodeWithText("Set up a phone").performClick()
        assertEquals(listOf<CabinQuickControlAction>(CabinQuickControlAction.Toggle("wifi", true)), actions)
    }

    @Test
    fun profileSwitcher_guestEntrySwitchesToExistingGuest() {
        val actions = mutableListOf<CabinProfileAction>()
        val state = CabinProfileSwitcherState(
            profiles = listOf(CabinProfile("10", "Alex Chen"), CabinProfile("12", "Guest", isGuest = true)),
            currentId = "10",
            canAddProfile = true,
        )
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinProfileSwitcher(state, { actions += it })
                CabinProfileCard(CabinProfile("10", "Alex Chen"), subtitle = "Driver")
            }
        }
        composeRule.onNodeWithContentDescription("Alex Chen, current profile").assertExists()
        composeRule.onNodeWithContentDescription("Guest").performClick()
        composeRule.onNodeWithContentDescription("Add profile").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("Driver").assertExists()
        assertEquals(listOf<CabinProfileAction>(CabinProfileAction.Switch("12")), actions)
    }

    @Test
    fun controlCenter_editIsParkedOnly() {
        var edits = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinControlCenter(
                    controls = listOf(
                        CabinQuickControl(
                            "wifi",
                            "Wi-Fi",
                            CabinQuickControlKind.Toggle(true),
                            CabinInteraction.NavigateSimple,
                        ),
                    ),
                    onAction = {},
                    profile = CabinProfile("10", "Alex Chen"),
                    onEdit = { edits++ },
                )
            }
        }
        composeRule.onNodeWithText("Alex Chen").assertExists()
        composeRule.onNodeWithText("Edit").performClick()
        composeRule.onNodeWithText("Wi-Fi").assertExists()
        assertEquals(0, edits)
    }

    @Test
    fun blockingScreen_showsNoticeAndControls() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinBlockingScreen(appName = "Video", controls = { androidx.compose.material3.Text("Controls") })
            }
        }
        composeRule.onNodeWithText("Not available while driving", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Controls").assertExists()
    }
}
