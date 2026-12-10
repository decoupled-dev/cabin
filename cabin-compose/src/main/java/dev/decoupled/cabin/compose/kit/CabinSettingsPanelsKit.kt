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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import dev.decoupled.cabin.foundation.kit.CabinUnitSetting
import dev.decoupled.cabin.foundation.maps.CabinWaypoint
import dev.decoupled.cabin.foundation.maps.CabinWaypointAction
import dev.decoupled.cabin.foundation.media.CabinAudioSettingsAction
import dev.decoupled.cabin.foundation.media.CabinAudioSettingsState
import kotlin.math.roundToInt

/**
 * Display units, one row per property the vehicle supports, each a
 * segmented choice from the property's config array
 * (`StatusDeepLinkSettings`). Properties with fewer than two units are
 * left out: there is nothing to choose.
 */
@Composable
fun CabinUnitsSettings(
    settings: List<CabinUnitSetting>,
    onSelect: (CabinUnitProperty, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        settings.filter { it.options.size > 1 }.forEach { setting ->
            Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
                val name = stringResource(setting.property.labelRes())
                Text(name, style = look.type.label, color = look.colors.onSurfaceVariant)
                CabinSegmentedControl(
                    options = setting.options.map { it.id },
                    selected = setting.selectedId,
                    onSelect = { onSelect(setting.property, it) },
                    interaction = CabinInteraction.StatusDeepLinkSettings,
                    label = { id -> setting.options.first { it.id == id }.label },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun CabinUnitProperty.labelRes(): Int = when (this) {
    CabinUnitProperty.Distance -> R.string.cabin_kit_units_distance
    CabinUnitProperty.Speed -> R.string.cabin_kit_units_speed
    CabinUnitProperty.Temperature -> R.string.cabin_kit_units_temperature
    CabinUnitProperty.FuelVolume -> R.string.cabin_kit_units_fuel_volume
    CabinUnitProperty.FuelConsumption -> R.string.cabin_kit_units_fuel_consumption
    CabinUnitProperty.TirePressure -> R.string.cabin_kit_units_tire_pressure
    CabinUnitProperty.EvBattery -> R.string.cabin_kit_units_ev_battery
}

/**
 * Fade, balance and equalizer, with one reset. Every control is
 * `VehicleAdjust`: held while moving. The host keeps the values per user.
 */
@Composable
fun CabinAudioSettingsPanel(
    state: CabinAudioSettingsState,
    onAction: (CabinAudioSettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val front = ((state.fade + 1f) / 2f * PercentMax).roundToInt()
    val right = ((state.balance + 1f) / 2f * PercentMax).roundToInt()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        LabeledSlider(
            stringResource(R.string.cabin_kit_audio_fade),
            state.fade,
            { onAction(CabinAudioSettingsAction.SetFade(it)) },
            stringResource(R.string.cabin_kit_audio_fade_value, front, PercentMax.toInt() - front),
        )
        LabeledSlider(
            stringResource(R.string.cabin_kit_audio_balance),
            state.balance,
            { onAction(CabinAudioSettingsAction.SetBalance(it)) },
            stringResource(R.string.cabin_kit_audio_balance_value, PercentMax.toInt() - right, right),
        )
        Text(stringResource(R.string.cabin_kit_audio_eq), style = look.type.label, color = look.colors.onSurfaceVariant)
        val range = state.gainRange
        state.bands.forEachIndexed { index, band ->
            val gain = stringResource(R.string.cabin_kit_audio_gain, band.gainDb)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
            ) {
                Text(band.label, style = look.type.body, maxLines = 1, modifier = Modifier.weight(BandLabelWeight))
                CabinSlider(
                    value = band.gainDb.toFloat(),
                    onValueChange = { onAction(CabinAudioSettingsAction.SetBand(index, it.roundToInt())) },
                    interaction = CabinInteraction.VehicleAdjust,
                    contentDescription = "${band.label}, $gain",
                    modifier = Modifier.weight(1f),
                    valueRange = range.first.toFloat()..range.last.toFloat(),
                    steps = (range.last - range.first - 1).coerceAtLeast(0),
                    valueText = gain,
                )
            }
        }
        CabinButton({ onAction(CabinAudioSettingsAction.Reset) }, CabinInteraction.VehicleAdjust) {
            CabinLabel(stringResource(R.string.cabin_kit_audio_reset))
        }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, onChange: (Float) -> Unit, spoken: String) {
    val look = CabinTheme.look
    Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        Text(label, style = look.type.label, color = look.colors.onSurfaceVariant)
        CabinSlider(
            value = value,
            onValueChange = onChange,
            interaction = CabinInteraction.VehicleAdjust,
            contentDescription = "$label, $spoken",
            valueRange = -1f..1f,
        )
    }
}

/**
 * The stops on a route, in order, with move and remove. Editing is
 * `MediaComplex` (held while moving); opening a stop is `NavigateSimple`.
 * While moving the list is cut to the content limit.
 */
@Composable
fun CabinWaypointList(
    waypoints: List<CabinWaypoint>,
    onAction: (CabinWaypointAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val limit = CabinTheme.compliance.maxContentItems()
    val shown = if (limit != null) waypoints.take(limit) else waypoints
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        shown.forEachIndexed { index, stop ->
            WaypointRow(stop, index, waypoints.size, onAction)
        }
    }
}

@Composable
private fun WaypointRow(stop: CabinWaypoint, index: Int, count: Int, onAction: (CabinWaypointAction) -> Unit) {
    val supporting = listOfNotNull(
        stringResource(R.string.cabin_kit_waypoint_charging).takeIf { stop.charging },
        stop.detail,
        stop.etaText,
    ).joinToString(" · ").ifEmpty { null }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        CabinListItem(
            headline = "${index + 1}. ${stop.name}",
            onClick = { onAction(CabinWaypointAction.Open(stop.id)) },
            interaction = CabinInteraction.NavigateSimple,
            modifier = Modifier.weight(1f),
            supporting = supporting,
            leadingIcon = if (stop.charging) CabinIcons.Bolt else CabinIcons.Location,
            showChevron = false,
        )
        if (index > 0) {
            MoveButton(stringResource(R.string.cabin_kit_waypoint_move_up, stop.name), UpDegrees) {
                onAction(CabinWaypointAction.Move(stop.id, index - 1))
            }
        }
        if (index < count - 1) {
            MoveButton(stringResource(R.string.cabin_kit_waypoint_move_down, stop.name), DownDegrees) {
                onAction(CabinWaypointAction.Move(stop.id, index + 1))
            }
        }
        CabinIconButton(
            CabinIcons.Minus,
            stringResource(R.string.cabin_kit_waypoint_remove, stop.name),
            { onAction(CabinWaypointAction.Remove(stop.id)) },
            CabinInteraction.MediaComplex,
        )
    }
}

@Composable
private fun MoveButton(description: String, degrees: Float, onClick: () -> Unit) {
    CabinIconButton(
        CabinIcons.ChevronRight,
        description,
        onClick,
        CabinInteraction.MediaComplex,
        Modifier.rotate(degrees),
    )
}

private const val PercentMax = 100f
private const val BandLabelWeight = 0.3f
private const val UpDegrees = -90f
private const val DownDegrees = 90f
