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

import dev.decoupled.cabin.compliance.car.CarUxRestrictionsMapping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** LIMIT_STRING_LENGTH and LIMIT_CONTENT: the limits the engine reports to widgets. */
class UxLimitsTest {
    private val engine = CabinRestrictionEngine()

    @Test
    fun noFlag_noLimit() {
        val state = VehicleUiState.moving().copy(maxStringLength = 10, maxContentItems = 5)
        assertNull(engine.maxStringLength(state))
        assertNull(engine.maxContentItems(state))
    }

    @Test
    fun flag_usesPlatformValueElseAaosDefault() {
        val flags = setOf(UxRestriction.LimitStringLength, UxRestriction.LimitContent)
        val given = VehicleUiState.restricted().copy(
            uxRestrictions = flags,
            maxStringLength = 40,
            maxContentItems = 8,
        )
        assertEquals(40, engine.maxStringLength(given))
        assertEquals(8, engine.maxContentItems(given))
        val defaults = VehicleUiState.restricted().copy(uxRestrictions = flags)
        assertEquals(VehicleUiState.DEFAULT_MAX_STRING_LENGTH, engine.maxStringLength(defaults))
        assertEquals(VehicleUiState.DEFAULT_MAX_CONTENT_ITEMS, engine.maxContentItems(defaults))
    }

    @Test
    fun mapping_carriesFlagsAndValues() {
        val state = CarUxRestrictionsMapping.toVehicleUiState(
            requiresDistractionOptimization = true,
            activeRestrictions = CarUxRestrictionsMapping.UX_RESTRICTIONS_LIMIT_STRING_LENGTH or
                CarUxRestrictionsMapping.UX_RESTRICTIONS_LIMIT_CONTENT or
                CarUxRestrictionsMapping.UX_RESTRICTIONS_NO_DIALPAD,
            maxStringLength = 60,
            maxContentItems = 12,
        )
        assertTrue(UxRestriction.LimitContent in state.uxRestrictions)
        assertTrue(UxRestriction.NoDialpad in state.uxRestrictions)
        assertEquals(60, engine.maxStringLength(state))
        assertEquals(12, engine.maxContentItems(state))
    }

    @Test
    fun messageText_parkedOnlyAndNeverUnderNoTextMessage() {
        assertTrue(engine.allowsMessageText(VehicleUiState.parked()))
        assertFalse(engine.allowsMessageText(VehicleUiState.moving()))
        assertFalse(engine.allowsMessageText(VehicleUiState.unknown()))
        val flagged = VehicleUiState.parked().copy(uxRestrictions = setOf(UxRestriction.NoTextMessage))
        assertFalse(engine.allowsMessageText(flagged))
        val mapped = CarUxRestrictionsMapping.toVehicleUiState(
            requiresDistractionOptimization = false,
            activeRestrictions = CarUxRestrictionsMapping.UX_RESTRICTIONS_NO_TEXT_MESSAGE,
        )
        assertTrue(UxRestriction.NoTextMessage in mapped.uxRestrictions)
    }

    @Test
    fun allowsDialpad_followsNoDialpadOnly() {
        val engine = CabinRestrictionEngine()
        assertTrue(engine.allowsDialpad(VehicleUiState.parked()))
        assertTrue(engine.allowsDialpad(VehicleUiState.moving()))
        val restricted = VehicleUiState.parked().copy(uxRestrictions = setOf(UxRestriction.NoDialpad))
        assertFalse(engine.allowsDialpad(restricted))
    }
}
