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
import org.junit.Test

class CabinProfileModelsTest {
    @Test
    fun initials_firstAndLastWord() {
        assertEquals("AC", cabinInitials("Alex Chen"))
        assertEquals("AL", cabinInitials("  ana maria  lopez "))
        assertEquals("S", cabinInitials("Sam"))
        assertEquals("", cabinInitials("   "))
        assertEquals("\uD835\uDC00", cabinInitials("\uD835\uDC00bc"))
    }
}
