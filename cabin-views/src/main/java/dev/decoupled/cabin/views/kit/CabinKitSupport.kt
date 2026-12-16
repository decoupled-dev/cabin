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
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinActiveStyle
import dev.decoupled.cabin.tokens.CabinEdgeStyle
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinResolvedColors
import dev.decoupled.cabin.views.theme.CabinResolvedLookColors
import dev.decoupled.cabin.views.theme.CabinResolvedShape
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import kotlin.math.roundToInt

/** Shared plumbing for the Views kit. Not public API. */

/** [dp] in whole pixels for this view's display, at least 1 for positive values. */
internal fun View.px(dp: Float): Int = context.px(dp)

internal fun Context.px(dp: Float): Int {
    val px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)
    return if (px > 0f) maxOf(1, px.roundToInt()) else 0
}

/** Look colors, safety colors and corners from the current Cabin theme. */
internal class KitPalette(context: Context) {
    val colors: CabinResolvedColors = CabinThemeResolver.resolveColors(context)
    val look: CabinResolvedLookColors = CabinThemeResolver.resolveLookColors(context)
    val shape: CabinResolvedShape = CabinThemeResolver.resolveShape(context)
    val activeStyle: CabinActiveStyle = CabinThemeResolver.resolveActiveStyle(context)
    val edgeStyle: CabinEdgeStyle = CabinThemeResolver.resolveEdgeStyle(context)

    /**
     * The look's raised surface for panels, cards and sheets: the Views twin of
     * Compose `look.colors.surface`. Theme Kit `colors.surface` is the window
     * background (bars and pages draw on it), so a kit surface filled with it
     * disappears in looks without edges; rule CR010 flags that.
     */
    @get:ColorInt
    val surface: Int get() = colors.container

    /** The look's edge color, or null when it draws no edges; the Views twin of Compose `edgeBorder`. */
    @get:ColorInt
    val edge: Int? get() = if (edgeStyle == CabinEdgeStyle.None) null else colors.outline

    /**
     * Colors for a selected or on control in this look's active style, else
     * the resting pair. Mirrors the Compose `cabinActiveColors`: Underline
     * keeps a raised surface and adds a primary bar; the other styles fill
     * with the primary container.
     */
    fun active(on: Boolean, @ColorInt restingContainer: Int, @ColorInt restingContent: Int): ActiveColors = when {
        !on -> ActiveColors(restingContainer, restingContent, null)
        activeStyle == CabinActiveStyle.Underline -> ActiveColors(
            look.surfaceContainerHigh,
            colors.onSurface,
            colors.primary,
        )
        else -> ActiveColors(look.primaryContainer, look.onPrimaryContainer, null)
    }
}

/** Container, content and optional bottom indicator bar for one control state. */
internal data class ActiveColors(
    @ColorInt val container: Int,
    @ColorInt val content: Int,
    @ColorInt val indicator: Int?,
)

/**
 * Sets a rounded background in [colors]: the container, an optional
 * hairline [edge], the indicator bar along the bottom (clipped to the
 * corners), and a ripple in the content color when [pressable].
 */
internal fun View.setActiveBackground(
    colors: ActiveColors,
    cornerPx: Float,
    @ColorInt edge: Int? = null,
    pressable: Boolean = true,
) {
    val base = roundRect(colors.container, cornerPx, edge, if (edge != null) px(CabinKitDimens.HAIRLINE) else 0)
    val content: Drawable = if (colors.indicator == null) {
        base
    } else {
        LayerDrawable(arrayOf(base, ColorDrawable(colors.indicator))).apply {
            setLayerGravity(1, Gravity.BOTTOM or Gravity.FILL_HORIZONTAL)
            setLayerHeight(1, px(CabinKitDimens.activeIndicator))
        }
    }
    background = if (pressable) pressable(content, colors.content, cornerPx) else content
    clipToOutline = colors.indicator != null
}

/**
 * [KitPalette] cached for a view that draws itself, so `onDraw` allocates
 * nothing. Call [invalidate] on attach and on configuration change (day/night,
 * look overlay swaps).
 */
internal class PaletteCache(private val view: View) {
    private var cached: KitPalette? = null

    fun get(): KitPalette = cached ?: KitPalette(view.context).also { cached = it }

    fun invalidate() {
        cached = null
    }
}

/** [color] at [alpha] (0..1), keeping its RGB. */
@ColorInt
internal fun withAlpha(@ColorInt color: Int, alpha: Float): Int =
    Color.argb(
        (Color.alpha(color) * alpha).roundToInt().coerceIn(0, MaxAlpha),
        Color.red(color),
        Color.green(color),
        Color.blue(color),
    )

/**
 * The Views twin of Compose `CabinSurface`: a rounded [fill] with the look's
 * edge (a hairline in the outline color, or none). Every non-pressable kit
 * background that follows the look's edge is drawn with it, so a change to
 * the edge reaches every view; a raw `roundRect` with the outline fails rule
 * CR010.
 */
