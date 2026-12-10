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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientLightAction
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientLightState
import dev.decoupled.cabin.foundation.vehicle.CabinHotspot
import dev.decoupled.cabin.foundation.vehicle.CabinOpening
import dev.decoupled.cabin.foundation.vehicle.CabinPressureUnit
import dev.decoupled.cabin.foundation.vehicle.CabinTire
import dev.decoupled.cabin.foundation.vehicle.CabinTirePosition
import dev.decoupled.cabin.foundation.vehicle.CabinTripStat
import dev.decoupled.cabin.foundation.vehicle.CabinVehicleWarning
import dev.decoupled.cabin.foundation.vehicle.cabinFormatPressure

/**
 * Tire pressures as a 2 × 2 grid in the display unit. A tire the vehicle
 * flags as low shows in the locked warning color and says "Low"; the kit
 * never decides what is low. Read-only (`Glance`).
 */
@Composable
fun CabinTirePressureCard(
    tires: List<CabinTire>,
    unit: CabinPressureUnit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val unitLabel = stringResource(unit.labelRes())
    CabinCard(modifier) {
        CardTitle(stringResource(R.string.cabin_kit_tire_title))
        CabinTirePosition.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg)) {
                pair.forEach { position ->
                    val tire = tires.firstOrNull { it.position == position }
                    Box(Modifier.weight(1f)) { tire?.let { TireCell(it, unit, unitLabel) } }
                }
            }
        }
    }
}

@Composable
private fun TireCell(tire: CabinTire, unit: CabinPressureUnit, unitLabel: String) {
    val look = CabinTheme.look
    val name = stringResource(tire.position.labelRes())
    val value = cabinSignalText(tire.pressureKpa) { cabinFormatPressure(it, unit) }
    val low = stringResource(R.string.cabin_kit_tire_low)
    val spoken = stringResource(R.string.cabin_kit_tire_value, name, value.description, unitLabel) +
        if (tire.low) ", $low" else ""
    val color = if (tire.low) look.colors.warning else look.colors.onSurface
    Column(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        Text(name, style = look.type.label, color = look.colors.onSurfaceVariant, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs), verticalAlignment = Alignment.Bottom) {
            Text(value.text, style = look.type.numeralSmall, color = color, maxLines = 1)
            Text(unitLabel, style = look.type.body, color = look.colors.onSurfaceVariant, maxLines = 1)
        }
        if (tire.low) Text(low, style = look.type.label, color = look.colors.warning)
    }
}

/**
 * What is open: doors, windows, trunk, hood, charge port. Lists only the
 * open ones, or "All closed". Unknown states are listed with a dash rather
 * than counted as closed. Read-only (`Glance`).
 */
@Composable
fun CabinVehicleStatusCard(
    openings: List<CabinOpening>,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val open = openings.filter { it.open.valueOrNull() != false }
    CabinCard(modifier) {
        CardTitle(stringResource(R.string.cabin_kit_openings_title))
        if (open.isEmpty()) {
            val allClosed = stringResource(R.string.cabin_kit_openings_all_closed)
            Text(allClosed, style = look.type.body, color = look.colors.charging)
        }
        open.forEach { opening ->
            val openText = stringResource(R.string.cabin_kit_opening_open, opening.label)
            val text = cabinSignalText(opening.open) { openText }
            val shown = if (opening.open.valueOrNull() == null) "${opening.label}: ${text.text}" else text.text
            Text(
                shown,
                style = look.type.body,
                color = if (opening.open.valueOrNull() == true) look.colors.warning else look.colors.onSurfaceVariant,
            )
        }
    }
}

/**
 * Vehicle warnings and service reminders, most severe first, each in its
 * severity's locked color. Rows open details when [onOpen] is given
 * (`NavigateSimple`). Capped by the engine's content limit.
 */
