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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinChargeLimitState
import dev.decoupled.cabin.foundation.ev.CabinChargePortAction
import dev.decoupled.cabin.foundation.ev.CabinChargePortState
import dev.decoupled.cabin.foundation.ev.CabinChargeSessionState
import dev.decoupled.cabin.foundation.ev.CabinConsumptionPoint
import dev.decoupled.cabin.foundation.ev.CabinEnergyFlow
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.ev.CabinFuelState

/**
 * Range in one line: battery percent and distance together ("82% · 340 km"),
 * both from Signals, never one without the other. Read-only (`Glance`).
 */
@Composable
fun CabinRangeDisplay(state: CabinEnergyState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val percent = cabinSignalText(state.batteryPercent) { "$it%" }
    val range = cabinSignalText(state.rangeText) { it }
    val low = state.batteryPercent.valueOrNull()?.let { it <= state.lowThresholdPercent } == true
    val spoken = stringResource(R.string.cabin_kit_range_a11y, percent.description, range.description)
    Text(
        stringResource(R.string.cabin_kit_range_value, percent.text, range.text),
        style = look.type.titleSmall,
        color = if (low) look.colors.warning else look.colors.onSurface,
        maxLines = 1,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

/**
 * Fuel level: percent bar, range, and for hybrids the electric part of the
 * range. At or below the low threshold the bar and label use the locked
 * warning color. Read-only (`Glance`).
 */
@Composable
fun CabinFuelLevel(state: CabinFuelState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val percent = state.percent.valueOrNull()
    val percentText = cabinSignalText(state.percent) { "$it%" }
    val range = cabinSignalText(state.rangeText) { it }
    val low = percent != null && percent <= state.lowThresholdPercent
    val electric = state.electricRangeText?.let { signal ->
        cabinSignalText(signal) { it }.let { text -> stringResource(R.string.cabin_kit_fuel_electric, text.text) }
    }
    val title = stringResource(if (low) R.string.cabin_kit_fuel_low else R.string.cabin_kit_fuel_title)
    val spoken = stringResource(R.string.cabin_kit_fuel_a11y, percentText.description, range.description) +
        (electric?.let { ", $it" } ?: "")
    Column(
        modifier.clearAndSetSemantics { contentDescription = "$title, $spoken" },
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            Text(title, style = look.type.label, color = if (low) look.colors.warning else look.colors.onSurfaceVariant)
            Text(percentText.text, style = look.type.numeralSmall)
        }
        CabinProgressBar(
            fraction = (percent ?: 0) / PercentMax,
            color = if (low) look.colors.warning else look.colors.onSurface,
        )
        Text(listOfNotNull(range.text, electric).joinToString(" · "), style = look.type.body, maxLines = 1)
    }
}

/**
 * Charging session: percent toward the limit, rate and time remaining.
 * Read-only (`Glance`).
 */
@Composable
fun CabinChargeSessionCard(state: CabinChargeSessionState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val percent = cabinSignalText(state.percent) { "$it%" }
    val rate = cabinSignalText(state.rateText) { it }
    val time = cabinSignalText(state.timeRemainingText) { it }
    val title = stringResource(
        if (state.charging) R.string.cabin_kit_charge_session_title else R.string.cabin_kit_charge_session_paused,
    )
    val limit = stringResource(R.string.cabin_kit_charge_limit_to, state.limitPercent)
    CabinCard(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        ) {
            val iconSize = Modifier.size(CabinKitMetrics.iconMd)
            Icon(CabinIcons.Bolt, contentDescription = null, tint = look.colors.charging, modifier = iconSize)
            Text(title, style = look.type.titleSmall, modifier = Modifier.weight(1f))
            Text(limit, style = look.type.label, color = look.colors.onSurfaceVariant)
        }
        Text(
            percent.text,
            style = look.type.numeralMedium,
            modifier = Modifier.semantics { contentDescription = percent.description },
        )
        CabinProgressBar(
            fraction = (state.percent.valueOrNull() ?: 0) / PercentMax,
            color = look.colors.charging,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg)) {
            Figure(stringResource(R.string.cabin_kit_charge_rate), rate.text, rate.description, Modifier.weight(1f))
            val timeLeft = stringResource(R.string.cabin_kit_charge_time_left)
            Figure(timeLeft, time.text, time.description, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Figure(label: String, value: String, spoken: String, modifier: Modifier) {
    val look = CabinTheme.look
    Column(modifier.clearAndSetSemantics { contentDescription = "$label: $spoken" }) {
        Text(label, style = look.type.label, color = look.colors.onSurfaceVariant, maxLines = 1)
        Text(value, style = look.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Charge limit from fixed steps, one tap each (`VehicleAdjust`). */
@Composable
fun CabinChargeLimitControl(
    state: CabinChargeLimitState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        SectionLabel(stringResource(R.string.cabin_kit_charge_limit_title))
        CabinSegmentedControl(
            options = state.steps,
            selected = state.limitPercent.takeIf { it in state.steps },
            onSelect = onSelect,
            interaction = CabinInteraction.VehicleAdjust,
            label = { "$it%" },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Charge port: door state, open or close, and releasing the cable when the
 * vehicle allows it. `VehicleAdjust`. Does nothing while the door state is
 * unknown.
 */
@Composable
fun CabinChargePortControl(
    state: CabinChargePortState,
    onAction: (CabinChargePortAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val openText = stringResource(R.string.cabin_kit_charge_port_is_open)
    val closedText = stringResource(R.string.cabin_kit_charge_port_is_closed)
    val status = cabinSignalText(state.open) { if (it) openText else closedText }
    val open = state.open.valueOrNull()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        SectionLabel(stringResource(R.string.cabin_kit_charge_port_title))
        Text(
            listOfNotNull(
                status.text,
                stringResource(R.string.cabin_kit_charge_port_connected).takeIf { state.cableConnected },
            ).joinToString(" · "),
            style = look.type.body,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            if (open != null) {
                CabinButton({ onAction(CabinChargePortAction.SetOpen(!open)) }, CabinInteraction.VehicleAdjust) {
                    val label = if (open) R.string.cabin_kit_charge_port_close else R.string.cabin_kit_charge_port_open
                    CabinLabel(stringResource(label))
                }
            }
            if (state.cableConnected && state.cableLocked?.valueOrNull() == true) {
                CabinButton({ onAction(CabinChargePortAction.ReleaseCable) }, CabinInteraction.VehicleAdjust) {
                    CabinLabel(stringResource(R.string.cabin_kit_charge_port_release))
                }
            }
        }
    }
}

/**
 * Token-only trend line for cards (energy, range, trip). Scales to its
 * own minimum and maximum; draws nothing for fewer than two values.
 *
 * @param description what the trend shows, for speech ("Range, last 7 days, rising")
 */
@Composable
fun CabinSparkline(
    values: List<Float>,
    description: String,
    modifier: Modifier = Modifier,
    color: Color = CabinTheme.look.colors.primary,
) {
    Canvas(
        modifier
            .fillMaxWidth()
            .height(CabinKitMetrics.control)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val span = (values.max() - min).takeIf { it > 0f } ?: 1f
        val stroke = CabinKitMetrics.outlineStroke.toPx()
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - stroke - (value - min) / span * (size.height - 2 * stroke)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

/**
 * Consumption as bars with their labels below, and the average when
 * given. Read-only (`Glance`).
 *
 * @param description summary for speech; the bars themselves are not read
 */
@Composable
fun CabinConsumptionChart(
    points: List<CabinConsumptionPoint>,
    description: String,
    modifier: Modifier = Modifier,
    averageText: String? = null,
) {
    val look = CabinTheme.look
    val bar = look.colors.primary
    val track = look.colors.surfaceHigh
    Column(
        modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        averageText?.let {
            SectionLabel(stringResource(R.string.cabin_kit_consumption_average, it))
        }
        val max = points.maxOfOrNull { it.value }?.takeIf { it > 0f } ?: 1f
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(CabinKitMetrics.control * 2),
        ) {
            if (points.isEmpty()) return@Canvas
            val slot = size.width / points.size
            val width = slot * BarFill
            points.forEachIndexed { index, point ->
                val x = index * slot + (slot - width) / 2
                drawRect(track, topLeft = Offset(x, 0f), size = Size(width, size.height))
                val h = size.height * (point.value / max).coerceIn(0f, 1f)
                drawRect(bar, topLeft = Offset(x, size.height - h), size = Size(width, h))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            points.forEach {
                Text(
                    it.label,
                    style = look.type.label,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Where energy flows now: charger, battery and wheels with arrows for the
 * active flow. Says the flow in words for speech. Read-only (`Glance`).
 */
@Composable
fun CabinEnergyFlowDiagram(flow: CabinEnergyFlow, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val spoken = stringResource(
        when (flow) {
            CabinEnergyFlow.Idle -> R.string.cabin_kit_energy_flow_idle
            CabinEnergyFlow.Driving -> R.string.cabin_kit_energy_flow_driving
            CabinEnergyFlow.Regenerating -> R.string.cabin_kit_energy_flow_regen
            CabinEnergyFlow.Charging -> R.string.cabin_kit_energy_flow_charging
        },
    )
    // Physical order charger, battery, wheels; arrows point the way energy moves.
    val chargerToBattery = flow == CabinEnergyFlow.Charging
    val batteryToWheels = when (flow) {
        CabinEnergyFlow.Driving -> true
        CabinEnergyFlow.Regenerating -> false
        else -> null
    }
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowNode(CabinIcons.Bolt, stringResource(R.string.cabin_kit_energy_flow_charger), chargerToBattery)
        FlowArrow(if (chargerToBattery) true else null)
        FlowNode(CabinIcons.Info, stringResource(R.string.cabin_kit_energy_flow_battery), flow != CabinEnergyFlow.Idle)
        FlowArrow(batteryToWheels)
        FlowNode(CabinIcons.Car, stringResource(R.string.cabin_kit_energy_flow_wheels), batteryToWheels != null)
    }
}

@Composable
private fun FlowNode(icon: ImageVector, label: String, active: Boolean) {
    val look = CabinTheme.look
    val color = if (active) look.colors.charging else look.colors.onSurfaceMuted
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(CabinKitMetrics.iconLg))
        Text(label, style = look.type.label, color = color, maxLines = 1)
    }
}

/** Arrow toward the end (true), toward the start (false) or none (null). */
@Composable
private fun FlowArrow(forward: Boolean?) {
    val look = CabinTheme.look
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(Modifier.size(CabinKitMetrics.iconLg), contentAlignment = Alignment.Center) {
        if (forward == null) return@Box
        // The chevron always points right; the row runs right to left in RTL, so flip it there.
        val flip = if (forward != rtl) 1f else -1f
        Icon(
            CabinIcons.ChevronRight,
            contentDescription = null,
            tint = look.colors.charging,
            modifier = Modifier.scale(scaleX = flip, scaleY = 1f),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val look = CabinTheme.look
    Text(text, style = look.type.label, color = look.colors.onSurfaceVariant, maxLines = 1)
}

private const val PercentMax = 100f
private const val BarFill = 0.6f
