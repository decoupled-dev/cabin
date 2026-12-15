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

package dev.decoupled.cabin.foundation.hvac

import dev.decoupled.cabin.compliance.Signal
import java.time.DayOfWeek

/** One climate zone (driver, passenger, rear …). */
data class CabinClimateZone(
    val id: String,
    val label: String,
    /** Set-point in °C (hosts convert for display units). */
    val temperatureC: Signal<Float>,
    /** Seat heat level, 0 = off. */
    val seatHeatLevel: Signal<Int>,
    val seatHeatMax: Int = 3,
    /** Seat ventilation level, 0 = off; null when the seat has none. */
    val seatVentLevel: Signal<Int>? = null,
    val seatVentMax: Int = 3,
)

/**
 * Preset airflow directions, as `HVAC_FAN_DIRECTION` combinations. Offer
 * only the ones `HVAC_FAN_DIRECTION_AVAILABLE` lists: no free-drag aiming.
 */
enum class CabinAirflow { Face, FaceAndFloor, Floor, FloorAndWindshield, Windshield }

/**
 * Climate state for the Home climate bar and the Climate panel (v0.2).
 *
 * Every control here is single-tap and gated as `HvacQuick` (allowed in every
 * drive state). Multi-step setup stays on `HvacAdjust`.
 *
 * The switches are [Signal]s like every other vehicle value: an unknown one
 * shows as unavailable, never as off, and cannot be toggled (see
 * [shownOn] and [toggleable]).
 */
data class CabinClimateState(
    val zones: List<CabinClimateZone>,
    /** 0 = off; [fanMax] = highest. Ignored while [fanAuto] is on. */
    val fanLevel: Signal<Int>,
    val fanMax: Int = 5,
    val fanAuto: Signal<Boolean>,
    val acOn: Signal<Boolean>,
    val recirculationOn: Signal<Boolean>,
    val frontDefrostOn: Signal<Boolean>,
    val rearDefrostOn: Signal<Boolean>,
    val zonesSynced: Signal<Boolean>,
    val temperatureStepC: Float = 0.5f,
    val temperatureMinC: Float = 16f,
    val temperatureMaxC: Float = 28f,
    /** Max defrost (front at full fan and heat); null when the vehicle has none. */
    val maxDefrostOn: Signal<Boolean>? = null,
    /** Heated side mirrors; null when the vehicle has none. */
    val mirrorHeatOn: Signal<Boolean>? = null,
    /** Heated steering wheel; null when the vehicle has none. */
    val steeringHeatOn: Signal<Boolean>? = null,
    /** Current airflow; null when unknown or not adjustable. */
    val airflow: CabinAirflow? = null,
    /** Airflow presets the vehicle offers, in display order. */
    val airflowOptions: List<CabinAirflow> = emptyList(),
)

/** True when the switch reads on, live or last known. */
val Signal<Boolean>.shownOn: Boolean
    get() = when (this) {
        is Signal.Value -> value
        is Signal.Stale -> last
        else -> false
    }

/**
 * True when the switch may be toggled: its reading is live. A stale or
 * missing reading cannot be flipped safely, so the control shows as
 * unavailable.
 */
val Signal<Boolean>.toggleable: Boolean
    get() = this is Signal.Value

/** Climate actions; the host applies them to vehicle properties. */
sealed interface CabinClimateAction {
    data class TemperatureStep(val zoneId: String, val steps: Int) : CabinClimateAction
    data class SeatHeatCycle(val zoneId: String) : CabinClimateAction
    data class SetFanLevel(val level: Int) : CabinClimateAction
    data object SetFanAuto : CabinClimateAction
    data object ToggleAc : CabinClimateAction
    data object ToggleRecirculation : CabinClimateAction
    data object ToggleFrontDefrost : CabinClimateAction
    data object ToggleRearDefrost : CabinClimateAction
    data object ToggleMaxDefrost : CabinClimateAction
    data object ToggleMirrorHeat : CabinClimateAction
    data object ToggleSync : CabinClimateAction
    data class SeatVentCycle(val zoneId: String) : CabinClimateAction
    data object ToggleSteeringHeat : CabinClimateAction
    data class SetAirflow(val airflow: CabinAirflow) : CabinClimateAction
}

/**
 * Preconditioning: have the cabin (and battery) ready by a time on the
 * chosen days.
 *
 * @param readyByMinute minute of the day, 0 until 1440
 * @param targetText the target temperature, formatted by the host
 */
data class CabinPreconditionState(
    val enabled: Boolean,
    val readyByMinute: Int,
    val days: Set<DayOfWeek>,
    val targetText: String? = null,
)

/** What the preconditioning scheduler asks the host to do. */
sealed interface CabinPreconditionAction {
    data class SetEnabled(val enabled: Boolean) : CabinPreconditionAction
    data class SetReadyBy(val minute: Int) : CabinPreconditionAction
    data class ToggleDay(val day: DayOfWeek) : CabinPreconditionAction
}

/** Air quality band, from the host's index. */
enum class CabinAirQuality { Good, Moderate, Poor }

/**
 * Cabin and outside air quality.
 *
 * @param pm25Text the PM2.5 reading with its unit, formatted by the host
 * @param suggestRecirculation outside air is worse than inside: offer recirculation
 */
data class CabinAirQualityState(
    val inside: Signal<CabinAirQuality>,
    val outside: Signal<CabinAirQuality>,
    val pm25Text: Signal<String>,
    val suggestRecirculation: Boolean = false,
)