internal fun View.surfaceBackground(p: KitPalette, @ColorInt fill: Int, cornerPx: Float): GradientDrawable =
    roundRect(fill, cornerPx, p.edge, if (p.edge != null) px(CabinKitDimens.HAIRLINE) else 0)

/** Rounded fill, optional stroke. */
internal fun roundRect(
    @ColorInt fill: Int,
    cornerPx: Float,
    @ColorInt stroke: Int? = null,
    strokePx: Int = 0,
): GradientDrawable = GradientDrawable().apply {
    setColor(fill)
    cornerRadius = cornerPx
    if (stroke != null && strokePx > 0) setStroke(strokePx, stroke)
}

/** [content] wrapped in a ripple in [rippleOn] at the pressed-state alpha. */
internal fun pressable(content: Drawable, @ColorInt rippleOn: Int, cornerPx: Float): Drawable =
    RippleDrawable(
        ColorStateList.valueOf(withAlpha(rippleOn, PressedAlpha)),
        content,
        roundRect(rippleOn, cornerPx),
    )

private const val PressedAlpha = 0.12f
private const val MaxAlpha = 255

/** A Cabin icon tinted [tint]; mutated so the tint stays local. */
internal fun Context.kitIcon(@DrawableRes res: Int, @ColorInt tint: Int): Drawable =
    requireNotNull(getDrawable(res)) { "Missing drawable $res" }.mutate().apply { setTint(tint) }

/**
 * Kit text style for [step] of the type ramp (ADR 0012): size, line height,
 * the look's family and weight, tabular figures, and for [CabinTypeStep.Label]
 * the look's casing and tracking. The Views twin of the Compose
 * `CabinLookType` field for the same step; rule CR011 keeps kit text on it.
 * [weightOf] takes the weight of another step, the twin of Compose
 * `look.type.body.copy(fontWeight = look.type.label.fontWeight)`. For tabular
 * figures on a step without them, set `fontFeatureSettings = "tnum"` after.
 */
internal fun TextView.cabinText(step: CabinTypeStep, weightOf: CabinTypeStep? = null) {
    val style = CabinThemeResolver.resolveTextStyle(context, step)
    val weighted = if (weightOf == null) {
        style
    } else {
        style.copy(weight = CabinThemeResolver.resolveTextStyle(context, weightOf).weight)
    }
    weighted.applyTo(this)
}

/**
 * Restriction Engine access for one kit view: an explicit host from
 * `setCompliance`, else the nearest host installed on an ancestor (looked up
 * on attach). No host means fail closed: every interaction is blocked, the
 * same contract as the Compose kit without a CabinTheme.
 */
internal class KitGate(private val view: View, private val onChange: () -> Unit) {
    private var explicit: CabinComplianceHost? = null
    private var found: CabinComplianceHost? = null
    private var listening: CabinComplianceHost? = null
    private val listener: () -> Unit = { onChange() }

    val host: CabinComplianceHost? get() = explicit ?: found

    fun setExplicit(host: CabinComplianceHost?) {
        explicit = host
        relisten()
        onChange()
    }

    fun disposition(interaction: CabinInteraction?): GateDisposition =
        if (interaction == null) GateDisposition.Block else host?.disposition(interaction) ?: GateDisposition.Block

    fun allows(interaction: CabinInteraction?): Boolean = disposition(interaction) == GateDisposition.Allow

    /**
     * The Restriction Engine's text limit now, or null for none. Fails
     * closed: with no host the platform default applies.
     */
    fun maxStringLength(): Int? {
        val h = host ?: return VehicleUiState.DEFAULT_MAX_STRING_LENGTH
        return h.maxStringLength()
    }

    /** The Restriction Engine's list item limit now, or null for none; fails closed like [maxStringLength]. */
    fun maxContentItems(): Int? {
        val h = host ?: return VehicleUiState.DEFAULT_MAX_CONTENT_ITEMS
        return h.maxContentItems()
    }

    /** Whether message text may show now; false with no host (fails closed). */
    fun allowsMessageText(): Boolean = host?.allowsMessageText() ?: false

    /** Whether a dial pad may show now; false with no host (fails closed). */
    fun allowsDialpad(): Boolean = host?.allowsDialpad() ?: false

    /** Touch minimum in px: the token, raised by the host's minimum while moving. */
    fun touchMinPx(): Int {
        val hostDp = host?.touchTargetMinDp()?.toFloat() ?: 0f
        return view.px(maxOf(CabinKitDimens.touchMin, hostDp))
    }

    fun onAttached() {
        found = CabinComplianceHost.nearest(view)
        relisten()
        onChange()
    }

    fun onDetached() {
        listening?.removeOnChangeListener(listener)
        listening = null
        found = null
    }

    private fun relisten() {
        // Listen only while attached, so a long-lived host never holds a detached view.
        val target = if (view.isAttachedToWindow) host else null
        if (target === listening) return
        listening?.removeOnChangeListener(listener)
        target?.addOnChangeListener(listener)
        listening = target
    }
}
