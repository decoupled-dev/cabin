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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import kotlin.math.roundToInt

// ---------------------------------------------------------------- chips

/**
 * Selectable chip for filters and quick choices (media sources, charging
 * limits, route options). Drawn in the look's active style when selected,
 * with an optional leading icon. Same touch target and gating as every
 * Cabin control.
 */
@Composable
fun CabinChip(
    label: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val state = stringResource(if (selected) R.string.cabin_kit_selected else R.string.cabin_kit_not_selected)
    CabinToggleButton(
        checked = selected,
        onCheckedChange = onSelectedChange,
        interaction = interaction,
        modifier = modifier,
        stateDescription = state,
        contentPadding = PaddingValues(horizontal = CabinKitMetrics.gapLg),
    ) {
        val shown = icon ?: if (selected) CabinIcons.Check else null
        if (shown != null) {
            Icon(shown, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconSm))
        }
        CabinLabel(label)
    }
}

/**
 * Single-select row of [CabinChip]s. Unlike [CabinSegmentedControl] the
 * chips size to their labels, so it suits short, uneven option lists.
 */
@Composable
fun <T> CabinChipGroup(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    interaction: CabinInteraction,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    icon: (T) -> ImageVector? = { null },
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        options.forEach { option ->
            CabinChip(
                label = label(option),
                selected = option == selected,
                onSelectedChange = { onSelect(option) },
                interaction = interaction,
                icon = icon(option),
            )
        }
    }
}

// ---------------------------------------------------------------- slider

/**
 * Stepped slider (volume, charge limit, display brightness). Values snap to
 * [steps]; prefer a [CabinStepper] or [CabinSegmentedControl] for anything
 * the driver adjusts at speed. Declare `MediaComplex`, `VehicleAdjust` or
 * `HvacAdjust` so the Restriction Engine can hold it while moving; the
 * current value stays visible either way.
 *
 * Focused, a rotary turn moves the value one step per detent (clockwise
 * up), or 1/20 of the range when [steps] is 0, under the same gate as touch.
 *
 * @param valueText formatted value shown at the end of the track, or null
 * @param contentDescription spoken name ("Volume")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CabinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    interaction: CabinInteraction,
    contentDescription: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    icon: ImageVector? = null,
    valueText: String? = null,
    valueWidth: Dp = CabinKitMetrics.touchMin,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val look = CabinTheme.look
    val c = look.colors
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val contentAlpha = if (enabled) 1f else DisabledAlpha
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CabinKitMetrics.touchMin),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = c.onSurfaceVariant.copy(alpha = contentAlpha),
                modifier = Modifier.size(CabinKitMetrics.iconMd),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier
                .weight(1f)
                .height(CabinKitMetrics.touchMin)
                .cabinFocusIndication(look.shapes.control)
                .cabinRotaryAdjust(enabled) { detents ->
                    val next = cabinSliderStep(value, detents, valueRange, steps)
                    if (next != value) {
                        onValueChange(next)
                        onValueChangeFinished?.invoke()
                    }
                }
                .semantics {
                    this.contentDescription = contentDescription
                    if (valueText != null) stateDescription = valueText
                },
            thumb = {
                Box(
                    Modifier
                        .size(CabinKitMetrics.iconMd)
                        .clip(CircleShape)
                        .background(if (enabled) c.primary else c.onSurfaceMuted),
                )
            },
            track = {
                CabinProgressBar(
                    fraction = fraction,
                    color = if (enabled) c.primary else c.onSurfaceMuted,
                    trackColor = c.surfaceHigh,
                    height = CabinKitMetrics.sliderTrack,
                )
            },
            colors = SliderDefaults.colors(activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent),
        )
        if (valueText != null) {
            Text(
                valueText,
                modifier = Modifier
                    .width(valueWidth)
                    .padding(start = CabinKitMetrics.gapXs),
                style = look.type.numeralSmall,
                color = c.onSurface.copy(alpha = contentAlpha),
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

/** [value] moved by [detents] slider steps, clamped to [valueRange]. */
internal fun cabinSliderStep(
    value: Float,
    detents: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
): Float {
    val span = valueRange.endInclusive - valueRange.start
    if (span <= 0f) return value
    if (steps <= 0) {
        return (value + detents * span * RotaryContinuousFraction).coerceIn(valueRange.start, valueRange.endInclusive)
    }
    // Snap to a tick so repeated turns don't drift between ticks.
    val tick = span / (steps + 1)
    val index = (((value - valueRange.start) / tick).roundToInt() + detents).coerceIn(0, steps + 1)
    return (valueRange.start + index * tick).coerceIn(valueRange.start, valueRange.endInclusive)
}

/** Share of a continuous slider's range one rotary detent moves. */
private const val RotaryContinuousFraction: Float = 0.05f
