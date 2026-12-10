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

package dev.decoupled.cabin.foundation.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CabinVoiceModelsTest {
    @Test
    fun bars_keepAFloorAndPeakInTheMiddle() {
        val quiet = cabinListeningBarHeights(0f)
        assertEquals(CabinListeningBars, quiet.size)
        assertTrue(quiet.all { it == quiet[0] && it > 0f })
        val loud = cabinListeningBarHeights(1f)
        assertEquals(1f, loud[2], 0.0001f)
        assertTrue(loud[0] < loud[1] && loud[1] < loud[2])
        assertEquals(loud[0], loud[4], 0.0001f)
        assertEquals(cabinListeningBarHeights(1f), cabinListeningBarHeights(5f))
    }
}
