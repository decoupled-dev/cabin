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
import android.graphics.Color
import android.os.Build
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import android.widget.ToggleButton
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

// Selection controls for the Views kit, the twins of the Compose
// CabinCheckbox, CabinRadio, CabinRadioGroup, CabinToggleButton and
// CabinSegmentedControl. State is hoisted: a tap reports the requested value
// and the caller sets it. Blocked controls keep their state, dim, and ignore
// taps, including accessibility clicks.

/**
 * A mark (checkbox or radio) with an optional label; the whole row is the
 * touch target, at least the touch minimum.
 */
sealed class CabinChoiceView(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
    private val kind: MarkKind,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val mark = SelectionMarkView(context, kind)
    private val labelView = TextView(context)
    internal var on: Boolean = false
        set(value) {
            field = value
            refresh()
        }

    /** What choosing this does, for the Restriction Engine. */
    var interaction: CabinInteraction? = null
        set(value) {
            field = value
            refresh()
        }

    /** Text after the mark, or null for the mark alone. */
    var label: CharSequence?
        get() = labelView.text.takeIf { labelView.visibility == VISIBLE }
        set(value) {
            labelView.text = value
            labelView.visibility = if (value == null) GONE else VISIBLE
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val gapSm = px(CabinKitDimens.gapSm)
        setPadding(gapSm, 0, gapSm, 0)
        addView(mark, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        labelView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        labelView.maxLines = 1
        labelView.ellipsize = TextUtils.TruncateAt.END
        labelView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(
            labelView,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = px(CabinKitDimens.gapMd)
            },
        )
        label = null
        isClickable = true
        isFocusable = true
        setOnClickListener { if (isActive) onActivate() }
        refresh()
    }

    internal abstract fun onActivate()

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would act now. */
    val isActive: Boolean get() = gate.allows(interaction)

    /** Refuses while blocked; see [CabinButtonView.performClick]. */
    override fun performClick(): Boolean = isActive && super.performClick()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence =
        if (kind == MarkKind.Radio) RadioButton::class.java.name else CheckBox::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = on
        info.text = labelView.text
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        mark.checked = on
        val alpha = if (isActive) 1f else CabinKitDimens.DISABLED_ALPHA
        mark.alpha = alpha
        labelView.alpha = alpha
        labelView.setTextColor(p.colors.onSurface)
        val corner = p.shape.cornerControlPx
        background = pressable(roundRect(Color.TRANSPARENT, corner), p.colors.onSurface, corner)
        CabinFocus.installRing(this)
        super.setEnabled(isActive)
        val min = gate.touchMinPx()
        minimumWidth = min
        minimumHeight = min
    }
}

/** Checkbox with an optional label; the Views twin of the Compose `CabinCheckbox`. */
class CabinCheckboxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinChoiceView(context, attrs, defStyleAttr, MarkKind.Checkbox) {
    private var listener: ((Boolean) -> Unit)? = null

    var checked: Boolean
        get() = on
        set(value) {
            on = value
        }

    /** Called with the requested value; set [checked] to apply it. */
    fun setOnCheckedChangeListener(listener: ((Boolean) -> Unit)?) {
        this.listener = listener
    }

    override fun onActivate() {
        listener?.invoke(!checked)
    }
}

/** Radio button with an optional label; the Views twin of the Compose `CabinRadio`. */
class CabinRadioView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinChoiceView(context, attrs, defStyleAttr, MarkKind.Radio) {
    private var listener: (() -> Unit)? = null

    /** Whether this option is the chosen one. */
    var checked: Boolean
        get() = on
        set(value) {
            on = value
        }

    /** Called when the driver picks this option; set [checked] to apply it. */
    fun setOnSelectListener(listener: (() -> Unit)?) {
        this.listener = listener
    }

    override fun onActivate() {
        listener?.invoke()
    }
}

