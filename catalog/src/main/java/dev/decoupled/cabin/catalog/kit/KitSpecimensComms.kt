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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinBluetoothPairingFlow
import dev.decoupled.cabin.compose.kit.CabinCannedReplyChips
import dev.decoupled.cabin.compose.kit.CabinContactList
import dev.decoupled.cabin.compose.kit.CabinContactRow
import dev.decoupled.cabin.compose.kit.CabinConversationList
import dev.decoupled.cabin.compose.kit.CabinDeviceList
import dev.decoupled.cabin.compose.kit.CabinDialer
import dev.decoupled.cabin.compose.kit.CabinInCallCard
import dev.decoupled.cabin.compose.kit.CabinIncomingCallAlert
import dev.decoupled.cabin.compose.kit.CabinMessageAlert
import dev.decoupled.cabin.compose.kit.CabinMinimizedCall
import dev.decoupled.cabin.compose.kit.CabinProjectionCard
import dev.decoupled.cabin.foundation.comms.CabinBluetoothDevice
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCallStatus
import dev.decoupled.cabin.foundation.comms.CabinCannedReply
import dev.decoupled.cabin.foundation.comms.CabinContact
import dev.decoupled.cabin.foundation.comms.CabinConversation
import dev.decoupled.cabin.foundation.comms.CabinDeviceAction
import dev.decoupled.cabin.foundation.comms.CabinDialerAction
import dev.decoupled.cabin.foundation.comms.CabinDialerState
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertState
import dev.decoupled.cabin.foundation.comms.CabinPairingAction
import dev.decoupled.cabin.foundation.comms.CabinPairingStep
import dev.decoupled.cabin.foundation.comms.CabinProjectionState
import dev.decoupled.cabin.foundation.comms.CabinProjectionStatus
import dev.decoupled.cabin.foundation.comms.CabinRecentCall
import dev.decoupled.cabin.views.kit.CabinIncomingCallAlertView
import dev.decoupled.cabin.views.kit.CabinMessageAlertView
import dev.decoupled.cabin.views.kit.CabinMinimizedCallView
import dev.decoupled.cabin.views.kit.CabinProjectionCardView

private const val AT = 0L

private val Contacts = listOf(
    CabinContact("maya", "Maya Chen", "Mobile"),
    CabinContact("sam", "Sam Okafor", "Work"),
    CabinContact("lena", "Lena Novak", "Home"),
    CabinContact("arjun", "Arjun Rao", "Mobile"),
)

private val RecentCalls = listOf(
    CabinRecentCall("r1", "Maya Chen", CabinRecentCall.Kind.Missed, "9:42", "Mobile"),
    CabinRecentCall("r2", "Sam Okafor", CabinRecentCall.Kind.Outgoing, "Yesterday", "Work"),
    CabinRecentCall("r3", "Lena Novak", CabinRecentCall.Kind.Incoming, "Monday", "Home"),
)

private val Ringing = CabinCallState(
    caller = Signal.Value("Maya Chen", AT),
    status = CabinCallStatus.Ringing,
    detail = Signal.Value("Mobile", AT),
)

/** A call from a number the phone could not resolve: the caller signal never arrived. */
private val RingingUnknown = CabinCallState(caller = Signal.Unavailable, status = CabinCallStatus.Ringing)

private val ActiveCall = CabinCallState(
    caller = Signal.Value("Maya Chen", AT),
    status = CabinCallStatus.Active,
    detail = Signal.Value("Mobile", AT),
    elapsedSeconds = Signal.Value(272L, AT),
)

private val HeldCall = CabinCallState(
    caller = Signal.Value("Sam Okafor", AT),
    status = CabinCallStatus.OnHold,
    detail = Signal.Value("Work", AT),
    elapsedSeconds = Signal.Value(64L, AT),
)

private val Message = CabinMessageAlertState(
    sender = Signal.Value("Maya Chen", AT),
    preview = Signal.Value("Running ten minutes late, save me a seat", AT),
    source = Signal.Value("Messages", AT),
)

/** Preview not delivered by the provider; the alert must not invent one. */
private val MessageNoPreview = CabinMessageAlertState(
    sender = Signal.Value("Sam Okafor", AT),
    preview = Signal.Unavailable,
    source = Signal.Value("Messages", AT),
    canReplyByVoice = false,
)

private val Conversations = listOf(
    CabinConversation("maya", "Maya Chen", "Running ten minutes late, save me a seat", "9:42", unread = 2),
    CabinConversation("sam", "Sam Okafor", "Slides are in the shared folder", "8:15"),
    CabinConversation("lena", "Lena Novak", "Dinner at seven?", "Yesterday"),
)

private val CannedReplies = listOf(
    CabinCannedReply("omw", "On my way"),
    CabinCannedReply("driving", "Driving, call you soon"),
    CabinCannedReply("late", "Running late"),
    CabinCannedReply("yes", "Yes"),
)

private val Devices = listOf(
    CabinBluetoothDevice("pixel", "Pixel 9", connected = true),
    CabinBluetoothDevice("iphone", "Maya's iPhone"),
    CabinBluetoothDevice("tablet", "Rear tablet"),
)

