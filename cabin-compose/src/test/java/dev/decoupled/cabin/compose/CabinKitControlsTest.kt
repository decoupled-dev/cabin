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

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.kit.CabinBadge
import dev.decoupled.cabin.compose.kit.CabinBanner
import dev.decoupled.cabin.compose.kit.CabinChipGroup
import dev.decoupled.cabin.compose.kit.CabinListItem
import dev.decoupled.cabin.compose.kit.CabinNoticeTone
import dev.decoupled.cabin.compose.kit.CabinSlider
import dev.decoupled.cabin.compose.kit.CabinSwitchRow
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
class CabinKitControlsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun switchRow_parked_togglesWholeRow() {
        var checked = false
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinSwitchRow(
                    headline = "Auto-lock",
                    checked = checked,
                    onCheckedChange = { checked = it },
                    interaction = CabinInteraction.VehicleAdjust,
                    modifier = Modifier.testTag("row"),
                )
            }
        }
        composeRule.onNodeWithTag("row").assertIsOff().performClick()
        assertTrue(checked)
    }

    @Test
    fun switchRow_moving_blocksAdjust() {
        var checked = false
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSwitchRow(
                    headline = "Auto-lock",
                    checked = checked,
                    onCheckedChange = { checked = it },
                    interaction = CabinInteraction.VehicleAdjust,
                    modifier = Modifier.testTag("row"),
                )
            }
        }
        composeRule.onNodeWithTag("row").assertIsNotEnabled().performClick()
        assertTrue(!checked)
    }

    @Test
    fun switchRow_moving_quickStillWorks() {
        var checked = true
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSwitchRow(
                    headline = "Defrost",
                    checked = checked,
                    onCheckedChange = { checked = it },
                    interaction = CabinInteraction.HvacQuick,
                    modifier = Modifier.testTag("row"),
                )
            }
        }
        composeRule.onNodeWithTag("row").assertIsOn().assertIsEnabled().performClick()
        assertTrue(!checked)
    }

    @Test
    fun listItem_moving_locksComplexEntry() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinListItem(
                    headline = "Browse library",
                    onClick = { opened++ },
                    interaction = CabinInteraction.MediaComplex,
                    modifier = Modifier.testTag("item"),
                )
            }
        }
        composeRule.onNodeWithTag("item")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Available when parked"))
            .performClick()
        assertEquals(0, opened)
    }

    @Test
    fun listItem_absentCompliance_failsClosed() {
        var opened = 0
        composeRule.setContent {
            CabinListItem(
                headline = "Contacts",
                onClick = { opened++ },
                interaction = CabinInteraction.NavigateSimple,
                modifier = Modifier.testTag("item"),
            )
        }
        composeRule.onNodeWithTag("item").performClick()
        assertEquals(0, opened)
    }

    @Test
    fun chipGroup_selectsOne() {
        var selected = "Radio"
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinChipGroup(
                    options = listOf("Radio", "Phone", "USB"),
                    selected = selected,
                    onSelect = { selected = it },
                    interaction = CabinInteraction.MediaComplex,
                    label = { it },
                )
            }
        }
        composeRule.onNodeWithText("USB").performClick()
        assertEquals("USB", selected)
    }

    @Test
    fun slider_moving_staysVisibleButDisabled() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSlider(
                    value = 0.8f,
                    onValueChange = {},
                    interaction = CabinInteraction.VehicleAdjust,
                    contentDescription = "Charge limit",
                    valueText = "80%",
                )
            }
        }
        composeRule.onNodeWithContentDescription("Charge limit").assertIsNotEnabled()
        composeRule.onNodeWithText("80%").assertExists()
    }

    @Test
    fun banner_announcesToneAndHidesUngatedAction() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinBanner(
                    title = "Tire pressure low",
                    tone = CabinNoticeTone.Warning,
                    actionLabel = "Details",
                    onAction = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Warning: Tire pressure low").assertExists()
        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    fun badge_capsCount() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinBadge(count = 140)
            }
        }
        composeRule.onNodeWithText("99+").assertExists()
        composeRule.onNodeWithContentDescription("140 new").assertExists()
    }
}
