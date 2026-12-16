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
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/** Visual weight of a Views kit button; same meaning as the Compose `CabinButtonStyle`. */
enum class CabinButtonStyle {
    /** Primary color; one per region (play/pause, start route). */
    Filled,

    /** Raised surface; secondary actions. */
    Tonal,

    /** No fill; actions inside a toolbar or a row. */
    Plain,

    /** No fill with a visible edge; a secondary action beside a filled one. */
    Outline,
}

/** Container and content color for [style]. */
private fun KitPalette.buttonColors(style: CabinButtonStyle): Pair<Int, Int> = when (style) {
    CabinButtonStyle.Filled -> colors.primary to colors.onPrimary
    CabinButtonStyle.Tonal -> look.surfaceContainerHigh to colors.onSurface
    CabinButtonStyle.Plain, CabinButtonStyle.Outline -> Color.TRANSPARENT to colors.onSurface
}

/** Edge color and width in px for [style], or null for none. */
private fun View.buttonEdge(
    palette: KitPalette,
    style: CabinButtonStyle,
    enabled: Boolean,
): Pair<Int, Int>? {
    val outline = palette.colors.outline
    return when (style) {
        CabinButtonStyle.Tonal -> palette.edge?.let { it to px(CabinKitDimens.HAIRLINE) }
        CabinButtonStyle.Outline -> {
            val color = if (enabled) outline else withAlpha(outline, CabinKitDimens.DISABLED_ALPHA)
            color to px(CabinKitDimens.OUTLINE_STROKE)
        }
        else -> null
    }
}

/**
 * Text button for the Views kit (needs a Cabin theme). The Restriction Engine
 * decides whether [interaction] can run now; when it can't, the button stays
 * in place, dims its label, and ignores taps. Without an [interaction] the
 * button never activates (fail closed).
 *
 * At least the 76 dp touch minimum in both directions, raised further while
 * the host's state asks for larger targets. Shows the Cabin focus ring.
 */
class CabinButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : Button(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var productEnabled = true

    /** What this button does, for the Restriction Engine. */
    var interaction: CabinInteraction? = null
        set(value) {
            field = value
            refresh()
        }

    var style: CabinButtonStyle = CabinButtonStyle.Tonal
        set(value) {
            field = value
            refresh()
        }

    /** Minimum width in dp; the touch minimum applies when it is larger. */
    var minWidthDp: Float = 0f
        set(value) {
            field = value
            refresh()
        }

    init {
        isAllCaps = false
        stateListAnimator = null
        gravity = Gravity.CENTER
        cabinText(CabinTypeStep.Label)
        val gapXl = px(CabinKitDimens.gapXl)
        setPadding(gapXl, 0, gapXl, 0)
        CabinFocus.installRing(this)
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** Product availability; the button activates only when this and the gate both allow. */
    override fun setEnabled(enabled: Boolean) {
        productEnabled = enabled
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    /** True when a tap would run the action now. */
    val isActive: Boolean get() = productEnabled && gate.allows(interaction)

    /**
     * Refuses while blocked. A disabled view still runs its listener from
     * [performClick], which accessibility click actions use, so gate here too.
     */
    override fun performClick(): Boolean = isActive && super.performClick()

    private fun refresh() {
        // Called from super constructors before fields exist.
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val palette = KitPalette(context)
        val (container, content) = palette.buttonColors(style)
        val corner = palette.shape.cornerControlPx
        val edge = buttonEdge(palette, style, isActive)
        background = pressable(roundRect(container, corner, edge?.first, edge?.second ?: 0), content, corner)
        val active = isActive
        super.setEnabled(active)
        setTextColor(if (active) content else withAlpha(content, CabinKitDimens.DISABLED_ALPHA))
        val min = gate.touchMinPx()
        val width = maxOf(min, px(minWidthDp))
        minWidth = width
        minimumWidth = width
        minHeight = min
        minimumHeight = min
    }
}

/**
 * Icon-only button for the Views kit. Set the icon and its spoken label
 * together with [setIcon]. Square, [CabinKitDimens.control] by default, with
 * the icon at [CabinKitDimens.ICON_LG]; gated like [CabinButtonView].
 */
open class CabinIconButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ImageButton(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var productEnabled = true

    @DrawableRes
    private var iconRes: Int = 0

    /** What this button does, for the Restriction Engine. */
    var interaction: CabinInteraction? = null
        set(value) {
            field = value
            refresh()
        }

    var style: CabinButtonStyle = CabinButtonStyle.Tonal
        set(value) {
            field = value
            refresh()
        }

    /** Button edge length in dp; at least the touch minimum. */
    var sizeDp: Float = CabinKitDimens.control
        set(value) {
            field = value
            requestLayout()
            refresh()
        }

    /** Icon edge length in dp. */
    var iconSizeDp: Float = CabinKitDimens.ICON_LG
        set(value) {
            field = value
            refresh()
        }

    init {
        scaleType = ImageView.ScaleType.FIT_CENTER
        stateListAnimator = null
        CabinFocus.installRing(this)
        refresh()
    }

    /** Sets the icon and the label spoken for it. */
    fun setIcon(@DrawableRes icon: Int, description: CharSequence) {
        iconRes = icon
        contentDescription = description
        refresh()
    }

    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    override fun setEnabled(enabled: Boolean) {
        productEnabled = enabled
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val edge = edgePx()
        setMeasuredDimension(resolveSize(edge, widthMeasureSpec), resolveSize(edge, heightMeasureSpec))
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    /** True when a tap would run the action now. */
    val isActive: Boolean get() = productEnabled && gate.allows(interaction)

    /** Refuses while blocked; see [CabinButtonView.performClick]. */
    override fun performClick(): Boolean = isActive && super.performClick()

    private fun edgePx(): Int = maxOf(px(sizeDp), gate.touchMinPx())

    @ColorInt
    internal fun contentColor(): Int = KitPalette(context).buttonColors(style).second

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val palette = KitPalette(context)
        val (container, content) = palette.buttonColors(style)
        val corner = palette.shape.cornerControlPx
        val edge = buttonEdge(palette, style, isActive)
        background = pressable(roundRect(container, corner, edge?.first, edge?.second ?: 0), content, corner)
        val active = isActive
        super.setEnabled(active)
        val tint = if (active) content else withAlpha(content, CabinKitDimens.DISABLED_ALPHA)
        setImageDrawable(if (iconRes != 0) context.kitIcon(iconRes, tint) else null)
        val inset = maxOf(0, (edgePx() - px(iconSizeDp)) / 2)
        setPadding(inset, inset, inset, inset)
    }
}

/**
 * Back arrow (mirrors in right-to-left layouts), gated as
 * [CabinInteraction.NavigateSimple] by default.
 *
 * With [handleSystemBack] on, the button also takes the system back action
 * (hardware key, gesture) through the platform `OnBackInvokedDispatcher`
 * while it is attached, shown and allowed by the Restriction Engine. When the
 * engine blocks it, system back falls through to the window as usual.
 * Needs Android 13 (API 33) or later; on older releases route back yourself.
 */
class CabinBackButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinIconButtonView(context, attrs, defStyleAttr) {

    private var onBack: (() -> Unit)? = null
    private var registered: Any? = null

    /** Also handle the system back action; see the class docs. */
    var handleSystemBack: Boolean = false
        set(value) {
            field = value
            syncSystemBack()
        }

    init {
        interaction = CabinInteraction.NavigateSimple
        setIcon(R.drawable.cabin_ic_arrow_back, context.getString(R.string.cabin_views_kit_bar_back))
        setOnClickListener { onBack?.invoke() }
    }

    /** Called on tap, and on system back when [handleSystemBack] is on. */
    fun setOnBackListener(listener: (() -> Unit)?) {
        onBack = listener
        syncSystemBack()
    }

    /**
     * Runs the back action as the system back callback would: only when the
     * gate allows. Returns whether it ran.
     */
    @VisibleForTesting
    internal fun dispatchSystemBack(): Boolean {
        val action = onBack ?: return false
        if (!isActive) return false
        action()
        return true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncSystemBack()
    }

    override fun onDetachedFromWindow() {
        unregisterSystemBack()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        syncSystemBack()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        // Enabled tracks the gate; re-check registration when it flips.
        syncSystemBack()
    }

    private fun syncSystemBack() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val want = handleSystemBack && onBack != null && isAttachedToWindow && isShown && isActive
        if (want && registered == null) registerSystemBack() else if (!want) unregisterSystemBack()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun registerSystemBack() {
        val dispatcher = findOnBackInvokedDispatcher() ?: return
        val callback = OnBackInvokedCallback { dispatchSystemBack() }
        dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        registered = callback
    }

    private fun unregisterSystemBack() {
        val callback = registered ?: return
        registered = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback as OnBackInvokedCallback)
        }
    }

    /** True while a system back callback is registered. */
    @VisibleForTesting
    internal val isHandlingSystemBack: Boolean get() = registered != null
}
