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
import android.graphics.Color
import android.view.ContextThemeWrapper
import androidx.annotation.ColorInt
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinLooks
import dev.decoupled.cabin.tokens.CabinTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinThemeResolverTest {

    private fun themedContext(night: Boolean = false): Context {
        val base = RuntimeEnvironment.getApplication()
        val config = Configuration(base.resources.configuration)
        config.uiMode = (
            config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()
            ) or if (night) {
            Configuration.UI_MODE_NIGHT_YES
        } else {
            Configuration.UI_MODE_NIGHT_NO
        }
        val configured = base.createConfigurationContext(config)
        return ContextThemeWrapper(configured, CabinThemes.ThemeCabin)
    }

    private fun assertArgbMatchesHex(@ColorInt argb: Int, hex: String) {
        val expected = Color.parseColor(hex)
        assertEquals(
            "expected $hex but was #${Integer.toHexString(argb)}",
            expected,
            argb,
        )
    }

    private val defaultLook get() = CabinLooks.spec(CabinLooks.Default)

    @Test
    fun dayTheme_resolvesDefaultLookAndSafetyRoles() {
        val colors = CabinThemeResolver.resolveColors(themedContext(night = false))
        val day = defaultLook.day
        val safety = CabinLooks.Safety.day

        assertEquals(day.background, colors.surface)
        assertEquals(day.onSurface, colors.onSurface)
        assertEquals(day.surfaceContainerHigh, colors.surfaceVariant)
        assertEquals(day.outline, colors.outline)
        assertEquals(day.surface, colors.container)
        assertEquals(day.onSurface, colors.onContainer)
        assertEquals(safety.warning, colors.warning)
        assertEquals(safety.error, colors.error)
        assertEquals(safety.charging, colors.charging)
        assertEquals(CabinColorScheme.Day, CabinThemeResolver.colorSchemeOf(themedContext(false)))
    }

    @Test
    @Config(qualifiers = "night")
    fun nightTheme_resolvesDefaultLookAndLockedSafety() {
        val colors = CabinThemeResolver.resolveColors(themedContext(night = true))
        val night = defaultLook.night
        val safety = CabinLooks.Safety.night

        assertEquals(night.background, colors.surface)
        assertEquals(night.onSurface, colors.onSurface)
        assertEquals(night.outline, colors.outline)
        assertEquals(night.surface, colors.container)
        assertEquals(night.onSurface, colors.onContainer)
        assertEquals(safety.warning, colors.warning)
        assertEquals(safety.error, colors.error)
        assertEquals(safety.charging, colors.charging)

        // Locked night feedback stays distinct from day (no soft-wash).
        val day = CabinLooks.Safety.day
        assertNotEquals(day.warning, colors.warning)
        assertNotEquals(day.error, colors.error)
        assertNotEquals(day.charging, colors.charging)
    }

    @Test
    fun brandRoles_resolveFromDefaultLook_domainAccentsFromTokens() {
        val colors = CabinThemeResolver.resolveColors(themedContext())
        assertEquals(defaultLook.day.primary, colors.primary)
        assertEquals(defaultLook.day.onPrimary, colors.onPrimary)
        assertArgbMatchesHex(colors.success, CabinTokens.Color.Semantic.success.hex)
        assertArgbMatchesHex(colors.climate, CabinTokens.Color.Semantic.climate.hex)
        assertArgbMatchesHex(colors.mediaAccent, CabinTokens.Color.Semantic.mediaAccent.hex)
    }

    @Test
    fun bodyTextRoles_areNotDomainAccents() {
        for (night in listOf(false, true)) {
            val colors = CabinThemeResolver.resolveColors(themedContext(night))
            val accents = setOf(colors.charging, colors.climate, colors.mediaAccent)
            assertFalse(accents.contains(colors.onSurface))
            assertFalse(accents.contains(colors.onContainer))
        }
    }

    @Test
    fun oemBrandOverlay_remapsPrimaryWithoutTouchingSafetyFeedback() {
        val baseline = themedContext()
        val overlaid = ContextThemeWrapper(
            baseline,
            CabinThemes.ThemeOverlayCabinOemBrandDemo,
        )

        val baseColors = CabinThemeResolver.resolveColors(baseline)
        val oemColors = CabinThemeResolver.resolveColors(overlaid)

        assertArgbMatchesHex(oemColors.primary, "#1565C0")
        assertArgbMatchesHex(oemColors.onPrimary, "#FFFFFF")
        assertNotEquals(baseColors.primary, oemColors.primary)

        // Safety / contrast-locked feedback unchanged by brand overlay.
        assertEquals(baseColors.warning, oemColors.warning)
        assertEquals(baseColors.error, oemColors.error)
        assertEquals(baseColors.charging, oemColors.charging)
        assertEquals(
            CabinThemeResolver.resolveLookColors(baseline),
            CabinThemeResolver.resolveLookColors(overlaid),
        )
        assertEquals(baseColors.outline, oemColors.outline)
        assertEquals(baseColors.container, oemColors.container)
    }

    @Test
    fun wrap_appliesThemeCabin() {
        val raw = RuntimeEnvironment.getApplication()
        val wrapped = CabinThemeResolver.wrap(raw, CabinThemes.ThemeCabin)
        val colors = CabinThemeResolver.resolveColors(wrapped)
        assertTrue(colors.primary != 0)
        assertEquals(defaultLook.day.primary, colors.primary)
    }
}
