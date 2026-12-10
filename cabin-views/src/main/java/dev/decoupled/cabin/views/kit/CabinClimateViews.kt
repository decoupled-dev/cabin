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
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.CabinFocus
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

/**
 * Defrost and demist row: front, rear, and max defrost and mirror heat when
 * the vehicle has them (non-null in the state). Single taps, gated as
 * `HvacQuick`. The Views twin of the Compose `CabinDefrostControls`.
 */
class CabinDefrostControlsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private var host: CabinComplianceHost? = null
    private var hostSet = false

    init {
        orientation = HORIZONTAL
    }

    fun bind(state: CabinClimateState, onAction: (CabinClimateAction) -> Unit) {
        val items = buildList {
            add(Mode(Defrost, FrontLabel, state.frontDefrostOn, CabinClimateAction.ToggleFrontDefrost))
            add(
                Mode(
                    R.drawable.cabin_ic_rear_defrost,
                    RearLabel,
                    state.rearDefrostOn,
                    CabinClimateAction.ToggleRearDefrost,
                ),
            )
            state.maxDefrostOn?.let {
                add(
                    Mode(
                        Defrost,
                        R.string.cabin_views_kit_climate_max_defrost,
                        it,
                        CabinClimateAction.ToggleMaxDefrost,
                    ),
                )
            }
            state.mirrorHeatOn?.let {
                add(
                    Mode(
                        R.drawable.cabin_ic_mirror_heat,
                        MirrorLabel,
                        it,
                        CabinClimateAction.ToggleMirrorHeat,
                    ),
                )
            }
        }
        removeAllViews()
        items.forEachIndexed { index, mode ->
            val toggle = CabinToggleButtonView(context).apply {
                interaction = CabinInteraction.HvacQuick
                setIcon(mode.icon)
                text = context.getString(mode.label)
                checked = mode.on
                setOnCheckedChangeListener { onAction(mode.action) }
                if (hostSet) setCompliance(host)
            }
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.marginStart = px(CabinKitDimens.gapSm)
            addView(toggle, params)
        }
    }

    /** Uses [host] for every toggle instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        hostSet = true
        toggles.forEach { it.setCompliance(host) }
    }

    @get:VisibleForTesting
    internal val toggles: List<CabinToggleButtonView>
        get() = (0 until childCount).map { getChildAt(it) as CabinToggleButtonView }

    private data class Mode(
        @DrawableRes val icon: Int,
        @StringRes val label: Int,
        val on: Boolean,
        val action: CabinClimateAction,
    )
}

/**
 * Seat heat button: icon over level dots; each tap reports
 * [CabinClimateAction.SeatHeatCycle]. Gated as `HvacQuick`. The Views twin
 * of the Compose `CabinSeatHeatButton`.
 */
class CabinSeatHeatButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val icon = ImageView(context)
    private val dots = LevelDotsView(context)
    private var level = 0

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        val edge = px(CabinKitDimens.barControl)
        minimumWidth = edge
        minimumHeight = edge
        icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        dots.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(icon, LayoutParams(px(CabinKitDimens.iconMd + 2f), px(CabinKitDimens.iconMd + 2f)))
        addView(
            dots,
            LayoutParams(LayoutParams.WRAP_CONTENT, px(CabinKitDimens.LEVEL_DOT)).apply { topMargin = px(SeatDotsGap) },
        )
        isClickable = true
        isFocusable = true
        CabinFocus.installRing(this)
        refresh()
    }

    fun bind(zone: CabinClimateZone, onAction: (CabinClimateAction) -> Unit) {
        level = when (val signal = zone.seatHeatLevel) {
            is Signal.Value -> signal.value
            is Signal.Stale -> signal.last
            else -> 0
        }
        dots.max = zone.seatHeatMax
        dots.level = level
        contentDescription = if (level > 0) {
            context.getString(R.string.cabin_views_kit_climate_seat_level, zone.label, level, zone.seatHeatMax)
        } else {
            context.getString(R.string.cabin_views_kit_climate_seat_off, zone.label)
        }
        setOnClickListener { if (isActive) onAction(CabinClimateAction.SeatHeatCycle(zone.id)) }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would act now. */
    val isActive: Boolean get() = gate.allows(CabinInteraction.HvacQuick)

    override fun performClick(): Boolean = isActive && super.performClick()

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val colors = p.active(level > 0, p.look.surfaceContainerHigh, p.colors.onSurface)
        val active = isActive
        val content = if (active) colors.content else withAlpha(colors.content, CabinKitDimens.DISABLED_ALPHA)
        setActiveBackground(colors, p.shape.cornerControlPx)
        icon.setImageDrawable(context.kitIcon(R.drawable.cabin_ic_seat_heat, content))
        dots.color = content
        dots.invalidate()
        isSelected = level > 0
        isEnabled = active
    }

    /** Dots for 1..max, filled up to the level. */
    private class LevelDotsView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var level = 0
        var max = 0
            set(value) {
                field = value
                requestLayout()
            }
        var color = 0

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val dot = px(CabinKitDimens.LEVEL_DOT)
            val width = if (max == 0) 0 else max * dot + (max - 1) * px(CabinKitDimens.levelDotGap)
            setMeasuredDimension(width, dot)
        }

        override fun onDraw(canvas: Canvas) {
            val dot = px(CabinKitDimens.LEVEL_DOT).toFloat()
            val gap = px(CabinKitDimens.levelDotGap).toFloat()
            for (i in 0 until max) {
                paint.color = if (i < level) color else withAlpha(color, DimDotAlpha)
                val cx = i * (dot + gap) + dot / 2f
                canvas.drawCircle(cx, height / 2f, dot / 2f, paint)
            }
        }
    }
}

