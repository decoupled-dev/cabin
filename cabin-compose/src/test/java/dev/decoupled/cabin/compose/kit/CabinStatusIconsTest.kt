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

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.CabinStatusBar
import dev.decoupled.cabin.compose.CabinStatusGlyph
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.status.CabinBluetoothStatus
import dev.decoupled.cabin.foundation.status.CabinSignalLevel
import dev.decoupled.cabin.foundation.status.CabinStatusIconIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinStatusIconsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun barShowsActiveIconsAndDegradedUnknowns() {
        var off: CabinStatusGlyph? = CabinStatusGlyph(id = "x", contentDescription = "x")
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                off = CabinStatusIcons.bluetooth(Signal.Value(CabinBluetoothStatus.Off, 0L))
                CabinStatusBar(
                    items = listOfNotNull(
                        CabinStatusIcons.mobileSignal(Signal.Value(CabinSignalLevel(2), 0L)),
                        CabinStatusIcons.location(Signal.Unavailable),
                        CabinStatusIcons.phoneCall(Signal.Value(true, 0L)),
                    ),
                )
            }
        }
        assertNull(off)
        composeRule.onNodeWithContentDescription("Mobile signal, 2 of 4 bars").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Call in progress").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Location in use unavailable").assertIsDisplayed()
        composeRule.onNodeWithTag(CabinStatusIconIds.LOCATION).assertIsDisplayed()
        assertEquals("phone_call", CabinStatusIconIds.PHONE_CALL)
    }
}
