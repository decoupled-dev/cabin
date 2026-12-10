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
import dev.decoupled.cabin.foundation.voice.CabinAssistantState
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
import dev.decoupled.cabin.foundation.voice.CabinVoiceResult
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Assistant surface, suggestions, results and confirm work while moving. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinAssistantKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun moving_everyVoicePathStaysUsable() {
        val events = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinAssistantSurface(
                    CabinAssistantState(CabinVoicePhase.Speaking, "call alex", "Which number?"),
                    { events += "close" },
                ) {
                    CabinVoiceResultCard(
                        listOf(CabinVoiceResult("m", "Alex Kim", "Mobile"), CabinVoiceResult("w", "Alex Kim", "Work")),
                        { events += it },
                    )
                    CabinSuggestionChips(listOf("Call home"), { events += it })
                    CabinVoiceConfirm("Open the trunk?", { events += "yes" }, { events += "no" })
                }
            }
        }
        composeRule.onNodeWithText("Which number?").assertExists()
        composeRule.onNodeWithText("2. Alex Kim", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Call home").performClick()
        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithContentDescription("Close assistant").performClick()
        assertEquals(listOf("w", "Call home", "yes", "close"), events)
    }
}
