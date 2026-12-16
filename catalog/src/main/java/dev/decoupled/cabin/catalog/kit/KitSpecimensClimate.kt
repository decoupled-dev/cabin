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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinAirQualityCard
import dev.decoupled.cabin.compose.kit.CabinAirflowSelector
import dev.decoupled.cabin.compose.kit.CabinClimateBar
import dev.decoupled.cabin.compose.kit.CabinClimateModeToggle
import dev.decoupled.cabin.compose.kit.CabinDefrostControls
import dev.decoupled.cabin.compose.kit.CabinFanButton
import dev.decoupled.cabin.compose.kit.CabinFanSelector
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinPreconditionScheduler
import dev.decoupled.cabin.compose.kit.CabinSeatClimateControl
import dev.decoupled.cabin.compose.kit.CabinSeatHeatButton
import dev.decoupled.cabin.compose.kit.CabinSeatVentButton
import dev.decoupled.cabin.compose.kit.CabinZoneTemperature
import dev.decoupled.cabin.foundation.hvac.CabinAirQuality
import dev.decoupled.cabin.foundation.hvac.CabinAirQualityState
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinPreconditionAction
import dev.decoupled.cabin.foundation.hvac.CabinPreconditionState
import dev.decoupled.cabin.screens.CabinClimateScreen
import dev.decoupled.cabin.screens.CabinScreenSamples
import dev.decoupled.cabin.views.kit.CabinClimateBarView
import dev.decoupled.cabin.views.kit.CabinClimatePanelView
import dev.decoupled.cabin.views.kit.CabinDefrostControlsView
import dev.decoupled.cabin.views.kit.CabinSeatClimateControlView
import dev.decoupled.cabin.views.kit.CabinSeatHeatButtonView
import dev.decoupled.cabin.views.kit.CabinSeatVentButtonView
import dev.decoupled.cabin.views.kit.CabinZoneTemperatureView
import java.time.DayOfWeek

private const val At = 0L

/** The sample cabin with every optional control present, so the specimens show all of them. */
private val Climate: CabinClimateState = CabinScreenSamples.climate.let { base ->
    base.copy(
        zones = base.zones.map { it.copy(seatVentLevel = Signal.Value(if (it.id == "driver") 1 else 0, At)) },
        maxDefrostOn = Signal.Value(false, At),
        mirrorHeatOn = Signal.Value(true, At),
        steeringHeatOn = Signal.Value(true, At),
        airflow = CabinAirflow.FaceAndFloor,
        airflowOptions = listOf(CabinAirflow.Face, CabinAirflow.FaceAndFloor, CabinAirflow.Floor, CabinAirflow.Windshield),
    )
}

/** Same cabin with the passenger reading gone stale, to show the not-live look. */
private val StaleZone = Climate.zones[1].copy(temperatureC = Signal.Stale(22.0f, At))

private val AirQuality = CabinAirQualityState(
    inside = Signal.Value(CabinAirQuality.Good, At),
    outside = Signal.Value(CabinAirQuality.Poor, At),
    pm25Text = Signal.Value("48 µg/m³", At),
    suggestRecirculation = true,
)

private val Precondition = CabinPreconditionState(
    enabled = true,
    readyByMinute = 7 * 60 + 30,
    days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
    targetText = "21.5°",
)

private fun reduce(state: CabinClimateState, action: CabinClimateAction) = CabinScreenSamples.reduce(state, action)

private fun reduce(state: CabinPreconditionState, action: CabinPreconditionAction): CabinPreconditionState = when (action) {
    is CabinPreconditionAction.SetEnabled -> state.copy(enabled = action.enabled)
    is CabinPreconditionAction.SetReadyBy -> state.copy(readyByMinute = action.minute)
    is CabinPreconditionAction.ToggleDay -> state.copy(days = if (action.day in state.days) state.days - action.day else state.days + action.day)
}

