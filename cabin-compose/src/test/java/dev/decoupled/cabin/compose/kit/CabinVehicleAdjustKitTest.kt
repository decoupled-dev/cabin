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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorAction
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorSide
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorState
import dev.decoupled.cabin.foundation.vehicle.CabinPositionAction
import dev.decoupled.cabin.foundation.vehicle.CabinSeatMemoryAction
import dev.decoupled.cabin.foundation.vehicle.CabinSeatMemoryState
import dev.decoupled.cabin.foundation.vehicle.CabinWindow
import dev.decoupled.cabin.foundation.vehicle.CabinWiperSettingsState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Jog controls, windows, mirrors, seat memory, trunk and wiper settings. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinVehicleAdjustKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val windows = listOf(CabinWindow("fl", "Front left", Signal.Value(40, 0L)))

    @Test
    fun jog_startsOnPressAndStopsOnRelease() {
        val actions = mutableListOf<CabinPositionAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinWindowControl(windows, { actions += it }) }
        }
        composeRule.onNodeWithText("40%").assertExists()
        composeRule.onNodeWithContentDescription("Open Front left").performTouchInput { down(center) }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Open Front left").performTouchInput { up() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Close Front left").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(
            listOf(
                CabinPositionAction.Start("fl", increase = true),
                CabinPositionAction.Stop("fl"),
                CabinPositionAction.Start("fl", increase = false),
                CabinPositionAction.Stop("fl"),
            ),
            actions,
        )
    }

    @Test
    fun jog_stopsWhenTheVehicleStartsMovingMidPress() {
        val actions = mutableListOf<CabinPositionAction>()
        var vehicle by mutableStateOf(VehicleUiState.parked())
        composeRule.setContent {
            CabinTheme(vehicleState = vehicle) { CabinWindowControl(windows, { actions += it }) }
        }
        composeRule.onNodeWithContentDescription("Open Front left").performTouchInput { down(center) }
        composeRule.waitForIdle()
        vehicle = VehicleUiState.moving()
        composeRule.waitForIdle()
        assertEquals(listOf(CabinPositionAction.Start("fl", true), CabinPositionAction.Stop("fl")), actions)
        composeRule.onNodeWithContentDescription("Open Front left").assertIsNotEnabled()
    }

    @Test
    fun mirrorsAndSeatMemory_whenParked() {
        val events = mutableListOf<Any>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    val mirrors = CabinMirrorState(CabinMirrorSide.Left, Signal.Value(false, 0L))
                    CabinMirrorControl(mirrors, { events += it })
                    CabinSeatMemory(CabinSeatMemoryState(slots = 2, active = 1), { events += it })
                    CabinWiperSettings(CabinWiperSettingsState(autoWipers = true, serviceMode = false), {})
                }
            }
        }
        composeRule.onNodeWithText("Right").performClick()
        composeRule.onNodeWithText("Fold", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("Tilt mirror up").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithContentDescription("Recall position 2").performClick()
        composeRule.onNodeWithContentDescription("Save position 1").performClick()
        composeRule.onNodeWithText("Service position", useUnmergedTree = true).assertExists()
        assertEquals(
            listOf(
                CabinMirrorAction.Select(CabinMirrorSide.Right),
                CabinMirrorAction.ToggleFold,
                CabinMirrorAction.Move(CabinPositionAction.Start("tilt", true)),
                CabinMirrorAction.Move(CabinPositionAction.Stop("tilt")),
                CabinSeatMemoryAction.Recall(2),
                CabinSeatMemoryAction.Save(1),
            ),
            events,
        )
    }

    @Test
    fun trunk_holdsToConfirmAndHidesWhileUnknown() {
        val toggles = mutableListOf<Boolean>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    CabinTrunkControl("Trunk", Signal.Value(false, 0L), { toggles += it })
                    CabinTrunkControl("Frunk", Signal.Unavailable, { toggles += it })
                }
            }
        }
        composeRule.onNodeWithText("Trunk closed").assertExists()
        composeRule.onNodeWithText("Hold to open Frunk", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Hold to open Trunk").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(true), toggles)
    }
}
