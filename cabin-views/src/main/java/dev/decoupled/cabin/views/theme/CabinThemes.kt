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

import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import dev.decoupled.cabin.tokens.CabinLook
import dev.decoupled.cabin.tokens.R as TokensR
import dev.decoupled.cabin.views.R as ViewsR

/**
 * Cabin Theme Kit style identifiers (Views-first).
 *
 * Apply [ThemeCabin] / [ThemeCabinDayNight] as an activity/application theme, or
 * layer [ThemeOverlayCabin] / [ThemeOverlayCabinOemBrandDemo] on a host theme.
 * Both bind the default look ([dev.decoupled.cabin.tokens.CabinLooks.Default]);
 * [lookOverlay] picks another look. Safety roles stay locked under every look.
 * Widgets resolve colors via [CabinThemeResolver] — never hardcoded hex.
 *
 * System/Status bar widgets use the same Theme Kit attrs for day/night chrome.
 */
object CabinThemes {
    /** Default DayNight theme resolving cabin-tokens roles. */
    @StyleRes
    val ThemeCabin: Int = ViewsR.style.Theme_Cabin

    /** Alias documenting DayNight UiMode contract (same as [ThemeCabin]). */
    @StyleRes
    val ThemeCabinDayNight: Int = ViewsR.style.Theme_Cabin_DayNight

    /** Overlay that sets cabin_* attrs without replacing the host theme tree. */
    @StyleRes
    val ThemeOverlayCabin: Int = ViewsR.style.ThemeOverlay_Cabin

    /**
     * Demo OEM brand overlay — remaps primary only.
     * Products replace this with their own overlay / RRO (ADR 0003).
     */
    @StyleRes
    val ThemeOverlayCabinOemBrandDemo: Int = ViewsR.style.ThemeOverlay_Cabin_OemBrandDemo

    /**
     * Generated `ThemeOverlay.Cabin.Look.*` style for [look]. Each inherits
     * [ThemeOverlayCabin] and rebinds look roles and corner radii; warning, error
     * and charging come from the locked safety tier. Layer a brand overlay on top.
     */
    @StyleRes
    fun lookOverlay(look: CabinLook): Int = when (look) {
        CabinLook.Quiet -> ViewsR.style.ThemeOverlay_Cabin_Look_Quiet
        CabinLook.Precision -> ViewsR.style.ThemeOverlay_Cabin_Look_Precision
        CabinLook.Warm -> ViewsR.style.ThemeOverlay_Cabin_Look_Warm
        CabinLook.Glass -> ViewsR.style.ThemeOverlay_Cabin_Look_Glass
        CabinLook.Graphic -> ViewsR.style.ThemeOverlay_Cabin_Look_Graphic
        CabinLook.Mono -> ViewsR.style.ThemeOverlay_Cabin_Look_Mono
    }

    /** Token attribute ids widgets should resolve (from cabin-tokens). */
    object Attr {
        @AttrRes val colorPrimary: Int = TokensR.attr.cabin_colorPrimary

        @AttrRes val colorOnPrimary: Int = TokensR.attr.cabin_colorOnPrimary

        @AttrRes val colorSecondary: Int = TokensR.attr.cabin_colorSecondary

        @AttrRes val colorOnSecondary: Int = TokensR.attr.cabin_colorOnSecondary

        @AttrRes val colorSurface: Int = TokensR.attr.cabin_colorSurface

        @AttrRes val colorOnSurface: Int = TokensR.attr.cabin_colorOnSurface

        @AttrRes val colorSurfaceVariant: Int = TokensR.attr.cabin_colorSurfaceVariant

        @AttrRes val colorOutline: Int = TokensR.attr.cabin_colorOutline

        @AttrRes val colorContainer: Int = TokensR.attr.cabin_colorContainer

        @AttrRes val colorOnContainer: Int = TokensR.attr.cabin_colorOnContainer

        @AttrRes val colorSuccess: Int = TokensR.attr.cabin_colorSuccess

        @AttrRes val colorWarning: Int = TokensR.attr.cabin_colorWarning

        @AttrRes val colorError: Int = TokensR.attr.cabin_colorError

        @AttrRes val colorCharging: Int = TokensR.attr.cabin_colorCharging

        @AttrRes val colorClimate: Int = TokensR.attr.cabin_colorClimate

        @AttrRes val colorMediaAccent: Int = TokensR.attr.cabin_colorMediaAccent

        @AttrRes val colorScrim: Int = TokensR.attr.cabin_colorScrim

        @AttrRes val colorCritical: Int = TokensR.attr.cabin_colorCritical

        @AttrRes val colorAdasActive: Int = TokensR.attr.cabin_colorAdasActive

