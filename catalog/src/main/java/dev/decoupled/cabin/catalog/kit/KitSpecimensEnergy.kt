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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinChargeLimitControl
import dev.decoupled.cabin.compose.kit.CabinChargePortControl
import dev.decoupled.cabin.compose.kit.CabinChargeSessionCard
import dev.decoupled.cabin.compose.kit.CabinChargingSchedule
import dev.decoupled.cabin.compose.kit.CabinChargingStationCard
import dev.decoupled.cabin.compose.kit.CabinConsumptionChart
import dev.decoupled.cabin.compose.kit.CabinEnergyCard
import dev.decoupled.cabin.compose.kit.CabinEnergyFlowDiagram
import dev.decoupled.cabin.compose.kit.CabinFuelLevel
import dev.decoupled.cabin.compose.kit.CabinRangeDisplay
import dev.decoupled.cabin.compose.kit.CabinSparkline
import dev.decoupled.cabin.compose.kit.CabinTripChargePlanner
import dev.decoupled.cabin.foundation.ev.CabinChargeLimitState
import dev.decoupled.cabin.foundation.ev.CabinChargePortAction
import dev.decoupled.cabin.foundation.ev.CabinChargePortState
import dev.decoupled.cabin.foundation.ev.CabinChargeSessionState
import dev.decoupled.cabin.foundation.ev.CabinChargingStation
import dev.decoupled.cabin.foundation.ev.CabinChargingStop
import dev.decoupled.cabin.foundation.ev.CabinConnector
import dev.decoupled.cabin.foundation.ev.CabinConsumptionPoint
import dev.decoupled.cabin.foundation.ev.CabinEnergyFlow
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.ev.CabinFuelState
import dev.decoupled.cabin.foundation.ev.CabinScheduleAction
import dev.decoupled.cabin.foundation.ev.CabinScheduleWindow
import dev.decoupled.cabin.foundation.ev.CabinTripChargePlan
import dev.decoupled.cabin.screens.CabinScreenSamples
import dev.decoupled.cabin.views.kit.CabinFuelLevelView
import dev.decoupled.cabin.views.kit.CabinRangeDisplayView
import java.time.DayOfWeek

private const val AT = 0L

private val Energy = CabinScreenSamples.energy

private val EnergyLow = CabinEnergyState(
    batteryPercent = Signal.Value(12, AT),
    rangeText = Signal.Value("48 km", AT),
    note = "Charger 4.2 km away",
)

private val EnergyCharging = CabinEnergyState(
    batteryPercent = Signal.Value(64, AT),
    rangeText = Signal.Value("256 km", AT),
    note = "Full by 06:40",
    charging = true,
)

/** Range estimate lost (e.g. the BMS stopped reporting); percent is still live. */
private val EnergyNoRange = CabinEnergyState(
    batteryPercent = Signal.Value(78, AT),
    rangeText = Signal.Unavailable,
)

private val Fuel = CabinFuelState(
    percent = Signal.Value(62, AT),
    rangeText = Signal.Value("540 km", AT),
    electricRangeText = Signal.Value("38 km", AT),
)

private val FuelLow = CabinFuelState(
    percent = Signal.Value(9, AT),
    rangeText = Signal.Value("70 km", AT),
)

private val Weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)

private val ScheduleWindows = listOf(
    CabinScheduleWindow("weeknights", Weekdays, startMinute = 22 * 60, endMinute = 6 * 60, enabled = true),
    CabinScheduleWindow("weekend", setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), startMinute = 60, endMinute = null, enabled = false),
)

private val Station = CabinChargingStation(
    id = "north-gate",
    name = "North Gate Charging",
    distanceText = "4.2 km",
    connectors = listOf(
        CabinConnector("CCS", "250 kW", available = 3, total = 6),
        CabinConnector("Type 2", "22 kW", available = 0, total = 4),
    ),
    priceText = "0.42 per kWh",
)

private val Week = listOf(
    CabinConsumptionPoint("Mon", 15.2f),
    CabinConsumptionPoint("Tue", 16.8f),
    CabinConsumptionPoint("Wed", 14.1f),
    CabinConsumptionPoint("Thu", 17.5f),
    CabinConsumptionPoint("Fri", 15.9f),
    CabinConsumptionPoint("Sat", 19.2f),
    CabinConsumptionPoint("Sun", 13.4f),
)

