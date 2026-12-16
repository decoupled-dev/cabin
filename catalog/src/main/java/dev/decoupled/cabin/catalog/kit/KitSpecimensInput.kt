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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinDateTimePicker
import dev.decoupled.cabin.compose.kit.CabinDialPad
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinNumericKeypad
import dev.decoupled.cabin.compose.kit.CabinPicker
import dev.decoupled.cabin.compose.kit.CabinPinField
import dev.decoupled.cabin.compose.kit.CabinSearchField
import dev.decoupled.cabin.compose.kit.CabinSlider
import dev.decoupled.cabin.compose.kit.CabinStepper
import dev.decoupled.cabin.compose.kit.CabinTextField
import dev.decoupled.cabin.compose.kit.CabinTimePicker
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.kit.CabinDialPadView
import dev.decoupled.cabin.views.kit.CabinNumericKeypadView
import dev.decoupled.cabin.views.kit.CabinPinFieldView
import dev.decoupled.cabin.views.kit.CabinSearchFieldView
import dev.decoupled.cabin.views.kit.CabinSliderView
import dev.decoupled.cabin.views.kit.CabinStepperView
import dev.decoupled.cabin.views.kit.CabinTextFieldView
import java.time.LocalDate
import java.time.LocalDateTime

private const val VolumeStart = 0.6f
private const val BrightnessStart = 0.4f
private const val PinLength = 4
private val Cabins = listOf("Driver", "Passenger", "Rear left", "Rear right")

private fun percent(v: Float) = "${(v * 100).toInt()}%"
private fun celsius(tenths: Int) = "${tenths / 10}.${tenths % 10}°"

/** Specimens for the "Input" catalog section. */
internal fun inputSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinSlider", views = ::sliderViews) {
        var volume by remember { mutableFloatStateOf(VolumeStart) }
        var brightness by remember { mutableFloatStateOf(BrightnessStart) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSlider(volume, { volume = it }, CabinInteraction.MediaTransport, "Volume", icon = CabinIcons.Volume, valueText = percent(volume))
            CabinSlider(brightness, { brightness = it }, CabinInteraction.VehicleAdjust, "Brightness", steps = 9, icon = CabinIcons.Sun, valueText = percent(brightness))
        }
    },
    KitSpecimen("CabinStepper", views = ::stepperViews) {
        var temp by remember { mutableIntStateOf(215) }
        CabinStepper(
            value = celsius(temp),
            onDecrement = { temp -= 5 },
            onIncrement = { temp += 5 },
            interaction = CabinInteraction.HvacQuick,
            decrementDescription = "Cooler",
            incrementDescription = "Warmer",
        )
    },
    KitSpecimen("CabinTextField", views = ::textFieldViews) {
        var name by remember { mutableStateOf("Home") }
        var note by remember { mutableStateOf("") }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinTextField(name, { name = it }, CabinInteraction.OpenKeyboard, label = "Place name", maxLength = 24)
            CabinTextField(note, { note = it }, CabinInteraction.OpenKeyboard, label = "Note", placeholder = "Gate code, parking level", onVoiceRequest = {})
        }
    },
    KitSpecimen("CabinSearchField", views = ::searchFieldViews) {
        var query by remember { mutableStateOf("") }
        var filled by remember { mutableStateOf("Charging near") }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSearchField(query, { query = it }, onSearch = {}, interaction = CabinInteraction.OpenKeyboard, onVoiceRequest = {})
            CabinSearchField(filled, { filled = it }, onSearch = {}, interaction = CabinInteraction.OpenKeyboard, onVoiceRequest = {})
        }
    },
    KitSpecimen("CabinPinField", width = KitSpecimenSize.Narrow, views = ::pinFieldViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinPinField(length = PinLength, filled = 0)
            CabinPinField(length = PinLength, filled = 2)
            CabinPinField(length = PinLength, filled = PinLength, error = true)
        }
    },
    KitSpecimen("CabinNumericKeypad", width = KitSpecimenSize.Narrow, views = ::numericKeypadViews) {
        var filled by remember { mutableIntStateOf(2) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinPinField(length = PinLength, filled = filled)
            CabinNumericKeypad(
                onDigit = { filled = (filled + 1).coerceAtMost(PinLength) },
                onDelete = { filled = (filled - 1).coerceAtLeast(0) },
                interaction = CabinInteraction.ParkedOnly,
                onDone = {},
            )
        }
    },
    KitSpecimen("CabinDialPad", width = KitSpecimenSize.Narrow, views = ::dialPadViews) {
        CabinDialPad(onKey = {}, interaction = CabinInteraction.OpenKeyboard)
    },
    KitSpecimen("CabinPicker") {
        var cabin by remember { mutableIntStateOf(0) }
        var hour by remember { mutableIntStateOf(7) }
        var minute by remember { mutableIntStateOf(30) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinPicker(Cabins, cabin, { cabin = it }, CabinInteraction.ParkedOnly)
            CabinTimePicker(hour, minute, { h, m -> hour = h; minute = m }, CabinInteraction.ParkedOnly)
        }
    },
    KitSpecimen("CabinDateTimePicker", width = KitSpecimenSize.Wide) {
        // Fixed dates so the golden doesn't change with the day it is recorded.
        val today = LocalDate.of(2026, 12, 16)
        var departure by remember { mutableStateOf(LocalDateTime.of(2026, 12, 17, 7, 30)) }
        CabinDateTimePicker(departure, { departure = it }, CabinInteraction.ParkedOnly, today = today)
    },
)

