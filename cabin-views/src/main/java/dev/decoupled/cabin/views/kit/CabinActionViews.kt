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
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import kotlin.math.abs
import kotlin.math.roundToInt
import dev.decoupled.cabin.tokens.R as TokensR

// Action pieces for the Views kit, the twins of the Compose
// CabinHoldToConfirmButton, CabinMultiPositionSelector and CabinActionSlot.

// ---------------------------------------------------------------- hold to confirm

/**
 * Button for actions that must not fire on a stray touch (unlock, reset,
 * end trip); the Views twin of the Compose `CabinHoldToConfirmButton`.
 * Pressing and holding (touch, or the rotary center key) fills it from start
 * to end; the confirm listener fires once when the fill completes, with a
 * haptic, and releasing early resets it. Accessibility services confirm with
 * a single activation.
 */
class CabinHoldToConfirmButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : TextView(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val fillPaint = Paint()
    private var interaction: CabinInteraction? = null
    private var onConfirm: (() -> Unit)? = null
    private var holdMillis = CabinKitDimens.HOLD_TO_CONFIRM_MILLIS

    /** Fill fraction, 0 at rest and 1 when confirmed. */
    @get:VisibleForTesting
    internal var progress: Float = 0f
        private set(value) {
            field = value
            invalidate()
        }

    init {
        gravity = Gravity.CENTER
        typeface = MediumTypeface
        textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        val gapXl = px(CabinKitDimens.gapXl)
        setPadding(gapXl, 0, gapXl, 0)
        isClickable = true
        isFocusable = true
        clipToOutline = true
        refresh()
    }

    /**
     * @param interaction what confirming does, for the Restriction Engine
     * @param holdMillis how long the press must last
     */
    @JvmOverloads
    fun bind(
        label: CharSequence,
        onConfirm: () -> Unit,
        interaction: CabinInteraction,
        holdMillis: Int = CabinKitDimens.HOLD_TO_CONFIRM_MILLIS,
    ) {
        require(holdMillis > 0) { "holdMillis must be positive" }
        text = label
        this.onConfirm = onConfirm
        this.interaction = interaction
        this.holdMillis = holdMillis
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a hold would confirm now. */
    val isActive: Boolean get() = onConfirm != null && gate.allows(interaction)

    @android.annotation.SuppressLint("ClickableViewAccessibility") // performClick confirms at once for a11y
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isActive) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> startHold()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancelHold()
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirmKey(keyCode) && isActive) {
            if (event.repeatCount == 0) startHold()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirmKey(keyCode)) {
            cancelHold()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    /** Accessibility activation: confirms without a hold. */
    override fun performClick(): Boolean {
        if (!isActive) return false
        super.performClick()
        confirm()
        return true
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            info.stateDescription = context.getString(R.string.cabin_views_kit_hold_to_confirm)
        }
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0f, 1f, progress)
    }

    override fun onDraw(canvas: Canvas) {
        if (progress > 0f) {
            val fill = width * progress
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            val start = if (rtl) width - fill else 0f
            canvas.drawRect(start, 0f, start + fill, height.toFloat(), fillPaint)
        }
        super.onDraw(canvas)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        cancelHold()
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    // The hold is timed on the clock, not by an animator: with system
    // animations off an animator would finish at once and confirm on touch.
    private val tick = object : Runnable {
        override fun run() {
            if (holdStart < 0L) return
            val elapsed = SystemClock.uptimeMillis() - holdStart
            progress = (elapsed.toFloat() / holdMillis).coerceAtMost(1f)
            if (elapsed >= holdMillis) {
                if (isActive) confirm() else cancelHold()
            } else {
                postDelayed(this, FrameMillis)
            }
        }
    }
    private var holdStart = -1L

    private fun startHold() {
        cancelHold()
        isPressed = true
        holdStart = SystemClock.uptimeMillis()
        post(tick)
    }

    private fun cancelHold() {
        isPressed = false
        holdStart = -1L
        removeCallbacks(tick)
        progress = 0f
    }

    private fun confirm() {
        performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
        )
        onConfirm?.invoke()
        cancelHold()
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val corner = p.shape.cornerControlPx
        background = roundRect(p.look.surfaceContainerHigh, corner, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        CabinFocus.installRing(this, corner)
        fillPaint.color = withAlpha(p.colors.primary, CabinKitDimens.HOLD_FILL_ALPHA)
        val active = isActive
        setTextColor(if (active) p.colors.onSurface else withAlpha(p.colors.onSurface, CabinKitDimens.DISABLED_ALPHA))
        val min = gate.touchMinPx()
        minWidth = min
        minHeight = min
        super.setEnabled(active)
        if (!active) cancelHold()
    }

    private companion object {
        /** Fill redraw interval, about 60 frames a second. */
        const val FrameMillis = 16L

        fun isConfirmKey(keyCode: Int) =
            keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
    }
}