private val RangeTrend = listOf(312f, 298f, 301f, 284f, 270f, 276f, 262f, 255f)

private val Plan = CabinTripChargePlan(
    destination = "Lake Arden",
    stops = listOf(
        CabinChargingStop("North Gate Charging", 22, 70, "22 min", "Arrive 10:42"),
        CabinChargingStop("Pine Ridge Services", 18, 60, "18 min", "Arrive 12:55"),
    ),
    arrivalPercent = Signal.Value(24, AT),
    totalTimeText = "4 h 35 min",
)

/** Specimens for the "Energy and charging" catalog section. */
internal fun energySpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinEnergyCard") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinEnergyCard(Energy)
            CabinEnergyCard(EnergyCharging)
            CabinEnergyCard(EnergyLow, compact = true)
        }
    },
    KitSpecimen("CabinRangeDisplay", width = KitSpecimenSize.Narrow, views = ::rangeViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinRangeDisplay(Energy)
            CabinRangeDisplay(EnergyLow)
            CabinRangeDisplay(EnergyNoRange)
        }
    },
    KitSpecimen("CabinChargeSessionCard") {
        CabinChargeSessionCard(
            CabinChargeSessionState(
                percent = Signal.Value(64, AT),
                rateText = Signal.Value("48 kW", AT),
                timeRemainingText = Signal.Value("35 min", AT),
                limitPercent = 80,
                charging = true,
            ),
        )
    },
    KitSpecimen("CabinChargeLimitControl", width = KitSpecimenSize.Wide) {
        var limit by remember { mutableStateOf(80) }
        CabinChargeLimitControl(CabinChargeLimitState(limit), onSelect = { limit = it })
    },
    KitSpecimen("CabinChargingSchedule", width = KitSpecimenSize.Wide) {
        var windows by remember { mutableStateOf(ScheduleWindows) }
        CabinChargingSchedule(windows, onAction = { action ->
            if (action is CabinScheduleAction.SetEnabled) {
                windows = windows.map { if (it.id == action.id) it.copy(enabled = action.enabled) else it }
            }
        })
    },
    KitSpecimen("CabinChargePortControl") {
        var open by remember { mutableStateOf(true) }
        CabinChargePortControl(
            CabinChargePortState(Signal.Value(open, AT), cableConnected = true, cableLocked = Signal.Value(true, AT)),
            onAction = { if (it is CabinChargePortAction.SetOpen) open = it.open },
        )
    },
    KitSpecimen("CabinChargingStationCard", width = KitSpecimenSize.Wide) {
        CabinChargingStationCard(Station, onOpen = {})
    },
    KitSpecimen("CabinEnergyFlowDiagram") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinEnergyFlowDiagram(CabinEnergyFlow.Driving)
            CabinEnergyFlowDiagram(CabinEnergyFlow.Regenerating)
            CabinEnergyFlowDiagram(CabinEnergyFlow.Charging)
            CabinEnergyFlowDiagram(CabinEnergyFlow.Idle)
        }
    },
    KitSpecimen("CabinConsumptionChart") {
        CabinConsumptionChart(Week, "Consumption this week, highest on Saturday", averageText = "16.0 kWh/100 km")
    },
    KitSpecimen("CabinSparkline", width = KitSpecimenSize.Narrow) {
        CabinSparkline(RangeTrend, "Range over the last eight days, falling")
    },
    KitSpecimen("CabinTripChargePlanner") {
        CabinTripChargePlanner(Plan, onStart = {})
    },
    KitSpecimen("CabinFuelLevel", width = KitSpecimenSize.Narrow, views = ::fuelViews) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinFuelLevel(Fuel)
            CabinFuelLevel(FuelLow)
        }
    },
)

private fun rangeViews(c: Context): View = c.kitColumn(
    CabinRangeDisplayView(c).apply { bind(Energy) },
    CabinRangeDisplayView(c).apply { bind(EnergyLow) },
    CabinRangeDisplayView(c).apply { bind(EnergyNoRange) },
)

private fun fuelViews(c: Context): View = c.kitColumn(
    CabinFuelLevelView(c).apply { bind(Fuel) },
    CabinFuelLevelView(c).apply { bind(FuelLow) },
    gapDp = 24,
)
