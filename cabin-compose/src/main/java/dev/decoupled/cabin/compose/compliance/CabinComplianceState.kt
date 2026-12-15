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

package dev.decoupled.cabin.compose.compliance

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.decoupled.cabin.compliance.AttentionStage
import dev.decoupled.cabin.compliance.AttentionThresholds
import dev.decoupled.cabin.compliance.CabinCompliance
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.CabinRestrictionEngine
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compliance.VehicleUiState

/**
 * Compose-side Restriction Engine host state.
 *
 * Widgets query [disposition] — they must not embed driving/UX if/else trees
 * (ADR 0004). Mirrors Views [dev.decoupled.cabin.views.compliance.CabinComplianceHost]
 * meaning without depending on cabin-views.
 */
@Immutable
data class CabinComplianceState(
    val policy: CabinCompliance = CabinRestrictionEngine.Default,
    val vehicleState: VehicleUiState = VehicleUiState.unknown(),
) {
    fun disposition(interaction: CabinInteraction): GateDisposition =
        policy.disposition(interaction, vehicleState)

    fun allows(interaction: CabinInteraction): Boolean =
        policy.allows(interaction, vehicleState)

    fun touchTargetMinDp(): Int = policy.touchTargetMinDp(vehicleState)

    /** Longest text a widget may show or accept now, or null for no limit. */
    fun maxStringLength(): Int? = policy.maxStringLength(vehicleState)

    /** Most items a list may show now, or null for no limit. */
    fun maxContentItems(): Int? = policy.maxContentItems(vehicleState)

    /** Whether message text may show now (`NO_TEXT_MESSAGE`; parked only). */
    fun allowsMessageText(): Boolean = policy.allowsMessageText(vehicleState)

    /** Whether a dial pad may show now (`NO_DIALPAD`). */
    fun allowsDialpad(): Boolean = policy.allowsDialpad(vehicleState)

    /** Driver attention escalation stage now; see `CabinCompliance.attentionStage`. */
    fun attentionStage(
        inattentiveForMillis: Long?,
        thresholds: AttentionThresholds = AttentionThresholds.Default,
    ): AttentionStage = policy.attentionStage(vehicleState, inattentiveForMillis, thresholds)

    companion object {
        /**
         * Sentinel used when [LocalCabinComplianceState] is absent.
         * All activating interactions resolve to [GateDisposition.Block]
         * (fail-closed — same contract as a null Views host).
         */
        val Absent: CabinComplianceState = CabinComplianceState(
            policy = FailClosedCompliance,
            vehicleState = VehicleUiState.unknown(),
        )
    }
}

/**
 * Fail-closed policy: every interaction is [GateDisposition.Block].
 * Used when product chrome forgot to provide compliance via [CabinTheme].
 */
private object FailClosedCompliance : CabinCompliance {
    override fun uiMode(state: VehicleUiState) =
        CabinRestrictionEngine.Default.uiMode(state)

    override fun allows(interaction: CabinInteraction, state: VehicleUiState): Boolean = false

    override fun disposition(
        interaction: CabinInteraction,
        state: VehicleUiState,
    ): GateDisposition = GateDisposition.Block

    override fun touchTargetMinDp(state: VehicleUiState): Int =
        CabinRestrictionEngine.Default.touchTargetMinDp(state)

    // Fail closed: with no host, the platform's default limits apply.
    override fun maxStringLength(state: VehicleUiState): Int = VehicleUiState.DEFAULT_MAX_STRING_LENGTH

    override fun maxContentItems(state: VehicleUiState): Int = VehicleUiState.DEFAULT_MAX_CONTENT_ITEMS
}

/**
 * Provided by [dev.decoupled.cabin.compose.theme.CabinTheme].
 * Default [CabinComplianceState.Absent] is fail-closed.
 */
val LocalCabinComplianceState = staticCompositionLocalOf {
    CabinComplianceState.Absent
}

/** Resolve gate for [interaction]; missing local → Block. */
fun dispositionOf(
    compliance: CabinComplianceState?,
    interaction: CabinInteraction,
): GateDisposition {
    val host = compliance ?: return GateDisposition.Block
    return host.disposition(interaction)
}
