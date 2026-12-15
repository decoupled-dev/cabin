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

package dev.decoupled.cabin.foundation.bar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CabinBarLayoutTest {

    @Test(expected = IllegalArgumentException::class)
    fun layout_rejectsARepeatedKey() {
        CabinBarLayout(listOf(CabinBarKeys.HOME), emptyList(), listOf(CabinBarKeys.HOME))
    }

    @Test
    fun fromArrays_dropsBlanksAndRepeats() {
        val layout = CabinBarLayout.fromArrays(
            arrayOf(" home ", "", "app_grid"),
            arrayOf("home", CabinBarKeys.dockSlot("maps")),
            arrayOf("volume"),
        )
        assertEquals(listOf("home", "app_grid"), layout.start)
        assertEquals(listOf("dock_slot:maps"), layout.center)
        assertEquals(CabinBarSlot.End, layout.slotOf("volume"))
        assertNull(layout.slotOf("user"))
    }

    @Test
    fun default_placesEveryStandardKeyOnce() {
        val keys = CabinBarSlot.entries.flatMap(CabinBarLayout.Default::keys)
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(CabinBarSlot.Start, CabinBarLayout.Default.slotOf(CabinBarKeys.HOME))
    }
}
