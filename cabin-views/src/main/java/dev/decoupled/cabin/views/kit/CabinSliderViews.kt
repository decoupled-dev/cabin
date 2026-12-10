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
import android.content.res.ColorStateList
import android.os.Build
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import kotlin.math.roundToInt
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Stepped or continuous slider (volume, charge limit, brightness); the Views
 * twin of the Compose `CabinSlider`. A platform `SeekBar` tinted from the
 * look, with an optional leading icon and a value at the end. Arrow keys and
 * rotary nudges move it one step at a time.
 *
 * Prefer a [CabinStepperView] or [CabinSegmentedControlView] for anything the
 * driver adjusts at speed. While the Restriction Engine blocks [interaction]
 * the slider holds and keeps showing its value. State is hoisted.
 */
class CabinSliderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val iconView = ImageView(context)
    private val valueView = TextView(context)

    /** The platform slider; exposed for tests. */
    @get:VisibleForTesting
    internal val seekBar = SeekBar(context)

    private var interaction: CabinInteraction? = null
    private var range: ClosedFloatingPointRange<Float> = 0f..1f
    private var onValueChange: ((Float) -> Unit)? = null
    private var onValueChangeFinished: (() -> Unit)? = null

    @DrawableRes
    private var iconRes = 0

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val touchMin = px(CabinKitDimens.touchMin)
        minimumHeight = touchMin
        val iconMd = px(CabinKitDimens.iconMd)
        addView(iconView, LayoutParams(iconMd, iconMd).apply { marginEnd = px(CabinKitDimens.gapLg) })
        addView(seekBar, LayoutParams(0, touchMin, 1f))
        addView(
            valueView,
            LayoutParams(touchMin, LayoutParams.WRAP_CONTENT).apply { marginStart = px(CabinKitDimens.gapXs) },
        )
        iconView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        valueView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        valueView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        valueView.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        valueView.maxLines = 1
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser && isActive) onValueChange?.invoke(valueAt(progress))
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) {
                onValueChangeFinished?.invoke()
            }
        })
        refresh()
    }

    /**
     * @param contentDescription spoken name ("Volume")
     * @param steps ticks between the ends; 0 for a continuous slider
     * @param valueText formatted value shown at the end and spoken, or null
     */
    @JvmOverloads
    fun bind(
        value: Float,
        onValueChange: (Float) -> Unit,
        interaction: CabinInteraction,
        contentDescription: CharSequence,
        valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
        steps: Int = 0,
        @DrawableRes icon: Int = 0,
        valueText: CharSequence? = null,
        onValueChangeFinished: (() -> Unit)? = null,
    ) {
        require(steps >= 0) { "steps must not be negative" }
        require(valueRange.endInclusive > valueRange.start) { "valueRange must not be empty" }
        this.interaction = interaction
        this.range = valueRange
        this.onValueChange = onValueChange
        this.onValueChangeFinished = onValueChangeFinished
        iconRes = icon
        valueView.text = valueText
        valueView.visibility = if (valueText == null) GONE else VISIBLE
        seekBar.max = if (steps > 0) steps + 1 else ContinuousTicks
        val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        seekBar.progress = (fraction * seekBar.max).roundToInt()
        seekBar.contentDescription = contentDescription
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) seekBar.stateDescription = valueText
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when the slider can move now. */
    val isActive: Boolean get() = gate.allows(interaction)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    private fun valueAt(progress: Int): Float =
        range.start + (range.endInclusive - range.start) * progress / seekBar.max

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val active = isActive
        val accent = if (active) p.colors.primary else p.look.onSurfaceMuted
        val alpha = if (active) 1f else CabinKitDimens.DISABLED_ALPHA
        valueView.setTextColor(p.colors.onSurface)
        valueView.alpha = alpha
        iconView.alpha = alpha
        iconView.visibility = if (iconRes == 0) GONE else VISIBLE
        if (iconRes != 0) iconView.setImageDrawable(context.kitIcon(iconRes, p.look.onSurfaceVariant))
        seekBar.progressTintList = ColorStateList.valueOf(accent)
        seekBar.thumbTintList = ColorStateList.valueOf(accent)
        seekBar.progressBackgroundTintList = ColorStateList.valueOf(p.look.surfaceContainerHigh)
        seekBar.isEnabled = active
    }
}

/**
 * − value + stepper (temperature); the Views twin of the Compose
 * `CabinStepper`. The value slot has a fixed width so the buttons stay put
 * as the number changes. Both buttons are gated by one interaction.
 */
class CabinStepperView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    @get:VisibleForTesting
    internal val decrement = CabinIconButtonView(context)

    @get:VisibleForTesting
    internal val increment = CabinIconButtonView(context)

    private val valueView = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val inset = px(CabinKitDimens.TRACK_INSET)
        setPadding(inset, 0, inset, 0)
        minimumHeight = px(CabinKitDimens.control + CabinKitDimens.gapSm)
        val p = KitPalette(context)
        background = roundRect(p.colors.surface, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        listOf(decrement, increment).forEach {
            it.style = CabinButtonStyle.Plain
            it.sizeDp = CabinKitDimens.touchMin + CabinKitDimens.gapXs
            it.iconSizeDp = CabinKitDimens.iconMd
        }
        valueView.gravity = Gravity.CENTER
        valueView.maxLines = 1
        valueView.typeface = MediumTypeface
        valueView.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        valueView.setTextColor(p.colors.onSurface)
        addView(decrement)
        addView(valueView, LayoutParams(px(StepperValueWidth), LayoutParams.WRAP_CONTENT))
        addView(increment)
    }

    /**
     * @param valueDescription spoken value ("21 degrees"); defaults to [value]
     * @param valueWidthDp width of the value slot
     */
    @JvmOverloads
    fun bind(
        value: CharSequence,
        onDecrement: () -> Unit,
        onIncrement: () -> Unit,
        interaction: CabinInteraction,
        decrementDescription: CharSequence,
        incrementDescription: CharSequence,
        valueDescription: CharSequence = value,
        valueWidthDp: Float = StepperValueWidth,
    ) {
        valueView.text = value
        valueView.contentDescription = valueDescription
        valueView.layoutParams = (valueView.layoutParams as LayoutParams).apply { width = px(valueWidthDp) }
        decrement.interaction = interaction
        increment.interaction = interaction
        decrement.setIcon(R.drawable.cabin_ic_minus, decrementDescription)
        increment.setIcon(R.drawable.cabin_ic_plus, incrementDescription)
        decrement.setOnClickListener { onDecrement() }
        increment.setOnClickListener { onIncrement() }
    }

    /** Uses [host] instead of the nearest installed one, for both buttons. */
    fun setCompliance(host: CabinComplianceHost?) {
        decrement.setCompliance(host)
        increment.setCompliance(host)
    }
}

/** Slider resolution when no steps are set. */
private const val ContinuousTicks = 1000

/** Default value slot of a stepper, as in the Compose kit. */
private const val StepperValueWidth = 108f
