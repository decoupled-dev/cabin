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

package dev.decoupled.cabin.views.bar

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.foundation.bar.CabinBarLayout
import dev.decoupled.cabin.foundation.bar.CabinBarSlot
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.kit.KitGate
import dev.decoupled.cabin.views.kit.KitPalette
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * The system bar as a host for [CabinBarElement]s in start, center and
 * end slots. Which elements show, and in what order, comes from a
 * [CabinBarLayout]: by default the `cabin_system_bar_start`, `_center`
 * and `_end` string arrays, which an OEM replaces in an RRO. Positions
 * never move while driving: a gated element stays in place, dimmed and
 * inert.
 *
 * Every element is gated by its declared interaction through the
 * Restriction Engine: an explicit [setCompliance] host, else the nearest
 * installed one. With no host every element is blocked (fail closed).
 * Content only: SystemUI owns the window and its insets.
 *
 * Spec: docs/components/specs/system-bar.md
 */
class CabinSystemBarHostView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ViewGroup(context, attrs, defStyleAttr) {

    private val rows = CabinBarSlot.entries.associateWith { slot ->
        LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = when (slot) {
                CabinBarSlot.Start -> Gravity.CENTER_VERTICAL or Gravity.START
                CabinBarSlot.Center -> Gravity.CENTER
                CabinBarSlot.End -> Gravity.CENTER_VERTICAL or Gravity.END
            }
        }
    }
    private val gate = KitGate(this) { applyGates() }
    private var elements: List<CabinBarElement> = emptyList()
    private var layoutOverride: CabinBarLayout? = null
    private var selectedKey: String? = null
    private val frames = mutableMapOf<String, GateFrame>()

    /** The layout in use: the one set with [setLayout], else the resource arrays. */
    val barLayout: CabinBarLayout
        get() = layoutOverride ?: CabinBarLayout.fromArrays(
            resources.getStringArray(R.array.cabin_system_bar_start),
            resources.getStringArray(R.array.cabin_system_bar_center),
            resources.getStringArray(R.array.cabin_system_bar_end),
        )

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        rows.values.forEach(::addView)
        applyChromeColor()
    }

    /** The elements this bar can show; [barLayout] picks and orders them. Keys must be unique. */
    fun setElements(elements: List<CabinBarElement>) {
        require(elements.size == elements.map { it.key }.toSet().size) { "element keys must be unique" }
        this.elements = elements
        rebuild()
    }

    /** Uses [layout] instead of the resource arrays; null goes back to them. */
    fun setLayout(layout: CabinBarLayout?) {
        layoutOverride = layout
        rebuild()
    }

    /** Marks the element for the current destination (home, app grid …); null for none. */
    fun setSelectedKey(key: String?) {
        selectedKey = key
        frames.forEach { (k, frame) -> frame.content.isSelected = k == key }
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        CabinComplianceHost.install(this, host)
        gate.setExplicit(host)
    }

    @VisibleForTesting
    internal fun elementView(key: String): View? = frames[key]?.content

    @VisibleForTesting
    internal fun keysIn(slot: CabinBarSlot): List<String> {
        val row = rows.getValue(slot)
        return (0 until row.childCount).map { (row.getChildAt(it) as GateFrame).key }
    }

    @VisibleForTesting
    internal fun dispositionOf(key: String): GateDisposition? = frames[key]?.disposition

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
        applyChromeColor()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val barHeight = resources.getDimensionPixelSize(TokensR.dimen.cabin_component_system_bar_height)
        val height = resolveSize(barHeight + paddingTop + paddingBottom, heightMeasureSpec)
        val childHeight = MeasureSpec.makeMeasureSpec(height - paddingTop - paddingBottom, MeasureSpec.EXACTLY)
        val unbounded = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        rows.values.forEach { it.measure(unbounded, childHeight) }
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val left = paddingLeft
        val right = measuredWidth - paddingRight
        val top = paddingTop
        val bottom = measuredHeight - paddingBottom
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val start = rows.getValue(CabinBarSlot.Start)
        val end = rows.getValue(CabinBarSlot.End)
        val center = rows.getValue(CabinBarSlot.Center)
        val (leftRow, rightRow) = if (rtl) end to start else start to end
        leftRow.layout(left, top, left + leftRow.measuredWidth, bottom)
        rightRow.layout(right - rightRow.measuredWidth, top, right, bottom)
        val centerLeft = left + (right - left - center.measuredWidth) / 2
        center.layout(centerLeft, top, centerLeft + center.measuredWidth, bottom)
    }

    override fun onRtlPropertiesChanged(layoutDirection: Int) {
        super.onRtlPropertiesChanged(layoutDirection)
        linkFocus()
    }

    private fun rebuild() {
        rows.values.forEach(LinearLayout::removeAllViews)
        frames.clear()
        val byKey = elements.associateBy { it.key }
        val layout = barLayout
        val itemMin = itemMinPx()
        CabinBarSlot.entries.forEach { slot ->
            layout.keys(slot).mapNotNull(byKey::get).forEach { element ->
                val frame = GateFrame(context, element.key, element.createView(context))
                frame.minimumWidth = itemMin
                frame.minimumHeight = itemMin
                frame.content.isSelected = element.key == selectedKey
                frames[element.key] = frame
                rows.getValue(slot).addView(frame)
            }
        }
        linkFocus()
        applyGates()
        requestLayout()
    }

    /** Rotary follows the slots (start, center, end); D-pad left and right follow the screen. */
    private fun linkFocus() {
        val ordered = CabinBarSlot.entries.map { slot ->
            val row = rows.getValue(slot)
            (0 until row.childCount).map { (row.getChildAt(it) as GateFrame).content }
        }
        CabinFocus.linkForward(ordered.flatten())
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        CabinFocus.linkRow(ordered.flatten(), rtl)
    }

    private fun applyGates() {
        val itemMin = itemMinPx()
        val byKey = elements.associateBy { it.key }
        frames.forEach { (key, frame) ->
            val element = byKey[key] ?: return@forEach
            frame.minimumWidth = itemMin
            frame.minimumHeight = itemMin
            frame.disposition = gate.disposition(element.interaction)
        }
    }

    private fun itemMinPx(): Int = maxOf(
        resources.getDimensionPixelSize(TokensR.dimen.cabin_component_system_bar_itemMinSize),
        gate.touchMinPx(),
    )

    private fun applyChromeColor() {
        setBackgroundColor(KitPalette(context).colors.container)
    }
}

