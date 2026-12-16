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

import android.graphics.Typeface
import android.util.TypedValue
import android.widget.TextView
import dev.decoupled.cabin.tokens.CabinGenericFamily
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Kit text style for one [dev.decoupled.cabin.tokens.CabinTypeStep], resolved
 * from a themed context by [CabinThemeResolver.resolveTextStyle].
 *
 * @property familyName the look's font family name; map it to a [Typeface]
 *   with [CabinTypefaces].
 * @property tabular true when numerals use tabular figures (`tnum`).
 * @property letterSpacingEm the look's label tracking; 0 for other steps.
 */
data class CabinResolvedTextStyle(
    val sizePx: Float,
    val lineHeightPx: Float,
    val familyName: String,
    val weight: Int,
    val tabular: Boolean,
    val allCaps: Boolean,
    val letterSpacingEm: Float,
) {
    /** The typeface for this style through [CabinTypefaces]. */
    val typeface: Typeface get() = CabinTypefaces.typeface(familyName, weight)

    /** Font feature settings for this style, or null. */
    val fontFeatureSettings: String? get() = if (tabular) TABULAR else null

    /**
     * Apply size, line height and typeface to [view], plus tabular figures,
     * capitals and tracking when the style has them. Settings the style does
     * not have are left as they are, so a caller may add `tnum` itself.
     */
    fun applyTo(view: TextView) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx)
        view.lineHeight = lineHeightPx.roundToInt().coerceAtLeast(1)
        view.typeface = typeface
        fontFeatureSettings?.let { view.fontFeatureSettings = it }
        if (allCaps) view.isAllCaps = true
        if (letterSpacingEm != 0f) view.letterSpacing = letterSpacingEm
    }
}

private const val TABULAR = "tnum"

/** Maps a look font family name to a base [Typeface]. */
fun interface CabinTypefaceResolver {
    /** The base typeface for [familyName], or null to use the platform fallback. */
    fun resolve(familyName: String): Typeface?
}

/**
 * Typefaces for the Views kit: the twin of Compose `CabinFonts`.
 *
 * Cabin ships no font files. Without an installed resolver, a family name
 * falls back to the platform family [CabinGenericFamily] picks (monospace,
 * serif or sans serif), the same rule Compose `CabinFonts.Platform` uses. A
 * host that bundles or installs the look fonts calls [install] once at
 * startup, before inflating kit views.
 */
object CabinTypefaces {
    @Volatile
    private var resolver: CabinTypefaceResolver = CabinTypefaceResolver { null }
    private val cache = ConcurrentHashMap<Pair<String, Int>, Typeface>()

    /** Use [resolver] for look family names; clears cached typefaces. */
    fun install(resolver: CabinTypefaceResolver) {
        this.resolver = resolver
        cache.clear()
    }

    /** The typeface for [familyName] at [weight] (100..900). */
    fun typeface(familyName: String, weight: Int): Typeface =
        cache.getOrPut(familyName to weight) {
            val base = resolver.resolve(familyName) ?: when (CabinGenericFamily.of(familyName)) {
                CabinGenericFamily.Monospace -> Typeface.MONOSPACE
                CabinGenericFamily.Serif -> Typeface.SERIF
                CabinGenericFamily.SansSerif -> Typeface.SANS_SERIF
            }
            Typeface.create(base, weight.coerceIn(MIN_WEIGHT, MAX_WEIGHT), false)
        }

    private const val MIN_WEIGHT = 1
    private const val MAX_WEIGHT = 1000
}