/**
 * Persistent climate strip, hostable as a Scalable UI decor panel: the
 * first zone's temperature and seat heat at the left edge, the second
 * zone's at the right, and a center slot between them (defrost by default).
 * Zones sit by physical side, so the bar keeps left-to-right order in every
 * layout direction; put the zones left first. Positions never move: a
 * missing zone leaves its corner empty. Takes its size from its container.
 * The Views twin of the Compose `CabinClimateBar`.
 */
class CabinClimateBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val leftGroup = LinearLayout(context)
    private val rightGroup = LinearLayout(context)
    private val centerSlot = FrameLayout(context)
    private val leftTemp = CabinZoneTemperatureView(context)
    private val leftSeat = CabinSeatHeatButtonView(context)
    private val rightTemp = CabinZoneTemperatureView(context)
    private val rightSeat = CabinSeatHeatButtonView(context)

    /** The default center content; replace it with [setCenter]. */
    val defrost = CabinDefrostControlsView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutDirection = LAYOUT_DIRECTION_LTR
        val gap = px(CabinKitDimens.gapMd)
        listOf(leftGroup, rightGroup).forEach {
            it.orientation = HORIZONTAL
            it.gravity = Gravity.CENTER_VERTICAL
        }
        leftGroup.addView(leftTemp)
        leftGroup.addView(leftSeat, wrap().apply { marginStart = gap })
        rightGroup.addView(rightSeat)
        rightGroup.addView(rightTemp, wrap().apply { marginStart = gap })
        // Groups sit at the physical edges whatever the locale's direction.
        leftGroup.layoutDirection = LAYOUT_DIRECTION_LTR
        rightGroup.layoutDirection = LAYOUT_DIRECTION_LTR
        centerSlot.addView(defrost, centered())
        addView(leftGroup, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(centerSlot, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(rightGroup, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val barHeight = px(CabinKitDimens.barControl + CabinKitDimens.gapMd)
        val height = MeasureSpec.makeMeasureSpec(barHeight, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, height)
    }

    @JvmOverloads
    fun bind(
        state: CabinClimateState,
        onAction: (CabinClimateAction) -> Unit,
        format: (Float) -> String = ::cabinFormatCelsius,
    ) {
        bindZone(state.zones.getOrNull(0), leftGroup, leftTemp, leftSeat, onAction, format)
        bindZone(state.zones.getOrNull(1), rightGroup, rightTemp, rightSeat, onAction, format)
        defrost.bind(state, onAction)
    }

    /** Replaces the center content (the defrost row by default); null empties it. */
    fun setCenter(view: View?) {
        centerSlot.removeAllViews()
        if (view != null) {
            centerSlot.addView(view, centered())
        }
    }

    /** Uses [host] for every control instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        listOf(leftTemp, rightTemp).forEach { it.setCompliance(host) }
        listOf(leftSeat, rightSeat).forEach { it.setCompliance(host) }
        defrost.setCompliance(host)
    }

    private fun wrap() = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)

    private fun centered() = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT,
        FrameLayout.LayoutParams.WRAP_CONTENT,
        Gravity.CENTER,
    )

    @get:VisibleForTesting
    internal val leftZone: Pair<CabinZoneTemperatureView, CabinSeatHeatButtonView> get() = leftTemp to leftSeat

    @get:VisibleForTesting
    internal val rightZone: Pair<CabinZoneTemperatureView, CabinSeatHeatButtonView> get() = rightTemp to rightSeat

    private fun bindZone(
        zone: CabinClimateZone?,
        group: LinearLayout,
        temp: CabinZoneTemperatureView,
        seat: CabinSeatHeatButtonView,
        onAction: (CabinClimateAction) -> Unit,
        format: (Float) -> String,
    ) {
        // A missing zone keeps its space so nothing else moves.
        group.visibility = if (zone == null) INVISIBLE else VISIBLE
        if (zone != null) {
            temp.bind(zone, onAction, format)
            seat.bind(zone, onAction)
        }
    }
}

/** Gap between the seat heat icon and its dots, as in the Compose kit. */
private const val SeatDotsGap = 6f

/** Alpha of a dot above the current level. */
private const val DimDotAlpha = 0.3f

private val Defrost = R.drawable.cabin_ic_defrost
private val FrontLabel = R.string.cabin_views_kit_climate_front_defrost
private val RearLabel = R.string.cabin_views_kit_climate_rear_defrost
private val MirrorLabel = R.string.cabin_views_kit_climate_mirror_heat
