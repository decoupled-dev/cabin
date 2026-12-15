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

package dev.decoupled.cabin.car

import android.media.AudioAttributes
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind

/**
 * Car audio volume groups as [CabinVolumeGroup] rows.
 *
 * Reading and setting a group's volume is system API
 * (`CAR_CONTROL_AUDIO_VOLUME`), which the public car library does not
 * expose. The privileged host reads the values and passes them to
 * [group]; [CarVolumeEvents] tells it when to read again.
 */
object CabinCarAudio {

    /**
     * The kind of a group from the audio usages it carries: media, then
     * calls, navigation, the assistant, and alerts; media when none match.
     */
    @JvmStatic
    fun kindOf(usages: IntArray): CabinVolumeGroupKind = when {
        AudioAttributes.USAGE_MEDIA in usages -> CabinVolumeGroupKind.Media
        usages.any { it in CallUsages } -> CabinVolumeGroupKind.Call
        AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE in usages -> CabinVolumeGroupKind.Navigation
        AudioAttributes.USAGE_ASSISTANT in usages -> CabinVolumeGroupKind.Voice
        usages.any { it in AlertUsages } -> CabinVolumeGroupKind.Alert
        else -> CabinVolumeGroupKind.Media
    }

    /**
     * One group as a row, or null when [max] is not positive (the group
     * cannot be shown as a level).
     *
     * @param groupId the car audio volume group ID
     * @param label the localized group name
     * @param level the current gain index, clamped to 0..[max]
     */
    @JvmStatic
    fun group(groupId: Int, label: String, level: Int, max: Int, muted: Boolean, usages: IntArray): CabinVolumeGroup? {
        if (max <= 0) return null
        return CabinVolumeGroup(
            id = groupId.toString(),
            label = label,
            level = level.coerceIn(0, max),
            max = max,
            kind = kindOf(usages),
            muted = muted,
        )
    }

    private val CallUsages = setOf(
        AudioAttributes.USAGE_VOICE_COMMUNICATION,
        AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING,
        AudioAttributes.USAGE_NOTIFICATION_RINGTONE,
    )
    private val AlertUsages = setOf(
        AudioAttributes.USAGE_ALARM,
        AudioAttributes.USAGE_NOTIFICATION,
        AudioAttributes.USAGE_NOTIFICATION_EVENT,
        AudioAttributes.USAGE_ASSISTANCE_SONIFICATION,
    )
}
