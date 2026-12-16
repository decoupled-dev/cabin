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

package dev.decoupled.cabin.views.theme

import android.content.Context
import android.content.res.Configuration
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import dev.decoupled.cabin.tokens.CabinActiveStyle
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinEdgeStyle
import dev.decoupled.cabin.tokens.CabinFontSlot
import dev.decoupled.cabin.tokens.CabinLook
import dev.decoupled.cabin.tokens.CabinLookSpec
import dev.decoupled.cabin.tokens.CabinLooks
import dev.decoupled.cabin.tokens.CabinTypeRamp
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.tokens.CabinWeightSlot
import dev.decoupled.cabin.tokens.fontFamily
import dev.decoupled.cabin.tokens.fontWeight
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Resolves Cabin token roles from a themed [Context].
 *
 * Prefer applying [CabinThemes.ThemeCabin] (or an overlay) so attrs resolve;
 * do not hardcode hex in widgets. OEM brand remaps via theme overlay / RRO
 * without forking Theme Kit or future bar widgets (ADR 0003).
 *
 * No AppCompat / Material dependency — platform DayNight + cabin-tokens only.
 */
object CabinThemeResolver {

    /**
     * Resolve a single cabin_* theme attribute to an ARGB color.
     *
     * @throws IllegalArgumentException if the attribute is not set on the theme
     */
    @ColorInt
    fun color(context: Context, @AttrRes attr: Int): Int {
        val typedValue = TypedValue()
        val resolved = context.theme.resolveAttribute(attr, typedValue, true)
        require(resolved) {
            "Theme attribute 0x${Integer.toHexString(attr)} is not set. " +
                "Apply Theme.Cabin / ThemeOverlay.Cabin (or an OEM overlay)."
        }
        return when {
            typedValue.resourceId != 0 ->
                context.resources.getColor(typedValue.resourceId, context.theme)
            typedValue.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT ->
                typedValue.data
            else -> error(
                "Theme attribute 0x${Integer.toHexString(attr)} did not resolve to a color",
            )
        }
    }

    /** All semantic + scheme color roles from the current theme. */
    fun resolveColors(context: Context): CabinResolvedColors {
        val attr = CabinThemes.Attr
        return CabinResolvedColors(
            primary = color(context, attr.colorPrimary),
            onPrimary = color(context, attr.colorOnPrimary),
            secondary = color(context, attr.colorSecondary),
            onSecondary = color(context, attr.colorOnSecondary),
            surface = color(context, attr.colorSurface),
            onSurface = color(context, attr.colorOnSurface),
            surfaceVariant = color(context, attr.colorSurfaceVariant),
            outline = color(context, attr.colorOutline),
            container = color(context, attr.colorContainer),
            onContainer = color(context, attr.colorOnContainer),
            success = color(context, attr.colorSuccess),
            warning = color(context, attr.colorWarning),
            error = color(context, attr.colorError),
            charging = color(context, attr.colorCharging),
            climate = color(context, attr.colorClimate),
            mediaAccent = color(context, attr.colorMediaAccent),
            scrim = color(context, attr.colorScrim),
            critical = color(context, attr.colorCritical),
            adasActive = color(context, attr.colorAdasActive),
            privacy = color(context, attr.colorPrivacy),
            focusRing = color(context, attr.colorFocusRing),
        )
    }

    /** Look-only roles and locked safety containers from the current theme. */
    fun resolveLookColors(context: Context): CabinResolvedLookColors {
        val attr = CabinThemes.Attr
        return CabinResolvedLookColors(
            background = color(context, attr.colorBackground),
            surfaceContainerHigh = color(context, attr.colorSurfaceContainerHigh),
            onSurfaceVariant = color(context, attr.colorOnSurfaceVariant),
            onSurfaceMuted = color(context, attr.colorOnSurfaceMuted),
            primaryContainer = color(context, attr.colorPrimaryContainer),
            onPrimaryContainer = color(context, attr.colorOnPrimaryContainer),
            warningContainer = color(context, attr.colorWarningContainer),
            errorContainer = color(context, attr.colorErrorContainer),
            chargingContainer = color(context, attr.colorChargingContainer),
        )
    }

    /**
     * Resolve a cabin_shapeCorner* theme attribute to pixels.
     *
     * @throws IllegalArgumentException if the attribute is not set on the theme
     */
    fun dimension(context: Context, @AttrRes attr: Int): Float {
        val typedValue = TypedValue()
        val resolved = context.theme.resolveAttribute(attr, typedValue, true)
        require(resolved && typedValue.type == TypedValue.TYPE_DIMENSION) {
            "Theme attribute 0x${Integer.toHexString(attr)} is not a dimension. " +
                "Apply Theme.Cabin / ThemeOverlay.Cabin (or a look overlay)."
        }
        return typedValue.getDimension(context.resources.displayMetrics)
    }

