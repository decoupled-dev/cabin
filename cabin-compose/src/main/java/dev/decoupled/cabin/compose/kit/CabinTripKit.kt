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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinChargingStation
import dev.decoupled.cabin.foundation.ev.CabinChargingStop
import dev.decoupled.cabin.foundation.ev.CabinConnector
import dev.decoupled.cabin.foundation.ev.CabinTripChargePlan
import dev.decoupled.cabin.foundation.hvac.CabinAirQuality
import dev.decoupled.cabin.foundation.hvac.CabinAirQualityState
import dev.decoupled.cabin.foundation.kit.CabinSeverity

/**
 * A charging station: name, distance, price and a chip per connector type
 * with its power and free count; a type with none free is a warning chip.
 * Tapping opens it (`NavigateSimple`).
 */
@Composable
fun CabinChargingStationCard(
    station: CabinChargingStation,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    CabinCard(modifier, onClick = onOpen, interaction = CabinInteraction.NavigateSimple) {
        Text(station.name, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(station.distanceText, station.priceText).joinToString(" · "),
            style = look.type.body,
            color = look.colors.onSurfaceVariant,
            maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
            station.connectors.forEach { ConnectorChip(it) }
        }
    }
}

@Composable
private fun ConnectorChip(connector: CabinConnector) {
    val base = stringResource(R.string.cabin_kit_station_connector, connector.label, connector.powerText)
    val available = connector.available
    val total = connector.total
    val label = if (available != null && total != null) {
        val free = stringResource(R.string.cabin_kit_station_available, available, total)
        stringResource(R.string.cabin_kit_station_a11y, base, free)
    } else {
        base
    }
    CabinStatusPill(label, severity = if (available == 0) CabinSeverity.Warning else CabinSeverity.Info)
}

/**
 * A charging stop inside a route: station, arrival and departure charge,
 * charge time and ETA. Read-only (`Glance`).
 */
@Composable
fun CabinChargingStopCard(stop: CabinChargingStop, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val title = stringResource(R.string.cabin_kit_charge_stop_title)
    val levels = stringResource(R.string.cabin_kit_charge_stop_levels, stop.arrivalPercent, stop.departurePercent)
    val time = stringResource(R.string.cabin_kit_charge_stop_time, stop.chargeTimeText)
    val detail = listOfNotNull(levels, time, stop.etaText).joinToString(" · ")
    Row(
        modifier.clearAndSetSemantics { contentDescription = "$title: ${stop.stationName}, $detail" },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconSize = Modifier.size(CabinKitMetrics.iconMd)
        Icon(CabinIcons.Bolt, contentDescription = null, tint = look.colors.charging, modifier = iconSize)
        Column(Modifier.weight(1f)) {
            Text(stop.stationName, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = look.type.body, color = look.colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * A trip's charge plan: destination, charge on arrival, total time, the
 * charging stops in order, and Start. Start is `NavigateSimple`; while
 * moving the stop list is cut to the content limit.
 */
@Composable
fun CabinTripChargePlanner(
    plan: CabinTripChargePlan,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val arrival = cabinSignalText(plan.arrivalPercent) { "$it%" }
    val limit = CabinTheme.compliance.maxContentItems()
    val stops = if (limit != null) plan.stops.take(limit) else plan.stops
    CabinCard(modifier) {
        Text(plan.destination, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOf(
                stringResource(R.string.cabin_kit_trip_plan_arrival, arrival.text),
                plan.totalTimeText,
                pluralStringResource(R.plurals.cabin_kit_trip_plan_stops, plan.stops.size, plan.stops.size),
            ).joinToString(" · "),
            style = look.type.body,
            color = look.colors.onSurfaceVariant,
        )
        stops.forEach { CabinChargingStopCard(it) }
        CabinButton(onStart, CabinInteraction.NavigateSimple) {
            CabinLabel(stringResource(R.string.cabin_kit_trip_plan_start))
        }
    }
}

/**
 * Inside and outside air quality with the PM2.5 reading; poor air uses
 * the error color, moderate the warning color. When outside air is worse
 * it offers recirculation (`HvacQuick`).
 */
@Composable
fun CabinAirQualityCard(
    state: CabinAirQualityState,
    modifier: Modifier = Modifier,
    onRecirculate: (() -> Unit)? = null,
) {
    val look = CabinTheme.look
    val pm = cabinSignalText(state.pm25Text) { it }
    CabinCard(modifier) {
        Text(stringResource(R.string.cabin_kit_air_title), style = look.type.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg)) {
            AirReading(stringResource(R.string.cabin_kit_air_inside), state.inside)
            AirReading(stringResource(R.string.cabin_kit_air_outside), state.outside)
        }
        val reading = stringResource(R.string.cabin_kit_air_pm25, pm.text)
        Text(reading, style = look.type.body, color = look.colors.onSurfaceVariant)
        if (state.suggestRecirculation && onRecirculate != null) {
            CabinButton(onRecirculate, CabinInteraction.HvacQuick) {
                CabinLabel(stringResource(R.string.cabin_kit_air_recirculate))
            }
        }
    }
}

@Composable
private fun AirReading(label: String, quality: Signal<CabinAirQuality>) {
    val look = CabinTheme.look
    val good = stringResource(R.string.cabin_kit_air_good)
    val moderate = stringResource(R.string.cabin_kit_air_moderate)
    val poor = stringResource(R.string.cabin_kit_air_poor)
    val text = cabinSignalText(quality) {
        when (it) {
            CabinAirQuality.Good -> good
            CabinAirQuality.Moderate -> moderate
            CabinAirQuality.Poor -> poor
        }
    }
    val color = when (quality.valueOrNull()) {
        CabinAirQuality.Poor -> look.colors.error
        CabinAirQuality.Moderate -> look.colors.warning
        else -> look.colors.onSurface
    }
    Column(Modifier.clearAndSetSemantics { contentDescription = "$label: ${text.description}" }) {
        Text(label, style = look.type.label, color = look.colors.onSurfaceVariant)
        Text(text.text, style = look.type.titleSmall, color = color)
    }
}
