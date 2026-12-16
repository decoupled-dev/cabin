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

package dev.decoupled.cabin.tokens

/**
 * One step of the kit type ramp ([CabinTypeRamp], ADR 0012). Compose
 * `CabinLookType` and the Views kit both resolve text through these steps, so
 * a step has the same size, family and weight on either stack.
 */
enum class CabinTypeStep {
    /** Hero numerals: battery %, speed. */
    NumeralHero,

    /** Large numerals: card values. */
    NumeralLarge,

    /** Medium numerals: next-turn distance. */
    NumeralMedium,

    /** Small numerals: temperatures in bars and steppers. */
    NumeralSmall,

    /** Screen and card titles. */
    Title,

    /** Status time, emphasized secondary lines. */
    TitleSmall,

    /** Body and secondary lines. */
    Body,

    /** Labels, button text, metadata; takes the look's casing and tracking. */
    Label,
}

/** Which of the look's font families a [CabinTypeStep] uses. */
enum class CabinFontSlot { Ui, Display, Label }

/** Which of the look's weights a [CabinTypeStep] uses; [Regular] is 400 in every look. */
enum class CabinWeightSlot { Display, Title, Label, Regular }

/**
 * Size, line height and slots for one [CabinTypeStep].
 *
 * @property tabular true when the step uses tabular figures (`tnum`).
 */
data class CabinTypeStepSpec(
    val sizeSp: Float,
    val lineHeightSp: Float,
    val font: CabinFontSlot,
    val weight: CabinWeightSlot,
    val tabular: Boolean,
)

/** Font family name for [slot] in this look. Names only; hosts map them to fonts. */
fun CabinLookSpec.fontFamily(slot: CabinFontSlot): String = when (slot) {
    CabinFontSlot.Ui -> uiFontFamily
    CabinFontSlot.Display -> displayFontFamily
    CabinFontSlot.Label -> labelFontFamily
}

/** Font weight (100..900) for [slot] in this look. */
fun CabinLookSpec.fontWeight(slot: CabinWeightSlot): Int = when (slot) {
    CabinWeightSlot.Display -> displayWeight
    CabinWeightSlot.Title -> titleWeight
    CabinWeightSlot.Label -> labelWeight
    CabinWeightSlot.Regular -> CabinGenericFamily.REGULAR_WEIGHT
}

/**
 * The platform family a look font name falls back to when the host maps no
 * font to it. Both stacks use this one rule, so an unmapped family renders
 * the same on Compose and Views.
 */
enum class CabinGenericFamily {
    SansSerif,
    Serif,
    Monospace,
    ;

    companion object {
        /** Weight of [CabinWeightSlot.Regular]. */
        const val REGULAR_WEIGHT: Int = 400

        /** "Mono" → [Monospace]; "Serif" without "Sans" → [Serif]; else [SansSerif]. */
        fun of(familyName: String): CabinGenericFamily = when {
            familyName.contains("Mono", ignoreCase = true) -> Monospace
            familyName.contains("Serif", ignoreCase = true) &&
                !familyName.contains("Sans", ignoreCase = true) -> Serif
            else -> SansSerif
        }
    }
}