    /** Look corner radii from the current theme. */
    fun resolveShape(context: Context): CabinResolvedShape {
        val attr = CabinThemes.Attr
        val control = dimension(context, attr.shapeCornerControl)
        val density = context.resources.displayMetrics.density
        return CabinResolvedShape(
            cornerLargePx = dimension(context, attr.shapeCornerLarge),
            cornerMediumPx = dimension(context, attr.shapeCornerMedium),
            cornerControlPx = control,
            controlIsPill = control / density >= CabinLookSpec.PILL_THRESHOLD_DP,
        )
    }

    /**
     * The look's active style (how selected and on states are drawn), from
     * `cabin_activeStyle`. Tonal when the theme does not set it, as with an
     * OEM theme written before the attr existed.
     */
    fun resolveActiveStyle(context: Context): CabinActiveStyle {
        val typedValue = TypedValue()
        val found = context.theme.resolveAttribute(CabinThemes.Attr.activeStyle, typedValue, true)
        if (!found || typedValue.type !in TypedValue.TYPE_FIRST_INT..TypedValue.TYPE_LAST_INT) {
            return CabinActiveStyle.Tonal
        }
        return when (typedValue.data) {
            ActiveUnderline -> CabinActiveStyle.Underline
            ActiveSolid -> CabinActiveStyle.Solid
            ActiveInvert -> CabinActiveStyle.Invert
            else -> CabinActiveStyle.Tonal
        }
    }

    /**
     * The look's edge style (whether surfaces draw a hairline in the outline
     * color), from `cabin_edgeStyle`; mirrors Compose `edgeBorder`. Line when
     * the theme does not set it, as with an OEM theme written before the attr
     * existed, which keeps the outlines those themes were drawn with.
     */
    fun resolveEdgeStyle(context: Context): CabinEdgeStyle {
        val typedValue = TypedValue()
        val found = context.theme.resolveAttribute(CabinThemes.Attr.edgeStyle, typedValue, true)
        if (!found || typedValue.type !in TypedValue.TYPE_FIRST_INT..TypedValue.TYPE_LAST_INT) {
            return CabinEdgeStyle.Line
        }
        return when (typedValue.data) {
            EdgeNone -> CabinEdgeStyle.None
            EdgeGlass -> CabinEdgeStyle.Glass
            else -> CabinEdgeStyle.Line
        }
    }

    /** True when the theme's look sets labels in capitals (`cabin_labelAllCaps`); false when unset. */
    fun resolveLabelAllCaps(context: Context): Boolean {
        val typedValue = TypedValue()
        val found = context.theme.resolveAttribute(CabinThemes.Attr.labelAllCaps, typedValue, true)
        return found && typedValue.type == TypedValue.TYPE_INT_BOOLEAN && typedValue.data != 0
    }

    /** The look's label letter tracking in em (`cabin_labelTracking`); 0 when unset. */
    fun resolveLabelTracking(context: Context): Float {
        val typedValue = TypedValue()
        val found = context.theme.resolveAttribute(CabinThemes.Attr.labelTracking, typedValue, true)
        return if (found && typedValue.type == TypedValue.TYPE_FLOAT) typedValue.float else 0f
    }

    /**
     * Text style for [step] of the kit type ramp (ADR 0012): the Views twin of
     * the Compose `CabinLookType` field for the same step. Size and line height
     * come from the `cabin_type_ramp_*` dimens; family and weight from the
     * look's `cabin_fontFamily*` and `cabin_fontWeight*` attrs, picked by the
     * step's slots. A theme written before those attrs existed falls back to
     * the default look's families and weights.
     */
    fun resolveTextStyle(context: Context, step: CabinTypeStep): CabinResolvedTextStyle {
        val ramp = CabinTypeRamp.spec(step)
        val fallback = CabinLooks.spec(CabinLooks.Default)
        val res = context.resources
        val (sizeRes, lineRes) = rampDimens(step)
        val familyAttr = when (ramp.font) {
            CabinFontSlot.Ui -> CabinThemes.Attr.fontFamilyUi
            CabinFontSlot.Display -> CabinThemes.Attr.fontFamilyDisplay
            CabinFontSlot.Label -> CabinThemes.Attr.fontFamilyLabel
        }
        val weightAttr = when (ramp.weight) {
            CabinWeightSlot.Display -> CabinThemes.Attr.fontWeightDisplay
            CabinWeightSlot.Title -> CabinThemes.Attr.fontWeightTitle
            CabinWeightSlot.Label -> CabinThemes.Attr.fontWeightLabel
            CabinWeightSlot.Regular -> null
        }
        val label = step == CabinTypeStep.Label
        return CabinResolvedTextStyle(
            sizePx = res.getDimension(sizeRes),
            lineHeightPx = res.getDimension(lineRes),
            familyName = stringAttr(context, familyAttr) ?: fallback.fontFamily(ramp.font),
            weight = weightAttr?.let { intAttr(context, it) } ?: fallback.fontWeight(ramp.weight),
            tabular = ramp.tabular,
            allCaps = label && resolveLabelAllCaps(context),
            letterSpacingEm = if (label) resolveLabelTracking(context) else 0f,
        )
    }

