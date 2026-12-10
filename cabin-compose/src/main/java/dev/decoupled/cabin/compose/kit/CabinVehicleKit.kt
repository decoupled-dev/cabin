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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.vehicle.CabinDriveModeState
import dev.decoupled.cabin.foundation.vehicle.CabinLightMode
import dev.decoupled.cabin.foundation.vehicle.CabinLightState
import dev.decoupled.cabin.foundation.vehicle.CabinRegenState

/**
 * Door lock toggle: one tap locks or unlocks (`VehicleQuick`). Shows the
 * reported state; while the lock signal is unavailable it shows a dash and
 * does nothing, because the kit never guesses a lock state.
 *
 * @param onLockedChange called with the state the driver asks for
 */
@Composable
fun CabinDoorLockControl(
    locked: Signal<Boolean>,
    onLockedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.cabin_kit_lock_title)
    val lockedText = stringResource(R.string.cabin_kit_lock_locked)
    val unlockedText = stringResource(R.string.cabin_kit_lock_unlocked)
    val text = cabinSignalText(locked) { if (it) lockedText else unlockedText }
    val current = locked.valueOrNull()
    CabinToggleButton(
        checked = current == true,
        onCheckedChange = { if (current != null) onLockedChange(!current) },
        interaction = CabinInteraction.VehicleQuick,
        modifier = modifier.semantics { contentDescription = title },
        stateDescription = text.description,
    ) {
        Icon(CabinIcons.Lock, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
        CabinLabel(text.text)
    }
}

/**
 * Headlight switch: the requested mode as one segmented control
 * (`VehicleQuick`), and below it what the lamps are actually doing, since
 * Auto can mean on or off.
 */
@Composable
fun CabinLightControl(
    state: CabinLightState,
    onSelect: (CabinLightMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val labels = state.options.associateWith { stringResource(it.labelRes()) }
    val on = stringResource(R.string.cabin_kit_light_actual_on)
    val off = stringResource(R.string.cabin_kit_light_actual_off)
    val actual = cabinSignalText(state.actualOn) { if (it) on else off }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        CabinSegmentedControl(
            options = state.options,
            selected = state.requested,
            onSelect = onSelect,
            interaction = CabinInteraction.VehicleQuick,
            label = { labels.getValue(it) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            actual.text,
            style = look.type.body,
            color = look.colors.onSurfaceVariant,
            modifier = Modifier.semantics {
                contentDescription = actual.description
                liveRegion = LiveRegionMode.Polite
            },
        )
    }
}

/** Drive modes on one segmented control, one tap each (`VehicleQuick`). */
@Composable
fun CabinDriveModeSelector(
    state: CabinDriveModeState,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = state.modes.associate { it.id to it.label }
    CabinSegmentedControl(
        options = state.modes.map { it.id },
        selected = state.selectedId,
        onSelect = onSelect,
        interaction = CabinInteraction.VehicleQuick,
        label = { labels.getValue(it) },
        modifier = modifier,
    )
}

/** Regenerative braking levels, one tap each (`VehicleQuick`). */
@Composable
fun CabinRegenSelector(
    state: CabinRegenState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    CabinSegmentedControl(
        options = state.levels.indices.toList(),
        selected = state.selected,
        onSelect = onSelect,
        interaction = CabinInteraction.VehicleQuick,
        label = { state.levels[it] },
        modifier = modifier,
    )
}

private fun CabinLightMode.labelRes(): Int = when (this) {
    CabinLightMode.Off -> R.string.cabin_kit_light_off
    CabinLightMode.Auto -> R.string.cabin_kit_light_auto
    CabinLightMode.Parking -> R.string.cabin_kit_light_parking
    CabinLightMode.On -> R.string.cabin_kit_light_on
}
