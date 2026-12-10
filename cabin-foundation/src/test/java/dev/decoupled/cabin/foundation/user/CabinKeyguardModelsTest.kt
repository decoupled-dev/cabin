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

package dev.decoupled.cabin.foundation.user

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CabinKeyguardModelsTest {

    @Test
    fun pinCells_followKnownLengthOrGrowFromFour() {
        assertEquals(6, CabinKeyguardState(pinLength = 6).pinCells)
        assertEquals(4, CabinKeyguardState(entered = 2).pinCells)
        assertEquals(7, CabinKeyguardState(entered = 7).pinCells)
    }

    @Test
    fun lockedOut_onlyWithSecondsLeft() {
        assertFalse(CabinKeyguardState().lockedOut)
        assertTrue(CabinKeyguardState(lockoutSeconds = 30).lockedOut)
    }

    @Test(expected = IllegalArgumentException::class)
    fun patternCell_rejectsOutOfGrid() {
        CabinKeyguardAction.PatternCell(9)
    }
}
