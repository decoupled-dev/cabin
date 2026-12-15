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
 * Restriction Engine / compliance policy surface.
 *
 * No Compose or Views widget dependencies. Chrome queries this API instead of
 * embedding OEM if/else trees (ADR 0004).
 */
interface CabinCompliance {
    /** Map adapter signals to a [CabinUiMode]. */
    fun uiMode(state: VehicleUiState): CabinUiMode

    /**
     * `true` when the interaction may activate ([GateDisposition.Allow]).
     * Substitute and Block both return `false`.
     */
    fun allows(interaction: CabinInteraction, state: VehicleUiState): Boolean

    /** Allow / substitute / block for the interaction under [state]. */
    fun disposition(interaction: CabinInteraction, state: VehicleUiState): GateDisposition

    /**
     * Baseline minimum touch target in dp from cabin-tokens.
     * Programs may tighten via policy overlays later.
     */
    fun touchTargetMinDp(state: VehicleUiState): Int

    /**
     * Longest text a widget may show or accept now, or null for no limit.
     * Non-null while [UxRestriction.LimitStringLength] is active.
     */
    fun maxStringLength(state: VehicleUiState): Int? =
        if (UxRestriction.LimitStringLength in state.uxRestrictions) {
            state.maxStringLength ?: VehicleUiState.DEFAULT_MAX_STRING_LENGTH
        } else {
            null
        }

    /**
     * Whether message text (a body or preview) may show now. False while
     * [UxRestriction.NoTextMessage] is active, and whenever
     * [CabinInteraction.ParkedOnly] is not allowed: message text is parked
     * content, so this fails closed. Sender names and read-aloud stay.
     */
    fun allowsMessageText(state: VehicleUiState): Boolean =
        UxRestriction.NoTextMessage !in state.uxRestrictions &&
            disposition(CabinInteraction.ParkedOnly, state) == GateDisposition.Allow

    /**
     * Whether a dial pad for entering a number may show now: false while
     * [UxRestriction.NoDialpad] is active. The dial pad's own interaction
     * gate still applies on top.
     */
    fun allowsDialpad(state: VehicleUiState): Boolean = UxRestriction.NoDialpad !in state.uxRestrictions

    /**
     * Most items a list may show now, or null for no limit. Non-null while
     * [UxRestriction.LimitContent] is active.
     */
    fun maxContentItems(state: VehicleUiState): Int? =
        if (UxRestriction.LimitContent in state.uxRestrictions) {
            state.maxContentItems ?: VehicleUiState.DEFAULT_MAX_CONTENT_ITEMS
        } else {
            null
        }

    /**
     * Driver attention escalation stage now ([AttentionPolicy]): none while
     * parked or idling, and in an unknown drive state treated as moving.
     *
     * @param inattentiveForMillis from the host's driver monitoring; null when it has no reading
     */
    fun attentionStage(
        state: VehicleUiState,
        inattentiveForMillis: Long?,
        thresholds: AttentionThresholds = AttentionThresholds.Default,
    ): AttentionStage = AttentionPolicy.stage(uiMode(state), inattentiveForMillis, thresholds)
}