@Composable
fun CabinWarningList(
    warnings: List<CabinVehicleWarning>,
    modifier: Modifier = Modifier,
    onOpen: ((String) -> Unit)? = null,
) {
    val look = CabinTheme.look
    val limit = CabinTheme.compliance.maxContentItems()
    val sorted = warnings.sortedByDescending { it.severity.rank() }
    val service = stringResource(R.string.cabin_kit_warning_service)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        CardTitle(stringResource(R.string.cabin_kit_warnings_title))
        if (sorted.isEmpty()) {
            val none = stringResource(R.string.cabin_kit_warnings_none)
            Text(none, style = look.type.body, color = look.colors.onSurfaceVariant)
        }
        sorted.take(limit ?: sorted.size).forEach { warning ->
            val colors = look.severityColors(warning.severity)
            val supporting = listOfNotNull(service.takeIf { warning.service }, warning.detail).joinToString(" · ")
            val trailing: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                val iconSize = Modifier.size(CabinKitMetrics.iconMd)
                Icon(colors.icon, contentDescription = null, tint = colors.accent, modifier = iconSize)
            }
            if (onOpen != null) {
                CabinListItem(
                    warning.title,
                    onClick = { onOpen(warning.id) },
                    interaction = CabinInteraction.NavigateSimple,
                    supporting = supporting.ifEmpty { null },
                    showChevron = false,
                    trailing = trailing,
                )
            } else {
                CabinListItem(warning.title, supporting = supporting.ifEmpty { null }, trailing = trailing)
            }
        }
    }
}

/**
 * Trip computer figures in two columns, formatted by the host in display
 * units. Resetting the trip is hold-to-confirm and `ParkedOnly`.
 */
@Composable
fun CabinTripComputerCard(
    title: String,
    stats: List<CabinTripStat>,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
) {
    val look = CabinTheme.look
    CabinCard(modifier) {
        CardTitle(title)
        stats.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg)) {
                pair.forEach { stat ->
                    val value = cabinSignalText(stat.value) { it }
                    Column(
                        Modifier
                            .weight(1f)
                            .clearAndSetSemantics { contentDescription = "${stat.label}: ${value.description}" },
                    ) {
                        Text(stat.label, style = look.type.label, color = look.colors.onSurfaceVariant, maxLines = 1)
                        Text(value.text, style = look.type.numeralSmall, maxLines = 1)
                    }
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
        onReset?.let {
            CabinHoldToConfirmButton(stringResource(R.string.cabin_kit_trip_reset), it, CabinInteraction.ParkedOnly)
        }
    }
}

/**
 * Slot for the OEM's 2D or 3D vehicle view. Cabin ships no 3D engine and
 * no real car model: without [model] it draws a neutral outline. Put
 * [CabinVehicleHotspots] in [overlay] to make parts tappable.
 */
@Composable
fun CabinVehicleModelSlot(
    modifier: Modifier = Modifier,
    model: (@Composable BoxScope.() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val outline = CabinTheme.look.colors.outline
    val description = stringResource(R.string.cabin_kit_vehicle_view)
    Box(
        modifier
            .aspectRatio(VehicleAspect)
            .semantics { contentDescription = description },
    ) {
        if (model != null) {
            model()
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = CabinKitMetrics.outlineStroke.toPx()
                val inset = size.minDimension * OutlineInset
                drawRoundRect(
                    outline,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - 2 * inset, size.height - 2 * inset),
                    cornerRadius = CornerRadius(size.height / 2f),
                    style = Stroke(stroke),
                )
            }
        }
        overlay()
    }
}

/**
 * Tap points over a vehicle view, placed by fraction of its size. Each is
 * gated by its own interaction; a blocked one shows dimmed and does
 * nothing. Active hotspots (an open door) use the active fill.
 */
