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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.Gravity
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compose.kit.CabinAssistantSurface
import dev.decoupled.cabin.compose.kit.CabinListeningIndicator
import dev.decoupled.cabin.compose.kit.CabinSuggestionChips
import dev.decoupled.cabin.compose.kit.CabinVoiceConfirm
import dev.decoupled.cabin.compose.kit.CabinVoiceMicButton
import dev.decoupled.cabin.compose.kit.CabinVoiceResultCard
import dev.decoupled.cabin.foundation.voice.CabinAssistantState
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
import dev.decoupled.cabin.foundation.voice.CabinVoiceResult
import dev.decoupled.cabin.views.kit.CabinAssistantSurfaceView
import dev.decoupled.cabin.views.kit.CabinListeningIndicatorView
import dev.decoupled.cabin.views.kit.CabinVoiceMicButtonView

private val Assistant = CabinAssistantState(
    phase = CabinVoicePhase.Speaking,
    transcript = "Navigate to Harbor Coffee",
    response = "Harbor Coffee is 12 minutes away. Start the route?",
)

private val AssistantListening = CabinAssistantState(
    phase = CabinVoicePhase.Listening,
    transcript = "Call Maya",
    level = 0.7f,
)

private val MicPhases = listOf(CabinVoicePhase.Idle, CabinVoicePhase.Listening, CabinVoicePhase.Unavailable)

/** Phase and input level per indicator, left to right. */
private val IndicatorPhases = listOf(
    CabinVoicePhase.Listening to 0.8f,
    CabinVoicePhase.Thinking to 0f,
    CabinVoicePhase.Speaking to 0f,
    CabinVoicePhase.Unavailable to 0f,
)

private val Suggestions = listOf("Navigate home", "Call Maya Chen", "Play Slow Coast")

private val Results = listOf(
    CabinVoiceResult("cafe", "Harbor Coffee", "12 Quay Street · 1.2 km"),
    CabinVoiceResult("market", "Harbor Market", "48 Pier Road · 2.6 km"),
    CabinVoiceResult("garage", "Harbor Park Garage", "3 Dock Lane · 1.8 km"),
)

/** Specimens for the "Voice and assistant" catalog section. */
internal fun voiceSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinAssistantSurface", width = KitSpecimenSize.Wide, views = ::assistantViews) {
        // The host owns the assistant window; the frame shows the panel inline.
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinAssistantSurface(Assistant, onClose = {})
            CabinAssistantSurface(AssistantListening, onClose = {})
        }
    },
    KitSpecimen("CabinVoiceMicButton", views = ::micViews) {
        var phase by remember { mutableStateOf(CabinVoicePhase.Idle) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinVoiceMicButton(phase, onClick = {
                phase = if (phase == CabinVoicePhase.Idle) CabinVoicePhase.Listening else CabinVoicePhase.Idle
            })
            MicPhases.drop(1).forEach { CabinVoiceMicButton(it, onClick = {}) }
        }
    },
    KitSpecimen("CabinListeningIndicator", views = ::indicatorViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            IndicatorPhases.forEach { (phase, level) -> CabinListeningIndicator(phase, level = level) }
        }
    },
    KitSpecimen("CabinSuggestionChips", width = KitSpecimenSize.Wide) {
        CabinSuggestionChips(Suggestions, onSelect = {})
    },
    KitSpecimen("CabinVoiceResultCard") {
        CabinVoiceResultCard(Results, onSelect = {})
    },
    KitSpecimen("CabinVoiceConfirm") {
        CabinVoiceConfirm("Send “On my way” to Maya Chen?", onConfirm = {}, onCancel = {})
    },
)

private fun assistantViews(c: Context): View = c.kitColumn(
    CabinAssistantSurfaceView(c).apply { bind(Assistant, onClose = {}) },
    CabinAssistantSurfaceView(c).apply { bind(AssistantListening, onClose = {}) },
)

private fun micViews(c: Context): View {
    val first = CabinVoiceMicButtonView(c)
    fun bindFirst(phase: CabinVoicePhase) {
        first.bind(phase, onClick = {
            bindFirst(if (phase == CabinVoicePhase.Idle) CabinVoicePhase.Listening else CabinVoicePhase.Idle)
        })
    }
    bindFirst(CabinVoicePhase.Idle)
    val rest = MicPhases.drop(1).map { phase -> CabinVoiceMicButtonView(c).apply { bind(phase, onClick = {}) } }
    return c.kitRow(first, *rest.toTypedArray())
}

private fun indicatorViews(c: Context): View = c.kitRow(
    *IndicatorPhases.map { (phase, level) -> CabinListeningIndicatorView(c).apply { bind(phase, level) } }.toTypedArray(),
    gapDp = 24,
).apply { gravity = Gravity.CENTER_VERTICAL }
