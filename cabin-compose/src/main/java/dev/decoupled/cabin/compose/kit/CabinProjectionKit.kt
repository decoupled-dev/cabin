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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import dev.decoupled.cabin.foundation.comms.CabinProjectionAction
import dev.decoupled.cabin.foundation.comms.CabinProjectionState
import dev.decoupled.cabin.foundation.comms.CabinProjectionStatus

/**
 * Phone projection as a card, so native climate and status stay visible
 * around it. While connected it shows [surface] (the host's projected
 * view) and opens full screen on tap (`NavigateSimple`); otherwise it says
 * what is happening and, after a drop or failure, offers Reconnect.
 */
@Composable
fun CabinProjectionCard(
    state: CabinProjectionState,
    onAction: (CabinProjectionAction) -> Unit,
    modifier: Modifier = Modifier,
    surface: (@Composable () -> Unit)? = null,
) {
    val look = CabinTheme.look
    val connected = state.status == CabinProjectionStatus.Connected
    val open = stringResource(R.string.cabin_kit_projection_open, state.serviceName)
    CabinCard(
        modifier,
        onClick = if (connected) ({ onAction(CabinProjectionAction.Open) }) else null,
        interaction = if (connected) CabinInteraction.NavigateSimple else null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(CabinIcons.Phone, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                Text(
                    if (connected) open else state.serviceName,
                    style = look.type.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (connected) {
                surface?.let { Box(Modifier.fillMaxWidth()) { it() } }
                return@Column
            }
            val status = when (state.status) {
                CabinProjectionStatus.Connecting -> R.string.cabin_kit_projection_connecting
                CabinProjectionStatus.Failed -> R.string.cabin_kit_projection_failed
                else -> R.string.cabin_kit_projection_disconnected
            }
            Text(
                stringResource(status, state.deviceName),
                style = look.type.body,
                color = if (state.status == CabinProjectionStatus.Failed) look.colors.error else look.colors.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (state.status != CabinProjectionStatus.Connecting) {
                CabinButton({ onAction(CabinProjectionAction.Reconnect) }, CabinInteraction.NavigateSimple) {
                    CabinLabel(stringResource(R.string.cabin_kit_projection_reconnect))
                }
            }
        }
    }
}
