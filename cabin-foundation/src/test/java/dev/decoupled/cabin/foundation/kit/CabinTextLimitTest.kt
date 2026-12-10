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
import org.junit.Assert.assertSame
import org.junit.Test

class CabinTextLimitTest {
    @Test
    fun unchangedWithinLimitOrWithoutOne() {
        val text = "Navigation"
        assertSame(text, cabinLimitText(text, null))
        assertSame(text, cabinLimitText(text, 10))
    }

    @Test
    fun cutsWithEllipsisToTheLimit() {
        val cut = cabinLimitText("Bluetooth audio", 6).toString()
        assertEquals("Bluet…", cut)
        assertEquals(6, cut.length)
        assertEquals("", cabinLimitText("abc", 0))
    }

    @Test
    fun keepsSurrogatePairsWhole() {
        val text = "ab🚗cd" // car emoji between letters
        assertEquals("ab…", cabinLimitText(text, 4).toString())
    }
}
