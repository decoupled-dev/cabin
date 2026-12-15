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

package dev.decoupled.cabin.foundation.adas

import dev.decoupled.cabin.compliance.Signal

/**
 * The one state vocabulary for every assistance feature, matching the
 * `*_STATE` properties: off, enabled (ready), active, driver override,
 * error, unavailable.
 */
enum class CabinAdasState { Off, Enabled, Active, DriverOverride, Error, Unavailable }

/** One assistance feature and its state (lane keeping, adaptive cruise …). */
data class CabinAdasFeature(val id: String, val label: String, val state: CabinAdasState)

/**
 * What the automation is doing now, for the persistent bar.
 *
 * @param handsOnRequired the vehicle asks for hands on the wheel
 */
data class CabinAutomationState(
    val features: List<CabinAdasFeature>,
    val handsOnRequired: Boolean = false,
)

/**
 * One assistance or alert setting, from the enabled, state and warning
 * property triple.
 *
 * @param enabled the `*_ENABLED` value; null when the vehicle has no switch
 * @param warning the latest warning text, when the feature raised one
 */
data class CabinAdasSetting(
    val id: String,
    val label: String,
    val enabled: Boolean?,
    val state: CabinAdasState,
    val warning: String? = null,
)

/**
 * Driver attention escalation stage, decided by the compliance policy
 * (`CabinCompliance.attentionStage`, thresholds the OEM sets). The kit
 * shows it and, at Haptic and above, pulses haptics. Sound is the host's:
 * Cabin ships no audio.
 */
typealias CabinAttentionStage = dev.decoupled.cabin.compliance.AttentionStage

/**
 * Cruise control readout.
 *
 * @param setSpeedText set speed in display units, formatted by the host
 * @param gap following gap step, 1 (closest) to [gapMax]; null for plain cruise
 */
data class CabinCruiseState(
    val state: CabinAdasState,
    val setSpeedText: Signal<String>,
    val gap: Int? = null,
    val gapMax: Int = DefaultGapMax,
)

private const val DefaultGapMax = 4

/** One camera the host can show (rear, front, surround, hitch …). */
data class CabinCamera(val id: String, val label: String)

/**
 * Camera chrome state. The picture itself is a Camera2 surface the host
 * owns; Cabin draws the selector and slots around it.
 *
 * @param hitch the selected camera is a hitch / trailer view; the chrome
 *   centers its guidelines slot on the coupling
 */
data class CabinCameraState(
    val cameras: List<CabinCamera>,
    val selectedId: String?,
    val hitch: Boolean = false,
)

/**
 * Parking sensor proximity per zone, front and rear, read left to right.
 * Each level runs 0 (clear) to [levelMax] (closest); null when the zone
 * has no sensor or reports nothing.
 *
 * @param nearestText the nearest distance, formatted by the host, for speech
 */
data class CabinParkingSensorState(
    val front: List<Int?>,
    val rear: List<Int?>,
    val nearestText: Signal<String>,
    val levelMax: Int = DefaultSensorLevelMax,
)

private const val DefaultSensorLevelMax = 3
