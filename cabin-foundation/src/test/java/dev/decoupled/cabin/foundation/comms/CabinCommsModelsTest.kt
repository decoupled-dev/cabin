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

package dev.decoupled.cabin.foundation.comms

import org.junit.Assert.assertEquals
import org.junit.Test

class CabinCommsModelsTest {
    @Test
    fun callTime_minutesThenHours() {
        assertEquals("0:00", cabinFormatCallTime(0))
        assertEquals("0:07", cabinFormatCallTime(7))
        assertEquals("12:05", cabinFormatCallTime(725))
        assertEquals("1:00:09", cabinFormatCallTime(3609))
        assertEquals("0:00", cabinFormatCallTime(-5))
    }
}
