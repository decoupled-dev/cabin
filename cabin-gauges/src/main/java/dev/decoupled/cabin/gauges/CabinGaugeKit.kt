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

package dev.decoupled.cabin.gauges

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinKitMetrics
import dev.decoupled.cabin.compose.kit.CabinSpeedLimitBadge
import dev.decoupled.cabin.compose.kit.cabinSignalText
import dev.decoupled.cabin.compose.kit.valueOrNull
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.cluster.CabinGaugeScale
import dev.decoupled.cabin.foundation.cluster.CabinGear
import dev.decoupled.cabin.foundation.cluster.CabinGearState
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Colors a gauge draws with, from the look. Warning and error are the locked semantic colors. */
private class GaugeColors(val track: Color, val value: Color, val warning: Color, val critical: Color, val tick: Color)

@Composable
private fun gaugeColors(value: Color): GaugeColors {
    val c = CabinTheme.look.colors
    return GaugeColors(c.surfaceHigh, value, c.warning, c.error, c.onSurfaceVariant)
}

/** The value's color: critical, warning or [GaugeColors.value]. */
private fun GaugeColors.forValue(scale: CabinGaugeScale, v: Float): Color = when {
    scale.criticalFrom?.let { v >= it } == true -> critical
    scale.warningFrom?.let { v >= it } == true -> warning
    else -> value
}

/**
 * Arc gauge: a track, the warning and critical bands, and the value as a
 * filled arc, with the value in the middle. Shows no fill while the
 * Signal is unavailable. Read-only (`Glance`).
 *
 * @param label what the gauge measures, spoken before the value
 * @param format the value as shown and spoken ("82 km/h")
 */
@Composable
fun CabinArcGauge(
    value: Signal<Float>,
    scale: CabinGaugeScale,
    label: String,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
    color: Color = CabinTheme.look.colors.primary,
) {
    val text = cabinSignalText(value, format)
    val colors = gaugeColors(color)
    val v = value.valueOrNull()
    GaugeFrame(text.text, stringResource(R.string.cabin_gauges_value_a11y, label, text.description), modifier) {
        val stroke = CabinKitMetrics.gapSm.toPx()
        drawBands(scale, stroke, colors)
        if (v != null) {
            drawArc(
                colors.forValue(scale, v),
                StartAngle,
                SweepAngle * scale.fraction(v),
                useCenter = false,
                topLeft = inset(stroke),
                size = arcSize(stroke),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Radial gauge: a tick scale with a needle, the warning and critical
 * bands on the track, and the value in the middle. No needle while the
 * Signal is unavailable. Read-only (`Glance`).
 */
@Composable
fun CabinRadialGauge(
    value: Signal<Float>,
    scale: CabinGaugeScale,
    label: String,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
    color: Color = CabinTheme.look.colors.primary,
) {
    val text = cabinSignalText(value, format)
    val colors = gaugeColors(color)
    val v = value.valueOrNull()
    GaugeFrame(text.text, stringResource(R.string.cabin_gauges_value_a11y, label, text.description), modifier) {
        val stroke = CabinKitMetrics.outlineStroke.toPx() * 2
        drawBands(scale, stroke, colors)
        drawTicks(scale, CabinKitMetrics.gapMd.toPx(), stroke, colors.tick)
        if (v != null) drawNeedle(scale.fraction(v), stroke * 2, colors.forValue(scale, v))
    }
}

/**
 * Linear gauge: a bar with major ticks below and warning and critical
 * bands on the track. Gauges are physical, so it fills left to right in
 * every layout direction. Read-only (`Glance`).
 */
@Composable
fun CabinLinearGauge(
    value: Signal<Float>,
    scale: CabinGaugeScale,
    label: String,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
    color: Color = CabinTheme.look.colors.primary,
) {
    val look = CabinTheme.look
    val text = cabinSignalText(value, format)
    val colors = gaugeColors(color)
    val v = value.valueOrNull()
    val spoken = stringResource(R.string.cabin_gauges_value_a11y, label, text.description)
    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = look.type.label, color = look.colors.onSurfaceVariant)
            Text(text.text, style = look.type.titleSmall)
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(CabinKitMetrics.gapLg),
        ) {
            val bar = CabinKitMetrics.gapSm.toPx()
            drawRect(colors.track, Offset.Zero, Size(size.width, bar))
            scale.warningFrom?.let { from ->
                val x = size.width * scale.fraction(from)
                drawRect(colors.warning.copy(alpha = BandAlpha), Offset(x, 0f), Size(size.width - x, bar))
            }
            scale.criticalFrom?.let { from ->
                val x = size.width * scale.fraction(from)
                drawRect(colors.critical.copy(alpha = BandAlpha), Offset(x, 0f), Size(size.width - x, bar))
            }
            if (v != null) drawRect(colors.forValue(scale, v), Offset.Zero, Size(size.width * scale.fraction(v), bar))
            scale.majorTicks().forEach { tick ->
                val x = size.width * scale.fraction(tick)
                drawLine(colors.tick, Offset(x, bar), Offset(x, size.height), CabinKitMetrics.outlineStroke.toPx())
            }
        }
    }
}

/**
 * Speed, digital or as a dial. The unit comes from the vehicle's
 * display-units property; pass its label. Read-only (`Glance`).
 *
 * @param dial a scale to show a [CabinRadialGauge]; null for digits only
 */
@Composable
fun CabinSpeedDisplay(
    speed: Signal<Int>,
    unitLabel: String,
    modifier: Modifier = Modifier,
    dial: CabinGaugeScale? = null,
) {
    val label = stringResource(R.string.cabin_gauges_speed)
    if (dial != null) {
        CabinRadialGauge(speed.map { it.toFloat() }, dial, label, { "${it.toInt()} $unitLabel" }, modifier)
        return
    }
    val look = CabinTheme.look
    val text = cabinSignalText(speed) { "$it" }
    val spoken = stringResource(R.string.cabin_gauges_value_a11y, label, "${text.description} $unitLabel")
    Column(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text.text, style = look.type.numeralHero, maxLines = 1)
        Text(unitLabel, style = look.type.label, color = look.colors.onSurfaceVariant)
    }
}

