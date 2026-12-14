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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.user.CabinSetupAction
import dev.decoupled.cabin.foundation.user.CabinSetupStep
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Setup steps move only while parked. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinSetupKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val steps = listOf(
        CabinSetupStep("welcome", "Welcome"),
        CabinSetupStep("terms", "Terms", nextLabel = "Agree"),
        CabinSetupStep("account", "Link your account", skippable = true),
    )

    @Test
    fun parked_stepsAdvance() {
        val events = mutableListOf<CabinSetupAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinSetupScaffold(steps, 2, { events += it }) { Text("Sign in") }
            }
        }
        composeRule.onNodeWithText("Step 3 of 3").assertExists()
        composeRule.onNodeWithText("Skip").performClick()
        composeRule.onNodeWithText("Finish").performClick()
        composeRule.onNodeWithText("Back").performClick()
        assertEquals(listOf(CabinSetupAction.Skip, CabinSetupAction.Next, CabinSetupAction.Back), events)
    }

    @Test
    fun moving_holdsSetup() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSetupScaffold(steps, 1, {}) { Text("Terms text") }
            }
        }
        composeRule.onNodeWithText("Agree").assertIsNotEnabled()
        composeRule.onNodeWithText("Finish setup when parked").assertExists()
    }
}
