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

package dev.decoupled.cabin.foundation.comms

// Phone, messages and Bluetooth state. Strings arrive formatted by the
// telephony or messaging provider.

/**
 * A contact.
 *
 * @param detail the number type or the number ("Mobile")
 */
data class CabinContact(
    val id: String,
    val name: String,
    val detail: String? = null,
)

/** One entry in the call log. */
data class CabinRecentCall(
    val id: String,
    val name: String,
    val kind: Kind,
    val timeText: String,
    val detail: String? = null,
) {
    enum class Kind { Incoming, Outgoing, Missed }
}

/** Dialer tabs, in display order. */
enum class CabinDialerTab { Recents, Contacts, Keypad }

/**
 * The dialer's state.
 *
 * @param number the number typed on the keypad so far
 */
data class CabinDialerState(
    val tab: CabinDialerTab = CabinDialerTab.Recents,
    val recents: List<CabinRecentCall> = emptyList(),
    val contacts: List<CabinContact> = emptyList(),
    val number: String = "",
)

/** What the driver did in the dialer. */
sealed interface CabinDialerAction {
    data class SelectTab(val tab: CabinDialerTab) : CabinDialerAction

    /** Call a contact or a call-log entry by its id. */
    data class Call(val id: String) : CabinDialerAction

    /** A keypad key: '0'–'9', '*' or '#'. */
    data class Key(val key: Char) : CabinDialerAction
    data object Delete : CabinDialerAction

    /** Call the typed number. */
    data object CallNumber : CabinDialerAction
}

/**
 * A message thread.
 *
 * @param preview the latest message; shown only while message text is
 *   allowed (`NO_TEXT_MESSAGE`, parked only)
 */
data class CabinConversation(
    val id: String,
    val sender: String,
    val preview: String,
    val timeText: String,
    val unread: Int = 0,
)

/** What the driver did on a conversation. */
sealed interface CabinConversationAction {
    data class ReadAloud(val id: String) : CabinConversationAction
    data class ReplyByVoice(val id: String) : CabinConversationAction

    /** Open the thread; parked only. */
    data class Open(val id: String) : CabinConversationAction
}

/** A preset reply sent with one tap. */
data class CabinCannedReply(val id: String, val text: String)

/** Most canned replies shown at once. */
const val CabinMaxCannedReplies: Int = 4

/** A Bluetooth device the car knows or found. */
data class CabinBluetoothDevice(
    val id: String,
    val name: String,
    val connected: Boolean = false,
)

/** What the driver did in the device list. */
sealed interface CabinDeviceAction {
    data class Connect(val id: String) : CabinDeviceAction
    data class Disconnect(val id: String) : CabinDeviceAction

    /** Start pairing a new device; setup, parked only. */
    data object AddDevice : CabinDeviceAction
}

/** Where Bluetooth pairing is. */
sealed interface CabinPairingStep {
    /** Looking for phones; [found] so far. */
    data class Searching(val found: List<CabinBluetoothDevice>) : CabinPairingStep

    /** Both screens show [code]; the driver confirms it matches. */
    data class Confirm(val deviceName: String, val code: String) : CabinPairingStep
    data class Paired(val deviceName: String) : CabinPairingStep
    data class Failed(val deviceName: String) : CabinPairingStep
}

/** What the driver did during pairing. */
sealed interface CabinPairingAction {
    data class Choose(val id: String) : CabinPairingAction
    data object ConfirmCode : CabinPairingAction
    data object Retry : CabinPairingAction
    data object Cancel : CabinPairingAction
    data object Done : CabinPairingAction
}

/** Phone projection session state, as the projection host reports it. */
enum class CabinProjectionStatus { Connected, Connecting, Disconnected, Failed }

/**
 * Phone projection card state.
 *
 * @param serviceName the projection service as the driver knows it
 * @param deviceName the phone
 */
data class CabinProjectionState(
    val serviceName: String,
    val deviceName: String,
    val status: CabinProjectionStatus,
)

/** What the driver did on the projection card. */
sealed interface CabinProjectionAction {
    /** Open projection full screen. */
    data object Open : CabinProjectionAction

    /** Try the connection again after a failure or a disconnect. */
    data object Reconnect : CabinProjectionAction
}
