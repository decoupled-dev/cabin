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

/**
 * One adjustable axis backed by a `_POS` and `_MOVE` property pair (seat
 * fore-aft, window, mirror tilt …).
 *
 * @param position current position in percent of travel, or null when the
 *   vehicle reports none
 * @param decreaseDescription spoken name of the decrease button
 * @param increaseDescription spoken name of the increase button
 */
data class CabinPositionAxis(
    val id: String,
    val label: String,
    val decreaseDescription: String,
    val increaseDescription: String,
    val position: Signal<Int>? = null,
)

/**
 * Jog actions. The host writes the `_MOVE` property on [Start] and clears
 * it on [Stop]; the kit always pairs them, including when the gate closes
 * mid-press.
 */
sealed interface CabinPositionAction {
    val axisId: String

    data class Start(override val axisId: String, val increase: Boolean) : CabinPositionAction

    data class Stop(override val axisId: String) : CabinPositionAction
}

/** One window and how far it is open, in percent. */
data class CabinWindow(val id: String, val label: String, val openPercent: Signal<Int>)

/** Which side mirror the jog pad moves. */
enum class CabinMirrorSide { Left, Right }

/** Side mirror state. */
data class CabinMirrorState(
    val selected: CabinMirrorSide,
    val folded: Signal<Boolean>,
)

/** What the driver did on the mirror control. */
sealed interface CabinMirrorAction {
    data class Select(val side: CabinMirrorSide) : CabinMirrorAction

    data object ToggleFold : CabinMirrorAction

    /** Tilt or turn the selected mirror; axis ids are "tilt" and "turn". */
    data class Move(val action: CabinPositionAction) : CabinMirrorAction
}

/** Seat memory presets: [slots] buttons, [active] the last recalled one. */
data class CabinSeatMemoryState(val slots: Int = 3, val active: Int? = null) {
    init {
        require(slots >= 1) { "slots must be at least 1" }
    }
}

/** Seat memory actions; slots count from 1. */
sealed interface CabinSeatMemoryAction {
    data class Recall(val slot: Int) : CabinSeatMemoryAction

    data class Save(val slot: Int) : CabinSeatMemoryAction
}

/**
 * Wiper settings; null hides a setting the vehicle lacks. Wiping itself
 * stays on the stalk.
 */
data class CabinWiperSettingsState(
    val autoWipers: Boolean? = null,
    val rearWithReverse: Boolean? = null,
    val serviceMode: Boolean? = null,
)

/** Wiper setting changes. */
sealed interface CabinWiperSettingsAction {
    data class SetAuto(val on: Boolean) : CabinWiperSettingsAction

    data class SetRearWithReverse(val on: Boolean) : CabinWiperSettingsAction

    /** Parks the wipers up for blade changes; parked only. */
    data class SetServiceMode(val on: Boolean) : CabinWiperSettingsAction
}

/**
 * Valet mode: what it limits and whether it is on.
 *
 * @param limits plain-language limits the host applies ("Glovebox locked")
 */
data class CabinValetState(val active: Boolean, val limits: List<String>)

/** What the valet flow asks the host to do. Turning it off is the host's PIN check. */
sealed interface CabinValetAction {
    data object Enable : CabinValetAction
    data object RequestDisable : CabinValetAction
}