private val Projection = CabinProjectionState("Android Auto", "Pixel 9", CabinProjectionStatus.Connected)
private val ProjectionFailed = CabinProjectionState("CarPlay", "Maya's iPhone", CabinProjectionStatus.Failed)

/** Specimens for the "Communications" catalog section. */
internal fun commsSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinDialer", width = KitSpecimenSize.Wide, height = 560.dp) {
        var state by remember { mutableStateOf(CabinDialerState(recents = RecentCalls, contacts = Contacts)) }
        CabinDialer(state, onAction = { action ->
            state = when (action) {
                is CabinDialerAction.SelectTab -> state.copy(tab = action.tab)
                is CabinDialerAction.Key -> state.copy(number = state.number + action.key)
                CabinDialerAction.Delete -> state.copy(number = state.number.dropLast(1))
                else -> state
            }
        })
    },
    KitSpecimen("CabinIncomingCallAlert", width = KitSpecimenSize.Wide, views = ::incomingCallViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinIncomingCallAlert(Ringing, onAction = {})
            CabinIncomingCallAlert(RingingUnknown, onAction = {})
        }
    },
    KitSpecimen("CabinInCallCard") {
        var call by remember { mutableStateOf(ActiveCall) }
        CabinInCallCard(
            call,
            onAction = { if (it == CabinCallAction.ToggleMute) call = call.copy(muted = !call.muted) },
            onDtmf = {},
        )
    },
    KitSpecimen("CabinMinimizedCall", views = ::minimizedCallViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinMinimizedCall(ActiveCall, onAction = {})
            CabinMinimizedCall(HeldCall, onAction = {})
        }
    },
    KitSpecimen("CabinContactList and CabinContactRow", height = 440.dp) {
        // The list is lazy and fills the height it is given.
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinContactRow(Contacts.first(), onCall = {})
            CabinContactList(Contacts.drop(1), onCall = {}, modifier = Modifier.weight(1f))
        }
    },
    KitSpecimen("CabinMessageAlert", width = KitSpecimenSize.Wide, views = ::messageAlertViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinMessageAlert(Message, onAction = {})
            CabinMessageAlert(MessageNoPreview, onAction = {})
        }
    },
    KitSpecimen("CabinConversationList", width = KitSpecimenSize.Wide, height = 400.dp) {
        CabinConversationList(Conversations, onAction = {})
    },
    KitSpecimen("CabinCannedReplyChips", width = KitSpecimenSize.Full) {
        CabinCannedReplyChips(CannedReplies, onSend = {})
    },
    KitSpecimen("CabinBluetoothPairingFlow", width = KitSpecimenSize.Full) {
        // Left: the live flow (choose a phone, confirm the code). Right: the failed step.
        var step by remember { mutableStateOf<CabinPairingStep>(CabinPairingStep.Searching(Devices.drop(1))) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f)) {
                CabinBluetoothPairingFlow(step, onAction = { action ->
                    step = when (action) {
                        is CabinPairingAction.Choose -> CabinPairingStep.Confirm(Devices.first { it.id == action.id }.name, "482 913")
                        CabinPairingAction.ConfirmCode -> CabinPairingStep.Paired((step as? CabinPairingStep.Confirm)?.deviceName.orEmpty())
                        else -> CabinPairingStep.Searching(Devices.drop(1))
                    }
                })
            }
            Column(Modifier.weight(1f)) {
                CabinBluetoothPairingFlow(CabinPairingStep.Failed("Rear tablet"), onAction = {})
            }
        }
    },
    KitSpecimen("CabinDeviceList") {
        var devices by remember { mutableStateOf(Devices) }
        CabinDeviceList(devices, onAction = { action ->
            devices = when (action) {
                is CabinDeviceAction.Connect -> devices.map { it.copy(connected = it.id == action.id) }
                is CabinDeviceAction.Disconnect -> devices.map { if (it.id == action.id) it.copy(connected = false) else it }
                CabinDeviceAction.AddDevice -> devices
            }
        })
    },
    KitSpecimen("CabinProjectionCard", width = KitSpecimenSize.Wide, views = ::projectionViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) { CabinProjectionCard(Projection, onAction = {}) }
            Column(Modifier.weight(1f)) { CabinProjectionCard(ProjectionFailed, onAction = {}) }
        }
    },
)

private fun incomingCallViews(c: Context): View = c.kitColumn(
    CabinIncomingCallAlertView(c).apply { bind(Ringing, onAction = {}) },
    CabinIncomingCallAlertView(c).apply { bind(RingingUnknown, onAction = {}) },
)

private fun minimizedCallViews(c: Context): View = c.kitColumn(
    CabinMinimizedCallView(c).apply { bind(ActiveCall, onAction = {}) },
    CabinMinimizedCallView(c).apply { bind(HeldCall, onAction = {}) },
)

private fun messageAlertViews(c: Context): View = c.kitColumn(
    CabinMessageAlertView(c).apply { bind(Message, onAction = {}) },
    CabinMessageAlertView(c).apply { bind(MessageNoPreview, onAction = {}) },
)

private fun projectionViews(c: Context): View {
    fun card(state: CabinProjectionState) = CabinProjectionCardView(c).apply {
        bind(state, onAction = {})
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    return c.kitRow(card(Projection), card(ProjectionFailed))
}
