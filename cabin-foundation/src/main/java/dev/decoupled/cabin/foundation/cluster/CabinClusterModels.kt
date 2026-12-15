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

package dev.decoupled.cabin.foundation.cluster

import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.adas.CabinAdasState

/**
 * A gauge's scale: its range, tick spacing and the bands that warn.
 *
 * @param majorStep value between major ticks
 * @param minorPerMajor minor ticks between two major ticks
 * @param warningFrom values at or above this use the warning color
 * @param criticalFrom values at or above this use the error color (a red line)
 */
data class CabinGaugeScale(
    val min: Float,
    val max: Float,
    val majorStep: Float,
    val minorPerMajor: Int = DefaultMinorPerMajor,
    val warningFrom: Float? = null,
    val criticalFrom: Float? = null,
) {
    init {
        require(max > min) { "max must be above min" }
        require(majorStep > 0f) { "majorStep must be positive" }
        require(minorPerMajor >= 0) { "minorPerMajor must not be negative" }
    }

    /** [value] as a fraction of the range, clamped to 0..1. */
    fun fraction(value: Float): Float = ((value - min) / (max - min)).coerceIn(0f, 1f)

    /** Major tick values from [min] to [max]. */
    fun majorTicks(): List<Float> {
        val count = ((max - min) / majorStep).toInt()
        return (0..count).map { min + it * majorStep }
    }
}

/** Gear or drive position. */
enum class CabinGear { Park, Reverse, Neutral, Drive, Low, Sport, Manual }

/**
 * Gear indicator state.
 *
 * @param manualGear the gear number in [CabinGear.Manual]
 * @param gears the positions to show, in order
 */
data class CabinGearState(
    val gear: Signal<CabinGear>,
    val manualGear: Int? = null,
    val gears: List<CabinGear> = DefaultGears,
)

private const val DefaultMinorPerMajor = 4
private val DefaultGears = listOf(CabinGear.Park, CabinGear.Reverse, CabinGear.Neutral, CabinGear.Drive)

/**
 * Telltale color meaning from ISO 2575: red is danger, amber is caution,
 * green is a function on, blue is high beam, white is information.
 */
enum class CabinTelltaleColor { Red, Amber, Green, Blue, White }

/**
 * One secondary indicator. Primary safety telltales (brake, airbag, oil
 * pressure) stay with the platform's certified cluster path, not Cabin.
 *
 * @param on whether it is lit; unavailable or faulted is shown, not hidden
 */
data class CabinTelltale(
    val id: String,
    val label: String,
    val color: CabinTelltaleColor,
    val on: Signal<Boolean>,
)

/** How much the cluster shows. */
enum class CabinClusterMode { Full, Minimal, Calm }

/** The lane edge the vehicle is drifting over. */
enum class CabinLaneSide { Left, Right }

/**
 * The cluster's minimal assistance picture: the edges of the ego lane,
 * the tracked lead vehicle and the following gap. Nothing else (no
 * surrounding traffic, no road model).
 *
 * @param laneKeeping lane keeping or centering state; [CabinAdasState.Active]
 *   draws detected edges in the ADAS-active color
 * @param leftLane whether the camera sees the left edge
 * @param rightLane whether the camera sees the right edge
 * @param leadVehicle whether a vehicle ahead is tracked
 * @param gap following gap step, 1 (closest) to [gapMax]; null when cruise
 *   is not following, which draws the lead vehicle at mid distance
 * @param departure the edge being crossed, drawn in the warning color
 */
data class CabinClusterAssistState(
    val laneKeeping: CabinAdasState,
    val leftLane: Signal<Boolean>,
    val rightLane: Signal<Boolean>,
    val leadVehicle: Signal<Boolean>,
    val gap: Int? = null,
    val gapMax: Int = DefaultAssistGapMax,
    val departure: CabinLaneSide? = null,
) {
    init {
        require(gapMax >= 1) { "gapMax must be at least 1" }
        require(gap == null || gap in 1..gapMax) { "gap must be within 1..gapMax" }
    }
}

private const val DefaultAssistGapMax = 4
