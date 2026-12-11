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
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.CabinOccupantZone
import dev.decoupled.cabin.foundation.passenger.CabinHandoffTarget
import dev.decoupled.cabin.foundation.passenger.CabinZoneDisplay
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Passenger displays use their own zone state; the driver can lock them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinPassengerKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun passengerZone_isGatedByItsOwnState() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinButton({}, CabinInteraction.ParkedOnly) { CabinLabel("Driver setup") }
                    val height = Modifier.height(CabinKitMetrics.control * 3)
                    CabinPassengerScaffold("Rear left", VehicleUiState.parked(), height) {
                        CabinButton({}, CabinInteraction.ParkedOnly) { CabinLabel("Rear setup") }
                    }
                }
            }
        }
        composeRule.onNodeWithText("Driver setup").assertIsNotEnabled()
        composeRule.onNodeWithText("Rear setup").assertIsEnabled()
    }

    @Test
    fun lockedPassengerDisplay_hidesContent_andDriverControlsWork() {
        val events = mutableListOf<Any>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinPassengerScaffold(
                        "Rear right",
                        VehicleUiState.parked(),
                        Modifier.height(CabinKitMetrics.control * 3),
                        locked = true,
                    ) { CabinLabel("Movies") }
                    CabinDisplayLock(
                        listOf(CabinZoneDisplay("rr", CabinOccupantZone.RearRight, "Rear right screen", locked = true)),
                        { id, locked -> events += id to locked },
                    )
                    CabinHandoffAction(
                        listOf(CabinHandoffTarget("rl", "Rear left screen", CabinOccupantZone.RearLeft)),
                        { events += it },
                    )
                }
            }
        }
        composeRule.onNodeWithText("Movies").assertDoesNotExist()
        composeRule.onNodeWithText("Locked by the driver").assertExists()
        composeRule.onNodeWithText("Rear right screen", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Send to Rear left screen").performClick()
        assertEquals(listOf<Any>("rr" to false, "rl"), events)
    }
}