private fun sliderViews(c: Context): View {
    fun slider(start: Float, label: String, icon: Int, interaction: CabinInteraction, steps: Int = 0) = CabinSliderView(c).apply {
        fun bindAt(v: Float) {
            bind(v, onValueChange = { bindAt(it) }, interaction = interaction, contentDescription = label, steps = steps, icon = icon, valueText = percent(v))
        }
        bindAt(start)
    }
    return c.kitColumn(
        slider(VolumeStart, "Volume", ViewsR.drawable.cabin_ic_volume, CabinInteraction.MediaTransport),
        slider(BrightnessStart, "Brightness", ViewsR.drawable.cabin_ic_sun, CabinInteraction.VehicleAdjust, steps = 9),
    )
}

private fun stepperViews(c: Context): View = CabinStepperView(c).apply {
    fun bindAt(temp: Int) {
        bind(
            value = celsius(temp),
            onDecrement = { bindAt(temp - 5) },
            onIncrement = { bindAt(temp + 5) },
            interaction = CabinInteraction.HvacQuick,
            decrementDescription = "Cooler",
            incrementDescription = "Warmer",
        )
    }
    bindAt(215)
}

private fun textFieldViews(c: Context): View {
    val name = CabinTextFieldView(c).apply {
        fun bindAt(v: String) {
            bind(v, onValueChange = { bindAt(it) }, interaction = CabinInteraction.OpenKeyboard, label = "Place name", maxLength = 24)
        }
        bindAt("Home")
    }
    val note = CabinTextFieldView(c).apply {
        fun bindAt(v: String) {
            bind(v, onValueChange = { bindAt(it) }, interaction = CabinInteraction.OpenKeyboard, label = "Note", placeholder = "Gate code, parking level", onVoiceRequest = {})
        }
        bindAt("")
    }
    return c.kitColumn(name, note)
}

private fun searchFieldViews(c: Context): View {
    fun field(start: String) = CabinSearchFieldView(c).apply {
        fun bindAt(v: String) {
            bind(v, onQueryChange = { bindAt(it) }, onSearch = {}, interaction = CabinInteraction.OpenKeyboard, onVoiceRequest = {})
        }
        bindAt(start)
    }
    return c.kitColumn(field(""), field("Charging near"))
}

private fun pinFieldViews(c: Context): View = c.kitColumn(
    CabinPinFieldView(c).apply { bind(PinLength, 0) },
    CabinPinFieldView(c).apply { bind(PinLength, 2) },
    CabinPinFieldView(c).apply { bind(PinLength, PinLength, error = true) },
)

private fun numericKeypadViews(c: Context): View {
    val pin = CabinPinFieldView(c)
    var filled = 2
    pin.bind(PinLength, filled)
    val keypad = CabinNumericKeypadView(c).apply {
        bind(
            onDigit = { filled = (filled + 1).coerceAtMost(PinLength); pin.bind(PinLength, filled) },
            onDelete = { filled = (filled - 1).coerceAtLeast(0); pin.bind(PinLength, filled) },
            interaction = CabinInteraction.ParkedOnly,
            onDone = {},
        )
    }
    return c.kitColumn(pin, keypad)
}

private fun dialPadViews(c: Context): View = CabinDialPadView(c).apply {
    bind(onKey = {}, interaction = CabinInteraction.OpenKeyboard)
}
