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
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinLauncherApp
import dev.decoupled.cabin.foundation.kit.CabinRecentTask
import dev.decoupled.cabin.foundation.kit.CabinRecentTaskAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** App grid, recents switcher and suggestion card. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinLauncherKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val apps = listOf(
        CabinLauncherApp("maps", "Maps"),
        CabinLauncherApp("video", "Video", distractionOptimized = false),
        CabinLauncherApp("store", "Store", available = false),
    )

    @Test
    fun appGrid_greysAppsTheEngineHoldsWhileMoving() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinAppGrid(apps, { opened += it }) }
        }
        composeRule.onNodeWithText("Video").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("Store").assertIsNotEnabled()
        composeRule.onNodeWithText("Maps").performClick()
        assertEquals(listOf("maps"), opened)
    }

    @Test
    fun appGrid_opensEveryAvailableAppWhenParked() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinAppGrid(apps, { opened += it }) }
        }
        composeRule.onNodeWithText("Video").performClick()
        composeRule.onNodeWithText("Store").assertIsNotEnabled()
        assertEquals(listOf("video"), opened)
    }

    @Test
    fun recentsAndSuggestion_openAndDismiss() {
        val actions = mutableListOf<CabinRecentTaskAction>()
        var opened = 0
        var dismissed = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinRecentsSwitcher(listOf(CabinRecentTask("t1", "Music")), { actions += it })
                    CabinSuggestionCard(
                        "Navigate home",
                        { opened++ },
                        reason = "Usually at this time",
                        onDismiss = { dismissed++ },
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription("Close Music").performClick()
        composeRule.onNodeWithText("Music", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Navigate home", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("Dismiss suggestion").performClick()
        assertEquals(listOf(CabinRecentTaskAction.Dismiss("t1"), CabinRecentTaskAction.Open("t1")), actions)
        assertEquals(1, opened)
        assertEquals(1, dismissed)
    }
}
