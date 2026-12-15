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

package dev.decoupled.cabin.views.compliance

import android.view.View
import dev.decoupled.cabin.compliance.AttentionStage
import dev.decoupled.cabin.compliance.AttentionThresholds
import dev.decoupled.cabin.compliance.CabinCompliance
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.CabinRestrictionEngine
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.views.R

/**
 * Views host that holds Restriction Engine policy + current [VehicleUiState].
 *
 * Widgets declare [CabinInteraction]s and query this host — they must not
 * embed driving/UX if/else trees (ADR 0004).
 *
 * Kit views (`dev.decoupled.cabin.views.kit`) take a host through their own
 * `setCompliance`, or else use the nearest one [install]ed on an ancestor.
 * With no host at all they fail closed: every interaction is blocked.
 */
class CabinComplianceHost(
    policy: CabinCompliance = CabinRestrictionEngine.Default,
    initialState: VehicleUiState = VehicleUiState.unknown(),
) {
    var policy: CabinCompliance = policy
        private set

    var state: VehicleUiState = initialState
        private set

    private val listeners = mutableListOf<() -> Unit>()

    /** Replace the Restriction Engine implementation. */
    fun attach(policy: CabinCompliance) {
        this.policy = policy
        notifyChanged()
    }

    /** Push adapter-owned vehicle / UX signals. */
    fun updateState(state: VehicleUiState) {
        this.state = state
        notifyChanged()
    }

    fun disposition(interaction: CabinInteraction): GateDisposition =
        policy.disposition(interaction, state)

    fun allows(interaction: CabinInteraction): Boolean =
        policy.allows(interaction, state)

    fun touchTargetMinDp(): Int = policy.touchTargetMinDp(state)

    /** Longest text a widget may show or accept now, or null for no limit. */
    fun maxStringLength(): Int? = policy.maxStringLength(state)

    /** Most items a list may show now, or null for no limit. */
    fun maxContentItems(): Int? = policy.maxContentItems(state)

    /** Whether message text may show now (`NO_TEXT_MESSAGE`; parked only). */
    fun allowsMessageText(): Boolean = policy.allowsMessageText(state)

    /** Whether a dial pad may show now (`NO_DIALPAD`). */
    fun allowsDialpad(): Boolean = policy.allowsDialpad(state)

    /** Driver attention escalation stage now; see `CabinCompliance.attentionStage`. */
    @JvmOverloads
    fun attentionStage(
        inattentiveForMillis: Long?,
        thresholds: AttentionThresholds = AttentionThresholds.Default,
    ): AttentionStage = policy.attentionStage(state, inattentiveForMillis, thresholds)

    fun addOnChangeListener(listener: () -> Unit) {
        listeners += listener
    }

    fun removeOnChangeListener(listener: () -> Unit) {
        listeners -= listener
    }

    private fun notifyChanged() {
        // Copy to avoid ConcurrentModification if a listener detaches.
        listeners.toList().forEach { it.invoke() }
    }

    companion object {
        /**
         * Makes [host] the compliance host for [root] and every kit view
         * below it that has no host of its own. Pass null to remove it.
         * Kit views look the host up when they attach to a window.
         */
        @JvmStatic
        fun install(root: View, host: CabinComplianceHost?) {
            root.setTag(R.id.cabin_compliance_host, host)
        }

        /** The host [install]ed on [view] or its nearest ancestor, or null. */
        @JvmStatic
        fun nearest(view: View): CabinComplianceHost? {
            var current: View? = view
            while (current != null) {
                (current.getTag(R.id.cabin_compliance_host) as? CabinComplianceHost)?.let { return it }
                current = current.parent as? View
            }
            return null
        }
    }
}
