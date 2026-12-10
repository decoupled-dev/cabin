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

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinScheduleAction
import dev.decoupled.cabin.foundation.ev.CabinScheduleWindow
import dev.decoupled.cabin.foundation.hvac.CabinPreconditionAction
import dev.decoupled.cabin.foundation.hvac.CabinPreconditionState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Date and time for schedules: a day picker over the next [days] days
 * from [today], then a [CabinTimePicker]. Times are wall-clock local.
 */
@Composable
fun CabinDateTimePicker(
    dateTime: LocalDateTime,
    onChange: (LocalDateTime) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    today: LocalDate = remember { LocalDate.now() },
    days: Int = DefaultPickerDays,
    is24Hour: Boolean = true,
) {
    val locale = cabinLocale()
    val todayLabel = stringResource(R.string.cabin_kit_datetime_today)
    val dates = remember(today, days) { (0 until days).map { today.plusDays(it.toLong()) } }
    val labels = remember(dates, locale, todayLabel) {
        val format = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale)
        dates.map { if (it == today) todayLabel else it.format(format) }
    }
    val index = dates.indexOf(dateTime.toLocalDate()).coerceAtLeast(0)
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinPicker(
            items = labels,
            selectedIndex = index,
            onSelect = { onChange(LocalDateTime.of(dates[it], dateTime.toLocalTime())) },
            interaction = interaction,
            previousDescription = stringResource(R.string.cabin_kit_datetime_day_previous),
            nextDescription = stringResource(R.string.cabin_kit_datetime_day_next),
        )
        CabinTimePicker(
            hour = dateTime.hour,
            minute = dateTime.minute,
            onTimeChange = { h, m -> onChange(dateTime.withHour(h).withMinute(m)) },
            interaction = interaction,
            is24Hour = is24Hour,
        )
    }
}

/**
 * Charging schedule: each window as a switch row ("Mon–Fri · 23:00–06:00"),
 * opening the host's editor on tap, and an Add action. `ParkedOnly`.
 */
@Composable
fun CabinChargingSchedule(
    windows: List<CabinScheduleWindow>,
    onAction: (CabinScheduleAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = cabinLocale()
    val everyDay = stringResource(R.string.cabin_kit_schedule_every_day)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        windows.forEach { window ->
            val days = formatDays(window.days, locale, everyDay)
            val start = formatMinute(window.startMinute, locale)
            val text = window.endMinute?.let {
                stringResource(R.string.cabin_kit_schedule_window, days, start, formatMinute(it, locale))
            } ?: stringResource(R.string.cabin_kit_schedule_until_full, days, start)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CabinListItem(
                    headline = text,
                    onClick = { onAction(CabinScheduleAction.Edit(window.id)) },
                    interaction = CabinInteraction.ParkedOnly,
                    modifier = Modifier.weight(1f),
                )
                CabinSwitch(
                    checked = window.enabled,
                    onCheckedChange = { onAction(CabinScheduleAction.SetEnabled(window.id, it)) },
                    interaction = CabinInteraction.ParkedOnly,
                    contentDescription = text,
                )
            }
        }
        CabinButton({ onAction(CabinScheduleAction.Add) }, CabinInteraction.ParkedOnly) {
            CabinLabel(stringResource(R.string.cabin_kit_schedule_add))
        }
    }
}

/**
 * Preconditioning: on/off, the ready-by time and the days it repeats.
 * `ParkedOnly`.
 */
@Composable
fun CabinPreconditionScheduler(
    state: CabinPreconditionState,
    onAction: (CabinPreconditionAction) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
) {
    val locale = cabinLocale()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        CabinSwitchRow(
            stringResource(R.string.cabin_kit_precondition_title),
            state.enabled,
            { onAction(CabinPreconditionAction.SetEnabled(it)) },
            CabinInteraction.ParkedOnly,
            supporting = state.targetText?.let { stringResource(R.string.cabin_kit_precondition_target, it) },
        )
        FieldLabel(stringResource(R.string.cabin_kit_precondition_ready_by))
        CabinTimePicker(
            hour = state.readyByMinute / MinutesPerHour,
            minute = state.readyByMinute % MinutesPerHour,
            onTimeChange = { h, m -> onAction(CabinPreconditionAction.SetReadyBy(h * MinutesPerHour + m)) },
            interaction = CabinInteraction.ParkedOnly,
            is24Hour = is24Hour,
        )
        FieldLabel(stringResource(R.string.cabin_kit_precondition_days))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
            weekOrder(locale).forEach { day ->
                CabinChip(
                    label = day.getDisplayName(TextStyle.SHORT, locale),
                    selected = day in state.days,
                    onSelectedChange = { onAction(CabinPreconditionAction.ToggleDay(day)) },
                    interaction = CabinInteraction.ParkedOnly,
                )
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    val look = CabinTheme.look
    Text(text, style = look.type.label, color = look.colors.onSurfaceVariant)
}

@Composable
private fun cabinLocale(): Locale = LocalConfiguration.current.locales[0]

private fun weekOrder(locale: Locale): List<DayOfWeek> {
    val first = WeekFields.of(locale).firstDayOfWeek
    return (0L until DaysPerWeek).map { first.plus(it) }
}

/** "Every day", a run such as "Mon–Fri", or a list such as "Mon, Wed". */
internal fun formatDays(days: Set<DayOfWeek>, locale: Locale, everyDay: String): String {
    if (days.size == DaysPerWeek.toInt()) return everyDay
    val ordered = weekOrder(locale).filter { it in days }
    val name = { d: DayOfWeek -> d.getDisplayName(TextStyle.SHORT, locale) }
    val order = weekOrder(locale)
    val contiguous = ordered.size > 2 &&
        ordered.zipWithNext().all { (a, b) -> order.indexOf(b) == order.indexOf(a) + 1 }
    if (contiguous) return "${name(ordered.first())}–${name(ordered.last())}"
    return ordered.joinToString(", ", transform = name)
}

internal fun formatMinute(minute: Int, locale: Locale): String =
    LocalTime.of(minute / MinutesPerHour % HoursPerDay, minute % MinutesPerHour)
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))

private const val DefaultPickerDays = 14
private const val DaysPerWeek = 7L
private const val MinutesPerHour = 60
private const val HoursPerDay = 24
