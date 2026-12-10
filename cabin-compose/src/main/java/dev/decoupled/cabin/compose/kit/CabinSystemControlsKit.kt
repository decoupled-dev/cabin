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
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinVolumeAction
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind
import kotlin.math.roundToInt

/**
 * Volume dialog: one row per volume group, each a mute button and a stepped
 * slider. Volume is `MediaTransport`, allowed in every drive state.
 * Panel-hostable; takes its width from its container.
 */
@Composable
fun CabinVolumeDialog(
    groups: List<CabinVolumeGroup>,
    onAction: (CabinVolumeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = look.shapes.large,
        color = look.colors.surface,
        border = look.edgeBorder(),
    ) {
        Column(
            Modifier.padding(CabinKitMetrics.gapLg),
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        ) {
            groups.forEach { group -> VolumeRow(group, onAction) }
        }
    }
}

@Composable
private fun VolumeRow(group: CabinVolumeGroup, onAction: (CabinVolumeAction) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinIconButton(
            icon = group.kind.icon(),
            contentDescription = stringResource(
                if (group.muted) R.string.cabin_kit_volume_unmute else R.string.cabin_kit_volume_mute,
                group.label,
            ),
            onClick = { onAction(CabinVolumeAction.ToggleMute(group.id)) },
            interaction = CabinInteraction.MediaTransport,
            style = if (group.muted) CabinButtonStyle.Filled else CabinButtonStyle.Tonal,
        )
        CabinSlider(
            value = group.level.toFloat(),
            onValueChange = { v ->
                val level = v.roundToInt()
                if (level != group.level) onAction(CabinVolumeAction.SetLevel(group.id, level))
            },
            interaction = CabinInteraction.MediaTransport,
            contentDescription = group.label,
            modifier = Modifier.weight(1f),
            valueRange = 0f..group.max.toFloat(),
            steps = (group.max - 1).coerceAtLeast(0),
            valueText = if (group.muted) stringResource(R.string.cabin_kit_volume_muted) else group.level.toString(),
        )
    }
}

/**
 * Display brightness: a stepped slider and, when the display has it, an
 * adaptive toggle. Brightness is `VehicleQuick`, allowed in every drive
 * state. Panel-hostable.
 */
@Composable
fun CabinBrightnessControl(
    state: CabinBrightnessState,
    onAction: (CabinBrightnessAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinSlider(
            value = state.level.toFloat(),
            onValueChange = { v ->
                val level = v.roundToInt()
                if (level != state.level) onAction(CabinBrightnessAction.SetLevel(level))
            },
            interaction = CabinInteraction.VehicleQuick,
            contentDescription = stringResource(R.string.cabin_kit_brightness),
            modifier = Modifier.weight(1f),
            valueRange = 0f..state.max.toFloat(),
            steps = (state.max - 1).coerceAtLeast(0),
            icon = CabinIcons.Sun,
        )
        state.auto?.let { auto ->
            CabinToggleButton(
                checked = auto,
                onCheckedChange = { onAction(CabinBrightnessAction.ToggleAuto) },
                interaction = CabinInteraction.VehicleQuick,
            ) { CabinLabel(stringResource(R.string.cabin_kit_brightness_auto)) }
        }
    }
}

private fun CabinVolumeGroupKind.icon(): ImageVector = when (this) {
    CabinVolumeGroupKind.Media -> CabinIcons.Music
    CabinVolumeGroupKind.Navigation -> CabinIcons.Navigation
    CabinVolumeGroupKind.Call -> CabinIcons.Phone
    CabinVolumeGroupKind.Alert -> CabinIcons.Volume
    CabinVolumeGroupKind.Voice -> CabinIcons.Mic
}
