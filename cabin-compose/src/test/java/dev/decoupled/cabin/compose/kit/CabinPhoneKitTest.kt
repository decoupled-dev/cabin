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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.comms.CabinBluetoothDevice
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCallStatus
import dev.decoupled.cabin.foundation.comms.CabinCannedReply
import dev.decoupled.cabin.foundation.comms.CabinContact
import dev.decoupled.cabin.foundation.comms.CabinConversation
import dev.decoupled.cabin.foundation.comms.CabinConversationAction
import dev.decoupled.cabin.foundation.comms.CabinDeviceAction
import dev.decoupled.cabin.foundation.comms.CabinDialerAction
import dev.decoupled.cabin.foundation.comms.CabinDialerState
import dev.decoupled.cabin.foundation.comms.CabinDialerTab
import dev.decoupled.cabin.foundation.comms.CabinPairingAction
import dev.decoupled.cabin.foundation.comms.CabinPairingStep
import dev.decoupled.cabin.foundation.comms.CabinRecentCall
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Dialer, in-call card, conversations, canned replies, devices and pairing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinPhoneKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun conversations_hideTextWhileMovingButReadAloudWorks() {
        val actions = mutableListOf<CabinConversationAction>()
        val threads = listOf(CabinConversation("c1", "Sam Lee", "Running late", "10:42", unread = 2))
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinConversationList(threads, { actions += it }) }
        }
        composeRule.onAllNodesWithText("Running late", substring = true, useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNodeWithText("10:42 · 2 unread", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Read aloud").performClick()
        composeRule.onNodeWithText("Sam Lee", useUnmergedTree = true).performClick()
        assertEquals(listOf<CabinConversationAction>(CabinConversationAction.ReadAloud("c1")), actions)
    }

    @Test
    fun dialer_recentsCallWhileMoving() {
        val actions = mutableListOf<CabinDialerAction>()
        val state = CabinDialerState(
            recents = listOf(CabinRecentCall("r1", "Alex Chen", CabinRecentCall.Kind.Missed, "09:15")),
            contacts = listOf(CabinContact("k1", "Sam Lee", "Mobile")),
        )
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinDialer(state, { actions += it }) }
        }
        composeRule.onNodeWithText("Missed · 09:15", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Alex Chen", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Contacts").performClick()
        val expected = listOf(CabinDialerAction.Call("r1"), CabinDialerAction.SelectTab(CabinDialerTab.Contacts))
        assertEquals(expected, actions)
    }

    @Test
    fun dialer_keypadHonorsNoDialpad() {
        val parkedButNoDialpad = VehicleUiState.parked().copy(uxRestrictions = setOf(UxRestriction.NoDialpad))
        composeRule.setContent {
            CabinTheme(vehicleState = parkedButNoDialpad) {
                CabinDialer(CabinDialerState(tab = CabinDialerTab.Keypad, number = "555"), {})
            }
        }
        composeRule.onNodeWithText("Dial pad not available while driving", useUnmergedTree = true).assertExists()
    }

    @Test
    fun dialer_keypadTypesWhenParked() {
        val actions = mutableListOf<CabinDialerAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinDialer(CabinDialerState(tab = CabinDialerTab.Keypad, number = "55"), { actions += it })
            }
        }
        composeRule.onNodeWithText("7", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("Call").performClick()
        assertEquals(listOf(CabinDialerAction.Key('7'), CabinDialerAction.CallNumber), actions)
    }

    @Test
    fun inCall_keypadOpensInPlaceAndEndWorks() {
        val actions = mutableListOf<CabinCallAction>()
        val tones = mutableListOf<Char>()
        val call = CabinCallState(
            Signal.Value("Alex Chen", atMillis = 1L),
            CabinCallStatus.Active,
            elapsedSeconds = Signal.Value(65L, atMillis = 1L),
        )
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinInCallCard(call, { actions += it }, onDtmf = { tones += it })
            }
        }
        composeRule.onNodeWithText("1:05", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Show keypad").performClick()
        composeRule.onNodeWithText("9", useUnmergedTree = true).performClick()
        composeRule.onNodeWithContentDescription("End call").performClick()
        assertEquals(listOf('9'), tones)
        assertEquals(listOf<CabinCallAction>(CabinCallAction.End), actions)
    }

    @Test
    fun devicesAndPairing_setupWaitsForParked() {
        val devices = mutableListOf<CabinDeviceAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinDeviceList(listOf(CabinBluetoothDevice("d1", "Pixel", connected = false)), { devices += it })
                    CabinBluetoothPairingFlow(CabinPairingStep.Searching(emptyList()), {})
                    CabinCannedReplyChips((1..6).map { CabinCannedReply("q$it", "Reply $it") }, {})
                }
            }
        }
        composeRule.onNodeWithText("Pixel", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Add device", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Pairing available when parked", useUnmergedTree = true).assertExists()
        composeRule.onAllNodesWithText("Reply 5").assertCountEquals(0)
        assertEquals(listOf<CabinDeviceAction>(CabinDeviceAction.Connect("d1")), devices)
    }

    @Test
    fun pairing_confirmsCodeWhenParked() {
        val actions = mutableListOf<CabinPairingAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinBluetoothPairingFlow(CabinPairingStep.Confirm("Pixel", "482 915"), { actions += it })
            }
        }
        composeRule.onNodeWithText("482 915").assertExists()
        composeRule.onNodeWithText("Pair").performClick()
        assertEquals(listOf<CabinPairingAction>(CabinPairingAction.ConfirmCode), actions)
    }
}
