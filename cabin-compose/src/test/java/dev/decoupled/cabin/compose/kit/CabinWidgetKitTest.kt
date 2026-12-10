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

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinWidget
import dev.decoupled.cabin.foundation.kit.CabinWidgetEditAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Widget host, picker and edit mode. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinWidgetKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val weather = CabinWidget("weather", "Weather")
    private val calendar = CabinWidget("calendar", "Calendar", span = 2)
    private val stocks = CabinWidget("stocks", "Stocks", available = false)

    @Test
    fun widgetRows_packInOrderWithinColumns() {
        val rows = widgetRows(listOf(weather, calendar, CabinWidget("big", "Big", span = 5), stocks), 3)
        val ids = rows.map { row -> row.map { it.id } }
        assertEquals(listOf(listOf("weather", "calendar"), listOf("big"), listOf("stocks")), ids)
    }

    @Test
    fun host_rendersAvailableWidgetsAndExplainsTheRest() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinWidgetHost(listOf(weather, stocks), { opened += it }) { Text("${it.id} view") }
            }
        }
        composeRule.onNodeWithText("Widget not available").assertExists()
        composeRule.onNodeWithText("stocks view").assertDoesNotExist()
        composeRule.onNodeWithText("weather view", useUnmergedTree = true).performClick()
        assertEquals(listOf("weather"), opened)
    }

    @Test
    fun editMode_isHeldWhileMoving() {
        val actions = mutableListOf<CabinWidgetEditAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinWidgetEditMode(listOf(weather, calendar), listOf(stocks), { actions += it })
            }
        }
        composeRule.onNodeWithText("Edit widgets when parked", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Remove Weather").assertIsNotEnabled()
        composeRule.onNodeWithText("Done", useUnmergedTree = true).performClick()
        assertEquals(listOf<CabinWidgetEditAction>(CabinWidgetEditAction.Done), actions)
    }

    @Test
    fun editMode_editsWhenParked() {
        val actions = mutableListOf<CabinWidgetEditAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinWidgetEditMode(listOf(weather, calendar), listOf(stocks), { actions += it })
            }
        }
        composeRule.onNodeWithContentDescription("Move Weather earlier").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Move Calendar earlier").performClick()
        composeRule.onNodeWithContentDescription("Remove Weather").performClick()
        composeRule.onNodeWithContentDescription("Add Stocks").performClick()
        assertEquals(
            listOf(
                CabinWidgetEditAction.MoveEarlier("calendar"),
                CabinWidgetEditAction.Remove("weather"),
                CabinWidgetEditAction.Add("stocks"),
            ),
            actions,
        )
    }
}
