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

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.notification.CabinNotification
import dev.decoupled.cabin.foundation.notification.CabinNotificationAction
import dev.decoupled.cabin.foundation.notification.CabinNotificationButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinNotificationKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val chat = CabinNotification(
        "k1",
        "Messages",
        "Sam",
        "Running late",
        isMessage = true,
        buttons = listOf(
            CabinNotificationButton("a", "One"),
            CabinNotificationButton("b", "Two"),
            CabinNotificationButton("c", "Three"),
        ),
    )

    @Test
    fun headsUp_twoButtonsAndNoMessageTextWhileMoving() {
        val actions = mutableListOf<CabinNotificationAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinHeadsUpNotification(chat, { actions += it }) }
        }
        composeRule.onNodeWithText("New message").assertExists()
        assertEquals(0, composeRule.onAllNodesWithText("Three").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Two").performClick()
        composeRule.onNodeWithContentDescription("Dismiss notification").performClick()
        assertEquals(
            listOf(CabinNotificationAction.Button("k1", "b"), CabinNotificationAction.Dismiss("k1")),
            actions,
        )
    }

    @Test
    fun center_clearAllAndEmptyState() {
        val actions = mutableListOf<CabinNotificationAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinNotificationCenter(listOf(chat), { actions += it })
            }
        }
        composeRule.onNodeWithText("Running late").assertExists()
        composeRule.onNodeWithText("Clear all").performClick()
        assertEquals(listOf<CabinNotificationAction>(CabinNotificationAction.ClearAll), actions)
    }

    @Test
    fun center_empty() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinNotificationCenter(emptyList(), {}) }
        }
        composeRule.onNodeWithText("No notifications").assertExists()
    }
}
