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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.compliance.LocalCabinComplianceState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.passenger.CabinHandoffTarget
import dev.decoupled.cabin.foundation.passenger.CabinZoneDisplay

/**
 * Chrome for a passenger or rear display. Everything inside is gated by
 * the Restriction Engine against [zoneState], the state the platform
 * reports for this display's own occupant zone (a passenger screen the
 * driver cannot see is usually unrestricted), not the driver's. While
 * [locked] by the driver, it shows a lock panel instead of [content].
 *
 * @param zoneLabel "Rear left", shown in the header
 */
@Composable
fun CabinPassengerScaffold(
    zoneLabel: String,
    zoneState: VehicleUiState,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    content: @Composable () -> Unit,
) {
    val look = CabinTheme.look
    val zoneCompliance = LocalCabinComplianceState.current.copy(vehicleState = zoneState)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        Text(zoneLabel, style = look.type.label, color = look.colors.onSurfaceVariant)
        Box(
            Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            if (locked) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(CabinIcons.Lock, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
                    Text(stringResource(R.string.cabin_kit_passenger_locked), style = look.type.titleSmall)
                }
            } else {
                CompositionLocalProvider(LocalCabinComplianceState provides zoneCompliance, content = content)
            }
        }
    }
}

/**
 * One zone's media: the mini player and that zone's volume, both
 * `MediaTransport`.
 *
 * @param volume 0..1
 */
@Composable
fun CabinZoneMediaControl(
    zoneLabel: String,
    state: CabinMediaNowPlayingState,
    volume: Float,
    onAction: (CabinMediaNowPlayingAction) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        CabinMiniPlayer(state, onAction)
        CabinSlider(
            value = volume,
            onValueChange = onVolumeChange,
            interaction = CabinInteraction.MediaTransport,
            contentDescription = stringResource(R.string.cabin_kit_zone_volume, zoneLabel),
            icon = CabinIcons.Volume,
        )
    }
}

/**
 * The driver's switch per passenger display: locked or not
 * (`NavigateSimple`, one tap in any drive state).
 */
@Composable
fun CabinDisplayLock(
    displays: List<CabinZoneDisplay>,
    onLockChange: (id: String, locked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val lockedText = stringResource(R.string.cabin_kit_display_lock_state_locked)
    val unlockedText = stringResource(R.string.cabin_kit_display_lock_state_unlocked)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        val title = stringResource(R.string.cabin_kit_display_lock_title)
        Text(title, style = look.type.label, color = look.colors.onSurfaceVariant)
        displays.forEach { display ->
            CabinSwitchRow(
                display.label,
                display.locked,
                { onLockChange(display.id, it) },
                CabinInteraction.NavigateSimple,
                supporting = if (display.locked) lockedText else unlockedText,
            )
        }
    }
}

/** "Send to …" for each other display (`NavigateSimple`). Shows nothing without targets. */
@Composable
fun CabinHandoffAction(
    targets: List<CabinHandoffTarget>,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        targets.forEach { target ->
            CabinButton({ onSend(target.id) }, CabinInteraction.NavigateSimple) {
                CabinLabel(stringResource(R.string.cabin_kit_handoff_send, target.label))
            }
        }
    }
}