/**
 * Power and regeneration on one arc: zero sits where [scale] crosses 0,
 * power fills toward the maximum and regeneration toward the minimum in
 * the charging color. For a tachometer, pass a scale from 0 with
 * `criticalFrom` at the red line. Read-only (`Glance`).
 */
@Composable
fun CabinPowerMeter(
    power: Signal<Float>,
    scale: CabinGaugeScale,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val text = cabinSignalText(power, format)
    val colors = gaugeColors(look.colors.primary)
    val regen = look.colors.charging
    val v = power.valueOrNull()
    val label = stringResource(if (v != null && v < 0f) R.string.cabin_gauges_regen else R.string.cabin_gauges_power)
    GaugeFrame(text.text, stringResource(R.string.cabin_gauges_value_a11y, label, text.description), modifier) {
        val stroke = CabinKitMetrics.gapSm.toPx()
        drawBands(scale, stroke, colors)
        if (v != null) {
            val zero = scale.fraction(0f)
            val at = scale.fraction(v)
            drawArc(
                if (v < 0f) regen else colors.forValue(scale, v),
                StartAngle + SweepAngle * min(zero, at),
                SweepAngle * abs(at - zero),
                useCenter = false,
                topLeft = inset(stroke),
                size = arcSize(stroke),
                style = Stroke(stroke, cap = StrokeCap.Butt),
            )
        }
    }
}

/**
 * Gear positions in a row with the current one emphasized; a manual gear
 * shows its number. Unknown gear shows no emphasis. Read-only (`Glance`).
 */
