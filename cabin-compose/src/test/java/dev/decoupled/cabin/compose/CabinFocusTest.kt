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

package dev.decoupled.cabin.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performRotaryScrollInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.kit.CabinButton
import dev.decoupled.cabin.compose.kit.CabinFocusArea
import dev.decoupled.cabin.compose.kit.CabinMultiPositionSelector
import dev.decoupled.cabin.compose.kit.CabinPicker
import dev.decoupled.cabin.compose.kit.CabinSlider
import dev.decoupled.cabin.compose.kit.CabinStepper
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.view.KeyEvent as AndroidKeyEvent

/** Rotary and D-pad behavior: focus moves, focus areas (restore, nudge), direct manipulation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinFocusTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** Kit controls take focus only outside touch mode, as under a rotary controller. */
    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun KeyboardMode(vehicle: VehicleUiState, content: @Composable () -> Unit) {
        val inputMode = LocalInputModeManager.current
        inputMode.requestInputMode(InputMode.Keyboard)
        CabinTheme(vehicleState = vehicle) { content() }
    }

    @Composable
    private fun TagButton(tag: String, interaction: CabinInteraction = CabinInteraction.NavigateSimple) {
        CabinButton(onClick = {}, interaction = interaction, modifier = Modifier.testTag(tag)) { Text(tag) }
    }

    private val notFocused = SemanticsMatcher("is not focused") {
        it.config.getOrElse(SemanticsProperties.Focused) { false } == false
    }

    private fun key(code: Int, shift: Boolean = false, action: Int = AndroidKeyEvent.ACTION_DOWN) = KeyEvent(
        AndroidKeyEvent(0L, 0L, action, code, 0, if (shift) AndroidKeyEvent.META_SHIFT_ON else 0),
    )

    private fun nudge(tag: String, code: Int, shift: Boolean = false) {
        composeRule.onNodeWithTag(tag).performKeyPress(key(code, shift))
        composeRule.onNodeWithTag(tag).performKeyPress(key(code, shift, AndroidKeyEvent.ACTION_UP))
        composeRule.waitForIdle()
    }

    @Composable
    private fun TwoAreas(rightDefault: FocusRequester? = null) {
        Row {
            CabinFocusArea {
                Column {
                    TagButton("a1")
                    TagButton("a2")
                }
            }
            CabinFocusArea(defaultFocus = rightDefault) {
                Column {
                    TagButton("b1")
                    if (rightDefault != null) {
                        CabinButton(
                            onClick = {},
                            interaction = CabinInteraction.NavigateSimple,
                            modifier = Modifier.testTag("b2").focusRequester(rightDefault),
                        ) { Text("b2") }
                    } else {
                        TagButton("b2")
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ focus moves

    @Test
    fun dpad_movesFocusBetweenControls() {
        composeRule.setContent {
            KeyboardMode(VehicleUiState.parked()) {
                Row {
                    TagButton("first")
                    TagButton("second")
                }
            }
        }
        composeRule.onNodeWithTag("first").requestFocus().assertIsFocused()
        composeRule.onNodeWithTag("first").performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.onNodeWithTag("second").assertIsFocused()
    }

    @Test
    fun dpad_skipsControlsTheEngineBlocks() {
        composeRule.setContent {
            KeyboardMode(VehicleUiState.moving()) {
                Row {
                    TagButton("play", CabinInteraction.MediaTransport)
                    TagButton("browse", CabinInteraction.MediaComplex)
                    TagButton("next", CabinInteraction.MediaTransport)
                }
            }
        }
        composeRule.onNodeWithTag("play").requestFocus().assertIsFocused()
        composeRule.onNodeWithTag("play").performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.onNodeWithTag("browse").assert(notFocused)
        composeRule.onNodeWithTag("next").assertIsFocused()
    }

    // ------------------------------------------------------------ focus areas

    @Test
    fun nudge_systemNavigationKey_movesToAdjacentArea() {
        composeRule.setContent { KeyboardMode(VehicleUiState.parked()) { TwoAreas() } }
        composeRule.onNodeWithTag("a2").requestFocus()
        nudge("a2", AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT)
        composeRule.onNodeWithTag("b1").assertIsFocused()
    }

    @Test
    fun nudge_shiftDpad_movesToAdjacentArea() {
        composeRule.setContent { KeyboardMode(VehicleUiState.parked()) { TwoAreas() } }
        composeRule.onNodeWithTag("a1").requestFocus()
        nudge("a1", AndroidKeyEvent.KEYCODE_DPAD_RIGHT, shift = true)
        composeRule.onNodeWithTag("b1").assertIsFocused()
    }

    @Test
    fun nudge_noAreaInDirection_keepsFocus() {
        composeRule.setContent { KeyboardMode(VehicleUiState.parked()) { TwoAreas() } }
        composeRule.onNodeWithTag("a1").requestFocus()
        nudge("a1", AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT)
        composeRule.onNodeWithTag("a1").assertIsFocused()
    }

    @Test
    fun area_restoresLastFocusedChild() {
        composeRule.setContent { KeyboardMode(VehicleUiState.parked()) { TwoAreas() } }
        composeRule.onNodeWithTag("a2").requestFocus()
        nudge("a2", AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT)
        composeRule.onNodeWithTag("b1").assertIsFocused()
        composeRule.onNodeWithTag("b1").performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.onNodeWithTag("b2").assertIsFocused()

        nudge("b2", AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT)
        composeRule.onNodeWithTag("a2").assertIsFocused()
        nudge("a2", AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT)
        composeRule.onNodeWithTag("b2").assertIsFocused()
    }

    @Test
    fun area_defaultFocus_usedWhenNothingRemembered() {
        composeRule.setContent {
            val requester = remember { FocusRequester() }
            KeyboardMode(VehicleUiState.parked()) { TwoAreas(rightDefault = requester) }
        }
        composeRule.onNodeWithTag("a1").requestFocus()
        nudge("a1", AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT)
        composeRule.onNodeWithTag("b2").assertIsFocused()
    }

    @Test
    fun area_initialFocus_focusesFirstChild() {
        composeRule.setContent {
            KeyboardMode(VehicleUiState.parked()) {
                Row {
                    CabinFocusArea { TagButton("a1") }
                    CabinFocusArea(initialFocus = true) { TagButton("b1") }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("b1").assertIsFocused()
    }

    // ------------------------------------------------------------ direct manipulation

    @Composable
    private fun SliderUnderTest(vehicle: VehicleUiState, onValue: (Float) -> Unit) {
        var value by remember { mutableFloatStateOf(60f) }
        KeyboardMode(vehicle) {
            CabinSlider(
                value = value,
                onValueChange = {
                    value = it
                    onValue(it)
                },
                interaction = CabinInteraction.VehicleAdjust,
                contentDescription = "Charge limit",
                valueRange = 50f..100f,
                steps = 4,
            )
        }
    }

    @Test
    fun rotary_slider_parked_stepsValue() {
        var value = 60f
        composeRule.setContent { SliderUnderTest(VehicleUiState.parked()) { value = it } }
        val slider = composeRule.onNodeWithContentDescription("Charge limit")
        slider.requestFocus()
        // Clockwise: RotaryService's positive AXIS_SCROLL arrives as negative scroll pixels.
        slider.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        assertEquals(70f, value, 0.01f)
        slider.performRotaryScrollInput { rotateToScrollVertically(1f) }
        slider.performRotaryScrollInput { rotateToScrollVertically(1f) }
        assertEquals(50f, value, 0.01f)
        slider.performRotaryScrollInput { rotateToScrollVertically(1f) }
        assertEquals(50f, value, 0.01f)
    }

    @Test
    fun rotary_slider_blockedWhenGateCloses_noChange() {
        var changes = 0
        var vehicle by mutableStateOf(VehicleUiState.parked())
        composeRule.setContent { SliderUnderTest(vehicle) { changes++ } }
        val slider = composeRule.onNodeWithContentDescription("Charge limit")
        slider.requestFocus()
        vehicle = VehicleUiState.moving()
        composeRule.waitForIdle()
        slider.assertIsNotEnabled()
        composeRule.onRoot().performRotaryScrollInput { rotateToScrollVertically(-1f) }
        assertEquals(0, changes)
    }

    @Composable
    private fun StepperUnderTest(vehicle: VehicleUiState, onStep: (Int) -> Unit) {
        KeyboardMode(vehicle) {
            CabinStepper(
                value = "21.0°",
                onDecrement = { onStep(-1) },
                onIncrement = { onStep(+1) },
                interaction = CabinInteraction.HvacQuick,
                decrementDescription = "Cooler",
                incrementDescription = "Warmer",
            )
        }
    }

    @Test
    fun rotary_stepper_allowed_stepsBothWays() {
        var total = 0
        composeRule.setContent { StepperUnderTest(VehicleUiState.moving()) { total += it } }
        val warmer = composeRule.onNodeWithContentDescription("Warmer")
        warmer.requestFocus()
        warmer.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        warmer.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        assertEquals(2, total)
        warmer.performRotaryScrollInput { rotateToScrollVertically(1f) }
        assertEquals(1, total)
    }

    @Test
    fun rotary_stepper_blocked_noChange() {
        var total = 0
        composeRule.setContent {
            KeyboardMode(VehicleUiState.moving()) {
                Row {
                    TagButton("anchor")
                    CabinStepper(
                        value = "3",
                        onDecrement = { total-- },
                        onIncrement = { total++ },
                        interaction = CabinInteraction.VehicleAdjust,
                        decrementDescription = "Less",
                        incrementDescription = "More",
                        modifier = Modifier.testTag("stepper"),
                    )
                }
            }
        }
        // Blocked buttons can't take focus, so a turn from a neighbor never reaches the stepper.
        composeRule.onNodeWithTag("anchor").requestFocus()
        composeRule.onNodeWithTag("anchor").performRotaryScrollInput { rotateToScrollVertically(-1f) }
        composeRule.onNodeWithContentDescription("More").assert(notFocused)
        assertEquals(0, total)
    }

    @Test
    fun rotary_multiPosition_movesLevelAndClamps() {
        var level by mutableIntStateOf(1)
        composeRule.setContent {
            KeyboardMode(VehicleUiState.parked()) {
                CabinMultiPositionSelector(
                    level = level,
                    max = 3,
                    onLevelChange = { level = it },
                    interaction = CabinInteraction.HvacQuick,
                    levelLabel = { "L$it" },
                )
            }
        }
        val position = composeRule.onNodeWithText("L1")
        position.requestFocus()
        position.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        assertEquals(2, level)
        position.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        position.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        assertEquals(3, level)
    }

    @Test
    fun rotary_picker_wraps() {
        var index by mutableIntStateOf(0)
        composeRule.setContent {
            KeyboardMode(VehicleUiState.parked()) {
                CabinPicker(
                    items = listOf("00", "15", "30", "45"),
                    selectedIndex = index,
                    onSelect = { index = it },
                    interaction = CabinInteraction.VehicleAdjust,
                    wrap = true,
                )
            }
        }
        val next = composeRule.onNodeWithContentDescription("Next")
        next.requestFocus()
        next.performRotaryScrollInput { rotateToScrollVertically(1f) }
        assertEquals(3, index)
        next.performRotaryScrollInput { rotateToScrollVertically(-1f) }
        assertEquals(0, index)
    }
}
