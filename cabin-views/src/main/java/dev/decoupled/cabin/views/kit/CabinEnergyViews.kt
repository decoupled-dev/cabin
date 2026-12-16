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
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.ev.CabinFuelState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.views.R

/**
 * Range in one line: battery percent and distance together, both from
 * Signals. Read-only (`Glance`). The Views twin of the Compose
 * `CabinRangeDisplay`.
 */
class CabinRangeDisplayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : TextView(context, attrs, defStyleAttr) {

    init {
        cabinText(CabinTypeStep.TitleSmall)
        maxLines = 1
    }

    fun bind(state: CabinEnergyState) {
        val p = KitPalette(context)
        val percent = context.signalText(state.batteryPercent) { "$it%" }
        val range = context.signalText(state.rangeText) { it }
        val level = state.batteryPercent.levelOrNull()
        val low = level != null && level <= state.lowThresholdPercent
        text = context.getString(R.string.cabin_views_kit_range_value, percent.text, range.text)
        contentDescription = context.getString(R.string.cabin_views_kit_range_a11y, percent.description, range.description)
        setTextColor(if (low) p.colors.warning else p.colors.onSurface)
    }
}

/**
 * Fuel level: title and percent, a level bar, and the range (with the
 * electric part for hybrids). At or below the low threshold the bar and
 * title use the locked warning color. Read-only (`Glance`). The Views twin
 * of the Compose `CabinFuelLevel`.
 */
class CabinFuelLevelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val title = TextView(context)
    private val percent = TextView(context)
    private val bar = LevelBarView(context)
    private val range = TextView(context)

    init {
        orientation = VERTICAL
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        title.cabinText(CabinTypeStep.Label)
        percent.cabinText(CabinTypeStep.NumeralSmall)
        range.cabinText(CabinTypeStep.Body)
        range.maxLines = 1
        val gap = px(CabinKitDimens.gapSm)
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.BOTTOM
            isBaselineAligned = false
            addView(title)
            addView(
                percent,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = gap },
            )
        }
        listOf(header, bar, range).forEachIndexed { index, view ->
            view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            val params = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = gap
            addView(view, params)
        }
    }

    fun bind(state: CabinFuelState) {
        val p = KitPalette(context)
        val level = state.percent.levelOrNull()
        val low = level != null && level <= state.lowThresholdPercent
        val percentText = context.signalText(state.percent) { "$it%" }
        val rangeText = context.signalText(state.rangeText) { it }
        val electric = state.electricRangeText?.let {
            context.getString(R.string.cabin_views_kit_fuel_electric, context.signalText(it) { v -> v }.text)
        }
        val name = context.getString(
            if (low) R.string.cabin_views_kit_fuel_low else R.string.cabin_views_kit_fuel_title,
        )
        title.text = name
        title.setTextColor(if (low) p.colors.warning else p.look.onSurfaceVariant)
        percent.text = percentText.text
        percent.setTextColor(p.colors.onSurface)
        bar.fraction = (level ?: 0) / PercentMax
        bar.color = if (low) p.colors.warning else p.colors.onSurface
        bar.track = p.look.surfaceContainerHigh
        bar.invalidate()
        range.text = listOfNotNull(rangeText.text, electric).joinToString(" · ")
        range.setTextColor(p.colors.onSurface)
        contentDescription = "$name, " +
            context.getString(R.string.cabin_views_kit_fuel_a11y, percentText.description, rangeText.description) +
            (electric?.let { ", $it" } ?: "")
    }

    @get:VisibleForTesting
    internal val barFraction: Float get() = bar.fraction

    @get:VisibleForTesting
    internal val titleText: CharSequence
        get() = context.getString(R.string.cabin_views_kit_fuel_header, title.text, percent.text)

    /** A thin rounded level bar. */
    private class LevelBarView(context: Context) : android.view.View(context) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        var fraction = 0f
        var color = 0
        var track = 0

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), px(CabinKitDimens.LEVEL_DOT))
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            val r = height / 2f
            paint.color = track
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, paint)
            paint.color = color
            val w = width * fraction.coerceIn(0f, 1f)
            val start = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - w else 0f
            canvas.drawRoundRect(start, 0f, start + w, height.toFloat(), r, r, paint)
        }
    }
}

private fun Signal<Int>.levelOrNull(): Int? = when (this) {
    is Signal.Value -> value
    is Signal.Stale -> last
    else -> null
}

private const val PercentMax = 100f