/** Specimens for the "Climate" catalog section. */
internal fun climateSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinClimateBar", width = KitSpecimenSize.Full, views = ::climateBarViews) {
        var state by remember { mutableStateOf(Climate) }
        CabinClimateBar(state, { state = reduce(state, it) }, Modifier.fillMaxWidth())
    },
    KitSpecimen("CabinZoneTemperature", width = KitSpecimenSize.Wide, views = ::zoneTemperatureViews) {
        var state by remember { mutableStateOf(Climate) }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            CabinZoneTemperature(state.zones[0], { state = reduce(state, it) })
            CabinZoneTemperature(StaleZone, {})
        }
    },
    KitSpecimen("CabinFanSelector", width = KitSpecimenSize.Wide) {
        var state by remember { mutableStateOf(Climate) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinFanSelector(state, { state = reduce(state, it) })
            CabinFanButton(state, onClick = {})
        }
    },
    KitSpecimen("CabinClimateModeToggle", width = KitSpecimenSize.Wide) {
        var ac by remember { mutableStateOf(true) }
        var recirculation by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinClimateModeToggle(CabinIcons.AirConditioning, "A/C", ac, { ac = !ac })
            CabinClimateModeToggle(CabinIcons.Recirculation, "Recirculate", recirculation, { recirculation = !recirculation })
            CabinClimateModeToggle(CabinIcons.Sync, "Sync", checked = false, onToggle = {}, available = false)
        }
    },
    KitSpecimen("CabinDefrostControls", width = KitSpecimenSize.Wide, views = ::defrostViews) {
        var state by remember { mutableStateOf(Climate) }
        CabinDefrostControls(state, { state = reduce(state, it) })
    },
    KitSpecimen("CabinSeatClimateControl", views = ::seatClimateViews) {
        var state by remember { mutableStateOf(Climate) }
        val act: (CabinClimateAction) -> Unit = { state = reduce(state, it) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSeatClimateControl(state.zones[0], act, steeringHeatOn = state.steeringHeatOn)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                CabinSeatHeatButton(state.zones[1], act)
                CabinSeatVentButton(state.zones[1], act)
            }
        }
    },
    KitSpecimen("CabinAirflowSelector", width = KitSpecimenSize.Wide) {
        var state by remember { mutableStateOf(Climate) }
        CabinAirflowSelector(state, { state = reduce(state, it) })
    },
    KitSpecimen("CabinClimatePanel", width = KitSpecimenSize.Full, height = 560.dp, views = ::climatePanelViews) {
        var state by remember { mutableStateOf(Climate) }
        CabinClimateScreen(state, { state = reduce(state, it) }, Modifier.fillMaxSize())
    },
    KitSpecimen("CabinAirQualityCard") {
        CabinAirQualityCard(AirQuality, onRecirculate = {})
    },
    KitSpecimen("CabinPreconditionScheduler", width = KitSpecimenSize.Full) {
        var state by remember { mutableStateOf(Precondition) }
        CabinPreconditionScheduler(state, { state = reduce(state, it) })
    },
)

private fun climateBarViews(c: Context): View = CabinClimateBarView(c).apply {
    fun bindAt(state: CabinClimateState) {
        bind(state, onAction = { bindAt(reduce(state, it)) })
    }
    bindAt(Climate)
}

private fun zoneTemperatureViews(c: Context): View {
    val live = CabinZoneTemperatureView(c)
    fun bindAt(state: CabinClimateState) {
        live.bind(state.zones[0], onAction = { bindAt(reduce(state, it)) })
    }
    bindAt(Climate)
    return c.kitRow(live, CabinZoneTemperatureView(c).apply { bind(StaleZone, onAction = {}) }, gapDp = 32)
}

private fun defrostViews(c: Context): View = CabinDefrostControlsView(c).apply {
    fun bindAt(state: CabinClimateState) {
        bind(state, onAction = { bindAt(reduce(state, it)) })
    }
    bindAt(Climate)
}

private fun seatClimateViews(c: Context): View {
    val control = CabinSeatClimateControlView(c)
    val heat = CabinSeatHeatButtonView(c)
    val vent = CabinSeatVentButtonView(c)
    fun bindAt(state: CabinClimateState) {
        val act: (CabinClimateAction) -> Unit = { bindAt(reduce(state, it)) }
        control.bind(state.zones[0], act, steeringHeatOn = state.steeringHeatOn)
        heat.bind(state.zones[1], act)
        vent.bind(state.zones[1], act)
    }
    bindAt(Climate)
    return c.kitColumn(control, c.kitRow(heat, vent))
}

private fun climatePanelViews(c: Context): View = CabinClimatePanelView(c).apply {
    fun bindAt(state: CabinClimateState) {
        bind(state, onAction = { bindAt(reduce(state, it)) })
    }
    bindAt(Climate)
}
