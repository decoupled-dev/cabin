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

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorAction
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorSide
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorState
import dev.decoupled.cabin.foundation.vehicle.CabinPositionAction
import dev.decoupled.cabin.foundation.vehicle.CabinPositionAxis
import dev.decoupled.cabin.foundation.vehicle.CabinSeatMemoryAction
import dev.decoupled.cabin.foundation.vehicle.CabinSeatMemoryState
import dev.decoupled.cabin.foundation.vehicle.CabinWindow
import dev.decoupled.cabin.foundation.vehicle.CabinWiperSettingsAction
import dev.decoupled.cabin.foundation.vehicle.CabinWiperSettingsState

/**
 * Generic position control for `_POS` and `_MOVE` property pairs: one row
 * per axis with its position and a press-and-hold jog pair. Pressing sends
 * [CabinPositionAction.Start]; releasing, losing the gate or leaving the
 * screen sends [CabinPositionAction.Stop], so movement never runs on. A
 * single accessibility activation sends Start then Stop (one step).
 *
 * @param interaction `VehicleAdjust` by default (held while moving);
 *   `ParkedOnly` for steering-column adjust
 */
@Composable
fun CabinPositionControl(
    axes: List<CabinPositionAxis>,
    onAction: (CabinPositionAction) -> Unit,
    modifier: Modifier = Modifier,
    interaction: CabinInteraction = CabinInteraction.VehicleAdjust,
) {
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        axes.forEach { axis -> PositionRow(axis, enabled, onAction) }
    }
}

@Composable
private fun PositionRow(axis: CabinPositionAxis, enabled: Boolean, onAction: (CabinPositionAction) -> Unit) {
    val look = CabinTheme.look
    val position = axis.position?.let { signal ->
        val percent = stringResource(R.string.cabin_kit_position_percent, signal.valueOrNull() ?: 0)
        cabinSignalText(signal) { percent }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(axis.label, style = look.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            position?.let {
                Text(
                    it.text,
                    style = look.type.label,
                    color = look.colors.onSurfaceVariant,
                    modifier = Modifier.semantics { contentDescription = it.description },
                )
            }
        }
        JogButton(CabinIcons.Minus, axis.decreaseDescription, enabled, axis.id, increase = false, onAction)
        JogButton(CabinIcons.Plus, axis.increaseDescription, enabled, axis.id, increase = true, onAction)
    }
}

@Composable
private fun JogButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    axisId: String,
    increase: Boolean,
    onAction: (CabinPositionAction) -> Unit,
) {
    val look = CabinTheme.look
    val send by rememberUpdatedState(onAction)
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) { if (!enabled) pressed = false }
    val moving = pressed && enabled
    // Start on press; stop on release, on losing the gate and on leaving composition.
    DisposableEffect(moving, axisId) {
        if (moving) send(CabinPositionAction.Start(axisId, increase))
        onDispose { if (moving) send(CabinPositionAction.Stop(axisId)) }
    }
    val active = cabinActiveColors(moving, look.colors.surfaceHigh, look.colors.onSurface)
    Surface(
        modifier = Modifier
            .size(CabinKitMetrics.control)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown()
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
                if (enabled) {
                    onClick {
                        send(CabinPositionAction.Start(axisId, increase))
                        send(CabinPositionAction.Stop(axisId))
                        true
                    }
                } else {
                    disabled()
                }
            },
        shape = look.shapes.control,
        color = active.container,
        contentColor = if (enabled) active.content else active.content.copy(alpha = DisabledAlpha),
        border = look.edgeBorder(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
        }
    }
}

/**
 * Windows: one jog row per window (open percent from the vehicle) and the
 * rear window lock when [lockOn] is not null. `VehicleAdjust`.
 */
@Composable
fun CabinWindowControl(
    windows: List<CabinWindow>,
    onMove: (CabinPositionAction) -> Unit,
    modifier: Modifier = Modifier,
    lockOn: Boolean? = null,
    onLockChange: (Boolean) -> Unit = {},
) {
    val open = windows.associate { it.id to stringResource(R.string.cabin_kit_window_open, it.label) }
    val close = windows.associate { it.id to stringResource(R.string.cabin_kit_window_close, it.label) }
    val axes = windows.map {
        CabinPositionAxis(it.id, it.label, close.getValue(it.id), open.getValue(it.id), it.openPercent)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        CabinPositionControl(axes, onMove)
        if (lockOn != null) {
            CabinSwitchRow(
                stringResource(R.string.cabin_kit_window_lock),
                lockOn,
                onLockChange,
                CabinInteraction.VehicleAdjust,
            )
        }
    }
}

/**
 * Side mirrors in one place: pick a side, fold both, and tilt or turn the
 * selected one with the jog pad (axis ids "tilt" and "turn"). `VehicleAdjust`.
 */