        @AttrRes val colorPrivacy: Int = TokensR.attr.cabin_colorPrivacy

        @AttrRes val colorFocusRing: Int = TokensR.attr.cabin_colorFocusRing

        @AttrRes val colorBackground: Int = TokensR.attr.cabin_colorBackground

        @AttrRes val colorSurfaceContainerHigh: Int = TokensR.attr.cabin_colorSurfaceContainerHigh

        @AttrRes val colorOnSurfaceVariant: Int = TokensR.attr.cabin_colorOnSurfaceVariant

        @AttrRes val colorOnSurfaceMuted: Int = TokensR.attr.cabin_colorOnSurfaceMuted

        @AttrRes val colorPrimaryContainer: Int = TokensR.attr.cabin_colorPrimaryContainer

        @AttrRes val colorOnPrimaryContainer: Int = TokensR.attr.cabin_colorOnPrimaryContainer

        @AttrRes val colorWarningContainer: Int = TokensR.attr.cabin_colorWarningContainer

        @AttrRes val colorErrorContainer: Int = TokensR.attr.cabin_colorErrorContainer

        @AttrRes val colorChargingContainer: Int = TokensR.attr.cabin_colorChargingContainer

        @AttrRes val shapeCornerLarge: Int = TokensR.attr.cabin_shapeCornerLarge

        @AttrRes val shapeCornerMedium: Int = TokensR.attr.cabin_shapeCornerMedium

        @AttrRes val shapeCornerControl: Int = TokensR.attr.cabin_shapeCornerControl

        @AttrRes val activeStyle: Int = TokensR.attr.cabin_activeStyle

        @AttrRes val edgeStyle: Int = TokensR.attr.cabin_edgeStyle

        @AttrRes val labelAllCaps: Int = TokensR.attr.cabin_labelAllCaps

        @AttrRes val labelTracking: Int = TokensR.attr.cabin_labelTracking

        @AttrRes val fontFamilyUi: Int = TokensR.attr.cabin_fontFamilyUi

        @AttrRes val fontFamilyDisplay: Int = TokensR.attr.cabin_fontFamilyDisplay

        @AttrRes val fontFamilyLabel: Int = TokensR.attr.cabin_fontFamilyLabel

        @AttrRes val fontWeightDisplay: Int = TokensR.attr.cabin_fontWeightDisplay

        @AttrRes val fontWeightTitle: Int = TokensR.attr.cabin_fontWeightTitle

        @AttrRes val fontWeightLabel: Int = TokensR.attr.cabin_fontWeightLabel
    }
}

/**
 * Resolved ARGB colors from a themed [android.content.Context].
 *
 * Scheme roles ([surface], [outline], [container], [warning], [error], [charging])
 * flip with day/night via CabinTokens `values` / `values-night`.
 */
data class CabinResolvedColors(
    @ColorInt val primary: Int,
    @ColorInt val onPrimary: Int,
    @ColorInt val secondary: Int,
    @ColorInt val onSecondary: Int,
    @ColorInt val surface: Int,
    @ColorInt val onSurface: Int,
    @ColorInt val surfaceVariant: Int,
    @ColorInt val outline: Int,
    @ColorInt val container: Int,
    @ColorInt val onContainer: Int,
    @ColorInt val success: Int,
    @ColorInt val warning: Int,
    @ColorInt val error: Int,
    @ColorInt val charging: Int,
    @ColorInt val climate: Int,
    @ColorInt val mediaAccent: Int,
    @ColorInt val scrim: Int,
    @ColorInt val critical: Int,
    @ColorInt val adasActive: Int,
    @ColorInt val privacy: Int,
    @ColorInt val focusRing: Int,
)

/**
 * Look roles added with Views look parity (ADR 0006) that [CabinResolvedColors]
 * does not carry. Safety containers come from the locked safety tier.
 */
data class CabinResolvedLookColors(
    @ColorInt val background: Int,
    @ColorInt val surfaceContainerHigh: Int,
    @ColorInt val onSurfaceVariant: Int,
    @ColorInt val onSurfaceMuted: Int,
    @ColorInt val primaryContainer: Int,
    @ColorInt val onPrimaryContainer: Int,
    @ColorInt val warningContainer: Int,
    @ColorInt val errorContainer: Int,
    @ColorInt val chargingContainer: Int,
)

/**
 * Look corner radii in pixels. [controlIsPill] is true when the look draws
 * controls fully rounded (control radius at or above
 * [dev.decoupled.cabin.tokens.CabinLookSpec.PILL_THRESHOLD_DP]).
 */
data class CabinResolvedShape(
    val cornerLargePx: Float,
    val cornerMediumPx: Float,
    val cornerControlPx: Float,
    val controlIsPill: Boolean,
)
