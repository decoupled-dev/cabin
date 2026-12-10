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

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinEntryKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun parked(content: @Composable () -> Unit) =
        composeRule.setContent { CabinTheme(vehicleState = VehicleUiState.parked(), content = content) }

    private fun moving(content: @Composable () -> Unit) =
        composeRule.setContent { CabinTheme(vehicleState = VehicleUiState.moving(), content = content) }

    private fun hasState(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    // ------------------------------------------------------------ text field

    @Test
    fun textField_parked_acceptsTextUpToMaxLength() {
        val changes = mutableListOf<String>()
        parked {
            CabinTextField(
                value = "",
                onValueChange = { changes += it },
                interaction = CabinInteraction.OpenKeyboard,
                label = "Name",
                placeholder = "Vehicle name",
                maxLength = 4,
            )
        }
        composeRule.onNodeWithText("Vehicle name").assertExists()
        composeRule.onNodeWithContentDescription("Name").assertIsEnabled().performTextInput("Roadster")
        assertEquals(listOf("Road"), changes)
    }

    @Test
    fun textField_engineCapsInputUnderLimitStringLength() {
        val changes = mutableListOf<String>()
        val limiting = VehicleUiState.parked().copy(
            uxRestrictions = setOf(UxRestriction.LimitStringLength),
            maxStringLength = 3,
        )
        composeRule.setContent {
            CabinTheme(vehicleState = limiting) {
                CabinTextField(
                    value = "",
                    onValueChange = { changes += it },
                    interaction = CabinInteraction.OpenKeyboard,
                    label = "Name",
                    maxLength = 10,
                )
            }
        }
        composeRule.onNodeWithContentDescription("Name").performTextInput("Roadster")
        assertEquals(listOf("Roa"), changes)
    }

    @Test
    fun textField_moving_readOnlyWithHintAndVoice() {
        val changes = mutableListOf<String>()
        var voice = 0
        moving {
            CabinTextField(
                value = "",
                onValueChange = { changes += it },
                interaction = CabinInteraction.OpenKeyboard,
                placeholder = "Vehicle name",
                onVoiceRequest = { voice++ },
            )
        }
        composeRule.onNode(hasState("Typing available when parked")).assertIsNotEnabled()
        composeRule.onNodeWithText("Typing available when parked", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Vehicle name", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Voice input").assertIsEnabled().performClick()
        assertEquals(1, voice)
        assertTrue(changes.isEmpty())
    }

    @Test
    fun textField_parked_hidesVoiceButton() {
        parked {
            CabinTextField("", {}, CabinInteraction.OpenKeyboard, onVoiceRequest = {})
        }
        composeRule.onNodeWithContentDescription("Voice input").assertDoesNotExist()
    }

    // ------------------------------------------------------------ search field

    @Test
    fun searchField_parked_clearsAndSubmits() {
        val changes = mutableListOf<String>()
        val searches = mutableListOf<String>()
        parked {
            CabinSearchField("coffee", { changes += it }, { searches += it }, CabinInteraction.OpenKeyboard)
        }
        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.onNodeWithContentDescription("Clear").performClick()
        assertEquals(listOf("coffee"), searches)
        assertEquals(listOf(""), changes)
    }

    @Test
    fun searchField_empty_showsPlaceholderWithoutClear() {
        parked {
            CabinSearchField("", {}, {}, CabinInteraction.OpenKeyboard)
        }
        composeRule.onNodeWithText("Search").assertExists()
        composeRule.onNodeWithContentDescription("Clear").assertDoesNotExist()
    }

    @Test
    fun searchField_moving_blocked() {
        val changes = mutableListOf<String>()
        moving {
            CabinSearchField("coffee", { changes += it }, {}, CabinInteraction.OpenKeyboard)
        }
        composeRule.onNode(hasState("Typing available when parked")).assertIsNotEnabled()
        composeRule.onNodeWithText("coffee").assertExists()
        composeRule.onNodeWithContentDescription("Clear").assertIsNotEnabled().performClick()
        assertTrue(changes.isEmpty())
    }

    // ------------------------------------------------------------ PIN field

    @Test
    fun pinField_announcesProgress() {
        parked {
            CabinPinField(length = 4, filled = 2)
        }
        composeRule.onNodeWithContentDescription("2 of 4 entered").assertExists()
    }

    @Test
    fun pinField_error_announcesFailure() {
        parked {
            CabinPinField(length = 4, filled = 4, error = true)
        }
        composeRule.onNodeWithContentDescription("4 of 4 entered")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Incorrect entry"))
    }

    // ------------------------------------------------------------ keypads

    @Test
    fun numericKeypad_parked_firesKeys() {
        val events = mutableListOf<String>()
        parked {
            CabinNumericKeypad(
                onDigit = { events += it.toString() },
                onDelete = { events += "delete" },
                interaction = CabinInteraction.ParkedOnly,
                onDone = { events += "done" },
            )
        }
        composeRule.onNodeWithText("5").performClick()
        composeRule.onNodeWithText("0").performClick()
        composeRule.onNodeWithContentDescription("Delete").performClick()
        composeRule.onNodeWithContentDescription("Done").performClick()
        assertEquals(listOf("5", "0", "delete", "done"), events)
    }

    @Test
    fun numericKeypad_withoutDone_hasNoDoneKey() {
        parked {
            CabinNumericKeypad({}, {}, CabinInteraction.ParkedOnly)
        }
        composeRule.onNodeWithContentDescription("Done").assertDoesNotExist()
    }

    @Test
    fun numericKeypad_moving_blocked() {
        val events = mutableListOf<String>()
        moving {
            CabinNumericKeypad({ events += it.toString() }, { events += "delete" }, CabinInteraction.ParkedOnly)
        }
        composeRule.onNodeWithText("5").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("Delete").assertIsNotEnabled().performClick()
        assertTrue(events.isEmpty())
    }

    @Test
    fun dialPad_parked_firesKeysWithLetters() {
        val keys = mutableListOf<Char>()
        parked {
            CabinDialPad({ keys += it }, CabinInteraction.ParkedOnly)
        }
        composeRule.onNodeWithText("ABC").performClick()
        composeRule.onNodeWithText("0").performClick()
        composeRule.onNodeWithContentDescription("Star").performClick()
        composeRule.onNodeWithContentDescription("Pound").performClick()
        assertEquals(listOf('2', '0', '*', '#'), keys)
    }

    @Test
    fun dialPad_moving_blocked() {
        val keys = mutableListOf<Char>()
        moving {
            CabinDialPad({ keys += it }, CabinInteraction.ParkedOnly)
        }
        composeRule.onNodeWithText("ABC").assertIsNotEnabled().performClick()
        assertTrue(keys.isEmpty())
    }

    // ------------------------------------------------------------ pickers

    @Test
    fun picker_parked_stepsAndStopsAtEnds() {
        val selections = mutableListOf<Int>()
        parked {
            CabinPicker(listOf("Eco", "Comfort", "Sport"), 2, { selections += it }, CabinInteraction.VehicleAdjust)
        }
        composeRule.onNodeWithText("Sport").assertExists()
        composeRule.onNodeWithContentDescription("Next").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("Previous").assertIsEnabled().performClick()
        assertEquals(listOf(1), selections)
    }

    @Test
    fun picker_moving_blocked() {
        val selections = mutableListOf<Int>()
        moving {
            CabinPicker(listOf("Eco", "Comfort", "Sport"), 1, { selections += it }, CabinInteraction.VehicleAdjust)
        }
        composeRule.onNodeWithText("Comfort").assertExists()
        composeRule.onNodeWithContentDescription("Next").assertIsNotEnabled().performClick()
        assertTrue(selections.isEmpty())
    }

    @Test
    fun timePicker_24Hour_wrapsHoursAndMinutes() {
        val times = mutableListOf<Pair<Int, Int>>()
        parked {
            CabinTimePicker(23, 0, { h, m -> times += h to m }, CabinInteraction.VehicleAdjust)
        }
        composeRule.onNodeWithText("23").assertExists()
        composeRule.onNodeWithContentDescription("Next hour").performClick()
        composeRule.onNodeWithContentDescription("Previous minute").performClick()
        composeRule.onNodeWithContentDescription("Switch to PM").assertDoesNotExist()
        assertEquals(listOf(0 to 0, 23 to 59), times)
    }

    @Test
    fun timePicker_12Hour_keepsPeriod() {
        val times = mutableListOf<Pair<Int, Int>>()
        parked {
            CabinTimePicker(9, 30, { h, m -> times += h to m }, CabinInteraction.VehicleAdjust, is24Hour = false)
        }
        composeRule.onNodeWithText("AM").assertExists()
        composeRule.onNodeWithContentDescription("Switch to PM").performClick()
        composeRule.onNodeWithContentDescription("Next hour").performClick()
        composeRule.onNodeWithContentDescription("Switch to AM").assertIsNotEnabled()
        assertEquals(listOf(21 to 30, 10 to 30), times)
    }

    @Test
    fun timePicker_moving_blocked() {
        val times = mutableListOf<Pair<Int, Int>>()
        moving {
            CabinTimePicker(9, 30, { h, m -> times += h to m }, CabinInteraction.VehicleAdjust)
        }
        composeRule.onNodeWithContentDescription("Next hour").assertIsNotEnabled().performClick()
        assertTrue(times.isEmpty())
    }
}