/** Vertical list of [CabinRadioView] rows; one option is selected at a time. */
class CabinRadioGroupView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private var host: CabinComplianceHost? = null

    init {
        orientation = VERTICAL
    }

    /** @param selectedIndex index into [options], or -1 for none */
    fun bind(
        options: List<CharSequence>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit,
        interaction: CabinInteraction,
    ) {
        require(selectedIndex in -1 until options.size) { "selectedIndex out of range" }
        while (childCount > options.size) removeViewAt(childCount - 1)
        while (childCount < options.size) {
            val radio = CabinRadioView(context)
            if (host != null) radio.setCompliance(host)
            addView(radio, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        options.forEachIndexed { index, option ->
            (getChildAt(index) as CabinRadioView).apply {
                label = option
                checked = index == selectedIndex
                this.interaction = interaction
                setOnSelectListener { if (index != selectedIndex) onSelect(index) }
            }
        }
    }

    /** Uses [host] instead of the nearest installed one, for every option. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        for (i in 0 until childCount) (getChildAt(i) as CabinRadioView).setCompliance(host)
    }

    /** The option rows, in order. */
    @get:VisibleForTesting
    internal val options: List<CabinRadioView> get() = (0 until childCount).map { getChildAt(it) as CabinRadioView }
}

// ---------------------------------------------------------------- toggle button

/**
 * Button with an on/off state, filled with the primary color while on; the
 * Views twin of the Compose `CabinToggleButton`. State is hoisted.
 */
class CabinToggleButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : Button(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var listener: ((Boolean) -> Unit)? = null

    @DrawableRes
    private var iconRes = 0

    var checked: Boolean = false
        set(value) {
            field = value
            refresh()
        }

    /** What toggling does, for the Restriction Engine. */
    var interaction: CabinInteraction? = null
        set(value) {
            field = value
            refresh()
        }

    /** Spoken state ("On", "Level 2 of 3"); defaults to On or Off. */
    var stateText: CharSequence? = null

    /**
     * False when the control's own state is unknown (the vehicle reading is
     * not live): shown disabled and announced as unavailable. The
     * compliance gate applies on top.
     */
    var available: Boolean = true
        set(value) {
            field = value
            refresh()
        }

    init {
        isAllCaps = false
        stateListAnimator = null
        gravity = Gravity.CENTER
        labelStyle()
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, 0, gapLg, 0)
        compoundDrawablePadding = px(CabinKitDimens.gapSm)
        CabinFocus.installRing(this)
        setOnClickListener { if (isActive) listener?.invoke(!checked) }
        refresh()
    }

    /** Leading icon, or 0 for none; tinted with the label. */
    fun setIcon(@DrawableRes icon: Int) {
        iconRes = icon
        refresh()
    }

    /** Called with the requested value; set [checked] to apply it. */
    fun setOnCheckedChangeListener(listener: ((Boolean) -> Unit)?) {
        this.listener = listener
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would toggle now. */
    val isActive: Boolean get() = available && gate.allows(interaction)

    /** Refuses while blocked; see [CabinButtonView.performClick]. */
    override fun performClick(): Boolean = isActive && super.performClick()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = ToggleButton::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checked
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val fallback = when {
                !available -> R.string.cabin_views_kit_value_unavailable_a11y
                checked -> R.string.cabin_views_kit_state_on
                else -> R.string.cabin_views_kit_state_off
            }
            info.stateDescription = stateText ?: context.getString(fallback)
        }
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val colors = p.active(checked, p.look.surfaceContainerHigh, p.colors.onSurface)
        val content = colors.content
        setActiveBackground(colors, p.shape.cornerControlPx, edge = p.colors.outline)
        val active = isActive
        val shown = if (active) content else withAlpha(content, CabinKitDimens.DISABLED_ALPHA)
        setTextColor(shown)
        val icon = if (iconRes == 0) null else context.kitIcon(iconRes, shown)
        val iconPx = px(CabinKitDimens.iconMd)
        icon?.setBounds(0, 0, iconPx, iconPx)
        setCompoundDrawablesRelative(icon, null, null, null)
        super.setEnabled(active)
        val min = gate.touchMinPx()
        minWidth = min
        minimumWidth = min
        minHeight = min
        minimumHeight = min
    }
}

// ---------------------------------------------------------------- segmented control

/**
 * One-of-many selector on a recessed track (fan levels, drive modes); the
 * Views twin of the Compose `CabinSegmentedControl`. Segments share the
 * width equally.
 */
class CabinSegmentedControlView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var interaction: CabinInteraction? = null
    private var selectedIndex = -1

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val inset = px(CabinKitDimens.TRACK_INSET)
        setPadding(inset, 0, inset, 0)
        minimumHeight = px(CabinKitDimens.control)
    }

    /**
     * @param selectedIndex index into [options], or -1 for none
     * @param descriptions spoken name per option; defaults to the labels
     */
    @JvmOverloads
    fun bind(
        options: List<CharSequence>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit,
        interaction: CabinInteraction,
        descriptions: List<CharSequence> = options,
    ) {
        require(selectedIndex in -1 until options.size) { "selectedIndex out of range" }
        require(descriptions.size == options.size) { "one description per option" }
        this.interaction = interaction
        this.selectedIndex = selectedIndex
        while (childCount > options.size) removeViewAt(childCount - 1)
        while (childCount < options.size) {
            addView(
                Segment(context),
                LayoutParams(0, px(CabinKitDimens.controlInset), 1f).apply {
                    marginEnd = px(CabinKitDimens.gapXs)
                },
            )
        }
        options.forEachIndexed { index, option ->
            (getChildAt(index) as Segment).apply {
                text = option
                contentDescription = descriptions[index]
                setOnClickListener {
                    if (isActive && index != this@CabinSegmentedControlView.selectedIndex) onSelect(index)
                }
            }
        }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when picking a segment would act now. */
    val isActive: Boolean get() = gate.allows(interaction)

    /** The segments, in order. */
    @get:VisibleForTesting
    internal val segments: List<TextView> get() = (0 until childCount).map { getChildAt(it) as TextView }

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
        segments.forEachIndexed { index, segment ->
            val on = index == selectedIndex
            val colors = p.active(on, Color.TRANSPARENT, p.look.onSurfaceVariant)
            val content = colors.content
            segment.setActiveBackground(colors, corner)
            segment.setTextColor(if (active) content else withAlpha(content, CabinKitDimens.DISABLED_ALPHA))
            segment.isSelected = on
            segment.isEnabled = active
        }
    }

    /** One segment: a centered label announced as a radio button. */
    private class Segment(context: Context) : TextView(context) {
        init {
            gravity = Gravity.CENTER
            labelStyle()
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
