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

package dev.decoupled.cabin.foundation.voice

/** Where the voice assistant is, as the mic button and indicator show it. */
enum class CabinVoicePhase {
    Idle,
    Listening,
    Thinking,
    Speaking,

    /** No assistant, no mic permission, or the mic is muted by the system. */
    Unavailable,
}

/** Bars in the listening indicator. */
const val CabinListeningBars: Int = 5

/**
 * Bar heights, 0..1, for an input [level] (0..1). The middle bar is
 * tallest; every bar keeps a floor so the indicator never vanishes.
 * Deterministic: the same level draws the same bars, with no animation of
 * its own.
 */
fun cabinListeningBarHeights(level: Float, bars: Int = CabinListeningBars): List<Float> {
    val clamped = level.coerceIn(0f, 1f)
    val center = (bars - 1) / 2f
    return List(bars) { i ->
        val falloff = if (center == 0f) 1f else 1f - kotlin.math.abs(i - center) / (center + 1f)
        (BarFloor + (1f - BarFloor) * clamped * falloff).coerceIn(BarFloor, 1f)
    }
}

private const val BarFloor = 0.2f

/**
 * What the assistant surface shows.
 *
 * @param transcript what the assistant heard so far
 * @param response what it says back
 * @param level mic input level, 0..1, while listening
 */
data class CabinAssistantState(
    val phase: CabinVoicePhase,
    val transcript: String? = null,
    val response: String? = null,
    val level: Float = 0f,
)

/** One result the assistant offers ("Call Alex Kim, mobile"). */
data class CabinVoiceResult(val id: String, val title: String, val detail: String? = null)
