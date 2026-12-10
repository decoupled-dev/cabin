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

package dev.decoupled.cabin.compose.kit

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinScheduleAction
import dev.decoupled.cabin.foundation.ev.CabinScheduleWindow
import dev.decoupled.cabin.foundation.hvac.CabinPreconditionAction
import dev.decoupled.cabin.foundation.hvac.CabinPreconditionState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

/** Date-time picker, charging schedule and preconditioning. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS-w1920dp-h720dp")
class CabinScheduleKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    @Test
    fun formatDays_namesRunsListsAndEveryDay() {
        assertEquals("Mon–Fri", formatDays(weekdays, Locale.US, "Every day"))
        assertEquals("Mon, Wed", formatDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), Locale.US, "Every day"))
        assertEquals("Every day", formatDays(DayOfWeek.entries.toSet(), Locale.US, "Every day"))
    }

    @Test
    fun parked_scheduleAndPreconditionAct() {
        val events = mutableListOf<Any>()
        val today = LocalDate.of(2026, 12, 10)
        var picked: LocalDateTime? = null
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                Column {
                    CabinDateTimePicker(
                        LocalDateTime.of(today, LocalTime.of(8, 0)),
                        { picked = it },
                        CabinInteraction.ParkedOnly,
                        today = today,
                    )
                    CabinChargingSchedule(
                        listOf(CabinScheduleWindow("night", weekdays, 23 * 60, 6 * 60, enabled = true)),
                        { events += it },
                    )
                }
            }
        }
        composeRule.onNodeWithText("Today").assertExists()
        composeRule.onNodeWithContentDescription("Next day").performClick()
        assertEquals(LocalDateTime.of(today.plusDays(1), LocalTime.of(8, 0)), picked)
        composeRule.onNodeWithText("Add schedule").performClick()
        assertEquals(listOf<Any>(CabinScheduleAction.Add), events)
    }

    @Test
    fun parked_preconditionTogglesADay() {
        val events = mutableListOf<CabinPreconditionAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinPreconditionScheduler(
                    CabinPreconditionState(enabled = false, readyByMinute = 7 * 60 + 30, days = weekdays),
                    { events += it },
                )
            }
        }
        composeRule.onNodeWithText("Sat").performClick()
        assertEquals(listOf(CabinPreconditionAction.ToggleDay(DayOfWeek.SATURDAY)), events)
    }

    @Test
    fun moving_holdsSchedules() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinChargingSchedule(emptyList(), {})
            }
        }
        composeRule.onNodeWithText("Add schedule").assertIsNotEnabled()
    }
}
