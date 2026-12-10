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

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.cabinAlphaBuckets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp-mdpi")
class CabinListKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listItem_chevron_parked_isButtonAndClicks() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinListItem(
                    headline = "Sound",
                    trailing = CabinListItemTrailing.Chevron,
                    modifier = Modifier.testTag("row"),
                    supporting = "Balance, equalizer",
                    onClick = { opened++ },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Balance, equalizer", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("row")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertIsEnabled()
            .performClick()
        assertEquals(1, opened)
    }

    @Test
    fun listItem_chevron_moving_locks() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinListItem(
                    headline = "Sound",
                    trailing = CabinListItemTrailing.Chevron,
                    modifier = Modifier.testTag("row"),
                    onClick = { opened++ },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithTag("row")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Available when parked"))
            .performClick()
        assertEquals(0, opened)
    }

    @Test
    fun listItem_text_showsValue() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinListItem(headline = "Language", trailing = CabinListItemTrailing.Text("English"))
            }
        }
        composeRule.onNodeWithText("English", useUnmergedTree = true).assertExists()
    }

    @Test
    fun listItem_switch_parked_togglesWholeRow() {
        var checked by mutableStateOf(false)
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinListItem(
                    headline = "Auto-lock",
                    trailing = CabinListItemTrailing.Switch(checked) { checked = it },
                    modifier = Modifier.testTag("row"),
                    interaction = CabinInteraction.VehicleAdjust,
                )
            }
        }
        composeRule.onNodeWithTag("row")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Off"))
            .assertIsOff()
            .performClick()
        assertTrue(checked)
        composeRule.onNodeWithTag("row").assertIsOn()
    }

    @Test
    fun listItem_switch_moving_blocksAdjust() {
        var checked = false
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinListItem(
                    headline = "Auto-lock",
                    trailing = CabinListItemTrailing.Switch(checked) { checked = it },
                    modifier = Modifier.testTag("row"),
                    interaction = CabinInteraction.VehicleAdjust,
                )
            }
        }
        composeRule.onNodeWithTag("row").assertIsNotEnabled().performClick()
        assertTrue(!checked)
    }

    @Test
    fun listItem_checkbox_togglesWhenAllowedOnly() {
        var checked by mutableStateOf(false)
        var vehicle by mutableStateOf(VehicleUiState.moving())
        composeRule.setContent {
            CabinTheme(vehicleState = vehicle) {
                CabinListItem(
                    headline = "Traffic alerts",
                    trailing = CabinListItemTrailing.Checkbox(checked) { checked = it },
                    modifier = Modifier.testTag("row"),
                    interaction = CabinInteraction.VehicleAdjust,
                )
            }
        }
        composeRule.onNodeWithTag("row")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOff()
            .performClick()
        assertTrue(!checked)

        vehicle = VehicleUiState.parked()
        composeRule.onNodeWithTag("row").assertIsEnabled().performClick()
        assertTrue(checked)
    }

    @Test
    fun listItem_radio_selectsThroughRowClick() {
        var picked by mutableStateOf("km")
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinListItem(
                    headline = "Miles",
                    trailing = CabinListItemTrailing.Radio(selected = picked == "mi"),
                    modifier = Modifier.testTag("row"),
                    onClick = { picked = "mi" },
                    interaction = CabinInteraction.VehicleAdjust,
                )
            }
        }
        composeRule.onNodeWithTag("row")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
            .performClick()
        assertEquals("mi", picked)
        composeRule.onNodeWithTag("row").assertIsSelected()
    }

    @Test
    fun listItem_action_firesSeparatelyAndIsGated() {
        var removed = 0
        var vehicle by mutableStateOf(VehicleUiState.parked())
        composeRule.setContent {
            CabinTheme(vehicleState = vehicle) {
                CabinListItem(
                    headline = "Home",
                    trailing = CabinListItemTrailing.Action(CabinIcons.Close, "Remove Home") { removed++ },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithContentDescription("Remove Home").performClick()
        assertEquals(1, removed)

        vehicle = VehicleUiState.moving()
        composeRule.onNodeWithContentDescription("Remove Home").assertIsNotEnabled().performClick()
        assertEquals(1, removed)
    }

    @Test
    fun pagedList_contentLimit_cutsListAndShowsHint() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinPagedList(itemCount = 10, contentLimit = 3) { index ->
                    CabinListItem(headline = "Station $index", trailing = CabinListItemTrailing.None)
                }
            }
        }
        composeRule.onNodeWithText("Station 2").assertExists()
        composeRule.onAllNodesWithText("Station 3").assertCountEquals(0)
        composeRule.onNodeWithText("More when parked").assertExists()
    }

    @Test
    fun pagedList_engineLimitUnderLimitContent() {
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitContent),
            maxContentItems = 4,
        )
        composeRule.setContent {
            CabinTheme(vehicleState = limiting) {
                CabinPagedList(itemCount = 10) { index ->
                    CabinListItem(headline = "Station $index", trailing = CabinListItemTrailing.None)
                }
            }
        }
        composeRule.onNodeWithText("Station 3").assertExists()
        composeRule.onAllNodesWithText("Station 4").assertCountEquals(0)
        composeRule.onNodeWithText("More when parked").assertExists()
    }

    @Test
    fun listItem_cutsTextUnderLimitStringLength() {
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitStringLength),
            maxStringLength = 10,
        )
        composeRule.setContent {
            CabinTheme(vehicleState = limiting) {
                CabinListItem(headline = "Bluetooth audio settings", trailing = CabinListItemTrailing.None)
            }
        }
        composeRule.onNodeWithText("Bluetooth\u2026").assertExists()
    }

    @Test
    fun alphaJump_reportsTheLettersFirstRow() {
        val names = listOf("Adele", "Beck", "Blur", "Cher")
        var jumped = -1
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinAlphaJump(buckets = cabinAlphaBuckets(names), onJump = { jumped = it })
            }
        }
        composeRule.onNodeWithText("B").assertIsEnabled().performClick()
        assertEquals(1, jumped)
        composeRule.onNodeWithText("C").performClick()
        assertEquals(3, jumped)
    }

    @Test
    fun alphaJump_moving_parkedOnlyLettersBlocked() {
        var jumped = -1
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinAlphaJump(
                    buckets = cabinAlphaBuckets(listOf("Alpha", "Beta")),
                    onJump = { jumped = it },
                    interaction = CabinInteraction.ParkedOnly,
                )
            }
        }
        composeRule.onNodeWithText("B").assertIsNotEnabled().performClick()
        assertEquals(-1, jumped)
    }

    @Test
    fun pagedList_withinLimit_showsNoHint() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinPagedList(itemCount = 3, contentLimit = 5) { index ->
                    CabinListItem(headline = "Station $index", trailing = CabinListItemTrailing.None)
                }
            }
        }
        composeRule.onNodeWithText("Station 2").assertExists()
        composeRule.onAllNodesWithText("More when parked").assertCountEquals(0)
    }

    @Test
    fun pagedList_pageButtons_scrollAndDisableAtEnds() {
        val state = LazyListState()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinPagedList(itemCount = 30, modifier = Modifier.height(300.dp), state = state) { index ->
                    CabinListItem(headline = "Station $index", trailing = CabinListItemTrailing.None)
                }
            }
        }
        composeRule.onNodeWithContentDescription("Page up").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Page down").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(state.firstVisibleItemIndex > 0)
        composeRule.onNodeWithContentDescription("Page up").assertIsEnabled()
    }

    @Test
    fun pagedList_absentCompliance_failsClosed() {
        val state = LazyListState()
        composeRule.setContent {
            CabinPagedList(itemCount = 30, modifier = Modifier.height(300.dp), state = state) { index ->
                CabinListItem(headline = "Station $index", trailing = CabinListItemTrailing.None)
            }
        }
        composeRule.onNodeWithContentDescription("Page down").assertIsNotEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(0, state.firstVisibleItemIndex)
    }

    @Test
    fun grid_laysOutEveryItem() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinGrid(itemCount = 5, columns = 2, modifier = Modifier.width(600.dp)) { index ->
                    CabinGridCell("App $index", CabinIcons.Apps, {}, CabinInteraction.NavigateSimple)
                }
            }
        }
        repeat(5) { composeRule.onNodeWithText("App $it").assertExists() }
    }

    @Test
    fun gridCell_clicksWhenAllowedOnly() {
        var opened = 0
        var vehicle by mutableStateOf(VehicleUiState.parked())
        composeRule.setContent {
            CabinTheme(vehicleState = vehicle) {
                CabinGridCell(
                    label = "Podcasts",
                    icon = CabinIcons.Music,
                    onClick = { opened++ },
                    interaction = CabinInteraction.OpenComplexApp,
                    modifier = Modifier.testTag("cell"),
                )
            }
        }
        composeRule.onNodeWithTag("cell")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        assertEquals(1, opened)

        vehicle = VehicleUiState.moving()
        composeRule.onNodeWithTag("cell").assertIsNotEnabled().performClick()
        assertEquals(1, opened)
    }
}
