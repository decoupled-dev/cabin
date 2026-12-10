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
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinLook
import dev.decoupled.cabin.tokens.CabinLooks
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Views look parity: for every look and scheme, the ThemeOverlay.Cabin.Look.*
 * styles resolve the same colors and radii as [CabinLooks.spec] (what Compose
 * renders), and safety roles resolve from [CabinLooks.Safety] under every look.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinLookParityTest {

    private fun configured(night: Boolean): Context {
        val base = RuntimeEnvironment.getApplication()
        val config = Configuration(base.resources.configuration)
        val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
        return base.createConfigurationContext(config)
    }

    @Test
    fun dayLooks_matchSpecAndSafety() = assertAllLooks(night = false)

    @Test
    @Config(qualifiers = "night")
    fun nightLooks_matchSpecAndSafety() = assertAllLooks(night = true)

    @Test
    fun defaultTheme_isDefaultLook() {
        val base = configured(night = false)
        val theme = CabinThemeResolver.wrap(base, CabinThemes.ThemeCabin)
        val look = CabinThemeResolver.wrap(base, CabinLooks.Default)
        assertEquals(CabinThemeResolver.resolveColors(look), CabinThemeResolver.resolveColors(theme))
        assertEquals(
            CabinThemeResolver.resolveLookColors(look),
            CabinThemeResolver.resolveLookColors(theme),
        )
        assertEquals(CabinThemeResolver.resolveShape(look), CabinThemeResolver.resolveShape(theme))
        assertEquals(CabinThemeResolver.resolveActiveStyle(look), CabinThemeResolver.resolveActiveStyle(theme))
        assertEquals(CabinThemeResolver.resolveLabelAllCaps(look), CabinThemeResolver.resolveLabelAllCaps(theme))
    }

    @Test
    fun brandOverlayOnLook_keepsSafetyLocked() {
        val look = CabinThemeResolver.wrap(configured(night = false), CabinLook.Warm)
        val branded = CabinThemeResolver.wrap(look, CabinThemes.ThemeOverlayCabinOemBrandDemo)
        val before = CabinThemeResolver.resolveColors(look)
        val after = CabinThemeResolver.resolveColors(branded)
        assertEquals(before.warning, after.warning)
        assertEquals(before.error, after.error)
        assertEquals(before.charging, after.charging)
        assertEquals(
            CabinThemeResolver.resolveLookColors(look),
            CabinThemeResolver.resolveLookColors(branded),
        )
    }

    private fun assertAllLooks(night: Boolean) {
        val base = configured(night)
        val scheme = if (night) CabinColorScheme.Night else CabinColorScheme.Day
        assertEquals(scheme, CabinThemeResolver.colorSchemeOf(base))
        for (look in CabinLook.values()) {
            val context = CabinThemeResolver.wrap(base, look)
            assertLookColors(context, look, scheme)
            assertSafety(context, look, night)
            assertShape(context, look)
        }
    }

    private fun assertLookColors(context: Context, look: CabinLook, scheme: CabinColorScheme) {
        val s = CabinLooks.spec(look).scheme(scheme)
        val colors = CabinThemeResolver.resolveColors(context)
        val lookColors = CabinThemeResolver.resolveLookColors(context)
        val where = "$look/$scheme"
        val expected = listOf(
            "primary" to (s.primary to colors.primary),
            "onPrimary" to (s.onPrimary to colors.onPrimary),
            "surface" to (s.background to colors.surface),
            "onSurface" to (s.onSurface to colors.onSurface),
            "outline" to (s.outline to colors.outline),
            "container" to (s.surface to colors.container),
            "onContainer" to (s.onSurface to colors.onContainer),
            "surfaceVariant" to (s.surfaceContainerHigh to colors.surfaceVariant),
            "secondary" to (s.primaryContainer to colors.secondary),
            "onSecondary" to (s.onPrimaryContainer to colors.onSecondary),
            "focusRing" to (s.primary to colors.focusRing),
            "background" to (s.background to lookColors.background),
            "surfaceContainerHigh" to (s.surfaceContainerHigh to lookColors.surfaceContainerHigh),
            "onSurfaceVariant" to (s.onSurfaceVariant to lookColors.onSurfaceVariant),
            "onSurfaceMuted" to (s.onSurfaceMuted to lookColors.onSurfaceMuted),
            "primaryContainer" to (s.primaryContainer to lookColors.primaryContainer),
            "onPrimaryContainer" to (s.onPrimaryContainer to lookColors.onPrimaryContainer),
        )
        for ((role, pair) in expected) {
            assertEquals("$where $role", pair.first, pair.second)
        }
    }

    private fun assertSafety(context: Context, look: CabinLook, night: Boolean) {
        val safety = if (night) CabinLooks.Safety.night else CabinLooks.Safety.day
        val colors = CabinThemeResolver.resolveColors(context)
        val lookColors = CabinThemeResolver.resolveLookColors(context)
        assertEquals("$look warning", safety.warning, colors.warning)
        assertEquals("$look error", safety.error, colors.error)
        assertEquals("$look charging", safety.charging, colors.charging)
        assertEquals("$look warningContainer", safety.warningContainer, lookColors.warningContainer)
        assertEquals("$look errorContainer", safety.errorContainer, lookColors.errorContainer)
        assertEquals("$look chargingContainer", safety.chargingContainer, lookColors.chargingContainer)
    }

    private fun assertShape(context: Context, look: CabinLook) {
        val spec = CabinLooks.spec(look)
        val density = context.resources.displayMetrics.density
        val shape = CabinThemeResolver.resolveShape(context)
        assertEquals("$look large", spec.cornerLargeDp * density, shape.cornerLargePx, EPSILON)
        assertEquals("$look medium", spec.cornerMediumDp * density, shape.cornerMediumPx, EPSILON)
        assertEquals("$look control", spec.cornerControlDp * density, shape.cornerControlPx, EPSILON)
        assertEquals("$look pill", spec.controlIsPill, shape.controlIsPill)
        assertEquals("$look active style", spec.activeStyle, CabinThemeResolver.resolveActiveStyle(context))
        assertEquals("$look label caps", spec.labelAllCaps, CabinThemeResolver.resolveLabelAllCaps(context))
        assertEquals(
            "$look label tracking",
            spec.labelTrackingEm,
            CabinThemeResolver.resolveLabelTracking(context),
            EPSILON,
        )
    }

    private companion object {
        const val EPSILON = 0.01f
    }
}
