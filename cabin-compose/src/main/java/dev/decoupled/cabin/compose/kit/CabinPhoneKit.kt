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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.comms.CabinBluetoothDevice
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCannedReply
import dev.decoupled.cabin.foundation.comms.CabinContact
import dev.decoupled.cabin.foundation.comms.CabinConversation
import dev.decoupled.cabin.foundation.comms.CabinConversationAction
import dev.decoupled.cabin.foundation.comms.CabinDeviceAction
import dev.decoupled.cabin.foundation.comms.CabinDialerAction
import dev.decoupled.cabin.foundation.comms.CabinDialerState
import dev.decoupled.cabin.foundation.comms.CabinDialerTab
import dev.decoupled.cabin.foundation.comms.CabinMaxCannedReplies
import dev.decoupled.cabin.foundation.comms.CabinPairingAction
import dev.decoupled.cabin.foundation.comms.CabinPairingStep
import dev.decoupled.cabin.foundation.comms.CabinRecentCall

/** One contact: name and number type; a tap calls (`NavigateSimple`). */
@Composable
fun CabinContactRow(
    contact: CabinContact,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CabinListItem(
        headline = contact.name,
        onClick = onCall,
        interaction = CabinInteraction.NavigateSimple,
        modifier = modifier,
        supporting = contact.detail,
        leadingIcon = CabinIcons.Person,
        showChevron = false,
    )
}

/** Contacts as rows; `LIMIT_CONTENT` caps how many show. */
@Composable
fun CabinContactList(
    contacts: List<CabinContact>,
    onCall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = contacts.limitedBy(CabinTheme.compliance.maxContentItems())
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        items(shown, key = { it.id }) { contact ->
            CabinContactRow(contact, { onCall(contact.id) })
        }
    }
}

private fun <T> List<T>.limitedBy(limit: Int?): List<T> = if (limit != null) take(limit) else this

/**
 * Full in-call card: caller and call time, then mute, the keypad when
 * [onDtmf] is given, and end call. The keypad opens in place and follows
 * `NO_DIALPAD`. Everything is `NavigateSimple`.
 */
@Composable
fun CabinInCallCard(
    state: CabinCallState,
    onAction: (CabinCallAction) -> Unit,
    modifier: Modifier = Modifier,
    onDtmf: ((Char) -> Unit)? = null,
) {
    val look = CabinTheme.look
    var keypad by rememberSaveable { mutableStateOf(false) }
    CabinCard(modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CallerLines(state, Modifier, live = true)
            if (keypad && onDtmf != null) {
                CabinDialPad(onKey = onDtmf, interaction = CabinInteraction.NavigateSimple)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CabinIconButton(
                    icon = if (state.muted) CabinIcons.MicOff else CabinIcons.Mic,
                    contentDescription = stringResource(
                        if (state.muted) R.string.cabin_kit_call_unmute else R.string.cabin_kit_call_mute,
                    ),
                    onClick = { onAction(CabinCallAction.ToggleMute) },
                    interaction = CabinInteraction.NavigateSimple,
                    style = if (state.muted) CabinButtonStyle.Filled else CabinButtonStyle.Tonal,
                )
                if (onDtmf != null) {
                    CabinIconButton(
                        icon = CabinIcons.Apps,
                        contentDescription = stringResource(
                            if (keypad) R.string.cabin_kit_call_keypad_hide else R.string.cabin_kit_call_keypad_show,
                        ),
                        onClick = { keypad = !keypad },
                        interaction = CabinInteraction.NavigateSimple,
                        style = if (keypad) CabinButtonStyle.Filled else CabinButtonStyle.Tonal,
                    )
                }
                CallButton(
                    icon = CabinIcons.CallEnd,
                    description = stringResource(R.string.cabin_kit_call_end),
                    container = look.colors.errorContainer,
                    content = look.colors.error,
                    onClick = { onAction(CabinCallAction.End) },
                )
            }
        }
    }
}

/**
 * Message threads: sender, time and unread count always; the latest
 * message only while message text is allowed (`NO_TEXT_MESSAGE`, parked
 * only). Read aloud and reply by voice stay available while driving
 * (`NavigateSimple`); opening a thread is `ParkedOnly`.
 */
