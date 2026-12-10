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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp-mdpi")
class CabinPreferenceKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sizes = listOf("Small", "Medium", "Large")

    @Test
    fun preference_showsValueAndOpens() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinPreference(
                    title = "Language",
                    modifier = Modifier.testTag("pref"),
                    value = "English",
                    onClick = { opened++ },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("English", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("pref").assertIsEnabled().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun switchPreference_movingBlocksToggle() {
        var checked = false
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSwitchPreference(
                    title = "Wi-Fi",
                    checked = checked,
                    onCheckedChange = { checked = it },
                    interaction = CabinInteraction.OpenComplexApp,
                    modifier = Modifier.testTag("pref"),
                )
            }
        }
        composeRule.onNodeWithTag("pref").assertIsNotEnabled().performClick()
        assertEquals(false, checked)
    }

    @Test
    fun primarySwitch_togglesWhileAllowed() {
        var checked by mutableStateOf(false)
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinPrimarySwitchPreference(
                    title = "Bluetooth",
                    checked = checked,
                    onCheckedChange = { checked = it },
                    interaction = CabinInteraction.VehicleQuick,
                    modifier = Modifier.testTag("bar"),
                )
            }
        }
        composeRule.onNodeWithTag("bar")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOff()
            .performClick()
            .assertIsOn()
    }

    @Test
    fun listPreference_appliesChoiceOnOk() {
        var picked: Int? = null
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinListPreference(
                    title = "Text size",
                    entries = sizes,
                    selectedIndex = 0,
                    onSelect = { picked = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Small").assertExists()
        composeRule.onNodeWithText("Text size").performClick()
        composeRule.onNodeWithText("Large").performClick()
        assertNull(picked)
        composeRule.onNodeWithText("OK").performClick()
        assertEquals(2, picked)
    }

    @Test
    fun listPreference_cancelKeepsValue() {
        var picked: Int? = null
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinListPreference(
                    title = "Text size",
                    entries = sizes,
                    selectedIndex = 0,
                    onSelect = { picked = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Text size").performClick()
        composeRule.onNodeWithText("Medium").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("OK").assertDoesNotExist()
        assertNull(picked)
    }

    @Test
    fun multiSelect_appliesSetOnOk() {
        var chosen: Set<Int>? = null
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinMultiSelectListPreference(
                    title = "Shortcuts",
                    entries = sizes,
                    selected = setOf(0),
                    onSelectedChange = { chosen = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Shortcuts", substring = true).performClick()
        composeRule.onNode(hasText("Small") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .performClick()
        composeRule.onNodeWithText("Large").performClick()
        composeRule.onNodeWithText("OK").performClick()
        assertEquals(setOf(2), chosen)
    }

    @Test
    fun dropDown_choosingAppliesAtOnce() {
        var picked: Int? = null
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinDropDownPreference(
                    title = "Units",
                    entries = listOf("Kilometers", "Miles"),
                    selectedIndex = 0,
                    onSelect = { picked = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Units").performClick()
        composeRule.onNodeWithText("Miles").performClick()
        assertEquals(1, picked)
    }

    @Test
    fun editText_appliesValueOnOk() {
        var name = "Car"
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinEditTextPreference(
                    title = "Device name",
                    value = name,
                    onValueChange = { name = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Device name").performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Family car")
        composeRule.onNodeWithText("OK").performClick()
        assertEquals("Family car", name)
    }

    @Test
    fun seekBar_movingHoldsSlider() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSeekBarPreference(
                    title = "Brightness",
                    value = 0.5f,
                    onValueChange = {},
                    interaction = CabinInteraction.VehicleAdjust,
                )
            }
        }
        composeRule.onNodeWithContentDescription("Brightness").assertIsNotEnabled()
    }

    @Test
    fun twoAction_secondaryIsGatedOnItsOwn() {
        var checked = false
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinTwoActionPreference(
                    title = "Phone",
                    secondary = CabinPreferenceSecondary.Switch(checked, { checked = it }, "Phone connection"),
                    interaction = CabinInteraction.OpenComplexApp,
                    modifier = Modifier.testTag("row"),
                    onClick = {},
                    secondaryInteraction = CabinInteraction.VehicleQuick,
                )
            }
        }
        composeRule.onNodeWithText("Phone").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Phone connection").performClick()
        assertEquals(true, checked)
    }

    @Test
    fun footer_showsText() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinFooterPreference(text = "Changes apply after restart.")
            }
        }
        composeRule.onNodeWithText("Changes apply after restart.").assertExists()
    }
}
