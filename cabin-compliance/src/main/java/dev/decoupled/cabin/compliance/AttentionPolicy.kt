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

package dev.decoupled.cabin.compliance

/**
 * Driver attention escalation stage: nothing, then a visual alert, then
 * haptics, then sound. Cabin ships no audio; the host plays it at
 * [Audible].
 */
enum class AttentionStage { None, Visual, Haptic, Audible }

/**
 * How long the driver may be inattentive before each stage. The defaults
 * are placeholders, not validated values: an OEM sets them from its own
 * driver monitoring validation (for example against the Euro NCAP driver
 * state monitoring protocol) and passes them to the policy.
 */
data class AttentionThresholds(
    val visualAfterMillis: Long = DEFAULT_VISUAL_MILLIS,
    val hapticAfterMillis: Long = DEFAULT_HAPTIC_MILLIS,
    val audibleAfterMillis: Long = DEFAULT_AUDIBLE_MILLIS,
) {
    init {
        require(visualAfterMillis > 0) { "visualAfterMillis must be positive" }
        require(hapticAfterMillis >= visualAfterMillis) { "haptic must not come before visual" }
        require(audibleAfterMillis >= hapticAfterMillis) { "audible must not come before haptic" }
    }

    companion object {
        const val DEFAULT_VISUAL_MILLIS: Long = 3_000L
        const val DEFAULT_HAPTIC_MILLIS: Long = 6_000L
        const val DEFAULT_AUDIBLE_MILLIS: Long = 9_000L

        @JvmField
        val Default: AttentionThresholds = AttentionThresholds()
    }
}

/**
 * The attention alert policy. Alerts escalate only while the vehicle may
 * be moving: parked and idling never alert. An unknown drive state counts
 * as moving, so a lost signal cannot silence an alert (fail safe). When
 * driver monitoring has no reading (`inattentiveForMillis` null) there is
 * nothing to escalate; the host reports that monitoring is unavailable.
 */
object AttentionPolicy {

    /**
     * @param mode the Restriction Engine's mode now
     * @param inattentiveForMillis how long the driver has been inattentive,
     *   from the host's driver monitoring; 0 or null when attentive or unknown
     */
    @JvmStatic
    @JvmOverloads
    fun stage(
        mode: CabinUiMode,
        inattentiveForMillis: Long?,
        thresholds: AttentionThresholds = AttentionThresholds.Default,
    ): AttentionStage {
        val elapsed = inattentiveForMillis ?: return AttentionStage.None
        if (mode == CabinUiMode.Parked || mode == CabinUiMode.Idling) return AttentionStage.None
        return when {
            elapsed >= thresholds.audibleAfterMillis -> AttentionStage.Audible
            elapsed >= thresholds.hapticAfterMillis -> AttentionStage.Haptic
            elapsed >= thresholds.visualAfterMillis -> AttentionStage.Visual
            else -> AttentionStage.None
        }
    }
}
