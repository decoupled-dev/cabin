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

package dev.decoupled.cabin.foundation.kit

import org.junit.Assert.assertEquals
import org.junit.Test

class CabinAlphaJumpTest {
    @Test
    fun bucketsByFirstLetterInListOrder() {
        val labels = listOf("2 Cellos", "Adele", "alt-J", "Beck", "Björk", "Émilie", "Zaz")
        val buckets = cabinAlphaBuckets(labels)
        assertEquals(listOf("#", "A", "B", "É", "Z"), buckets.map { it.label })
        assertEquals(listOf(0, 1, 3, 5, 6), buckets.map { it.firstIndex })
    }

    @Test
    fun emptyAndBlankLabelsGoToOther() {
        assertEquals(listOf(CabinAlphaBucket("#", 0)), cabinAlphaBuckets(listOf("", "  ")))
        assertEquals(emptyList<CabinAlphaBucket>(), cabinAlphaBuckets(emptyList()))
    }
}
