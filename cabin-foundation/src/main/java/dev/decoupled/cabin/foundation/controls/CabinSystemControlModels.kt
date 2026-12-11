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

package dev.decoupled.cabin.foundation.controls

import dev.decoupled.cabin.compliance.CabinInteraction

/** What a volume group carries, for its icon. */
enum class CabinVolumeGroupKind { Media, Navigation, Call, Alert, Voice }

/**
 * One car audio volume group (`CarAudioManager` volume group) as a row.
 *
 * @property level current index, 0..[max]
 */
data class CabinVolumeGroup(
    val id: String,
    val label: String,
    val level: Int,
    val max: Int,
    val kind: CabinVolumeGroupKind = CabinVolumeGroupKind.Media,
    val muted: Boolean = false,
) {
    init {
        require(max > 0) { "max must be positive" }
        require(level in 0..max) { "level must be within 0..max" }
    }
}

sealed interface CabinVolumeAction {
    data class SetLevel(val groupId: String, val level: Int) : CabinVolumeAction
    data class ToggleMute(val groupId: String) : CabinVolumeAction
}

/**
 * Display brightness.
 *
 * @property auto adaptive brightness on or off, or null when the display has none
 */
data class CabinBrightnessState(
    val level: Int,
    val max: Int,
    val auto: Boolean? = null,
) {
    init {
        require(max > 0) { "max must be positive" }
        require(level in 0..max) { "level must be within 0..max" }
    }
}

sealed interface CabinBrightnessAction {
    data class SetLevel(val level: Int) : CabinBrightnessAction
    data object ToggleAuto : CabinBrightnessAction
}

/** Which physical control changed, for the feedback icon. */
enum class CabinHardKeyKind { Volume, Temperature, Fan, DriveMode, Other }

/**
 * Brief confirmation after a physical control changes something, so the
 * hardware and the screen never disagree. The host shows it on each change
 * and hides it after a short delay; Cabin does not time it.
 *
 * @property label what changed ("Media volume", "Driver temperature")
 * @property value the new value, formatted ("12", "21.5°", "Sport")
 * @property fraction position in its range for a level bar, or null for none
 */
data class CabinHardKeyFeedbackState(
    val kind: CabinHardKeyKind,
    val label: String,
    val value: String,
    val fraction: Float? = null,
)

/** What a quick control row does. */
sealed interface CabinQuickControlKind {
    /** A switch; the whole row toggles. */
    data class Toggle(val checked: Boolean) : CabinQuickControlKind

    /** Opens or runs something. */
    data object Action : CabinQuickControlKind

    /** A stepped level, 0..[max]. */
    data class Level(val level: Int, val max: Int) : CabinQuickControlKind {
        init {
            require(max > 0) { "max must be positive" }
            require(level in 0..max) { "level must be within 0..max" }
        }
    }
}

/**
 * One quick control row in the style of car-qc-lib (`QCRow`). Each row
 * declares its own [interaction], so the Restriction Engine gates rows one
 * by one.
 */
data class CabinQuickControl(
    val id: String,
    val title: String,
    val kind: CabinQuickControlKind,
    val interaction: CabinInteraction,
    val subtitle: String? = null,
)

sealed interface CabinQuickControlAction {
    data class Toggle(val id: String, val checked: Boolean) : CabinQuickControlAction
    data class Activate(val id: String) : CabinQuickControlAction
    data class SetLevel(val id: String, val level: Int) : CabinQuickControlAction
}

/** What the power menu offers. The host performs each and asks no more. */
enum class CabinPowerOption { ScreenOff, Restart, PowerOff }

/** Where a software update is. */
enum class CabinUpdatePhase { Downloading, ReadyToInstall, Installing, Done, Failed }

/**
 * A software update, from download to the "what changed" card.
 *
 * @param percent progress in [CabinUpdatePhase.Downloading] and
 *   [CabinUpdatePhase.Installing]
 * @param changes plain-language "what changed" lines for [CabinUpdatePhase.Done]
 * @param carriedOver settings kept across the update, for [CabinUpdatePhase.Done]
 */
data class CabinUpdateState(
    val phase: CabinUpdatePhase,
    val versionText: String,
    val percent: Int? = null,
    val changes: List<String> = emptyList(),
    val carriedOver: List<String> = emptyList(),
)
