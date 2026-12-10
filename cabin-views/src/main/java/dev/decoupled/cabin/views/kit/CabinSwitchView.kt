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
import android.os.Build
import android.util.AttributeSet
import android.view.Gravity
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.Switch
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/**
 * On/off switch for the Views kit; the Views twin of the Compose
 * `CabinSwitch`. State is hoisted: a tap calls the listener with the new
 * value and the caller sets [checked].
 *
 * The Restriction Engine decides whether [interaction] can run; when it
 * can't, the switch keeps its state, dims, and ignores taps. The touch target
 * is at least the touch minimum. With no listener the switch only draws, for
 * a parent row that owns the toggle.
 */
class CabinSwitchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val mark = SelectionMarkView(context, MarkKind.Switch)
    private var listener: ((Boolean) -> Unit)? = null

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

    init {
        addView(mark, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        setOnClickListener { if (isActive) listener?.invoke(!checked) }
        refresh()
    }

    /** Called with the requested value; null leaves the switch display-only. */
    fun setOnCheckedChangeListener(listener: ((Boolean) -> Unit)?) {
        this.listener = listener
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would toggle now. */
    val isActive: Boolean get() = listener != null && gate.allows(interaction)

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

    override fun getAccessibilityClassName(): CharSequence = Switch::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checked
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val state = if (checked) R.string.cabin_views_kit_state_on else R.string.cabin_views_kit_state_off
            info.stateDescription = context.getString(state)
        }
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        mark.checked = checked
        val interactive = listener != null
        val allowed = (interaction == null && !interactive) || gate.allows(interaction)
        mark.alpha = if (allowed) 1f else CabinKitDimens.DISABLED_ALPHA
        isClickable = interactive
        isFocusable = interactive
        importantForAccessibility =
            if (interactive) IMPORTANT_FOR_ACCESSIBILITY_YES else IMPORTANT_FOR_ACCESSIBILITY_NO
        if (interactive) CabinFocus.installRing(this) else foreground = null
        super.setEnabled(!interactive || isActive)
        val min = gate.touchMinPx()
        minimumWidth = min
        minimumHeight = min
    }
}
