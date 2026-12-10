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
