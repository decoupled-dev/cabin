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
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.cabinLimitText

/**
 * Dimensions for the selection and entry kits, built on [CabinKitMetrics].
 */
internal object CabinInputMetrics {
    /** Checkbox box and radio circle. */
    val checkBox: Dp = 40.dp

    /** Largest checkbox corner, so a pill look never turns the box into a radio. */
    val checkBoxCornerMax: Dp = checkBox / 4

    /** Outline of an unchecked box or unselected radio. */
    val checkBoxBorder: Dp = 2.dp

    /** Inner dot of a selected radio. */
    val radioDot: Dp = 16.dp

    /** Track of a multi-position selector: a full touch target plus the inset. */
    val selectorTrack: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.trackInset * 2

    /** Square action slot tile (96 dp). */
    val actionSlot: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.gapMd + CabinKitMetrics.gapXs

    /** Edit badge on an action slot and its icon. */
    val editBadge: Dp = 28.dp
    val editBadgeIcon: Dp = 16.dp

    /** Dashed outline of an empty action slot. */
    val dashStroke: Dp = 2.dp
    val dashLength: Dp = 6.dp

    /** Narrowest menu. */
    val menuMinWidth: Dp = 280.dp

    /** Most rows a menu shows; longer lists belong on a parked-only page. */
    const val MenuMaxItems: Int = 5

    /** Default press time for a hold-to-confirm button. */
    const val HoldToConfirmMillis: Int = 1200

    /** Strength of the hold-to-confirm fill over the button surface. */
    const val HoldFillAlpha: Float = 0.35f

    /** PIN cell and its dot. */
    val pinCellWidth: Dp = 56.dp
    val pinCellHeight: Dp = 64.dp
    val pinDot: Dp = 16.dp

    /** Keypad and dial pad key. */
    val keyWidth: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.gapXl
    val keyHeight: Dp = CabinKitMetrics.control

    /** Column width of a picker. */
    val pickerWidth: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.gapLg * 2
}

// ---------------------------------------------------------------- checkbox, radio

/**
 * Checkbox with an optional [label]. The whole row is the touch target; the
 * box is drawn in the look's active style when checked.
 *
 * @param interaction what checking this does, for the Restriction Engine
 */
@Composable
fun CabinCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val state = stringResource(if (checked) R.string.cabin_kit_checked else R.string.cabin_kit_not_checked)
    val colors = cabinActiveColors(checked, Color.Transparent, look.colors.onSurfaceVariant)
    Surface(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier
            .cabinFocusIndication(look.shapes.control)
            .sizeIn(minWidth = CabinKitMetrics.touchMin, minHeight = CabinKitMetrics.touchMin)
            .semantics {
                role = Role.Checkbox
                stateDescription = state
            },
        shape = look.shapes.control,
        color = Color.Transparent,
        contentColor = look.colors.onSurface,
    ) {
        SelectionRow(label, enabled) {
            SelectionIndicator(checked, colors, checkboxShape(), Modifier.activeIndicator(colors.indicator)) {
                Icon(
                    CabinIcons.Check,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(CabinKitMetrics.iconSm),
                )
            }
        }
    }
}

/**
 * Radio button with an optional [label]. The whole row is the touch target.
 * Use [CabinRadioGroup] for a list of options.
 *
 * @param interaction what selecting this does, for the Restriction Engine
 */
@Composable
fun CabinRadio(
    selected: Boolean,
    onClick: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val state = stringResource(if (selected) R.string.cabin_kit_selected else R.string.cabin_kit_not_selected)
    val colors = cabinActiveColors(selected, Color.Transparent, look.colors.onSurfaceVariant)
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .cabinFocusIndication(look.shapes.control)
            .sizeIn(minWidth = CabinKitMetrics.touchMin, minHeight = CabinKitMetrics.touchMin)
            .semantics {
                role = Role.RadioButton
                stateDescription = state
            },
        shape = look.shapes.control,
        color = Color.Transparent,
        contentColor = look.colors.onSurface,
    ) {
        SelectionRow(label, enabled) {
            SelectionIndicator(selected, colors, CircleShape) {
                // The Underline look has no room for a bar in a circle; the dot takes the accent.
                val dot = if (colors.indicator.isSpecified) colors.indicator else colors.content
                Box(
                    Modifier
                        .size(CabinInputMetrics.radioDot)
                        .background(dot, CircleShape),
                )
            }
        }
    }
}

/**
 * Vertical list of [CabinRadio] rows; one option is selected at a time.
 */
@Composable
fun <T> CabinRadioGroup(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    interaction: CabinInteraction,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    Column(modifier.selectableGroup()) {
        options.forEach { option ->
            CabinRadio(
                selected = option == selected,
                onClick = { onSelect(option) },
                interaction = interaction,
                modifier = Modifier.fillMaxWidth(),
                label = label(option),
            )
        }
    }
}

