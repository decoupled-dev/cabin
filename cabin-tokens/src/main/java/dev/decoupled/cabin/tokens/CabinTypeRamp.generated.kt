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

@file:JvmName("CabinTypeRampGenerated")

package dev.decoupled.cabin.tokens

/**
 * The kit type ramp, generated from `tokens/cabin.tokens.json`
 * (`cabin.type.ramp`, ADR 0012). Compose and Views both read it, so kit text
 * has one size, family and weight per step on either stack.
 *
 * Do not edit by hand -- run `python3 tools/generate_cabin_tokens.py`.
 * Source version: 0.2.0-looks
 */
object CabinTypeRamp {
    const val SOURCE_VERSION: String = "0.2.0-looks"
    /** Nothing in the ramp is smaller than this (sp). */
    const val MIN_SIZE_SP: Float = 24.0f
    /** Spec for [step]. */
    fun spec(step: CabinTypeStep): CabinTypeStepSpec = when (step) {
        CabinTypeStep.NumeralHero -> NumeralHero
        CabinTypeStep.NumeralLarge -> NumeralLarge
        CabinTypeStep.NumeralMedium -> NumeralMedium
        CabinTypeStep.NumeralSmall -> NumeralSmall
        CabinTypeStep.Title -> Title
        CabinTypeStep.TitleSmall -> TitleSmall
        CabinTypeStep.Body -> Body
        CabinTypeStep.Label -> Label
    }

    /** Hero numerals: battery %, speed. */
    private val NumeralHero: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 112.0f,
        lineHeightSp = 112.0f,
        font = CabinFontSlot.Display,
        weight = CabinWeightSlot.Display,
        tabular = true,
    )

    /** Card values. */
    private val NumeralLarge: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 72.0f,
        lineHeightSp = 72.0f,
        font = CabinFontSlot.Display,
        weight = CabinWeightSlot.Display,
        tabular = true,
    )

    /** Next-turn distance. */
    private val NumeralMedium: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 48.0f,
        lineHeightSp = 52.0f,
        font = CabinFontSlot.Display,
        weight = CabinWeightSlot.Display,
        tabular = true,
    )

    /** Temperatures in bars and steppers. */
    private val NumeralSmall: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 40.0f,
        lineHeightSp = 44.0f,
        font = CabinFontSlot.Display,
        weight = CabinWeightSlot.Display,
        tabular = true,
    )

    /** Screen and card titles. */
    private val Title: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 32.0f,
        lineHeightSp = 38.0f,
        font = CabinFontSlot.Ui,
        weight = CabinWeightSlot.Title,
        tabular = false,
    )

    /** Status time, emphasized secondary. */
    private val TitleSmall: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 28.0f,
        lineHeightSp = 34.0f,
        font = CabinFontSlot.Ui,
        weight = CabinWeightSlot.Title,
        tabular = true,
    )

    /** Body and secondary lines. */
    private val Body: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 24.0f,
        lineHeightSp = 32.0f,
        font = CabinFontSlot.Ui,
        weight = CabinWeightSlot.Regular,
        tabular = false,
    )

    /** Labels, button text, metadata; takes the look's casing and tracking. */
    private val Label: CabinTypeStepSpec = CabinTypeStepSpec(
        sizeSp = 24.0f,
        lineHeightSp = 30.0f,
        font = CabinFontSlot.Label,
        weight = CabinWeightSlot.Label,
        tabular = false,
    )

}
