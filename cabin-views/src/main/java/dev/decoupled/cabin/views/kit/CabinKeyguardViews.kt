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

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinKeyguardAction
import dev.decoupled.cabin.foundation.user.CabinKeyguardMethod
import dev.decoupled.cabin.foundation.user.CabinKeyguardState
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import kotlin.math.abs
import kotlin.math.hypot
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Keyguard content: whose lock screen it is, the prompt, the PIN field and
 * one message line on the start side; the numeric keypad or the pattern
 * grid on the end side. The host keeps the credential and checks it; this
 * view only reports digits, deletes and pattern cells.
 *
 * Entry is gated `ParkedOnly` by default; a passenger display passes the
 * interaction its zone allows. While held, the message reads "Available
 * when parked". During a lockout the keys and the grid refuse input and the
 * message counts down. Content only: SystemUI owns the window.
 */
class CabinKeyguardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val profileCard = CabinProfileCardView(context)
    private val prompt = TextView(context)
    private val field = CabinPinFieldView(context)
    private val message = TextView(context)
    private val keypad = CabinNumericKeypadView(context)
    private val pattern = CabinPatternView(context)
    private var state = CabinKeyguardState()
    private var interaction: CabinInteraction = CabinInteraction.ParkedOnly
    private var hasDoneKey = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val p = KitPalette(context)
        setBackgroundColor(p.look.background)
        val pad = px(CabinKitDimens.gapXl)
        setPadding(pad, pad, pad, pad)

        val start = LinearLayout(context)
        start.orientation = VERTICAL
        start.gravity = Gravity.CENTER_HORIZONTAL
        prompt.typeface = MediumTypeface
        prompt.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        prompt.setTextColor(p.colors.onSurface)
        prompt.isAccessibilityHeading = true
        message.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        message.gravity = Gravity.CENTER
        message.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        val gap = px(CabinKitDimens.gapLg)
        listOf(profileCard, prompt, field, message).forEachIndexed { index, view ->
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = gap
            start.addView(view, params)
        }
        addView(start, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        val end = LinearLayout(context)
        end.gravity = Gravity.CENTER
        end.addView(keypad)
        end.addView(pattern)
        addView(end, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bind(CabinKeyguardState(), {})
    }

    /**
     * @param interaction what entering the credential does here, for the
     *   Restriction Engine
     */
    @JvmOverloads
    fun bind(
        state: CabinKeyguardState,
        onAction: (CabinKeyguardAction) -> Unit,
        interaction: CabinInteraction = CabinInteraction.ParkedOnly,
    ) {
        val methodChanged = state.method != this.state.method || interaction != this.interaction
        this.state = state
        this.interaction = interaction
        val pin = state.method == CabinKeyguardMethod.Pin
        state.profile?.let { profileCard.bind(it) }
        profileCard.visibility = if (state.profile == null) GONE else VISIBLE
        val promptRes = if (pin) R.string.cabin_views_kit_keyguard_pin_prompt else R.string.cabin_views_kit_keyguard_pattern_prompt
        prompt.setText(promptRes)
        field.visibility = if (pin) VISIBLE else GONE
        keypad.visibility = if (pin) VISIBLE else GONE
        pattern.visibility = if (pin) GONE else VISIBLE
        if (pin) {
            field.bind(state.pinCells, state.entered, state.error)
            if (methodChanged || keypad.keys.isEmpty() || (state.pinLength == null) != hasDoneKey) {
                keypad.bind(
                    onDigit = { onAction(CabinKeyguardAction.Digit(it)) },
                    onDelete = { onAction(CabinKeyguardAction.Delete) },
                    interaction = interaction,
                    onDone = if (state.pinLength == null) ({ onAction(CabinKeyguardAction.Submit) }) else null,
                )
                hasDoneKey = state.pinLength == null
            }
            keypad.keys.forEach { it.isEnabled = !state.lockedOut }
        } else {
            pattern.bind(interaction, onAction)
            pattern.locked = state.lockedOut
            pattern.error = state.error
            if (state.entered == 0) pattern.clear()
        }
        refresh()
    }

    /** Uses [host] for every key and the grid instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        gate.setExplicit(host)
        keypad.setCompliance(host)
        pattern.setCompliance(host)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    @get:VisibleForTesting
    internal val messageText: CharSequence get() = message.text

    @get:VisibleForTesting
    internal val keypadView: CabinNumericKeypadView get() = keypad

    @get:VisibleForTesting
    internal val patternView: CabinPatternView get() = pattern

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null || message == null) return
        val p = KitPalette(context)
        val pin = state.method == CabinKeyguardMethod.Pin
        val text = when {
            state.lockedOut -> resources.getQuantityString(
                R.plurals.cabin_views_kit_keyguard_lockout,
                state.lockoutSeconds,
                state.lockoutSeconds,
            )
            state.error -> context.getString(
                if (pin) R.string.cabin_views_kit_keyguard_wrong_pin else R.string.cabin_views_kit_keyguard_wrong_pattern,
            )
            !gate.allows(interaction) -> context.getString(R.string.cabin_views_kit_when_parked)
            else -> ""
        }
        message.text = text
        message.setTextColor(if (state.error || state.lockedOut) p.colors.error else p.look.onSurfaceVariant)
    }
}

/**
 * Pattern grid: 3 by 3 dots the driver joins with one stroke. Reports the
 * start, each cell as the stroke reaches it (a dot skipped over in a
 * straight line is added first, as on the platform) and the lift. Touch
 * only: rotary and screen-reader users unlock with a PIN.
 */
class CabinPatternView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { invalidate() }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val chosen = mutableListOf<Int>()
    private var interaction: CabinInteraction = CabinInteraction.ParkedOnly
    private var onAction: (CabinKeyguardAction) -> Unit = {}
    private var tracking = false
    private var fingerX = 0f
    private var fingerY = 0f

    /** Refuses strokes, as during a lockout. */
    var locked: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    /** Draws the last stroke in the error color. */
    var error: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = context.getString(R.string.cabin_views_kit_keyguard_pattern_area)
    }

    fun bind(interaction: CabinInteraction, onAction: (CabinKeyguardAction) -> Unit) {
        this.interaction = interaction
        this.onAction = onAction
        invalidate()
    }

    /** Removes the drawn stroke. */
    fun clear() {
        chosen.clear()
        tracking = false
        invalidate()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a stroke would be accepted now. */
    val isActive: Boolean get() = !locked && gate.allows(interaction)

    @get:VisibleForTesting
    internal val cells: List<Int> get() = chosen.toList()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val edge = px(CabinKitDimens.keyWidth * Grid + CabinKitDimens.gapSm * (Grid - 1))
        setMeasuredDimension(resolveSize(edge, widthMeasureSpec), resolveSize(edge, heightMeasureSpec))
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isActive) return false
        fingerX = event.x
        fingerY = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                chosen.clear()
                tracking = true
                error = false
                onAction(CabinKeyguardAction.PatternStart)
                reach(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> if (tracking) reach(event.x, event.y)
            MotionEvent.ACTION_UP -> if (tracking) {
                reach(event.x, event.y)
                tracking = false
                onAction(CabinKeyguardAction.PatternDone)
            }
            MotionEvent.ACTION_CANCEL -> {
                tracking = false
                chosen.clear()
            }
        }
        invalidate()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = KitPalette(context)
        val accent = if (error) p.colors.error else p.colors.primary
        if (chosen.isNotEmpty()) {
            val path = Path()
            chosen.forEachIndexed { index, cell ->
                if (index == 0) path.moveTo(cx(cell), cy(cell)) else path.lineTo(cx(cell), cy(cell))
            }
            if (tracking) path.lineTo(fingerX, fingerY)
            linePaint.color = accent
            linePaint.strokeWidth = px(CabinKitDimens.PIN_DOT) / 2f
            canvas.drawPath(path, linePaint)
        }
        val radius = px(CabinKitDimens.PIN_DOT) / 2f
        for (cell in 0 until Grid * Grid) {
            val on = cell in chosen
            dotPaint.color = if (on) accent else p.colors.onSurface
            dotPaint.alpha = if (isActive || on) Opaque else (Opaque * CabinKitDimens.DISABLED_ALPHA).toInt()
            canvas.drawCircle(cx(cell), cy(cell), if (on) radius * 2 else radius, dotPaint)
        }
    }

    private fun reach(x: Float, y: Float) {
        val hit = (0 until Grid * Grid).firstOrNull { hypot(x - cx(it), y - cy(it)) <= hitRadius() } ?: return
        if (hit in chosen) return
        chosen.lastOrNull()?.let { last ->
            val (r1, c1) = last / Grid to last % Grid
            val (r2, c2) = hit / Grid to hit % Grid
            val straight = (r1 == r2 || c1 == c2 || abs(r1 - r2) == abs(c1 - c2))
            if (straight && abs(r1 - r2) != 1 && abs(c1 - c2) != 1) {
                val middle = (r1 + r2) / 2 * Grid + (c1 + c2) / 2
                if (middle !in chosen) add(middle)
            }
        }
        add(hit)
    }

    private fun add(cell: Int) {
        chosen += cell
        onAction(CabinKeyguardAction.PatternCell(cell))
    }

    private fun step(): Float = (minOf(width, height)) / Grid.toFloat()

    private fun cx(cell: Int): Float = (width - step() * Grid) / 2f + step() * (cell % Grid + Half)

    private fun cy(cell: Int): Float = (height - step() * Grid) / 2f + step() * (cell / Grid + Half)

    private fun hitRadius(): Float = step() * HitFraction

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val Grid = 3
        const val Opaque = 255
        const val HitFraction = 0.35f
        const val Half = 0.5f
    }
}