// ---------------------------------------------------------------- multi-position

/**
 * Level selector on a recessed track (seat heat, wiper speed,
 * regeneration); the Views twin of the Compose `CabinMultiPositionSelector`.
 * Positions run from 0 to `max`; 0 is off. Each position is a full touch
 * target, so prefer it over a slider for anything adjusted while driving.
 * Focused, a rotary turn moves one position per detent (clockwise up),
 * under the same gate as touch.
 */
class CabinMultiPositionSelectorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var interaction: CabinInteraction? = null
    private var level = 0
    private var max = 0
    private var onLevelChange: ((Int) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val inset = px(CabinKitDimens.TRACK_INSET)
        setPadding(inset, 0, inset, 0)
    }

    /** @param levelLabel text for a position, e.g. "Off", "1", "2", "3" */
    fun bind(
        level: Int,
        max: Int,
        onLevelChange: (Int) -> Unit,
        interaction: CabinInteraction,
        levelLabel: (Int) -> CharSequence,
    ) {
        require(max >= 1) { "max must be at least 1" }
        require(level in 0..max) { "level out of range" }
        this.level = level
        this.max = max
        this.onLevelChange = onLevelChange
        this.interaction = interaction
        while (childCount > max + 1) removeViewAt(childCount - 1)
        while (childCount < max + 1) {
            addView(
                PositionView(context),
                LayoutParams(0, px(CabinKitDimens.touchMin), 1f).apply { marginEnd = px(CabinKitDimens.gapXs) },
            )
        }
        positions.forEachIndexed { position, view ->
            view.text = levelLabel(position)
            view.minWidth = px(CabinKitDimens.touchMin)
            view.setOnClickListener { if (isActive && position != this.level) onLevelChange(position) }
        }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when changing the level would act now. */
    val isActive: Boolean get() = gate.allows(interaction)

    /** The position views, 0 to max. */
    @get:VisibleForTesting
    internal val positions: List<TextView> get() = (0 until childCount).map { getChildAt(it) as TextView }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val track = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.selectorTrack), MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, track)
    }

    /** Rotary detents while a position has focus: clockwise raises the level. */
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (hasFocus() && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER) && event.action == MotionEvent.ACTION_SCROLL) {
            val scroll = event.getAxisValue(MotionEvent.AXIS_SCROLL)
            if (scroll != 0f && isActive) {
                val detents = maxOf(1, abs(scroll).roundToInt()) * if (scroll > 0f) 1 else -1
                val target = (level + detents).coerceIn(0, max)
                if (target != level) onLevelChange?.invoke(target)
            }
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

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
        val corner = p.shape.cornerControlPx
        background = roundRect(p.look.surfaceContainerHigh, corner, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val active = isActive
        positions.forEachIndexed { position, view ->
            val on = position == level
            val colors = p.active(on, Color.TRANSPARENT, p.look.onSurfaceVariant)
            view.setActiveBackground(colors, corner)
            view.setTextColor(if (active) colors.content else withAlpha(colors.content, CabinKitDimens.DISABLED_ALPHA))
            view.isSelected = on
            view.isEnabled = active
        }
    }

    /** One position: a centered label announced as a radio button. */
    private class PositionView(context: Context) : TextView(context) {
        init {
            gravity = Gravity.CENTER
            typeface = MediumTypeface
            textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            isClickable = true
            isFocusable = true
            CabinFocus.installRing(this)
        }

        override fun performClick(): Boolean = isEnabled && super.performClick()

        override fun getAccessibilityClassName(): CharSequence = RadioButton::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.isCheckable = true
            info.isChecked = isSelected
        }
    }
}

// ---------------------------------------------------------------- action slot

/**
 * Square tile for a driver-assigned shortcut; the Views twin of the Compose
 * `CabinActionSlot`. Filled, it shows the action's icon over its label and
 * runs the click action. Empty, it shows a dashed outline with a plus.
 * While editing, it shows an edit badge and a tap calls the edit action;
 * rearranging shortcuts is gated as `ParkedOnly`.
 */
class CabinActionSlotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** A shortcut the driver assigned to the slot. */
    data class Action(@DrawableRes val icon: Int, val label: CharSequence)

    private val gate = KitGate(this) { refresh() }
    private val content = LinearLayout(context)
    private val iconView = ImageView(context)
    private val labelView = TextView(context)
    private val badge = ImageView(context)
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dashRect = RectF()
    private var action: Action? = null
    private var interaction: CabinInteraction? = null
    private var editing = false
    private var onClick: (() -> Unit)? = null
    private var onEdit: (() -> Unit)? = null

    init {
        content.orientation = LinearLayout.VERTICAL
        content.gravity = Gravity.CENTER
        val gapSm = px(CabinKitDimens.gapSm)
        content.setPadding(gapSm, gapSm, gapSm, gapSm)
        val iconMd = px(CabinKitDimens.iconMd)
        content.addView(
            iconView,
            LinearLayout.LayoutParams(iconMd, iconMd).apply { bottomMargin = px(CabinKitDimens.gapXs) },
        )
        content.addView(labelView)
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val badgeSize = px(CabinKitDimens.EDIT_BADGE)
        val gapXs = px(CabinKitDimens.gapXs)
        addView(
            badge,
            LayoutParams(
                badgeSize,
                badgeSize,
                Gravity.TOP or Gravity.END,
            ).apply { setMargins(gapXs, gapXs, gapXs, gapXs) },
        )
        val badgeIcon = (badgeSize - px(CabinKitDimens.EDIT_BADGE_ICON)) / 2
        badge.setPadding(badgeIcon, badgeIcon, badgeIcon, badgeIcon)
        listOf<View>(
            iconView,
            labelView,
            badge,
        ).forEach { it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
        labelView.typeface = MediumTypeface
        labelView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        labelView.maxLines = 1
        labelView.ellipsize = TextUtils.TruncateAt.END
        dashPaint.style = Paint.Style.STROKE
        dashPaint.strokeWidth = px(CabinKitDimens.DASH_STROKE).toFloat()
        val dash = px(CabinKitDimens.DASH_LENGTH).toFloat()
        dashPaint.pathEffect = DashPathEffect(floatArrayOf(dash, dash), 0f)
        setWillNotDraw(false)
        isClickable = true
        isFocusable = true
        setOnClickListener { if (isActive) (if (editing) onEdit else onClick)?.invoke() }
        refresh()
    }

    /**
     * @param action the assigned shortcut, or null for an empty slot
     * @param interaction what the assigned action does, for the Restriction Engine
     * @param editing shows the edit badge; taps call [onEdit], gated as `ParkedOnly`
     */
    @JvmOverloads
    fun bind(
        action: Action?,
        onClick: () -> Unit,
        onEdit: () -> Unit,
        interaction: CabinInteraction,
        editing: Boolean = false,
    ) {
        this.action = action
        this.onClick = onClick
        this.onEdit = onEdit
        this.interaction = interaction
        this.editing = editing
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would act now. */
    val isActive: Boolean get() = onClick != null && gate.allows(if (editing) CabinInteraction.ParkedOnly else interaction)

    /** True while the edit badge shows. */
    @get:VisibleForTesting
    internal val showsEditBadge: Boolean get() = badge.visibility == VISIBLE

    override fun performClick(): Boolean = isActive && super.performClick()

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val side = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.actionSlot), MeasureSpec.EXACTLY)
        super.onMeasure(side, side)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (action == null) {
            val inset = dashPaint.strokeWidth / 2
            val corner = KitPalette(context).shape.cornerMediumPx
            dashRect.set(inset, inset, width - inset, height - inset)
            canvas.drawRoundRect(dashRect, corner, corner, dashPaint)
        }
    }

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
        val corner = p.shape.cornerMediumPx
        val current = action
        val tint = if (current == null) p.look.onSurfaceVariant else p.colors.onSurface
        background = if (current == null) {
            pressable(roundRect(Color.TRANSPARENT, corner), tint, corner)
        } else {
            pressable(roundRect(p.look.surfaceContainerHigh, corner, p.colors.outline, px(CabinKitDimens.HAIRLINE)), tint, corner)
        }
        CabinFocus.installRing(this, corner)
        dashPaint.color = p.colors.outline
        iconView.setImageDrawable(context.kitIcon(current?.icon ?: CabinIcons.Plus, tint))
        labelView.text = current?.label ?: context.getString(R.string.cabin_views_kit_slot_add)
        labelView.setTextColor(tint)
        content.alpha = if (isActive) 1f else CabinKitDimens.DISABLED_ALPHA
        badge.visibility = if (editing) VISIBLE else GONE
        badge.background = roundRect(p.colors.primary, px(CabinKitDimens.EDIT_BADGE) / 2f)
        badge.setImageDrawable(context.kitIcon(CabinIcons.Edit, p.colors.onPrimary))
        contentDescription = when {
            current == null -> context.getString(R.string.cabin_views_kit_slot_add_shortcut)
            editing -> context.getString(R.string.cabin_views_kit_slot_edit, current.label)
            else -> current.label
        }
        super.setEnabled(isActive)
        invalidate()
    }
}
