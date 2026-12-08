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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp-mdpi")
class CabinLayoutKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun card_parked_isSelectedButtonAndClicks() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinCard(
                    modifier = Modifier.testTag("card"),
                    onClick = { opened++ },
                    interaction = CabinInteraction.MediaComplex,
                    selected = true,
                ) {
                    Text("Library")
                }
            }
        }
        composeRule.onNodeWithTag("card")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertIsSelected()
            .assertIsEnabled()
            .performClick()
        assertEquals(1, opened)
    }

    @Test
    fun card_moving_blocksComplexEntry() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinCard(
                    modifier = Modifier.testTag("card"),
                    onClick = { opened++ },
                    interaction = CabinInteraction.MediaComplex,
                ) {
                    Text("Library")
                }
            }
        }
        composeRule.onNodeWithText("Library").assertExists()
        composeRule.onNodeWithTag("card").assertIsNotEnabled().performClick()
        assertEquals(0, opened)
    }

    @Test
    fun card_withoutOnClick_isNotClickable() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinCard(modifier = Modifier.testTag("card")) { Text("Range") }
            }
        }
        composeRule.onNodeWithTag("card")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        composeRule.onNodeWithText("Range").assertExists()
    }

    @Test
    fun card_onClickWithoutInteraction_isRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent {
                CabinTheme { CabinCard(onClick = {}) {} }
            }
        }
    }

    @Test
    fun keyValueRow_isAnnouncedAsOneItem() {
        composeRule.setContent {
            CabinTheme {
                CabinKeyValueRow(label = "Range", value = "320 km")
            }
        }
        composeRule.onNode(hasText("Range") and hasText("320 km")).assertExists()
    }

    @Test
    fun scrim_parked_dismissesOnTap() {
        var dismissed = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinScrim(visible = true, onDismiss = { dismissed++ })
            }
        }
        composeRule.onNodeWithContentDescription("Dismiss").assertHasClickAction().performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun scrim_hidden_isAbsent() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinScrim(visible = false, onDismiss = {})
            }
        }
        composeRule.onAllNodesWithContentDescription("Dismiss").assertCountEquals(0)
    }

    @Test
    fun scrim_absentCompliance_failsClosed() {
        var dismissed = 0
        composeRule.setContent {
            CabinScrim(visible = true, onDismiss = { dismissed++ })
        }
        composeRule.onNodeWithContentDescription("Dismiss").assertIsNotEnabled().performClick()
        assertEquals(0, dismissed)
    }

    @Test
    fun sheet_showsContentAndDismissesFromScrim() {
        var visible by mutableStateOf(true)
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSheet(visible = visible, onDismissRequest = { visible = false }) {
                    Text("Sound settings")
                }
            }
        }
        composeRule.onNodeWithText("Sound settings").assertExists()
        // The scrim is only exposed outside the 560 dp panel; tap its start edge.
        composeRule.onNodeWithContentDescription("Dismiss").performTouchInput { click(Offset(10f, centerY)) }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Sound settings").assertCountEquals(0)
    }

    @Test
    fun sheet_bottom_hidden_composesNoContent() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinSheet(visible = false, onDismissRequest = {}, side = CabinSheetSide.Bottom) {
                    Text("Sound settings")
                }
            }
        }
        composeRule.onAllNodesWithText("Sound settings").assertCountEquals(0)
    }

    @Test
    fun expandableSection_parked_togglesAndAnnouncesState() {
        var expanded by mutableStateOf(false)
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinExpandableSection(
                    title = "Advanced",
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    interaction = CabinInteraction.OpenComplexApp,
                ) {
                    Text("Equalizer")
                }
            }
        }
        composeRule.onAllNodesWithText("Equalizer").assertCountEquals(0)
        composeRule.onNodeWithText("Advanced")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
            .performClick()
        composeRule.onNodeWithText("Equalizer").assertExists()
        composeRule.onNodeWithText("Advanced")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
    }

    @Test
    fun expandableSection_moving_blocksAndKeepsState() {
        var changes = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinExpandableSection(
                    title = "Advanced",
                    expanded = false,
                    onExpandedChange = { changes++ },
                    interaction = CabinInteraction.OpenComplexApp,
                ) {
                    Text("Equalizer")
                }
            }
        }
        composeRule.onNodeWithText("Advanced").assertIsNotEnabled().performClick()
        assertEquals(0, changes)
        composeRule.onAllNodesWithText("Equalizer").assertCountEquals(0)
    }

    @Test
    fun focusArea_rendersContent() {
        composeRule.setContent {
            CabinTheme {
                CabinFocusArea(Modifier.size(200.dp)) {
                    Box { Text("Presets") }
                }
            }
        }
        composeRule.onNodeWithText("Presets").assertExists()
    }
}