@Composable
fun CabinConversationList(
    conversations: List<CabinConversation>,
    onAction: (CabinConversationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val compliance = CabinTheme.compliance
    val showText = compliance.allowsMessageText()
    val readAloud = stringResource(R.string.cabin_kit_conversation_read_aloud)
    val reply = stringResource(R.string.cabin_kit_conversation_reply)
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        items(conversations.limitedBy(compliance.maxContentItems()), key = { it.id }) { thread ->
            val unreadText = stringResource(R.string.cabin_kit_conversation_unread, thread.unread)
            val unread = unreadText.takeIf { thread.unread > 0 }
            val status = listOfNotNull(thread.timeText, unread).joinToString(" · ")
            val supporting = if (showText) thread.preview else status
            CabinListItem(
                headline = thread.sender,
                onClick = { onAction(CabinConversationAction.Open(thread.id)) },
                interaction = CabinInteraction.ParkedOnly,
                supporting = supporting,
                leadingIcon = CabinIcons.Message,
                showChevron = false,
            ) {
                CabinIconButton(
                    CabinIcons.Volume,
                    readAloud,
                    { onAction(CabinConversationAction.ReadAloud(thread.id)) },
                    CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Plain,
                )
                CabinIconButton(
                    CabinIcons.Mic,
                    reply,
                    { onAction(CabinConversationAction.ReplyByVoice(thread.id)) },
                    CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Plain,
                )
            }
        }
    }
}

/**
 * Preset replies, at most [CabinMaxCannedReplies], each sent with one tap
 * (`NavigateSimple`): no typing while driving.
 */
@Composable
fun CabinCannedReplyChips(
    replies: List<CabinCannedReply>,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        replies.take(CabinMaxCannedReplies).forEach { reply ->
            CabinButton(
                onClick = { onSend(reply.id) },
                interaction = CabinInteraction.NavigateSimple,
                style = CabinButtonStyle.Tonal,
            ) { CabinLabel(reply.text) }
        }
    }
}

/**
 * Known Bluetooth devices: a tap connects or disconnects (`NavigateSimple`);
 * "Add device" starts pairing, which is setup and `ParkedOnly` (`NO_SETUP`).
 */
@Composable
fun CabinDeviceList(
    devices: List<CabinBluetoothDevice>,
    onAction: (CabinDeviceAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val connected = stringResource(R.string.cabin_kit_device_connected)
    val notConnected = stringResource(R.string.cabin_kit_device_not_connected)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        devices.forEach { device ->
            CabinListItem(
                headline = device.name,
                onClick = { onAction(device.toggle()) },
                interaction = CabinInteraction.NavigateSimple,
                supporting = if (device.connected) connected else notConnected,
                leadingIcon = CabinIcons.Bluetooth,
                showChevron = false,
            )
        }
        CabinListItem(
            headline = stringResource(R.string.cabin_kit_device_add),
            onClick = { onAction(CabinDeviceAction.AddDevice) },
            interaction = CabinInteraction.ParkedOnly,
            leadingIcon = CabinIcons.Plus,
        )
    }
}

private fun CabinBluetoothDevice.toggle(): CabinDeviceAction =
    if (connected) CabinDeviceAction.Disconnect(id) else CabinDeviceAction.Connect(id)

@Composable
private fun PairingBody(text: String) {
    val look = CabinTheme.look
    Text(text, style = look.type.body, color = look.colors.onSurfaceVariant)
}

/**
 * Bluetooth pairing, one step at a time: phones found, the code to compare,
 * then paired or failed. Pairing is setup: the whole flow is `ParkedOnly`
 * (`NO_SETUP`), and while it is held only a "when parked" hint shows.
 */
@Composable
fun CabinBluetoothPairingFlow(
    step: CabinPairingStep,
    onAction: (CabinPairingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    if (cabinGate(CabinInteraction.ParkedOnly) != dev.decoupled.cabin.compliance.GateDisposition.Allow) {
        CabinRestrictedHint(stringResource(R.string.cabin_kit_pairing_when_parked), modifier)
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg)) {
        when (step) {
            is CabinPairingStep.Searching -> {
                PairingTitle(stringResource(R.string.cabin_kit_pairing_searching))
                PairingBody(stringResource(R.string.cabin_kit_pairing_hint))
                step.found.forEach { device ->
                    CabinListItem(
                        headline = device.name,
                        onClick = { onAction(CabinPairingAction.Choose(device.id)) },
                        interaction = CabinInteraction.ParkedOnly,
                        leadingIcon = CabinIcons.Phone,
                    )
                }
                val cancel = stringResource(R.string.cabin_kit_pairing_cancel)
                PairingButtons(cancel, null, onAction, CabinPairingAction.Cancel)
            }
            is CabinPairingStep.Confirm -> {
                PairingTitle(stringResource(R.string.cabin_kit_pairing_confirm_title, step.deviceName))
                PairingBody(stringResource(R.string.cabin_kit_pairing_confirm_body))
                Text(
                    step.code,
                    style = look.type.numeralLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                PairingButtons(
                    stringResource(R.string.cabin_kit_pairing_cancel),
                    stringResource(R.string.cabin_kit_pairing_pair) to CabinPairingAction.ConfirmCode,
                    onAction,
                    CabinPairingAction.Cancel,
                )
            }
            is CabinPairingStep.Paired -> {
                PairingTitle(stringResource(R.string.cabin_kit_pairing_paired, step.deviceName))
                val done = stringResource(R.string.cabin_kit_pairing_done) to CabinPairingAction.Done
                PairingButtons(null, done, onAction, null)
            }
            is CabinPairingStep.Failed -> {
                PairingTitle(stringResource(R.string.cabin_kit_pairing_failed, step.deviceName))
                PairingButtons(
                    stringResource(R.string.cabin_kit_pairing_cancel),
                    stringResource(R.string.cabin_kit_pairing_retry) to CabinPairingAction.Retry,
                    onAction,
                    CabinPairingAction.Cancel,
                )
            }
        }
    }
}

@Composable
private fun PairingTitle(text: String) {
    Text(text, style = CabinTheme.look.type.title, modifier = Modifier.semantics { heading() })
}

@Composable
private fun PairingButtons(
    dismissLabel: String?,
    confirm: Pair<String, CabinPairingAction>?,
    onAction: (CabinPairingAction) -> Unit,
    dismiss: CabinPairingAction?,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        if (dismissLabel != null && dismiss != null) {
            CabinButton({ onAction(dismiss) }, CabinInteraction.ParkedOnly, style = CabinButtonStyle.Tonal) {
                CabinLabel(dismissLabel)
            }
        }
        confirm?.let { (label, action) ->
            CabinButton({ onAction(action) }, CabinInteraction.ParkedOnly, style = CabinButtonStyle.Filled) {
                CabinLabel(label)
            }
        }
    }
}

