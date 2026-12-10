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

package dev.decoupled.cabin.foundation.vehicle

import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.kit.CabinSeverity

/** Tire pressure units, as the display-units property offers them. */
enum class CabinPressureUnit { Kpa, Psi, Bar }

/** [kpa] in [unit], rounded for display: kPa and psi whole, bar to one decimal. */
fun cabinFormatPressure(kpa: Float, unit: CabinPressureUnit): String = when (unit) {
    CabinPressureUnit.Kpa -> "%.0f".format(kpa)
    CabinPressureUnit.Psi -> "%.0f".format(kpa * PsiPerKpa)
    CabinPressureUnit.Bar -> "%.1f".format(kpa / KpaPerBar)
}

/** Wheel positions. */
enum class CabinTirePosition { FrontLeft, FrontRight, RearLeft, RearRight }

/**
 * One tire.
 *
 * @param pressureKpa as `TIRE_PRESSURE` reports it
 * @param low the vehicle's low-pressure flag; the kit never decides this
 */
data class CabinTire(
    val position: CabinTirePosition,
    val pressureKpa: Signal<Float>,
    val low: Boolean = false,
)

/** Something that opens: a door, window, trunk, hood or charge port. */
data class CabinOpening(val id: String, val label: String, val open: Signal<Boolean>)

/**
 * One vehicle warning or service reminder.
 *
 * @param service true for a service reminder rather than a fault
 */
data class CabinVehicleWarning(
    val id: String,
    val title: String,
    val detail: String? = null,
    val severity: CabinSeverity = CabinSeverity.Warning,
    val service: Boolean = false,
)

/** One trip computer figure, formatted by the host in display units. */
data class CabinTripStat(val label: String, val value: Signal<String>)

/**
 * A tap point over the vehicle view (door, trunk, charge port, lights).
 *
 * @param x horizontal position, 0 (left edge of the view) to 1
 * @param y vertical position, 0 (top) to 1
 * @param interaction what tapping it does, for the Restriction Engine
 */
data class CabinHotspot(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val interaction: CabinInteraction,
    val active: Boolean = false,
) {
    init {
        require(x in 0f..1f && y in 0f..1f) { "x and y are fractions of the view" }
    }
}

/** One ambient light color the vehicle offers; [argb] comes from the vehicle or OEM. */
data class CabinAmbientColor(val id: String, val label: String, val argb: Int)

/**
 * Ambient lighting.
 *
 * @param followLook null when the vehicle cannot follow the active look
 */
data class CabinAmbientLightState(
    val on: Boolean,
    val colors: List<CabinAmbientColor>,
    val selectedId: String?,
    val brightnessPercent: Int,
    val followLook: Boolean? = null,
)

/** Ambient light changes. */
sealed interface CabinAmbientLightAction {
    data class SetOn(val on: Boolean) : CabinAmbientLightAction

    data class Select(val id: String) : CabinAmbientLightAction

    data class SetBrightness(val percent: Int) : CabinAmbientLightAction

    data class SetFollowLook(val on: Boolean) : CabinAmbientLightAction
}

private const val PsiPerKpa = 0.145038f
private const val KpaPerBar = 100f
