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
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCallStatus
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertAction
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinCommsKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val ringing = CabinCallState(Signal.Value("Alex Chen", 0L), CabinCallStatus.Ringing)
    private val message = CabinMessageAlertState(
        sender = Signal.Value("Sam", 0L),
        preview = Signal.Value("Running ten minutes late", 0L),
    )

    @Test
    fun incomingCall_answerAndDeclineWhileMoving() {
        val actions = mutableListOf<CabinCallAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinIncomingCallAlert(ringing, { actions += it }) }
        }
        composeRule.onNodeWithText("Incoming call").assertExists()
        composeRule.onNodeWithContentDescription("Decline").performClick()
        composeRule.onNodeWithContentDescription("Answer").performClick()
        assertEquals(listOf(CabinCallAction.Decline, CabinCallAction.Answer), actions)
    }

    @Test
    fun minimizedCall_showsCallTimeAndMute() {
        val actions = mutableListOf<CabinCallAction>()
        val active = ringing.copy(status = CabinCallStatus.Active, elapsedSeconds = Signal.Value(75L, 0L))
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinMinimizedCall(active, { actions += it }) }
        }
        composeRule.onNodeWithText("1:15").assertExists()
        composeRule.onNodeWithContentDescription("Mute").performClick()
        composeRule.onNodeWithContentDescription("End call").performClick()
        assertEquals(listOf(CabinCallAction.ToggleMute, CabinCallAction.End), actions)
    }

    @Test
    fun messageAlert_textWhenParked() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) { CabinMessageAlert(message, {}) }
        }
        composeRule.onNodeWithText("Running ten minutes late").assertExists()
    }

    @Test
    fun messageAlert_hidesTextWhileMovingButKeepsVoiceActions() {
        val actions = mutableListOf<CabinMessageAlertAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) { CabinMessageAlert(message, { actions += it }) }
        }
        composeRule.onNodeWithText("New message").assertExists()
        composeRule.onNodeWithText("Reply").performClick()
        assertEquals(listOf<CabinMessageAlertAction>(CabinMessageAlertAction.ReplyByVoice), actions)
    }

    @Test
    fun messageAlert_hidesTextUnderNoTextMessage() {
        val flagged = VehicleUiState.parked().copy(uxRestrictions = setOf(UxRestriction.NoTextMessage))
        composeRule.setContent {
            CabinTheme(vehicleState = flagged) { CabinMessageAlert(message, {}) }
        }
        composeRule.onNodeWithText("New message").assertExists()
    }
}