/**
 * Dialer: Recents, Contacts and Keypad tabs. Calling from a list is
 * `NavigateSimple`; the keypad follows its own gate (`OpenKeyboard`) and
 * `NO_DIALPAD`, so while driving the lists and voice are the way to call.
 */
@Composable
fun CabinDialer(
    state: CabinDialerState,
    onAction: (CabinDialerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val tabs = CabinDialerTab.entries
    val labels = listOf(
        stringResource(R.string.cabin_kit_dialer_recents),
        stringResource(R.string.cabin_kit_dialer_contacts),
        stringResource(R.string.cabin_kit_dialer_keypad),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg)) {
        CabinTabs(
            tabs = labels,
            selectedIndex = tabs.indexOf(state.tab),
            onSelect = { onAction(CabinDialerAction.SelectTab(tabs[it])) },
            interaction = CabinInteraction.NavigateSimple,
        )
        when (state.tab) {
            CabinDialerTab.Recents -> RecentsList(state.recents, onAction)
            CabinDialerTab.Contacts -> CabinContactList(state.contacts, { onAction(CabinDialerAction.Call(it)) })
            CabinDialerTab.Keypad -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            ) {
                Text(
                    state.number,
                    style = look.type.numeralMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CabinDialPad({ onAction(CabinDialerAction.Key(it)) }, CabinInteraction.OpenKeyboard)
                Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                    CabinIconButton(
                        CabinIcons.Backspace,
                        stringResource(R.string.cabin_kit_dialer_delete),
                        { onAction(CabinDialerAction.Delete) },
                        CabinInteraction.OpenKeyboard,
                        style = CabinButtonStyle.Plain,
                    )
                    CabinIconButton(
                        CabinIcons.Phone,
                        stringResource(R.string.cabin_kit_dialer_call),
                        { onAction(CabinDialerAction.CallNumber) },
                        CabinInteraction.NavigateSimple,
                        style = CabinButtonStyle.Filled,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentsList(recents: List<CabinRecentCall>, onAction: (CabinDialerAction) -> Unit) {
    val look = CabinTheme.look
    val kinds = mapOf(
        CabinRecentCall.Kind.Missed to stringResource(R.string.cabin_kit_recent_missed),
        CabinRecentCall.Kind.Incoming to stringResource(R.string.cabin_kit_recent_incoming),
        CabinRecentCall.Kind.Outgoing to stringResource(R.string.cabin_kit_recent_outgoing),
    )
    val shown = recents.limitedBy(CabinTheme.compliance.maxContentItems())
    LazyColumn(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        items(shown, key = { it.id }) { call ->
            CabinListItem(
                headline = call.name,
                onClick = { onAction(CabinDialerAction.Call(call.id)) },
                interaction = CabinInteraction.NavigateSimple,
                supporting = listOfNotNull(kinds.getValue(call.kind), call.detail, call.timeText).joinToString(" · "),
                showChevron = false,
            ) {
                if (call.kind == CabinRecentCall.Kind.Missed) {
                    Box(Modifier.size(CabinKitMetrics.iconMd)) {
                        Icon(CabinIcons.Phone, contentDescription = null, tint = look.colors.error)
                    }
                }
            }
        }
    }
}
