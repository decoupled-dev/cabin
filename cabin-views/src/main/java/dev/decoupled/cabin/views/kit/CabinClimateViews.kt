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
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import dev.decoupled.cabin.foundation.hvac.shownOn
import dev.decoupled.cabin.foundation.hvac.toggleable
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinTypeStep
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
                checked = mode.state.shownOn
                available = mode.state.toggleable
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
        val state: Signal<Boolean>,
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
) : CabinSeatLevelButtonView(context, attrs, defStyleAttr) {
    override val iconRes: Int get() = R.drawable.cabin_ic_seat_heat

    override fun level(zone: CabinClimateZone): Signal<Int>? = zone.seatHeatLevel

    override fun max(zone: CabinClimateZone): Int = zone.seatHeatMax

    override fun describe(zone: CabinClimateZone, level: Int): String = if (level > 0) {
        context.getString(R.string.cabin_views_kit_climate_seat_level, zone.label, level, zone.seatHeatMax)
    } else {
        context.getString(R.string.cabin_views_kit_climate_seat_off, zone.label)
    }

    override fun action(zone: CabinClimateZone): CabinClimateAction = CabinClimateAction.SeatHeatCycle(zone.id)
}

/**
 * Seat ventilation button: icon over level dots; each tap reports
 * [CabinClimateAction.SeatVentCycle]. Hidden when the seat has no
 * ventilation. `HvacQuick`. The Views twin of the Compose
 * `CabinSeatVentButton`.
 */
class CabinSeatVentButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinSeatLevelButtonView(context, attrs, defStyleAttr) {
    override val iconRes: Int get() = R.drawable.cabin_ic_seat_vent

    override fun level(zone: CabinClimateZone): Signal<Int>? = zone.seatVentLevel

    override fun max(zone: CabinClimateZone): Int = zone.seatVentMax

    override fun describe(zone: CabinClimateZone, level: Int): String = if (level > 0) {
        context.getString(R.string.cabin_views_kit_climate_vent_level, zone.label, level, zone.seatVentMax)
    } else {
        context.getString(R.string.cabin_views_kit_climate_vent_off, zone.label)
    }

    override fun action(zone: CabinClimateZone): CabinClimateAction = CabinClimateAction.SeatVentCycle(zone.id)
}

/** Icon over level dots for a per-seat level; each tap cycles it. `HvacQuick`. */
sealed class CabinSeatLevelButtonView(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
) : LinearLayout(context, attrs, defStyleAttr) {

    internal abstract val iconRes: Int

    internal abstract fun level(zone: CabinClimateZone): Signal<Int>?

    internal abstract fun max(zone: CabinClimateZone): Int

    internal abstract fun describe(zone: CabinClimateZone, level: Int): String

    internal abstract fun action(zone: CabinClimateZone): CabinClimateAction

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
        val signal = level(zone)
        visibility = if (signal == null) GONE else VISIBLE
        level = when (signal) {
            is Signal.Value -> signal.value
            is Signal.Stale -> signal.last
            else -> 0
        }
        dots.max = max(zone)
        dots.level = level
        contentDescription = describe(zone, level)
        setOnClickListener { if (isActive) onAction(action(zone)) }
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
        icon.setImageDrawable(context.kitIcon(iconRes, content))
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

/**
 * Seat climate for one zone: heat, ventilation when the seat has it, and
 * the heated steering wheel when `steeringHeatOn` is not null (pass it for
 * the driver's zone only). Every control is one tap, `HvacQuick`. The Views
 * twin of the Compose `CabinSeatClimateControl`.
 */
class CabinSeatClimateControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    val heat = CabinSeatHeatButtonView(context)
    val vent = CabinSeatVentButtonView(context)
    val steeringHeat = CabinToggleButtonView(context)

    init {
        orientation = HORIZONTAL
        val gap = px(CabinKitDimens.gapSm)
        steeringHeat.interaction = CabinInteraction.HvacQuick
        steeringHeat.setIcon(R.drawable.cabin_ic_steering_heat)
        steeringHeat.contentDescription = context.getString(R.string.cabin_views_kit_climate_steering_heat)
        val edge = px(CabinKitDimens.barControl)
        steeringHeat.minimumWidth = edge
        steeringHeat.minimumHeight = edge
        listOf<View>(heat, vent, steeringHeat).forEachIndexed { index, view ->
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.marginStart = gap
            addView(view, params)
        }
        steeringHeat.visibility = GONE
    }

    @JvmOverloads
    fun bind(zone: CabinClimateZone, onAction: (CabinClimateAction) -> Unit, steeringHeatOn: Signal<Boolean>? = null) {
        heat.bind(zone, onAction)
        vent.bind(zone, onAction)
        steeringHeat.visibility = if (steeringHeatOn == null) GONE else VISIBLE
        steeringHeat.checked = steeringHeatOn?.shownOn == true
        steeringHeat.available = steeringHeatOn?.toggleable ?: true
        steeringHeat.setOnCheckedChangeListener { onAction(CabinClimateAction.ToggleSteeringHeat) }
    }
}