@Composable
private fun SelectionRow(
    label: String?,
    enabled: Boolean,
    indicator: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .alpha(if (enabled) 1f else DisabledAlpha)
            .padding(horizontal = if (label == null) 0.dp else CabinKitMetrics.gapSm),
        horizontalArrangement = Arrangement.spacedBy(
            CabinKitMetrics.gapMd,
            if (label == null) Alignment.CenterHorizontally else Alignment.Start,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        indicator()
        if (label != null) {
            Text(label, style = CabinTheme.look.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The 40 dp box or circle: outlined at rest, filled with the active container when on. */
@Composable
private fun SelectionIndicator(
    active: Boolean,
    colors: CabinActiveColors,
    shape: Shape,
    modifier: Modifier = Modifier,
    mark: @Composable () -> Unit,
) {
    // Tonal, Solid and Invert fills carry the state alone; rest and Underline keep the outline.
    val outlined = !active || colors.indicator.isSpecified
    Box(
        modifier = Modifier
            .size(CabinInputMetrics.checkBox)
            .clip(shape)
            .background(colors.container)
            .then(modifier)
            .then(
                if (outlined) {
                    Modifier.border(CabinInputMetrics.checkBoxBorder, CabinTheme.look.colors.onSurfaceVariant, shape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (active) mark()
    }
}

/** The look's control corner scaled down to the box, capped so pill looks stay square. */
@Composable
private fun checkboxShape(): Shape {
    val control = CabinTheme.look.shapes.control
    val scale = CabinInputMetrics.checkBox / CabinKitMetrics.control
    return with(LocalDensity.current) {
        val side = CabinKitMetrics.control.toPx()
        val corner = (control.topStart.toPx(Size(side, side), this) * scale).toDp()
        RoundedCornerShape(minOf(corner, CabinInputMetrics.checkBoxCornerMax))
    }
}

// ---------------------------------------------------------------- multi-position

/**
 * Level selector on a recessed track (seat heat, wiper speed, regeneration).
 * Positions run from 0 to [max]; 0 is off. Each position is a full touch
 * target, so prefer it over a slider for anything adjusted while driving.
 *
 * Focused, a rotary turn moves one position per detent (clockwise up),
 * under the same gate as touch.
 *
 * @param levelLabel text for a position, e.g. "Off", "1", "2", "3"
 */
@Composable
fun CabinMultiPositionSelector(
    level: Int,
    max: Int,
    onLevelChange: (Int) -> Unit,
    interaction: CabinInteraction,
    levelLabel: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    Surface(
        modifier = modifier
            .height(CabinInputMetrics.selectorTrack)
            .cabinRotaryAdjust(enabled) { detents ->
                val target = (level + detents).coerceIn(0, max)
                if (target != level) onLevelChange(target)
            },
        shape = look.shapes.control,
        color = look.colors.surfaceHigh,
        border = look.edgeBorder(),
    ) {
        Row(
            modifier = Modifier
                .selectableGroup()
                .padding(horizontal = CabinKitMetrics.trackInset),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (position in 0..max) {
                val isSelected = position == level
                val colors = cabinActiveColors(isSelected, Color.Transparent, look.colors.onSurfaceVariant)
                Surface(
                    selected = isSelected,
                    onClick = { onLevelChange(position) },
                    enabled = enabled,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = CabinKitMetrics.touchMin)
                        .height(CabinKitMetrics.touchMin)
                        .cabinFocusIndication(look.shapes.control)
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                        },
                    shape = look.shapes.control,
                    color = colors.container,
                    contentColor = if (enabled) colors.content else colors.content.copy(alpha = DisabledAlpha),
                ) {
                    Box(Modifier.activeIndicator(colors.indicator), contentAlignment = Alignment.Center) {
                        CabinLabel(levelLabel(position))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- hold to confirm

/**
 * Button for actions that must not fire on a stray touch (unlock, reset,
 * end trip). Pressing and holding fills it from start to end; [onConfirm]
 * fires once when the fill completes, and releasing early resets it.
 * Accessibility services can confirm with a single activation.
 *
 * @param interaction what confirming does, for the Restriction Engine
 * @param holdMillis how long the press must last
 */
@Composable
fun CabinHoldToConfirmButton(
    label: String,
    onConfirm: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    holdMillis: Int = CabinInputMetrics.HoldToConfirmMillis,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val hint = stringResource(R.string.cabin_kit_hold_to_confirm)
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(pressed, enabled, holdMillis) {
        if (pressed && enabled) {
            // Timed on frame times, not with an animation: animations are scaled by the
            // system animator setting, and at "Remove animations" one would end at once
            // and confirm on touch.
            val start = withFrameMillis { it }
            var elapsed = 0L
            while (elapsed < holdMillis) {
                elapsed = withFrameMillis { it } - start
                progress = (elapsed.toFloat() / holdMillis).coerceAtMost(1f)
            }
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnConfirm()
            pressed = false
        } else {
            progress = 0f
        }
    }
    val fill = look.colors.primary.copy(alpha = CabinInputMetrics.HoldFillAlpha)
    Surface(
        modifier = modifier
            .sizeIn(minWidth = CabinKitMetrics.touchMin, minHeight = CabinKitMetrics.touchMin)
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
                stateDescription = hint
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                if (enabled) {
                    onClick {
                        currentOnConfirm()
                        true
                    }
                } else {
                    disabled()
                }
            },
        shape = look.shapes.control,
        color = look.colors.surfaceHigh,
        contentColor = if (enabled) look.colors.onSurface else look.colors.onSurface.copy(alpha = DisabledAlpha),
        border = look.edgeBorder(),
    ) {
        Box(
            modifier = Modifier
                .drawBehind {
                    val width = size.width * progress
                    val start = if (layoutDirection == LayoutDirection.Rtl) size.width - width else 0f
                    drawRect(fill, topLeft = Offset(start, 0f), size = Size(width, size.height))
                }
                .padding(horizontal = CabinKitMetrics.gapXl),
            contentAlignment = Alignment.Center,
        ) {
            CabinLabel(label)
        }
    }
}

// ---------------------------------------------------------------- action slot

/** A shortcut a driver assigned to a [CabinActionSlot]. */
@Immutable
data class CabinSlotAction(val icon: ImageVector, val label: String)

/**
 * Square tile for a driver-assigned shortcut. Filled, it shows the action's
 * icon over its label and runs [onClick]. Empty ([action] is null), it shows
 * a dashed outline with a plus. While [editing], it shows an edit badge and a
 * tap calls [onEdit]; rearranging shortcuts is gated as `ParkedOnly`.
 *
 * @param interaction what the assigned action does, for the Restriction Engine
 */
@Composable
fun CabinActionSlot(
    action: CabinSlotAction?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    editing: Boolean = false,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(if (editing) CabinInteraction.ParkedOnly else interaction) == GateDisposition.Allow
    val description = when {
        action == null -> stringResource(R.string.cabin_kit_slot_add_shortcut)
        editing -> stringResource(R.string.cabin_kit_slot_edit, action.label)
        else -> action.label
    }
    val shape = look.shapes.medium
    val outline = look.colors.outline
    Surface(
        onClick = if (editing) onEdit else onClick,
        enabled = enabled,
        modifier = modifier
            .size(CabinInputMetrics.actionSlot)
            .cabinFocusIndication(shape)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        shape = shape,
        color = if (action == null) Color.Transparent else look.colors.surfaceHigh,
        contentColor = if (action == null) look.colors.onSurfaceVariant else look.colors.onSurface,
        border = if (action == null) null else look.edgeBorder(),
    ) {
        Box(
            modifier = Modifier
                .alpha(if (enabled) 1f else DisabledAlpha)
                .then(if (action == null) Modifier.dashedOutline(shape, outline) else Modifier),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(CabinKitMetrics.gapSm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs, Alignment.CenterVertically),
            ) {
                Icon(
                    action?.icon ?: CabinIcons.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(CabinKitMetrics.iconMd),
                )
                CabinLabel(action?.label ?: stringResource(R.string.cabin_kit_slot_add))
            }
            if (editing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(CabinKitMetrics.gapXs)
                        .size(CabinInputMetrics.editBadge)
                        .background(look.colors.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        CabinIcons.Edit,
                        contentDescription = null,
                        tint = look.colors.onPrimary,
                        modifier = Modifier.size(CabinInputMetrics.editBadgeIcon),
                    )
                }
            }
        }
    }
}

private fun Modifier.dashedOutline(shape: Shape, color: Color): Modifier = drawBehind {
    val stroke = CabinInputMetrics.dashStroke.toPx()
    val dash = CabinInputMetrics.dashLength.toPx()
    inset(stroke / 2) {
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            color = color,
            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
        )
    }
}

// ---------------------------------------------------------------- menu

/** One row of a [CabinMenu]. */
@Immutable
data class CabinMenuItem(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
)

/**
 * Short menu anchored to the control that opened it; place it in the same
 * `Box` as that control. Shows at most [maxItems] rows, fewer when the
 * Restriction Engine limits content (`LIMIT_CONTENT`), and does not scroll:
 * a longer list is a page, not a menu. The host closes it by setting
 * [expanded] to false, usually from the item's `onClick`.
 *
 * @param interaction what choosing an item does, for the Restriction Engine
 */
@Composable
fun CabinMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<CabinMenuItem>,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    maxItems: Int = CabinInputMetrics.MenuMaxItems,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = CabinInputMetrics.menuMinWidth),
        shape = look.shapes.large,
        containerColor = look.colors.surfaceHigh,
        tonalElevation = 0.dp,
        border = look.edgeBorder(),
    ) {
        val compliance = CabinTheme.compliance
        val shown = listOfNotNull(maxItems, compliance.maxContentItems()).min()
        val textLimit = compliance.maxStringLength()
        items.take(shown).forEach { item ->
            Surface(
                onClick = item.onClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CabinKitMetrics.touchMin)
                    .cabinFocusIndication(look.shapes.medium),
                shape = look.shapes.medium,
                color = Color.Transparent,
                contentColor = look.colors.onSurface,
            ) {
                Row(
                    modifier = Modifier
                        .alpha(if (enabled) 1f else DisabledAlpha)
                        .padding(horizontal = CabinKitMetrics.gapLg),
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.icon != null) {
                        Icon(item.icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                    }
                    Text(
                        cabinLimitText(item.label, textLimit).toString(),
                        style = look.type.body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