    private fun rampDimens(step: CabinTypeStep): Pair<Int, Int> = when (step) {
        CabinTypeStep.NumeralHero ->
            TokensR.dimen.cabin_type_ramp_numeralHero_size to TokensR.dimen.cabin_type_ramp_numeralHero_lineHeight
        CabinTypeStep.NumeralLarge ->
            TokensR.dimen.cabin_type_ramp_numeralLarge_size to TokensR.dimen.cabin_type_ramp_numeralLarge_lineHeight
        CabinTypeStep.NumeralMedium ->
            TokensR.dimen.cabin_type_ramp_numeralMedium_size to TokensR.dimen.cabin_type_ramp_numeralMedium_lineHeight
        CabinTypeStep.NumeralSmall ->
            TokensR.dimen.cabin_type_ramp_numeralSmall_size to TokensR.dimen.cabin_type_ramp_numeralSmall_lineHeight
        CabinTypeStep.Title ->
            TokensR.dimen.cabin_type_ramp_title_size to TokensR.dimen.cabin_type_ramp_title_lineHeight
        CabinTypeStep.TitleSmall ->
            TokensR.dimen.cabin_type_ramp_titleSmall_size to TokensR.dimen.cabin_type_ramp_titleSmall_lineHeight
        CabinTypeStep.Body ->
            TokensR.dimen.cabin_type_ramp_body_size to TokensR.dimen.cabin_type_ramp_body_lineHeight
        CabinTypeStep.Label ->
            TokensR.dimen.cabin_type_ramp_label_size to TokensR.dimen.cabin_type_ramp_label_lineHeight
    }

    private fun stringAttr(context: Context, @AttrRes attr: Int): String? {
        val typedValue = TypedValue()
        val found = context.theme.resolveAttribute(attr, typedValue, true)
        return if (found && typedValue.type == TypedValue.TYPE_STRING) typedValue.string?.toString() else null
    }

    private fun intAttr(context: Context, @AttrRes attr: Int): Int? {
        val typedValue = TypedValue()
        val found = context.theme.resolveAttribute(attr, typedValue, true)
        return if (found && typedValue.type in TypedValue.TYPE_FIRST_INT..TypedValue.TYPE_LAST_INT) typedValue.data else null
    }

    // cabin_activeStyle values, as tools/cabin_looks.py writes them.
    private const val ActiveUnderline = 1
    private const val ActiveSolid = 2
    private const val ActiveInvert = 3
    private const val EdgeNone = 0
    private const val EdgeGlass = 2

    /**
     * Wrap [base] with [themeResId] (typically [CabinThemes.ThemeCabin] or an overlay).
     */
    fun wrap(base: Context, @StyleRes themeResId: Int): Context =
        ContextThemeWrapper(base, themeResId)

    /**
     * Wrap [base] with the [look] overlay ([CabinThemes.lookOverlay]). The overlay
     * carries every Cabin attr, so [base] need not already use a Cabin theme.
     * Apply an OEM brand overlay on the returned context, not on [base].
     */
    fun wrap(base: Context, look: CabinLook): Context =
        ContextThemeWrapper(base, CabinThemes.lookOverlay(look))

    /**
     * Infer [CabinColorScheme] from the context configuration's night bit.
     * Useful for tests and diagnostics; widgets should still prefer theme attrs.
     */
    fun colorSchemeOf(context: Context): CabinColorScheme {
        val night =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (night == Configuration.UI_MODE_NIGHT_YES) {
            CabinColorScheme.Night
        } else {
            CabinColorScheme.Day
        }
    }
}
