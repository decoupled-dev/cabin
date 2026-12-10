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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.media.CabinMediaQueueAction
import dev.decoupled.cabin.foundation.media.CabinMediaQueueItem
import dev.decoupled.cabin.foundation.media.CabinMediaSource
import dev.decoupled.cabin.foundation.media.CabinRadioAction
import dev.decoupled.cabin.foundation.media.CabinRadioBand
import dev.decoupled.cabin.foundation.media.CabinRadioState
import dev.decoupled.cabin.foundation.media.CabinRadioStation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Queue, source switcher, radio and media error state. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinMediaLibraryKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val queue = (1..6).map { CabinMediaQueueItem("t$it", "Track $it", "Artist") }

    @Test
    fun queue_marksCurrentAndPlaysTappedItem() {
        val actions = mutableListOf<CabinMediaQueueAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinQueueList(queue, "t2", { actions += it }) }
        }
        composeRule.onNodeWithText("Track 2", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Track 4").performClick()
        assertEquals(listOf<CabinMediaQueueAction>(CabinMediaQueueAction.Play("t4")), actions)
    }

    @Test
    fun queue_followsLimitContent() {
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitContent),
            maxContentItems = 3,
        )
        composeRule.setContent { CabinTheme(vehicleState = limiting) { CabinQueueList(queue, null, {}) } }
        composeRule.onNodeWithText("Track 3").assertExists()
        composeRule.onAllNodesWithText("Track 4").assertCountEquals(0)
    }

    @Test
    fun sourceSwitcher_greysUnavailableSource() {
        val picked = mutableListOf<String>()
        val sources = listOf(
            CabinMediaSource("radio", "Radio", CabinMediaSource.Kind.Radio),
            CabinMediaSource("phone", "Phone", CabinMediaSource.Kind.Bluetooth, available = false),
            CabinMediaSource("usb", "USB", CabinMediaSource.Kind.Usb),
        )
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSourceSwitcher(sources, "radio", { picked += it })
            }
        }
        composeRule.onNodeWithContentDescription("Radio").assertIsSelected()
        composeRule.onNodeWithContentDescription("Phone, not connected").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("USB").performClick()
        assertEquals(listOf("usb"), picked)
    }

    @Test
    fun radio_transportAndPresetsWorkWhileMoving() {
        val actions = mutableListOf<CabinRadioAction>()
        val station = CabinRadioStation("987", CabinRadioBand.Fm, "98.7", "Cabin Radio")
        val state = CabinRadioState(
            band = CabinRadioBand.Fm,
            station = station,
            metadata = "Night Drive",
            presets = listOf(station, CabinRadioStation("1011", CabinRadioBand.Fm, "101.1")),
        )
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinRadioCard(state, { actions += it }) }
        }
        composeRule.onNodeWithContentDescription("Seek up").performClick()
        composeRule.onNodeWithText("101.1").performClick()
        composeRule.onNodeWithText("AM").performClick()
        assertEquals(
            listOf(
                CabinRadioAction.SeekUp,
                CabinRadioAction.PlayPreset("1011"),
                CabinRadioAction.SelectBand(CabinRadioBand.Am),
            ),
            actions,
        )
    }

    @Test
    fun mediaError_showsResolutionAction() {
        var taps = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    CabinMediaErrorState(
                        "Sign in to keep listening",
                        action = CabinStateAction(
                            "Sign in",
                            { taps++ },
                            dev.decoupled.cabin.compliance.CabinInteraction.NavigateSimple,
                        ),
                    )
                }
            }
        }
        composeRule.onNodeWithText("Sign in").performClick()
        assertEquals(1, taps)
    }
}
