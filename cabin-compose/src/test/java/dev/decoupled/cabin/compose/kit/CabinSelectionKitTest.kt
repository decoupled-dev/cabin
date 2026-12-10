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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinSelectionKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun parked(content: @Composable () -> Unit) =
        composeRule.setContent { CabinTheme(vehicleState = VehicleUiState.parked(), content = content) }

    private fun moving(content: @Composable () -> Unit) =
        composeRule.setContent { CabinTheme(vehicleState = VehicleUiState.moving(), content = content) }

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun hasState(state: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state)

    // ------------------------------------------------------------ checkbox

    @Test
    fun checkbox_parked_announcesStateAndToggles() {
        var checked = false
        parked {
            CabinCheckbox(
                checked,
                { checked = it },
                CabinInteraction.VehicleAdjust,
                Modifier.testTag("box"),
                label = "Fold mirrors",
            )
        }
        composeRule.onNodeWithText("Fold mirrors").assertExists()
        composeRule.onNodeWithTag("box")
            .assert(hasRole(Role.Checkbox))
            .assert(hasState("Not checked"))
            .assertIsOff()
            .performClick()
        assertTrue(checked)
    }

    @Test
    fun checkbox_moving_blocked() {
        var checked = true
        moving {
            CabinCheckbox(checked, { checked = it }, CabinInteraction.VehicleAdjust, Modifier.testTag("box"))
        }
        composeRule.onNodeWithTag("box").assertIsOn().assertIsNotEnabled().performClick()
        assertTrue(checked)
    }

    // ------------------------------------------------------------ radio

    @Test
    fun radio_parked_selects() {
        var clicks = 0
        parked {
            CabinRadio(false, { clicks++ }, CabinInteraction.VehicleAdjust, Modifier.testTag("radio"), label = "Metric")
        }
        composeRule.onNodeWithTag("radio")
            .assert(hasRole(Role.RadioButton))
            .assert(hasState("Not selected"))
            .assertIsNotSelected()
            .performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun radioGroup_parked_selectsOne() {
        var selected = "Metric"
        parked {
            CabinRadioGroup(
                listOf("Metric", "Imperial"),
                selected,
                { selected = it },
                CabinInteraction.VehicleAdjust,
                { it },
            )
        }
        composeRule.onNodeWithText("Metric").assertIsSelected()
        composeRule.onNodeWithText("Imperial").assertIsNotSelected().performClick()
        assertEquals("Imperial", selected)
    }

    @Test
    fun radioGroup_moving_blocked() {
        var selected = "Metric"
        moving {
            CabinRadioGroup(
                listOf("Metric", "Imperial"),
                selected,
                { selected = it },
                CabinInteraction.VehicleAdjust,
                { it },
            )
        }
        composeRule.onNodeWithText("Imperial").assertIsNotEnabled().performClick()
        assertEquals("Metric", selected)
    }

    // ------------------------------------------------------------ multi-position

    @Test
    fun multiPosition_parked_showsLevelAndChanges() {
        var level = 1
        parked {
            CabinMultiPositionSelector(level, 3, { level = it }, CabinInteraction.VehicleAdjust, ::levelLabel)
        }
        composeRule.onNodeWithText("Off").assertIsNotSelected()
        composeRule.onNodeWithText("1").assert(hasRole(Role.RadioButton)).assertIsSelected()
        composeRule.onNodeWithText("3").performClick()
        assertEquals(3, level)
    }

    @Test
    fun multiPosition_moving_blocksAdjustButAllowsQuick() {
        var adjust = 1
        var quick = 1
        moving {
            Column {
                CabinMultiPositionSelector(adjust, 2, { adjust = it }, CabinInteraction.VehicleAdjust, { "A$it" })
                CabinMultiPositionSelector(quick, 2, { quick = it }, CabinInteraction.HvacQuick, { "Q$it" })
            }
        }
        composeRule.onNodeWithText("A2").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("Q2").assertIsEnabled().performClick()
        assertEquals(1, adjust)
        assertEquals(2, quick)
    }

    private fun levelLabel(level: Int) = if (level == 0) "Off" else level.toString()

    // ------------------------------------------------------------ hold to confirm

    @Composable
    private fun HoldButton(onConfirm: () -> Unit) {
        CabinHoldToConfirmButton(
            "Reset trip",
            onConfirm,
            CabinInteraction.VehicleAdjust,
            Modifier.testTag("hold"),
            holdMillis = 1000,
        )
    }

    @Test
    fun holdToConfirm_firesOnceAfterFullHold() {
        var confirmed = 0
        parked { HoldButton { confirmed++ } }
        composeRule.onNodeWithTag("hold").assert(hasRole(Role.Button)).assert(hasState("Hold to confirm"))
        composeRule.onNodeWithText("Reset trip").assertExists()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("hold").performTouchInput { down(center) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(500)
        assertEquals(0, confirmed)
        composeRule.mainClock.advanceTimeBy(1000)
        assertEquals(1, confirmed)
        composeRule.onNodeWithTag("hold").performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(2000)
        assertEquals(1, confirmed)
    }

    @Test
    fun holdToConfirm_earlyReleaseResets() {
        var confirmed = 0
        parked { HoldButton { confirmed++ } }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("hold").performTouchInput { down(center) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.onNodeWithTag("hold").performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(3000)
        assertEquals(0, confirmed)
    }

    @Test
    fun holdToConfirm_accessibilityActionConfirmsDirectly() {
        var confirmed = 0
        parked { HoldButton { confirmed++ } }
        composeRule.onNodeWithTag("hold").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, confirmed)
    }

    @Test
    fun holdToConfirm_moving_blocked() {
        var confirmed = 0
        moving { HoldButton { confirmed++ } }
        composeRule.onNodeWithTag("hold")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("hold").performTouchInput { down(center) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(3000)
        assertEquals(0, confirmed)
    }

    // ------------------------------------------------------------ action slot

    private val home = CabinSlotAction(CabinIcons.Home, "Home")

    @Test
    fun actionSlot_filled_runsAction() {
        var clicks = 0
        var edits = 0
        parked {
            CabinActionSlot(home, { clicks++ }, { edits++ }, CabinInteraction.NavigateSimple)
        }
        composeRule.onNodeWithContentDescription("Home").assert(hasRole(Role.Button)).performClick()
        assertEquals(1, clicks)
        assertEquals(0, edits)
    }

    @Test
    fun actionSlot_empty_offersAdd() {
        var clicks = 0
        parked {
            CabinActionSlot(null, { clicks++ }, {}, CabinInteraction.NavigateSimple)
        }
        composeRule.onNodeWithContentDescription("Add shortcut").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun actionSlot_editing_parkedCallsEdit() {
        var clicks = 0
        var edits = 0
        parked {
            CabinActionSlot(home, { clicks++ }, { edits++ }, CabinInteraction.NavigateSimple, editing = true)
        }
        composeRule.onNodeWithContentDescription("Edit Home").performClick()
        assertEquals(0, clicks)
        assertEquals(1, edits)
    }

    @Test
    fun actionSlot_editing_movingIsParkedOnly() {
        var edits = 0
        moving {
            CabinActionSlot(home, {}, { edits++ }, CabinInteraction.NavigateSimple, editing = true)
        }
        composeRule.onNodeWithContentDescription("Edit Home").assertIsNotEnabled().performClick()
        assertEquals(0, edits)
    }

    @Test
    fun actionSlot_moving_blocksGatedAction() {
        var clicks = 0
        moving {
            CabinActionSlot(home, { clicks++ }, {}, CabinInteraction.OpenComplexApp)
        }
        composeRule.onNodeWithContentDescription("Home").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    // ------------------------------------------------------------ menu

    @Test
    fun menu_parked_showsAtMostMaxItemsAndFires() {
        val chosen = mutableListOf<String>()
        val items = (1..6).map { n -> CabinMenuItem("Item $n", { chosen += "Item $n" }) }
        parked {
            CabinMenu(
                expanded = true,
                onDismissRequest = {},
                items = items,
                interaction = CabinInteraction.NavigateSimple,
            )
        }
        composeRule.onNodeWithText("Item 5").assertExists()
        composeRule.onNodeWithText("Item 6").assertDoesNotExist()
        composeRule.onNodeWithText("Item 2").performClick()
        assertEquals(listOf("Item 2"), chosen)
    }

    @Test
    fun menu_followsLimitContent() {
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitContent),
            maxContentItems = 2,
        )
        composeRule.setContent {
            CabinTheme(vehicleState = limiting) {
                CabinMenu(
                    expanded = true,
                    onDismissRequest = {},
                    items = (1..4).map { n -> CabinMenuItem("Item $n", {}) },
                    interaction = CabinInteraction.NavigateSimple,
                )
            }
        }
        composeRule.onNodeWithText("Item 2").assertExists()
        composeRule.onNodeWithText("Item 3").assertDoesNotExist()
    }

    @Test
    fun menu_collapsed_showsNothing() {
        parked {
            CabinMenu(
                expanded = false,
                onDismissRequest = {},
                items = listOf(CabinMenuItem("Rename", {})),
                interaction = CabinInteraction.NavigateSimple,
            )
        }
        composeRule.onNodeWithText("Rename").assertDoesNotExist()
    }

    @Test
    fun menu_moving_blocked() {
        var chosen = false
        moving {
            CabinMenu(
                expanded = true,
                onDismissRequest = {},
                items = listOf(CabinMenuItem("Rename", { chosen = true })),
                interaction = CabinInteraction.ParkedOnly,
            )
        }
        composeRule.onNodeWithText("Rename").assertIsNotEnabled().performClick()
        assertFalse(chosen)
    }
}
