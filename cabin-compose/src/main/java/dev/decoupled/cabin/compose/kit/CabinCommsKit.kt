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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCallStatus
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertAction
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertState
import dev.decoupled.cabin.foundation.comms.cabinFormatCallTime
import dev.decoupled.cabin.foundation.kit.cabinLimitText

/**
 * Incoming call as a heads-up card: caller, a second line, then decline
 * and answer, nothing else. Both are `NavigateSimple`, allowed in every
 * drive state. The caller line is a polite live region.
 */
@Composable
fun CabinIncomingCallAlert(
    state: CabinCallState,
    onAction: (CabinCallAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    CabinCard(modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CallBadge(CabinIcons.Phone)
            CallerLines(state, Modifier.weight(1f), live = true)
            CallButton(
                icon = CabinIcons.CallEnd,
                description = stringResource(R.string.cabin_kit_call_decline),
                container = look.colors.errorContainer,
                content = look.colors.error,
                onClick = { onAction(CabinCallAction.Decline) },
            )
            CallButton(
                icon = CabinIcons.Phone,
                description = stringResource(R.string.cabin_kit_call_answer),
                container = look.colors.primary,
                content = look.colors.onPrimary,
                onClick = { onAction(CabinCallAction.Answer) },
            )
        }
    }
}

/**
 * Minimized call bar, hostable as a panel like the mini player: caller and
 * call time, mute, and end call. Tapping the caller opens the in-call
 * screen. Everything is `NavigateSimple`. Takes its size from its container.
 */
@Composable
fun CabinMinimizedCall(
    state: CabinCallState,
    onAction: (CabinCallAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val canOpen = cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(CabinMediaMetrics.miniPlayer),
        shape = look.shapes.large,
        color = look.colors.surface,
        border = look.edgeBorder(),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = CabinKitMetrics.gapMd),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = { onAction(CabinCallAction.Open) },
                enabled = canOpen,
                modifier = Modifier
                    .weight(1f)
                    .cabinFocusIndication(look.shapes.medium),
                shape = look.shapes.medium,
                color = Color.Transparent,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CallBadge(CabinIcons.Phone)
                    CallerLines(state, Modifier.weight(1f), live = false)
                }
            }
            CabinIconButton(
                icon = if (state.muted) CabinIcons.MicOff else CabinIcons.Mic,
                contentDescription = stringResource(
                    if (state.muted) R.string.cabin_kit_call_unmute else R.string.cabin_kit_call_mute,
                ),
                onClick = { onAction(CabinCallAction.ToggleMute) },
                interaction = CabinInteraction.NavigateSimple,
                style = if (state.muted) CabinButtonStyle.Filled else CabinButtonStyle.Tonal,
            )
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

/**
 * New message as a heads-up card: sender, the message text only while the
 * Restriction Engine allows it (`NO_TEXT_MESSAGE`, parked only; otherwise
 * "New message"), then read aloud and reply by voice, two actions at most.
 * Actions are `NavigateSimple`.
 */
@Composable
fun CabinMessageAlert(
    state: CabinMessageAlertState,
    onAction: (CabinMessageAlertAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val compliance = CabinTheme.compliance
    val sender = cabinSignalText(state.sender) { it }
    val preview = state.preview
    val body = if (compliance.allowsMessageText() && preview is Signal.Value) {
        cabinLimitText(preview.value, compliance.maxStringLength()).toString()
    } else {
        stringResource(R.string.cabin_kit_message_new)
    }
    CabinCard(modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.Top,
        ) {
            CallBadge(CabinIcons.Message)
            Column(
                Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
            ) {
                Text(
                    sender.text,
                    style = look.type.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { contentDescription = sender.description },
                )
                Text(
                    body,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                (state.source as? Signal.Value)?.let { CabinLabel(it.value, color = look.colors.onSurfaceMuted) }
            }
            CabinIconButton(
                icon = CabinIcons.Close,
                contentDescription = stringResource(R.string.cabin_kit_message_dismiss),
                onClick = { onAction(CabinMessageAlertAction.Dismiss) },
                interaction = CabinInteraction.NavigateSimple,
                style = CabinButtonStyle.Plain,
            )
        }
        if (state.canReadAloud || state.canReplyByVoice) {
            Row(
                Modifier.padding(top = CabinKitMetrics.gapMd),
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            ) {
                if (state.canReadAloud) {
                    CabinButton(
                        onClick = { onAction(CabinMessageAlertAction.ReadAloud) },
                        interaction = CabinInteraction.NavigateSimple,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            CabinIcons.Volume,
                            contentDescription = null,
                            modifier = Modifier.size(CabinKitMetrics.iconMd),
                        )
                        CabinLabel(stringResource(R.string.cabin_kit_message_read_aloud))
                    }
                }
                if (state.canReplyByVoice) {
                    CabinButton(
                        onClick = { onAction(CabinMessageAlertAction.ReplyByVoice) },
                        interaction = CabinInteraction.NavigateSimple,
                        style = CabinButtonStyle.Filled,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            CabinIcons.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(CabinKitMetrics.iconMd),
                        )
                        CabinLabel(stringResource(R.string.cabin_kit_message_reply))
                    }
                }
            }
        }
    }
}

/** Caller name over the status line: call time, calling, on hold or incoming. */
@Composable
internal fun CallerLines(state: CabinCallState, modifier: Modifier, live: Boolean) {
    val look = CabinTheme.look
    val caller = cabinSignalText(state.caller) { it }
    val elapsed = state.elapsedSeconds
    val detail = state.detail
    val status = when {
        state.status == CabinCallStatus.Active && elapsed is Signal.Value -> cabinFormatCallTime(elapsed.value)
        state.status == CabinCallStatus.Active && detail is Signal.Value -> detail.value
        state.status == CabinCallStatus.Ringing && detail is Signal.Value -> detail.value
        state.status == CabinCallStatus.Ringing -> stringResource(R.string.cabin_kit_call_incoming)
        state.status == CabinCallStatus.Dialing -> stringResource(R.string.cabin_kit_call_dialing)
        state.status == CabinCallStatus.OnHold -> stringResource(R.string.cabin_kit_call_on_hold)
        else -> ""
    }
    Column(
        modifier.then(
            if (live) Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite } else Modifier,
        ),
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
    ) {
        Text(
            caller.text,
            style = look.type.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { contentDescription = caller.description },
        )
        if (status.isNotEmpty()) {
            Text(
                status,
                style = look.type.body.copy(fontFeatureSettings = "tnum"),
                color = look.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Round icon well leading a call or message row; decorative. */
@Composable
private fun CallBadge(icon: ImageVector) {
    val look = CabinTheme.look
    Box(
        Modifier
            .size(CabinKitMetrics.control)
            .clip(CircleShape)
            .background(look.colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = look.colors.onPrimaryContainer,
            modifier = Modifier.size(CabinKitMetrics.iconMd),
        )
    }
}

/** Answer, decline and end: a wide pill in semantic colors, `NavigateSimple`. */
@Composable
internal fun CallButton(
    icon: ImageVector,
    description: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    width: Dp = CabinKitMetrics.controlLarge,
) {
    val enabled = cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .cabinFocusIndication(CircleShape)
            .sizeIn(minWidth = CabinKitMetrics.touchMin, minHeight = CabinKitMetrics.touchMin)
            .width(width)
            .height(CabinKitMetrics.control)
            .semantics { contentDescription = description },
        shape = CircleShape,
        color = container,
        contentColor = if (enabled) content else content.copy(alpha = DisabledAlpha),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
        }
    }
}
