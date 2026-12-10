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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyFeedbackState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyKind
import dev.decoupled.cabin.foundation.controls.CabinQuickControl
import dev.decoupled.cabin.foundation.controls.CabinQuickControlAction
import dev.decoupled.cabin.foundation.controls.CabinQuickControlKind
import dev.decoupled.cabin.foundation.controls.CabinVolumeAction
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinProfile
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

/**
 * Brief confirmation after a physical control changes something: icon,
 * label, the new value and an optional level bar. Read-only (`Glance`) and
 * announced politely. The host shows and hides it.
 */
@Composable
fun CabinHardKeyFeedback(
    state: CabinHardKeyFeedbackState,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = look.shapes.large,
        color = look.colors.surfaceHigh,
        border = look.edgeBorder(),
    ) {
        Column(
            Modifier
                .width(CabinControlMetrics.hardKeyWidth)
                .padding(CabinKitMetrics.gapLg),
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(state.kind.icon(), contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
                Text(
                    state.label,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(state.value, style = look.type.title.copy(fontFeatureSettings = "tnum"))
            }
            state.fraction?.let { CabinProgressBar(it.coerceIn(0f, 1f)) }
        }
    }
}

/**
 * Screen-cleaning mode: fills its container, swallows every touch, and
 * unlocks only on a full hold of its one button, so wiping the screen
 * never unlocks it. The unlock is `NavigateSimple`.
 */
@Composable
fun CabinDisplayInputLock(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Box(
        modifier
            .fillMaxSize()
            .background(look.colors.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        ) {
            Icon(
                CabinIcons.Lock,
                contentDescription = null,
                tint = look.colors.onSurfaceVariant,
                modifier = Modifier.size(CabinKitMetrics.iconLg * 2),
            )
            Text(stringResource(R.string.cabin_kit_input_lock_title), style = look.type.title)
            Text(
                stringResource(R.string.cabin_kit_input_lock_body),
                style = look.type.body,
                color = look.colors.onSurfaceVariant,
            )
            CabinHoldToConfirmButton(
                label = stringResource(R.string.cabin_kit_input_lock_unlock),
                onConfirm = onUnlock,
                interaction = CabinInteraction.NavigateSimple,
            )
        }
    }
}

/**
 * Quick control rows in the style of car-qc-lib: switches, actions and
 * stepped levels, each gated by its own interaction. Panel-hostable.
 *
 * @param icon leading icon for a row, or null for none
 */
@Composable
fun CabinQuickControls(
    controls: List<CabinQuickControl>,
    onAction: (CabinQuickControlAction) -> Unit,
    modifier: Modifier = Modifier,
    icon: (CabinQuickControl) -> ImageVector? = { null },
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        controls.forEach { control ->
            when (val kind = control.kind) {
                is CabinQuickControlKind.Toggle -> CabinSwitchRow(
                    headline = control.title,
                    checked = kind.checked,
                    onCheckedChange = { onAction(CabinQuickControlAction.Toggle(control.id, it)) },
                    interaction = control.interaction,
                    supporting = control.subtitle,
                    leadingIcon = icon(control),
                )
                CabinQuickControlKind.Action -> CabinListItem(
                    headline = control.title,
                    onClick = { onAction(CabinQuickControlAction.Activate(control.id)) },
                    interaction = control.interaction,
                    supporting = control.subtitle,
                    leadingIcon = icon(control),
                )
                is CabinQuickControlKind.Level -> Column(
                    Modifier.padding(horizontal = CabinKitMetrics.gapLg, vertical = CabinKitMetrics.gapSm),
                    verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
                ) {
                    Text(control.title, style = CabinTheme.look.type.body)
                    CabinSlider(
                        value = kind.level.toFloat(),
                        onValueChange = { v ->
                            val level = v.roundToInt()
                            if (level != kind.level) onAction(CabinQuickControlAction.SetLevel(control.id, level))
                        },
                        interaction = control.interaction,
                        contentDescription = control.title,
                        valueRange = 0f..kind.max.toFloat(),
                        steps = (kind.max - 1).coerceAtLeast(0),
                        icon = icon(control),
                        valueText = kind.level.toString(),
                    )
                }
            }
        }
    }
}

/**
 * Control center: the pull-down panel. The current profile and an edit
 * entry on top, then brightness when given, then the quick controls. Each
 * control keeps its own gate; editing the layout is setup, so the edit
 * entry is `ParkedOnly`. Panel-hostable; takes its size from its container.
 *
 * @param onEdit opens the host's editor, or null for no edit entry
 */
@Composable
fun CabinControlCenter(
    controls: List<CabinQuickControl>,
    onAction: (CabinQuickControlAction) -> Unit,
    modifier: Modifier = Modifier,
    profile: CabinProfile? = null,
    brightness: CabinBrightnessState? = null,
    onBrightness: (CabinBrightnessAction) -> Unit = {},
    onEdit: (() -> Unit)? = null,
    icon: (CabinQuickControl) -> ImageVector? = { null },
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
            if (profile != null || onEdit != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { profile?.let { CabinProfileCard(it) } }
                    onEdit?.let { edit ->
                        CabinButton(
                            onClick = edit,
                            interaction = CabinInteraction.ParkedOnly,
                            style = CabinButtonStyle.Plain,
                        ) { CabinLabel(stringResource(R.string.cabin_kit_control_center_edit)) }
                    }
                }
            }
            brightness?.let { CabinBrightnessControl(it, onBrightness) }
            CabinQuickControls(controls, onAction, icon = icon)
        }
    }
}

/** Sizes of the system control pieces. */
object CabinControlMetrics {
    /** Hard-key feedback width. */
    val hardKeyWidth: Dp = CabinKitDimens.HARD_KEY_FEEDBACK_WIDTH.dp
}

private fun CabinHardKeyKind.icon(): ImageVector = when (this) {
    CabinHardKeyKind.Volume -> CabinIcons.Volume
    CabinHardKeyKind.Temperature -> CabinIcons.Thermometer
    CabinHardKeyKind.Fan -> CabinIcons.Fan
    CabinHardKeyKind.DriveMode -> CabinIcons.DriveMode
    CabinHardKeyKind.Other -> CabinIcons.Info
}

private fun CabinVolumeGroupKind.icon(): ImageVector = when (this) {
    CabinVolumeGroupKind.Media -> CabinIcons.Music
    CabinVolumeGroupKind.Navigation -> CabinIcons.Navigation
    CabinVolumeGroupKind.Call -> CabinIcons.Phone
    CabinVolumeGroupKind.Alert -> CabinIcons.Volume
    CabinVolumeGroupKind.Voice -> CabinIcons.Mic
}
