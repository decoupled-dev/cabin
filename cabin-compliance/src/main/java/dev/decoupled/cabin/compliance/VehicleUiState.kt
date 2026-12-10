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
 * Adapter-owned vehicle / UX signals used to derive [CabinUiMode].
 *
 * Cabin does not call Car APIs directly — platform / app adapters map into this
 * model (see docs/compliance/restriction-states.md).
 *
 * @property parkMode `true` when gear/park indicates parked; `null` if unknown
 * @property speedKph vehicle speed in km/h when known
 * @property isDriving adapter hint that the vehicle is in purposeful motion
 * @property uxRestrictions active UX restriction flags from the platform profile
 * @property movingSpeedThresholdKph speeds at or above this count as moving
 * @property maxStringLength the platform's limit on displayed and typed text
 *   while [UxRestriction.LimitStringLength] is active
 *   (`CarUxRestrictions.getMaxRestrictedStringLength()`); null uses
 *   [DEFAULT_MAX_STRING_LENGTH]
 * @property maxContentItems the platform's limit on list items while
 *   [UxRestriction.LimitContent] is active
 *   (`CarUxRestrictions.getMaxCumulativeContentItems()`); null uses
 *   [DEFAULT_MAX_CONTENT_ITEMS]
 */
data class VehicleUiState(
    val parkMode: Boolean? = null,
    val speedKph: Float? = null,
    val isDriving: Boolean? = null,
    val uxRestrictions: Set<UxRestriction> = emptySet(),
    val movingSpeedThresholdKph: Float = DEFAULT_MOVING_SPEED_THRESHOLD_KPH,
    /** Optional fixture label for tests / debugging. */
    val label: String? = null,
    val maxStringLength: Int? = null,
    val maxContentItems: Int? = null,
) {
    override fun toString(): String = label ?: "VehicleUiState"

    companion object {
        const val DEFAULT_MOVING_SPEED_THRESHOLD_KPH: Float = 1.0f

        /** AAOS default `maxRestrictedStringLength` in `car_ux_restrictions_map.xml`. */
        const val DEFAULT_MAX_STRING_LENGTH: Int = 120

        /** AAOS default `maxCumulativeContentItems` in `car_ux_restrictions_map.xml`. */
        const val DEFAULT_MAX_CONTENT_ITEMS: Int = 21

        /** Test / demo helpers aligned with restriction-states fixtures. */
        fun parked(): VehicleUiState =
            VehicleUiState(
                parkMode = true,
                speedKph = 0f,
                isDriving = false,
                label = "Parked",
            )

        fun idling(): VehicleUiState =
            VehicleUiState(
                parkMode = false,
                speedKph = 0f,
                isDriving = false,
                label = "Idling",
            )

        fun moving(speedKph: Float = 40f): VehicleUiState =
            VehicleUiState(
                parkMode = false,
                speedKph = speedKph,
                isDriving = true,
                label = "Moving",
            )

        fun restricted(speedKph: Float = 40f): VehicleUiState =
            VehicleUiState(
                parkMode = false,
                speedKph = speedKph,
                isDriving = true,
                uxRestrictions = setOf(UxRestriction.DistractionOptimized),
                label = "Restricted",
            )

        fun unknown(): VehicleUiState = VehicleUiState(label = "Unknown")
    }
}
