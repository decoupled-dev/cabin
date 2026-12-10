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

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinPrimitivesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setThemed(vehicle: VehicleUiState, content: @Composable () -> Unit) {
        composeRule.setContent { CabinTheme(vehicleState = vehicle, content = content) }
    }

    // ------------------------------------------------------------ CabinButton

    @Test
    fun button_parked_firesAndMeetsTouchMinimum() {
        var clicks = 0
        setThemed(VehicleUiState.parked()) {
            CabinButton(onClick = { clicks++ }, interaction = CabinInteraction.VehicleAdjust) { Text("Save") }
        }
        composeRule.onNodeWithText("Save")
            .assertIsEnabled()
            .assertHeightIsAtLeast(CabinKitMetrics.touchMin)
            .assertWidthIsAtLeast(CabinKitMetrics.touchMin)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun button_outline_firesAndMeetsTouchMinimum() {
        var clicks = 0
        setThemed(VehicleUiState.parked()) {
            CabinButton(
                onClick = { clicks++ },
                interaction = CabinInteraction.NavigateSimple,
                style = CabinButtonStyle.Outline,
            ) { Text("Later") }
        }
        composeRule.onNodeWithText("Later")
            .assertIsEnabled()
            .assertHeightIsAtLeast(CabinKitMetrics.touchMin)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun button_moving_staysInPlaceButIgnoresTaps() {
        var clicks = 0
        setThemed(VehicleUiState.moving()) {
            CabinButton(onClick = { clicks++ }, interaction = CabinInteraction.VehicleAdjust) { Text("Save") }
        }
        composeRule.onNodeWithText("Save").assertIsDisplayed().assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun button_moving_allowsQuickInteraction() {
        var clicks = 0
        setThemed(VehicleUiState.moving()) {
            CabinButton(onClick = { clicks++ }, interaction = CabinInteraction.HvacQuick) { Text("Defrost") }
        }
        composeRule.onNodeWithText("Defrost").assertIsEnabled().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun button_absentCompliance_failsClosed() {
        var clicks = 0
        composeRule.setContent {
            // No CabinTheme: the compliance local defaults to Absent.
            CabinButton(onClick = { clicks++ }, interaction = CabinInteraction.NavigateSimple) { Text("Open") }
        }
        composeRule.onNodeWithText("Open").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    // ------------------------------------------------------------ CabinIconButton

    @Test
    fun iconButton_parked_firesByDescription() {
        var clicks = 0
        setThemed(VehicleUiState.parked()) {
            CabinIconButton(
                icon = CabinIcons.Settings,
                contentDescription = "Settings",
                onClick = { clicks++ },
                interaction = CabinInteraction.OpenComplexApp,
            )
        }
        composeRule.onNodeWithContentDescription("Settings")
            .assertIsEnabled()
            .assertWidthIsEqualTo(CabinKitMetrics.control)
            .assertHeightIsEqualTo(CabinKitMetrics.control)
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun iconButton_moving_blocked() {
        var clicks = 0
        setThemed(VehicleUiState.moving()) {
            CabinIconButton(
                icon = CabinIcons.Settings,
                contentDescription = "Settings",
                onClick = { clicks++ },
                interaction = CabinInteraction.OpenComplexApp,
            )
        }
        composeRule.onNodeWithContentDescription("Settings").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    // ------------------------------------------------------------ CabinToggleButton

    @Test
    fun toggleButton_parked_togglesAndAnnouncesState() {
        val changes = mutableListOf<Boolean>()
        setThemed(VehicleUiState.parked()) {
            CabinToggleButton(
                checked = false,
                onCheckedChange = { changes += it },
                interaction = CabinInteraction.VehicleAdjust,
                stateDescription = "Off",
            ) { Text("Auto-lock") }
        }
        composeRule.onNodeWithText("Auto-lock")
            .assertIsOff()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Off"))
            .assertHeightIsAtLeast(CabinKitMetrics.touchMin)
            .performClick()
        assertEquals(listOf(true), changes)
    }

    @Test
    fun toggleButton_moving_blocked() {
        val changes = mutableListOf<Boolean>()
        setThemed(VehicleUiState.moving()) {
            CabinToggleButton(
                checked = true,
                onCheckedChange = { changes += it },
                interaction = CabinInteraction.VehicleAdjust,
            ) { Text("Auto-lock") }
        }
        composeRule.onNodeWithText("Auto-lock").assertIsOn().assertIsNotEnabled().performClick()
        assertEquals(emptyList<Boolean>(), changes)
    }

    // ------------------------------------------------------------ CabinSegmentedControl

    @Test
    fun segmentedControl_parked_selectsOption() {
        val picked = mutableListOf<String>()
        setThemed(VehicleUiState.parked()) {
            CabinSegmentedControl(
                options = listOf("Eco", "Comfort", "Sport"),
                selected = "Comfort",
                onSelect = { picked += it },
                interaction = CabinInteraction.VehicleAdjust,
                label = { it },
                modifier = Modifier.width(600.dp),
            )
        }
        composeRule.onNodeWithContentDescription("Comfort").assertIsSelected()
        composeRule.onNodeWithContentDescription("Sport").assertIsNotSelected().performClick()
        assertEquals(listOf("Sport"), picked)
    }

    @Test
    fun segmentedControl_moving_blocked() {
        val picked = mutableListOf<String>()
        setThemed(VehicleUiState.moving()) {
            CabinSegmentedControl(
                options = listOf("Eco", "Comfort", "Sport"),
                selected = "Comfort",
                onSelect = { picked += it },
                interaction = CabinInteraction.VehicleAdjust,
                label = { it },
                modifier = Modifier.width(600.dp),
            )
        }
        composeRule.onNodeWithContentDescription("Comfort").assertIsSelected()
        composeRule.onNodeWithContentDescription("Sport").assertIsNotEnabled().performClick()
        assertEquals(emptyList<String>(), picked)
    }

    // ------------------------------------------------------------ CabinStepper

    @Test
    fun stepper_parked_stepsBothWays() {
        val steps = mutableListOf<Int>()
        setThemed(VehicleUiState.parked()) {
            CabinStepper(
                value = "21.5°",
                onDecrement = { steps += -1 },
                onIncrement = { steps += 1 },
                interaction = CabinInteraction.HvacQuick,
                decrementDescription = "Temperature down",
                incrementDescription = "Temperature up",
                valueDescription = "Temperature 21.5°",
            )
        }
        composeRule.onNodeWithContentDescription("Temperature 21.5°").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Temperature up")
            .assertHeightIsAtLeast(CabinKitMetrics.touchMin)
            .performClick()
        composeRule.onNodeWithContentDescription("Temperature down").performClick()
        assertEquals(listOf(1, -1), steps)
    }

    @Test
    fun stepper_moving_blocksAdjustButShowsValue() {
        val steps = mutableListOf<Int>()
        setThemed(VehicleUiState.moving()) {
            CabinStepper(
                value = "80%",
                onDecrement = { steps += -1 },
                onIncrement = { steps += 1 },
                interaction = CabinInteraction.VehicleAdjust,
                decrementDescription = "Charge limit down",
                incrementDescription = "Charge limit up",
            )
        }
        composeRule.onNodeWithText("80%").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Charge limit up").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("Charge limit down").assertIsNotEnabled().performClick()
        assertEquals(emptyList<Int>(), steps)
    }

    // ------------------------------------------------------------ indicators

    @Test
    fun progressBar_rendersAtTokenHeightAndClampsFraction() {
        setThemed(VehicleUiState.moving()) {
            CabinProgressBar(fraction = 1.7f, modifier = Modifier.width(200.dp).testTag("bar"))
        }
        composeRule.onNodeWithTag("bar")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(200.dp)
            .assertHeightIsEqualTo(CabinKitMetrics.progressThin)
    }

    @Test
    fun restrictedHint_showsTextWhileMoving() {
        setThemed(VehicleUiState.moving()) {
            CabinRestrictedHint("Opens when parked")
        }
        composeRule.onNodeWithText("Opens when parked").assertIsDisplayed()
    }
}
