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

import dev.decoupled.cabin.compliance.Signal

/** Headlight switch positions, as `HEADLIGHTS_SWITCH` offers them. */
enum class CabinLightMode { Off, Auto, Parking, On }

/**
 * Light switch state. [requested] is the switch the driver set;
 * [actualOn] is what the lamps are doing (`HEADLIGHTS_STATE`), shown
 * separately because Auto can mean either.
 */
data class CabinLightState(
    val requested: CabinLightMode,
    val actualOn: Signal<Boolean>,
    val options: List<CabinLightMode> = CabinLightMode.entries,
)

/** One drive mode the vehicle offers (Comfort, Sport, Eco …). */
data class CabinDriveMode(val id: String, val label: String)

/** Drive modes and the active one; null while unknown. */
data class CabinDriveModeState(
    val modes: List<CabinDriveMode>,
    val selectedId: String?,
)

/**
 * Regenerative braking levels.
 *
 * @param levels labels from weakest to strongest, as the vehicle names them
 * @param selected index into [levels], or null while unknown
 */
data class CabinRegenState(
    val levels: List<String>,
    val selected: Int?,
) {
    init {
        require(selected == null || selected in levels.indices) { "selected out of range" }
    }
}
