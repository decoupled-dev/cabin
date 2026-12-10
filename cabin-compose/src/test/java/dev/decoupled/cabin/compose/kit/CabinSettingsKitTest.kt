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
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinSettingsPage
import dev.decoupled.cabin.foundation.kit.CabinSettingsSearchResult
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Settings scaffold and search. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinSettingsKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val pages = listOf(
        CabinSettingsPage("display", "Display", "Brightness, theme"),
        CabinSettingsPage("sound", "Sound"),
    )

    @Test
    fun wideScaffold_showsMenuAndPageTogether() {
        val selected = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSettingsScaffold("Settings", pages, "display", { selected += it }, {}) { Text("Page ${it.id}") }
            }
        }
        composeRule.onNodeWithText("Page display").assertExists()
        composeRule.onNodeWithText("Sound", useUnmergedTree = true).performClick()
        assertEquals(listOf("sound"), selected)
    }

    @Test
    fun narrowScaffold_showsPageWithBack() {
        var back = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinSettingsScaffold("Settings", pages, "sound", {}, { back++ }, Modifier.width(600.dp)) {
                    Text("Page ${it.id}")
                }
            }
        }
        composeRule.onNodeWithText("Display", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, back)
    }

    @Test
    fun search_showsPathsAndEmptyState() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinSettingsSearch(
                    "bright",
                    {},
                    listOf(CabinSettingsSearchResult("brightness", "Brightness", listOf("Display"))),
                    { opened += it },
                )
            }
        }
        composeRule.onNodeWithText("Display", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Brightness", useUnmergedTree = true).performClick()
        assertEquals(listOf("brightness"), opened)
    }

    @Test
    fun search_saysWhenNothingMatches() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinSettingsSearch("zzz", {}, emptyList(), {}) }
        }
        composeRule.onNodeWithText("No settings match").assertExists()
    }
}
