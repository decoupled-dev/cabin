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

package dev.decoupled.cabin.views.kit

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/** Display text and spoken description for a vehicle [Signal]; never invents a value. */
internal data class SignalText(val text: String, val description: String)

/** Format [signal]: unavailable and faulted show a dash, stale values are announced as not updated. */
internal fun <T> Context.signalText(signal: Signal<T>, format: (T) -> String): SignalText = when (signal) {
    is Signal.Value -> format(signal.value).let { SignalText(it, it) }
    is Signal.Stale -> format(signal.last).let {
        SignalText(it, getString(R.string.cabin_views_kit_value_stale_a11y, it))
    }
    Signal.Unavailable, is Signal.Fault -> SignalText(
        getString(R.string.cabin_status_unavailable),
        getString(R.string.cabin_views_kit_value_unavailable_a11y),
    )
}

/** Default °C formatting with one decimal ("21.5°"); hosts pass their own for °F. */
fun cabinFormatCelsius(value: Float): String = "%.1f°".format(value)

/**
 * Temperature stepper for one zone: a [CabinStepperView] that reports
 * [CabinClimateAction.TemperatureStep]. Single tap, gated as `HvacQuick`.
 * The Views twin of the Compose `CabinZoneTemperature`.
 */
class CabinZoneTemperatureView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    @get:VisibleForTesting
    internal val stepper = CabinStepperView(context)

    init {
        addView(stepper, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    @JvmOverloads
    fun bind(
        zone: CabinClimateZone,
        onAction: (CabinClimateAction) -> Unit,
        format: (Float) -> String = ::cabinFormatCelsius,
    ) {
        val value = context.signalText(zone.temperatureC, format)
        val spoken = context.getString(R.string.cabin_views_kit_climate_temp_value, zone.label, value.description)
        stepper.bind(
            value = value.text,
            onDecrement = { onAction(CabinClimateAction.TemperatureStep(zone.id, -1)) },
            onIncrement = { onAction(CabinClimateAction.TemperatureStep(zone.id, +1)) },
            interaction = CabinInteraction.HvacQuick,
            decrementDescription = context.getString(R.string.cabin_views_kit_climate_temp_down, zone.label),
            incrementDescription = context.getString(R.string.cabin_views_kit_climate_temp_up, zone.label),
            valueDescription = spoken,
        )
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = stepper.setCompliance(host)
}
