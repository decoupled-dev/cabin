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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.media.CabinContentStyle
import dev.decoupled.cabin.foundation.media.CabinMediaBrowseAction
import dev.decoupled.cabin.foundation.media.CabinMediaBrowseState
import dev.decoupled.cabin.foundation.media.CabinMediaItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Media browse tree with content-style hints. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinMediaBrowseKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val albums = CabinMediaItem("albums", "Albums", browsable = true, playable = false)
    private val song = CabinMediaItem("s1", "Night Drive", subtitle = "Cabin Radio")
    private val state = CabinMediaBrowseState(
        path = listOf("Library"),
        items = listOf(albums, song),
        browsableStyle = CabinContentStyle.Grid,
    )

    @Test
    fun browseRows_groupGridRunsAndKeepOrder() {
        val a = CabinMediaItem("a", "A", browsable = true)
        val b = CabinMediaItem("b", "B", browsable = true)
        val c = CabinMediaItem("c", "C", browsable = true)
        val rows = browseRows(listOf(a, b, c, song), 2) {
            if (it.browsable) CabinContentStyle.Grid else CabinContentStyle.List
        }
        assertEquals(listOf(listOf("a", "b"), listOf("c"), listOf("s1")), rows.map { r -> r.items.map { it.id } })
    }

    @Test
    fun parked_opensFoldersPlaysItemsAndGoesBack() {
        val actions = mutableListOf<CabinMediaBrowseAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinMediaBrowse(state, { actions += it }) }
        }
        composeRule.onNodeWithText("Albums", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Night Drive", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        assertEquals(
            listOf(
                CabinMediaBrowseAction.Open("albums"),
                CabinMediaBrowseAction.Play("s1"),
                CabinMediaBrowseAction.Back,
            ),
            actions,
        )
    }

    @Test
    fun moving_showsOnlyTheHint() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinMediaBrowse(state, {}) }
        }
        composeRule.onNodeWithText("Browse when parked", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Albums", useUnmergedTree = true).assertDoesNotExist()
    }
}