/**
 * Holds one element's view and enforces its gate: while the disposition
 * is not Allow it dims the view, disables it, and swallows touches and
 * activation keys, so even a custom OEM view cannot be activated.
 */
internal class GateFrame(context: Context, val key: String, val content: View) : FrameLayout(context) {

    private val clickable = content.isClickable
    private val longClickable = content.isLongClickable

    var disposition: GateDisposition = GateDisposition.Block
        set(value) {
            field = value
            val allowed = value == GateDisposition.Allow
            content.isEnabled = allowed
            content.isClickable = allowed && clickable
            content.isLongClickable = allowed && longClickable
            alpha = when (value) {
                GateDisposition.Allow -> 1f
                GateDisposition.Substitute -> SubstituteAlpha
                GateDisposition.Block -> BlockAlpha
            }
        }

    init {
        addView(content, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.CENTER))
        disposition = GateDisposition.Block
    }

    private val inert: Boolean get() = disposition != GateDisposition.Allow

    // While gated the frame takes every gesture from its child and, not being
    // clickable itself, lets it fall through unhandled.
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = inert || super.onInterceptTouchEvent(ev)

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (inert && event.keyCode in ActivationKeys) return true
        return super.dispatchKeyEvent(event)
    }

    /** Whether the element may be activated now. */
    val open: Boolean get() = !inert

    private companion object {
        const val SubstituteAlpha = 0.55f
        const val BlockAlpha = 0.4f
        val ActivationKeys = setOf(
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_SPACE,
        )
    }
}

/**
 * Runs [onClick] only while the nearest [GateFrame] allows its element.
 * Outside a host there is no gate, so it fails closed. A click from code
 * or accessibility does not pass the frame's touch filter, so standard
 * elements check here as well.
 */
internal fun View.gatedClick(onClick: () -> Unit) {
    setOnClickListener {
        var current = it.parent
        while (current != null && current !is GateFrame) current = current.parent
        if ((current as? GateFrame)?.open == true) onClick()
    }
}
