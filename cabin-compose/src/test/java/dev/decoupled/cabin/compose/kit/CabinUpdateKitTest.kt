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

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.controls.CabinUpdatePhase
import dev.decoupled.cabin.foundation.controls.CabinUpdateState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Update install is held while moving; the done card lists the changes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinUpdateKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ready_installIsHeldWhileMoving() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinUpdateProgress(CabinUpdateState(CabinUpdatePhase.ReadyToInstall, "2.4"))
            }
        }
        composeRule.onNodeWithText("Update 2.4 is ready").assertExists()
        composeRule.onNodeWithText("Install").assertIsNotEnabled()
    }

    @Test
    fun done_showsWhatChangedAndWhatWasKept() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinUpdateProgress(
                    CabinUpdateState(
                        CabinUpdatePhase.Done,
                        "2.4",
                        changes = listOf("Faster charging estimates"),
                        carriedOver = listOf("Seat positions"),
                    ),
                )
            }
        }
        composeRule.onNodeWithText("Updated to 2.4").assertExists()
        composeRule.onNodeWithText("Faster charging estimates").assertExists()
        composeRule.onNodeWithText("Seat positions").assertExists()
    }
}
