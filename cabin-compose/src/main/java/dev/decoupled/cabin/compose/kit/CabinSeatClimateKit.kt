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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import dev.decoupled.cabin.foundation.hvac.shownOn
import dev.decoupled.cabin.foundation.hvac.toggleable

/**
 * Seat ventilation button: icon over level dots; each tap cycles the level.
 * Shows nothing when the seat has no ventilation. `HvacQuick`.
 */
@Composable
fun CabinSeatVentButton(
    zone: CabinClimateZone,
    onAction: (CabinClimateAction) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = CabinKitMetrics.barControl,
) {
    val signal = zone.seatVentLevel ?: return
    val level = signal.valueOrNull() ?: 0
    val description = if (level > 0) {
        stringResource(R.string.cabin_kit_climate_vent_level, zone.label, level, zone.seatVentMax)
    } else {
        stringResource(R.string.cabin_kit_climate_vent_off, zone.label)
    }
    CabinToggleButton(
        checked = level > 0,
        onCheckedChange = { onAction(CabinClimateAction.SeatVentCycle(zone.id)) },
        interaction = CabinInteraction.HvacQuick,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description },
        contentPadding = PaddingValues(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
        ) {
            Icon(CabinIcons.SeatVent, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
            CabinLevelDots(level, zone.seatVentMax)
        }
    }
}

/**
 * Seat climate for one zone: heat, ventilation when the seat has it, and
 * the heated steering wheel when [steeringHeatOn] is not null (pass it for
 * the driver's zone only). Every control is one tap, `HvacQuick`.
 */
@Composable
fun CabinSeatClimateControl(
    zone: CabinClimateZone,
    onAction: (CabinClimateAction) -> Unit,
    modifier: Modifier = Modifier,
    steeringHeatOn: Signal<Boolean>? = null,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        CabinSeatHeatButton(zone, onAction)
        CabinSeatVentButton(zone, onAction)
        if (steeringHeatOn != null) {
            val description = stringResource(R.string.cabin_kit_climate_steering_heat)
            val state = stringResource(
                when {
                    !steeringHeatOn.toggleable -> R.string.cabin_kit_value_unavailable_a11y
                    steeringHeatOn.shownOn -> R.string.cabin_kit_state_on
                    else -> R.string.cabin_kit_state_off
                },
            )
            CabinToggleButton(
                checked = steeringHeatOn.shownOn,
                enabled = steeringHeatOn.toggleable,
                stateDescription = state,
                onCheckedChange = { onAction(CabinClimateAction.ToggleSteeringHeat) },
                interaction = CabinInteraction.HvacQuick,
                modifier = Modifier
                    .size(CabinKitMetrics.barControl)
                    .semantics { contentDescription = description },
                contentPadding = PaddingValues(),
            ) {
                val iconSize = Modifier.size(CabinKitMetrics.iconMd)
                Icon(CabinIcons.SteeringHeat, contentDescription = null, modifier = iconSize)
            }
        }
    }
}

/**
 * Airflow presets the vehicle offers ([CabinClimateState.airflowOptions]),
 * as one segmented control. Presets only: no free-drag vent aiming.
 * Changing airflow is setup, `HvacAdjust`, held while moving.
 */
@Composable
fun CabinAirflowSelector(
    state: CabinClimateState,
    onAction: (CabinClimateAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.airflowOptions.isEmpty()) return
    val labels = state.airflowOptions.associateWith { stringResource(it.labelRes()) }
    CabinSegmentedControl(
        options = state.airflowOptions,
        selected = state.airflow,
        onSelect = { onAction(CabinClimateAction.SetAirflow(it)) },
        interaction = CabinInteraction.HvacAdjust,
        label = { labels.getValue(it) },
        modifier = modifier,
    )
}

private fun CabinAirflow.labelRes(): Int = when (this) {
    CabinAirflow.Face -> R.string.cabin_kit_airflow_face
    CabinAirflow.FaceAndFloor -> R.string.cabin_kit_airflow_face_floor
    CabinAirflow.Floor -> R.string.cabin_kit_airflow_floor
    CabinAirflow.FloorAndWindshield -> R.string.cabin_kit_airflow_floor_windshield
    CabinAirflow.Windshield -> R.string.cabin_kit_airflow_windshield
}