@Composable
fun CabinVehicleHotspots(
    hotspots: List<CabinHotspot>,
    onTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    BoxWithConstraints(modifier.fillMaxSize()) {
        val half = CabinKitMetrics.touchMin / 2
        hotspots.forEach { spot ->
            val enabled = cabinGate(spot.interaction) == GateDisposition.Allow
            val colors = cabinActiveColors(spot.active, look.colors.surfaceHigh, look.colors.onSurface)
            Surface(
                onClick = { onTap(spot.id) },
                enabled = enabled,
                modifier = Modifier
                    .offset(x = maxWidth * spot.x - half, y = maxHeight * spot.y - half)
                    .size(CabinKitMetrics.touchMin)
                    .semantics { contentDescription = spot.label },
                shape = CircleShape,
                color = colors.container.copy(alpha = if (enabled) 1f else DisabledAlpha),
                contentColor = colors.content,
                border = look.edgeBorder(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(CabinIcons.Plus, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconSm))
                }
            }
        }
    }
}

/**
 * Ambient lighting: on and off, color presets from the vehicle,
 * brightness, and following the display theme when the vehicle can.
 * `VehicleAdjust`.
 */
@Composable
fun CabinAmbientLightCard(
    state: CabinAmbientLightState,
    onAction: (CabinAmbientLightAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(CabinInteraction.VehicleAdjust) == GateDisposition.Allow
    CabinCard(modifier) {
        CabinSwitchRow(
            stringResource(R.string.cabin_kit_ambient_title),
            state.on,
            { onAction(CabinAmbientLightAction.SetOn(it)) },
            CabinInteraction.VehicleAdjust,
        )
        if (!state.on) return@CabinCard
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            state.colors.forEach { color ->
                val selected = color.id == state.selectedId
                val name = stringResource(R.string.cabin_kit_ambient_color, color.label)
                val ring = if (selected) look.colors.primary else look.colors.outline
                val ringWidth = if (selected) CabinKitMetrics.activeIndicator else CabinKitMetrics.outlineStroke
                Surface(
                    selected = selected,
                    onClick = { onAction(CabinAmbientLightAction.Select(color.id)) },
                    enabled = enabled,
                    modifier = Modifier
                        .size(CabinKitMetrics.touchMin)
                        .semantics {
                            contentDescription = name
                            role = Role.RadioButton
                        },
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(ringWidth, ring),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(CabinKitMetrics.iconLg)) { drawCircle(Color(color.argb)) }
                    }
                }
            }
        }
        CabinSlider(
            value = state.brightnessPercent / PercentMax,
            onValueChange = { onAction(CabinAmbientLightAction.SetBrightness((it * PercentMax).toInt())) },
            interaction = CabinInteraction.VehicleAdjust,
            contentDescription = stringResource(R.string.cabin_kit_ambient_brightness),
            modifier = Modifier.fillMaxWidth(),
        )
        state.followLook?.let {
            CabinSwitchRow(
                stringResource(R.string.cabin_kit_ambient_follow_look),
                it,
                { on -> onAction(CabinAmbientLightAction.SetFollowLook(on)) },
                CabinInteraction.VehicleAdjust,
            )
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    val look = CabinTheme.look
    Text(
        text,
        style = look.type.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() },
    )
}

// Most severe first: Error, Warning, Info, Success.
private fun CabinSeverity.rank(): Int = when (this) {
    CabinSeverity.Error -> SeverityRanks.lastIndex
    CabinSeverity.Warning -> SeverityRanks.lastIndex - 1
    CabinSeverity.Info -> 1
    CabinSeverity.Success -> 0
}

private val SeverityRanks = CabinSeverity.entries

private fun CabinPressureUnit.labelRes(): Int = when (this) {
    CabinPressureUnit.Kpa -> R.string.cabin_kit_unit_kpa
    CabinPressureUnit.Psi -> R.string.cabin_kit_unit_psi
    CabinPressureUnit.Bar -> R.string.cabin_kit_unit_bar
}

private fun CabinTirePosition.labelRes(): Int = when (this) {
    CabinTirePosition.FrontLeft -> R.string.cabin_kit_tire_fl
    CabinTirePosition.FrontRight -> R.string.cabin_kit_tire_fr
    CabinTirePosition.RearLeft -> R.string.cabin_kit_tire_rl
    CabinTirePosition.RearRight -> R.string.cabin_kit_tire_rr
}

private const val VehicleAspect = 2f
private const val OutlineInset = 0.08f
private const val PercentMax = 100f
