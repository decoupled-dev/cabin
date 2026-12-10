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

package dev.decoupled.cabin.foundation.ev

import dev.decoupled.cabin.compliance.Signal
import java.time.DayOfWeek

/**
 * A charging session in progress or paused.
 *
 * @param rateText charging power as the vehicle reports it, formatted
 * @param timeRemainingText time to the limit, formatted
 */
data class CabinChargeSessionState(
    val percent: Signal<Int>,
    val rateText: Signal<String>,
    val timeRemainingText: Signal<String>,
    val limitPercent: Int,
    val charging: Boolean,
)

/** Charge limit, chosen from fixed [steps] in percent (stepped, not free). */
data class CabinChargeLimitState(
    val limitPercent: Int,
    val steps: List<Int> = DefaultChargeLimitSteps,
) {
    init {
        require(steps.isNotEmpty()) { "steps must not be empty" }
    }
}

/** Charge port door and cable lock. */
data class CabinChargePortState(
    val open: Signal<Boolean>,
    val cableConnected: Boolean = false,
    /** Null when the vehicle cannot release the cable from the screen. */
    val cableLocked: Signal<Boolean>? = null,
)

/** Charge port actions. */
sealed interface CabinChargePortAction {
    /** Open (true) or close (false) the port door. */
    data class SetOpen(val open: Boolean) : CabinChargePortAction

    data object ReleaseCable : CabinChargePortAction
}

/**
 * Fuel level, for combustion and hybrid cars.
 *
 * @param electricRangeText hybrids only: the electric part of the range
 */
data class CabinFuelState(
    val percent: Signal<Int>,
    val rangeText: Signal<String>,
    val electricRangeText: Signal<String>? = null,
    val lowThresholdPercent: Int = DefaultLowFuelPercent,
)

/** One bar of a consumption chart. */
data class CabinConsumptionPoint(val label: String, val value: Float)

/** Where energy is flowing now. */
enum class CabinEnergyFlow { Idle, Driving, Regenerating, Charging }

private val DefaultChargeLimitSteps = listOf(50, 60, 70, 80, 90, 100)
private const val DefaultLowFuelPercent = 15

/**
 * One repeating schedule window, such as off-peak charging.
 *
 * @param startMinute minute of the day, 0 until 1440
 * @param endMinute minute of the day, or null for "until full"
 */
data class CabinScheduleWindow(
    val id: String,
    val days: Set<DayOfWeek>,
    val startMinute: Int,
    val endMinute: Int?,
    val enabled: Boolean,
)

/** What a schedule list asks the host to do. Editing a window is the host's screen. */
sealed interface CabinScheduleAction {
    data object Add : CabinScheduleAction
    data class Edit(val id: String) : CabinScheduleAction
    data class SetEnabled(val id: String, val enabled: Boolean) : CabinScheduleAction
}

/**
 * One connector type at a station.
 *
 * @param available free connectors now, or null when the network does not say
 */
data class CabinConnector(
    val label: String,
    val powerText: String,
    val available: Int? = null,
    val total: Int? = null,
)

/** A charging station, as a search or map result. */
data class CabinChargingStation(
    val id: String,
    val name: String,
    val distanceText: String,
    val connectors: List<CabinConnector>,
    val priceText: String? = null,
)

/** A charging stop inside a route. */
data class CabinChargingStop(
    val stationName: String,
    val arrivalPercent: Int,
    val departurePercent: Int,
    val chargeTimeText: String,
    val etaText: String? = null,
)

/**
 * A trip's charge plan: the stops and the charge left on arrival.
 *
 * @param totalTimeText driving plus charging time, formatted by the host
 */
data class CabinTripChargePlan(
    val destination: String,
    val stops: List<CabinChargingStop>,
    val arrivalPercent: Signal<Int>,
    val totalTimeText: String,
)
