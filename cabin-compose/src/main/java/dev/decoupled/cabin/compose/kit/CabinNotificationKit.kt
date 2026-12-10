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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.foundation.kit.cabinLimitText
import dev.decoupled.cabin.foundation.notification.CabinHeadsUpMaxButtons
import dev.decoupled.cabin.foundation.notification.CabinNotification
import dev.decoupled.cabin.foundation.notification.CabinNotificationAction
import dev.decoupled.cabin.foundation.notification.CabinNotificationButtonKind

/**
 * One notification: app name, title, text, then its buttons. Tapping the
 * card opens it; everything is `NavigateSimple`. Message text
 * ([CabinNotification.isMessage]) shows only while the Restriction Engine
 * allows it; all text is cut to the engine's string limit. Play and mute
 * buttons get their icons (car-extended notifications, CDD 3.8.3).
 *
 * @param maxButtons most buttons to show, in order
 */
@Composable
fun CabinNotificationCard(
    notification: CabinNotification,
    onAction: (CabinNotificationAction) -> Unit,
    modifier: Modifier = Modifier,
    maxButtons: Int = Int.MAX_VALUE,
) {
    val look = CabinTheme.look
    val compliance = CabinTheme.compliance
    val limit = compliance.maxStringLength()
    val key = notification.key
    val text = notification.text?.takeIf { !notification.isMessage || compliance.allowsMessageText() }
    CabinCard(
        modifier = modifier.fillMaxWidth(),
        onClick = { onAction(CabinNotificationAction.Open(key)) },
        interaction = CabinInteraction.NavigateSimple,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
                CabinLabel(notification.appName, color = look.colors.onSurfaceMuted)
                Text(
                    cabinLimitText(notification.title, limit).toString(),
                    style = look.type.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text?.let { cabinLimitText(it, limit).toString() } ?: if (notification.isMessage) {
                        stringResource(R.string.cabin_kit_message_new)
                    } else {
                        ""
                    },
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (notification.dismissible) {
                CabinIconButton(
                    icon = CabinIcons.Close,
                    contentDescription = stringResource(R.string.cabin_kit_notification_dismiss),
                    onClick = { onAction(CabinNotificationAction.Dismiss(key)) },
                    interaction = CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Plain,
                )
            }
        }
        val buttons = notification.buttons.take(maxButtons.coerceAtLeast(0))
        if (buttons.isNotEmpty()) {
            Row(
                Modifier.padding(top = CabinKitMetrics.gapMd),
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            ) {
                buttons.forEach { button ->
                    CabinButton(
                        onClick = { onAction(CabinNotificationAction.Button(key, button.id)) },
                        interaction = CabinInteraction.NavigateSimple,
                        modifier = Modifier.weight(1f),
                    ) {
                        when (button.kind) {
                            CabinNotificationButtonKind.Play -> CabinIcons.Play
                            CabinNotificationButtonKind.Mute -> CabinIcons.Volume
                            CabinNotificationButtonKind.Default -> null
                        }?.let { Icon(it, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd)) }
                        CabinLabel(cabinLimitText(button.label, limit).toString())
                    }
                }
            }
        }
    }
}

/**
 * Heads-up form of [CabinNotificationCard]: two buttons at most, announced
 * politely. Panel-hostable; takes its width from its container.
 */
@Composable
fun CabinHeadsUpNotification(
    notification: CabinNotification,
    onAction: (CabinNotificationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    CabinNotificationCard(
        notification = notification,
        onAction = onAction,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        maxButtons = CabinHeadsUpMaxButtons,
    )
}

/**
 * Notification center: a header with clear all, then the cards, newest
 * first as given. Shows at most the engine's item limit (`LIMIT_CONTENT`),
 * then a "More when parked" hint. Empty shows a quiet empty state.
 */
@Composable
fun CabinNotificationCenter(
    notifications: List<CabinNotification>,
    onAction: (CabinNotificationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val limit = CabinTheme.compliance.maxContentItems()
    val shown = if (limit != null) notifications.take(limit) else notifications
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        CabinSectionHeader(title = stringResource(R.string.cabin_kit_notification_center)) {
            if (notifications.any { it.dismissible }) {
                CabinButton(
                    onClick = { onAction(CabinNotificationAction.ClearAll) },
                    interaction = CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Plain,
                ) { CabinLabel(stringResource(R.string.cabin_kit_notification_clear_all)) }
            }
        }
        if (notifications.isEmpty()) {
            CabinStateMessage(
                kind = CabinStateKind.Empty,
                title = stringResource(R.string.cabin_kit_notification_empty),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                items(shown, key = { it.key }) { CabinNotificationCard(it, onAction) }
                if (shown.size < notifications.size) {
                    item { CabinRestrictedHint(stringResource(R.string.cabin_kit_list_more_when_parked)) }
                }
            }
        }
    }
}
