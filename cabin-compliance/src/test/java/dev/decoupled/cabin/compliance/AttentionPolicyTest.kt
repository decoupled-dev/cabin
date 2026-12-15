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

import org.junit.Assert.assertEquals
import org.junit.Test

class AttentionPolicyTest {

    private val engine = CabinRestrictionEngine.Default

    @Test
    fun escalatesWhileMovingAtEachThreshold() {
        val moving = VehicleUiState.moving()
        assertEquals(AttentionStage.None, engine.attentionStage(moving, 2_999L))
        assertEquals(AttentionStage.Visual, engine.attentionStage(moving, 3_000L))
        assertEquals(AttentionStage.Haptic, engine.attentionStage(moving, 6_000L))
        assertEquals(AttentionStage.Audible, engine.attentionStage(moving, 60_000L))
    }

    @Test
    fun parkedAndIdlingNeverAlert_unknownStateStillDoes() {
        assertEquals(AttentionStage.None, engine.attentionStage(VehicleUiState.parked(), 60_000L))
        assertEquals(AttentionStage.Audible, engine.attentionStage(VehicleUiState.unknown(), 60_000L))
    }

    @Test
    fun noMonitoringReadingMeansNoStage() {
        assertEquals(AttentionStage.None, engine.attentionStage(VehicleUiState.moving(), null))
    }

    @Test
    fun oemThresholdsApply() {
        val oem = AttentionThresholds(
            visualAfterMillis = 1_000L,
            hapticAfterMillis = 1_500L,
            audibleAfterMillis = 2_000L,
        )
        assertEquals(AttentionStage.Haptic, engine.attentionStage(VehicleUiState.moving(), 1_600L, oem))
    }

    @Test(expected = IllegalArgumentException::class)
    fun thresholdsMustEscalateInOrder() {
        AttentionThresholds(visualAfterMillis = 5_000L, hapticAfterMillis = 4_000L)
    }
}
