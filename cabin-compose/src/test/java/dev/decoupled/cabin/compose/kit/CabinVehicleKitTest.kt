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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.vehicle.CabinDriveMode
import dev.decoupled.cabin.foundation.vehicle.CabinDriveModeState
import dev.decoupled.cabin.foundation.vehicle.CabinLightMode
import dev.decoupled.cabin.foundation.vehicle.CabinLightState
import dev.decoupled.cabin.foundation.vehicle.CabinRegenState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Door lock, lights, drive mode and regen: quick vehicle controls. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinVehicleKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun quickControls_workWhileMoving() {
        val events = mutableListOf<Any>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinDoorLockControl(Signal.Value(true, 0L), { events += "lock:$it" })
                    CabinLightControl(CabinLightState(CabinLightMode.Auto, Signal.Value(true, 0L)), { events += it })
                    val modes = listOf(CabinDriveMode("eco", "Eco"), CabinDriveMode("sport", "Sport"))
                    CabinDriveModeSelector(CabinDriveModeState(modes, "eco"), { events += it })
                    CabinRegenSelector(CabinRegenState(listOf("Low", "High"), 0), { events += it })
                }
            }
        }
        composeRule.onNodeWithText("Lights are on").assertExists()
        composeRule.onNodeWithContentDescription("Door locks").performClick()
        composeRule.onNodeWithText("Parking").performClick()
        composeRule.onNodeWithText("Sport").performClick()
        composeRule.onNodeWithText("High").performClick()
        assertEquals(listOf("lock:false", CabinLightMode.Parking, "sport", 1), events)
    }

    @Test
    fun lock_doesNothingWhileTheSignalIsUnavailable() {
        val events = mutableListOf<Boolean>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinDoorLockControl(Signal.Unavailable, { events += it })
            }
        }
        composeRule.onNodeWithContentDescription("Door locks").performClick()
        assertEquals(emptyList<Boolean>(), events)
    }
}