@Composable
fun CabinGearIndicator(state: CabinGearState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val current = state.gear.valueOrNull()
    val manual = state.manualGear
    val currentSpoken = current?.let { gearSpoken(it, manual) }
        ?: cabinSignalText(state.gear) { "" }.description
    val gearLabel = stringResource(R.string.cabin_gauges_gear)
    val spoken = stringResource(R.string.cabin_gauges_value_a11y, gearLabel, currentSpoken)
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.gears.forEach { gear ->
            val selected = gear == current
            Text(
                gearLabel(gear, manual.takeIf { selected }),
                style = if (selected) look.type.numeralSmall else look.type.titleSmall,
                color = if (selected) look.colors.onSurface else look.colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun gearLabel(gear: CabinGear, manual: Int?): String = when (gear) {
    CabinGear.Park -> stringResource(R.string.cabin_gauges_gear_park)
    CabinGear.Reverse -> stringResource(R.string.cabin_gauges_gear_reverse)
    CabinGear.Neutral -> stringResource(R.string.cabin_gauges_gear_neutral)
    CabinGear.Drive -> stringResource(R.string.cabin_gauges_gear_drive)
    CabinGear.Low -> stringResource(R.string.cabin_gauges_gear_low)
    CabinGear.Sport -> stringResource(R.string.cabin_gauges_gear_sport)
    CabinGear.Manual -> manual?.let { stringResource(R.string.cabin_gauges_gear_manual, it) }
        ?: stringResource(R.string.cabin_gauges_gear_manual_short)
}

@Composable
private fun gearSpoken(gear: CabinGear, manual: Int?): String = when (gear) {
    CabinGear.Park -> stringResource(R.string.cabin_gauges_gear_park_a11y)
    CabinGear.Reverse -> stringResource(R.string.cabin_gauges_gear_reverse_a11y)
    CabinGear.Neutral -> stringResource(R.string.cabin_gauges_gear_neutral_a11y)
    CabinGear.Drive -> stringResource(R.string.cabin_gauges_gear_drive_a11y)
    CabinGear.Low -> stringResource(R.string.cabin_gauges_gear_low_a11y)
    CabinGear.Sport -> stringResource(R.string.cabin_gauges_gear_sport_a11y)
    CabinGear.Manual -> manual?.let { stringResource(R.string.cabin_gauges_gear_manual_a11y, it) }
        ?: stringResource(R.string.cabin_gauges_gear_manual_short_a11y)
}

/**
 * The posted limit for the cluster: the regional sign while one is known,
 * nothing otherwise (spoken as "No speed limit known"). Read-only (`Glance`).
 */
@Composable
fun CabinSpeedLimitIndicator(limit: Signal<CabinSpeedLimit>, modifier: Modifier = Modifier) {
    val known = limit.valueOrNull()
    if (known != null) {
        CabinSpeedLimitBadge(known, modifier)
    } else {
        val none = stringResource(R.string.cabin_gauges_speed_limit_none)
        Box(modifier.clearAndSetSemantics { contentDescription = none })
    }
}

/** A square gauge face with [center] text over the drawing. */
@Composable
private fun GaugeFrame(center: String, spoken: String, modifier: Modifier, draw: DrawScope.() -> Unit) {
    val look = CabinTheme.look
    Box(
        modifier
            .aspectRatio(1f)
            .clearAndSetSemantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize(), onDraw = draw)
        Text(center, style = look.type.numeralSmall, maxLines = 1)
    }
}

private fun DrawScope.inset(stroke: Float): Offset {
    val side = min(size.width, size.height) - stroke
    return Offset((size.width - side) / 2, (size.height - side) / 2)
}

private fun DrawScope.arcSize(stroke: Float): Size {
    val side = min(size.width, size.height) - stroke
    return Size(side, side)
}

/** The track with its warning and critical bands. */
private fun DrawScope.drawBands(scale: CabinGaugeScale, stroke: Float, colors: GaugeColors) {
    val style = Stroke(stroke, cap = StrokeCap.Butt)
    drawArc(colors.track, StartAngle, SweepAngle, false, inset(stroke), arcSize(stroke), style = style)
    val warnEnd = scale.criticalFrom?.let { scale.fraction(it) } ?: 1f
    val band = { color: Color, from: Float, to: Float ->
        val start = scale.fraction(from)
        val sweep = SweepAngle * (to - start)
        drawArc(
            color.copy(alpha = BandAlpha),
            StartAngle + SweepAngle * start,
            sweep,
            false,
            inset(stroke),
            arcSize(stroke),
            style = style,
        )
    }
    scale.warningFrom?.let { band(colors.warning, it, warnEnd) }
    scale.criticalFrom?.let { band(colors.critical, it, 1f) }
}

private fun DrawScope.drawTicks(scale: CabinGaugeScale, length: Float, stroke: Float, color: Color) {
    val radius = min(size.width, size.height) / 2 - stroke
    val majors = scale.majorTicks()
    val minorStep = scale.majorStep / (scale.minorPerMajor + 1)
    majors.forEachIndexed { index, major ->
        drawTick(scale.fraction(major), radius, length, stroke, color)
        if (index < majors.lastIndex) {
            for (i in 1..scale.minorPerMajor) {
                drawTick(scale.fraction(major + i * minorStep), radius, length / 2, stroke / 2, color)
            }
        }
    }
}

private fun DrawScope.drawTick(fraction: Float, radius: Float, length: Float, stroke: Float, color: Color) {
    val angle = (StartAngle + SweepAngle * fraction) * PI.toFloat() / HalfTurn
    val outer = center + Offset(cos(angle) * radius, sin(angle) * radius)
    val inner = center + Offset(cos(angle) * (radius - length), sin(angle) * (radius - length))
    drawLine(color, inner, outer, stroke)
}

private fun DrawScope.drawNeedle(fraction: Float, stroke: Float, color: Color) {
    val angle = (StartAngle + SweepAngle * fraction) * PI.toFloat() / HalfTurn
    val radius = min(size.width, size.height) / 2 * NeedleReach
    drawLine(color, center, center + Offset(cos(angle) * radius, sin(angle) * radius), stroke, StrokeCap.Round)
}

private fun <T, R> Signal<T>.map(transform: (T) -> R): Signal<R> = when (this) {
    is Signal.Value -> Signal.Value(transform(value), atMillis)
    is Signal.Stale -> Signal.Stale(transform(last), atMillis)
    is Signal.Unavailable -> Signal.Unavailable
    is Signal.Fault -> this
}

/** The dial opens at the bottom: 240° from lower left, clockwise. */
private const val StartAngle = 150f
private const val SweepAngle = 240f
private const val HalfTurn = 180f
private const val BandAlpha = 0.6f
private const val NeedleReach = 0.8f