/**
 * Full climate panel, for an overlay over any app: zone temperatures, fan
 * (Auto and levels), A/C, recirculation and sync, airflow presets when the
 * vehicle offers them, defrost, and seat climate per zone (steering-wheel
 * heat with the first zone). Single taps are `HvacQuick` and work while
 * moving; airflow is `HvacAdjust` and is held. Content only: the host owns
 * the window. The Views twin of the Compose `CabinClimateScreen` panel.
 */
class CabinClimatePanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val zonesRow = LinearLayout(context)
    private val zoneTemps = listOf(CabinZoneTemperatureView(context), CabinZoneTemperatureView(context))

    /** Auto, then levels 1..fanMax. */
    val fan = CabinSegmentedControlView(context)

    val ac = CabinToggleButtonView(context)
    val recirculation = CabinToggleButtonView(context)
    val sync = CabinToggleButtonView(context)

    /** Hidden when the vehicle offers no airflow presets. */
    val airflow = CabinSegmentedControlView(context)
    private val airflowLabel = sectionLabel(R.string.cabin_views_kit_climate_airflow)

    val defrost = CabinDefrostControlsView(context)
    private val seatsRow = LinearLayout(context)
    private val seats = listOf(CabinSeatClimateControlView(context), CabinSeatClimateControlView(context))

    init {
        orientation = VERTICAL
        val gap = px(CabinKitDimens.gapMd)
        zonesRow.orientation = HORIZONTAL
        zonesRow.addView(zoneTemps[0])
        zonesRow.addView(View(context), LayoutParams(0, 0, 1f))
        zonesRow.addView(zoneTemps[1])
        val modes = LinearLayout(context).apply { orientation = HORIZONTAL }
        listOf(
            Triple(ac, R.drawable.cabin_ic_air_conditioning, R.string.cabin_views_kit_climate_ac),
            Triple(recirculation, R.drawable.cabin_ic_recirculation, R.string.cabin_views_kit_climate_recirculation),
            Triple(sync, R.drawable.cabin_ic_sync, R.string.cabin_views_kit_climate_sync),
        ).forEachIndexed { index, (button, icon, label) ->
            button.interaction = CabinInteraction.HvacQuick
            button.setIcon(icon)
            button.text = context.getString(label)
            val params = LayoutParams(0, px(CabinKitDimens.control), 1f)
            if (index > 0) params.marginStart = px(CabinKitDimens.gapSm)
            modes.addView(button, params)
        }
        seatsRow.orientation = HORIZONTAL
        seats.forEachIndexed { index, seat ->
            val params = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
            if (index > 0) params.marginStart = gap
            seatsRow.addView(seat, params)
        }
        val sections = listOf<View>(
            zonesRow,
            sectionLabel(R.string.cabin_views_kit_climate_fan), fan,
            sectionLabel(R.string.cabin_views_kit_climate_modes), modes,
            airflowLabel, airflow,
            defrost,
            sectionLabel(R.string.cabin_views_kit_climate_seats), seatsRow,
        )
        sections.forEachIndexed { index, view ->
            val params = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = if (view is TextView) gap else px(CabinKitDimens.gapSm)
            addView(view, params)
        }
    }

    @JvmOverloads
    fun bind(
        state: CabinClimateState,
        onAction: (CabinClimateAction) -> Unit,
        format: (Float) -> String = ::cabinFormatCelsius,
    ) {
        zoneTemps.forEachIndexed { index, view ->
            val zone = state.zones.getOrNull(index)
            view.visibility = if (zone == null) INVISIBLE else VISIBLE
            zone?.let { view.bind(it, onAction, format) }
        }
        bindFan(state, onAction)
        ac.checked = state.acOn.shownOn
        ac.available = state.acOn.toggleable
        ac.setOnCheckedChangeListener { onAction(CabinClimateAction.ToggleAc) }
        recirculation.checked = state.recirculationOn.shownOn
        recirculation.available = state.recirculationOn.toggleable
        recirculation.setOnCheckedChangeListener { onAction(CabinClimateAction.ToggleRecirculation) }
        sync.checked = state.zonesSynced.shownOn
        sync.available = state.zonesSynced.toggleable
        sync.setOnCheckedChangeListener { onAction(CabinClimateAction.ToggleSync) }
        bindAirflow(state, onAction)
        defrost.bind(state, onAction)
        seats.forEachIndexed { index, view ->
            val zone = state.zones.getOrNull(index)
            view.visibility = if (zone == null) INVISIBLE else VISIBLE
            zone?.let { view.bind(it, onAction, state.steeringHeatOn.takeIf { index == 0 }) }
        }
    }

    private fun bindFan(state: CabinClimateState, onAction: (CabinClimateAction) -> Unit) {
        val auto = context.getString(R.string.cabin_views_kit_climate_fan_auto)
        val levels = (1..state.fanMax).map { it.toString() }
        val level = when (val signal = state.fanLevel) {
            is Signal.Value -> signal.value
            is Signal.Stale -> signal.last
            else -> -1
        }
        fan.bind(
            options = listOf(auto) + levels,
            selectedIndex = if (state.fanAuto.shownOn) 0 else level.takeIf { it in 1..state.fanMax } ?: -1,
            onSelect = { onAction(if (it == 0) CabinClimateAction.SetFanAuto else CabinClimateAction.SetFanLevel(it)) },
            interaction = CabinInteraction.HvacQuick,
            descriptions = listOf(auto) + levels.map { context.getString(R.string.cabin_views_kit_climate_fan_level, it) },
        )
    }

    private fun bindAirflow(state: CabinClimateState, onAction: (CabinClimateAction) -> Unit) {
        val options = state.airflowOptions
        val shown = if (options.isEmpty()) GONE else VISIBLE
        airflow.visibility = shown
        airflowLabel.visibility = shown
        if (options.isEmpty()) return
        airflow.bind(
            options = options.map { context.getString(it.labelRes()) },
            selectedIndex = options.indexOf(state.airflow),
            onSelect = { onAction(CabinClimateAction.SetAirflow(options[it])) },
            interaction = CabinInteraction.HvacAdjust,
        )
    }

    private fun sectionLabel(@StringRes text: Int): TextView = TextView(context).apply {
        setText(text)
        cabinText(CabinTypeStep.Label)
        setTextColor(KitPalette(context).look.onSurfaceVariant)
        isAccessibilityHeading = true
    }
}

@StringRes
private fun CabinAirflow.labelRes(): Int = when (this) {
    CabinAirflow.Face -> R.string.cabin_views_kit_airflow_face
    CabinAirflow.FaceAndFloor -> R.string.cabin_views_kit_airflow_face_floor
    CabinAirflow.Floor -> R.string.cabin_views_kit_airflow_floor
    CabinAirflow.FloorAndWindshield -> R.string.cabin_views_kit_airflow_floor_windshield
    CabinAirflow.Windshield -> R.string.cabin_views_kit_airflow_windshield
}