@Composable
fun CabinMirrorControl(
    state: CabinMirrorState,
    onAction: (CabinMirrorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val left = stringResource(R.string.cabin_kit_mirror_left)
    val right = stringResource(R.string.cabin_kit_mirror_right)
    val axes = listOf(
        CabinPositionAxis(
            MirrorTilt,
            stringResource(R.string.cabin_kit_mirror_tilt),
            stringResource(R.string.cabin_kit_mirror_tilt_down),
            stringResource(R.string.cabin_kit_mirror_tilt_up),
        ),
        CabinPositionAxis(
            MirrorTurn,
            stringResource(R.string.cabin_kit_mirror_turn),
            stringResource(R.string.cabin_kit_mirror_turn_left),
            stringResource(R.string.cabin_kit_mirror_turn_right),
        ),
    )
    val folded = state.folded.valueOrNull()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            CabinSegmentedControl(
                options = CabinMirrorSide.entries,
                selected = state.selected,
                onSelect = { onAction(CabinMirrorAction.Select(it)) },
                interaction = CabinInteraction.VehicleAdjust,
                label = { if (it == CabinMirrorSide.Left) left else right },
                modifier = Modifier.weight(1f),
            )
            CabinToggleButton(
                checked = folded == true,
                onCheckedChange = { if (folded != null) onAction(CabinMirrorAction.ToggleFold) },
                interaction = CabinInteraction.VehicleAdjust,
            ) {
                CabinLabel(stringResource(R.string.cabin_kit_mirror_fold))
            }
        }
        CabinPositionControl(axes, { onAction(CabinMirrorAction.Move(it)) })
    }
}

/** Seat adjustment: the host's seat axes on the jog pad. `VehicleAdjust`. */
@Composable
fun CabinSeatAdjust(
    axes: List<CabinPositionAxis>,
    onAction: (CabinPositionAction) -> Unit,
    modifier: Modifier = Modifier,
) = CabinPositionControl(axes, onAction, modifier)

/**
 * Seat memory: recall a preset (`VehicleAdjust`) or save the current
 * position into one (`ParkedOnly`).
 */
@Composable
fun CabinSeatMemory(
    state: CabinSeatMemoryState,
    onAction: (CabinSeatMemoryAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        Text(
            stringResource(R.string.cabin_kit_seat_memory),
            style = look.type.label,
            color = look.colors.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            for (slot in 1..state.slots) {
                val recall = stringResource(R.string.cabin_kit_seat_memory_recall, slot)
                CabinToggleButton(
                    checked = state.active == slot,
                    onCheckedChange = { onAction(CabinSeatMemoryAction.Recall(slot)) },
                    interaction = CabinInteraction.VehicleAdjust,
                    modifier = Modifier
                        .width(CabinKitMetrics.control)
                        .semantics { contentDescription = recall },
                ) { CabinLabel(slot.toString()) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            for (slot in 1..state.slots) {
                val save = stringResource(R.string.cabin_kit_seat_memory_save, slot)
                CabinButton(
                    { onAction(CabinSeatMemoryAction.Save(slot)) },
                    CabinInteraction.ParkedOnly,
                    contentDescription = save,
                ) { CabinLabel(stringResource(R.string.cabin_kit_seat_memory_save_label) + " $slot") }
            }
        }
    }
}

/** Steering column adjustment on the jog pad; parked only. */
@Composable
fun CabinSteeringAdjust(
    axes: List<CabinPositionAxis>,
    onAction: (CabinPositionAction) -> Unit,
    modifier: Modifier = Modifier,
) = CabinPositionControl(axes, onAction, modifier, CabinInteraction.ParkedOnly)

/**
 * Trunk or frunk: hold to open or close (`VehicleAdjust`), with the
 * reported state. Does nothing while the state is unavailable.
 *
 * @param label "Trunk", "Frunk" or the OEM's name
 * @param onToggle called with the state the driver asks for (true = open)
 */
@Composable
fun CabinTrunkControl(
    label: String,
    open: Signal<Boolean>,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val isOpen = stringResource(R.string.cabin_kit_trunk_is_open, label)
    val isClosed = stringResource(R.string.cabin_kit_trunk_is_closed, label)
    val status = cabinSignalText(open) { if (it) isOpen else isClosed }
    val current = open.valueOrNull()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        Text(
            status.text,
            style = look.type.body,
            color = look.colors.onSurfaceVariant,
            modifier = Modifier.semantics { contentDescription = status.description },
        )
        if (current != null) {
            val action = stringResource(
                if (current) R.string.cabin_kit_trunk_close else R.string.cabin_kit_trunk_open,
                label,
            )
            CabinHoldToConfirmButton(action, { onToggle(!current) }, CabinInteraction.VehicleAdjust)
        }
    }
}

/**
 * Wiper settings only; wiping, indicators, hazards and horn stay on
 * physical controls. Service position is `ParkedOnly`; the rest are
 * `VehicleAdjust`.
 */
@Composable
fun CabinWiperSettings(
    state: CabinWiperSettingsState,
    onAction: (CabinWiperSettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        state.autoWipers?.let {
            CabinSwitchRow(
                stringResource(R.string.cabin_kit_wiper_auto),
                it,
                { on -> onAction(CabinWiperSettingsAction.SetAuto(on)) },
                CabinInteraction.VehicleAdjust,
            )
        }
        state.rearWithReverse?.let {
            CabinSwitchRow(
                stringResource(R.string.cabin_kit_wiper_rear_reverse),
                it,
                { on -> onAction(CabinWiperSettingsAction.SetRearWithReverse(on)) },
                CabinInteraction.VehicleAdjust,
            )
        }
        state.serviceMode?.let {
            CabinSwitchRow(
                stringResource(R.string.cabin_kit_wiper_service),
                it,
                { on -> onAction(CabinWiperSettingsAction.SetServiceMode(on)) },
                CabinInteraction.ParkedOnly,
                supporting = stringResource(R.string.cabin_kit_wiper_service_summary),
            )
        }
    }
}

private const val MirrorTilt = "tilt"
private const val MirrorTurn = "turn"
