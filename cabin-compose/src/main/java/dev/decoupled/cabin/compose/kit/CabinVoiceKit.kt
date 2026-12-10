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

package dev.decoupled.cabin.compose.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.voice.CabinListeningBars
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
import dev.decoupled.cabin.foundation.voice.cabinListeningBarHeights

/**
 * Push-to-talk mic button. Filled while the assistant listens; shows the
 * mic-off icon and does nothing while [phase] is
 * [CabinVoicePhase.Unavailable]. `NavigateSimple`, allowed in every drive
 * state: voice is the safe path while moving.
 */
@Composable
fun CabinVoiceMicButton(
    phase: CabinVoicePhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unavailable = phase == CabinVoicePhase.Unavailable
    CabinIconButton(
        icon = if (unavailable) CabinIcons.MicOff else CabinIcons.Mic,
        contentDescription = stringResource(
            if (unavailable) R.string.cabin_kit_voice_unavailable else R.string.cabin_kit_voice_assistant,
        ),
        onClick = { if (!unavailable) onClick() },
        interaction = CabinInteraction.NavigateSimple,
        modifier = modifier,
        style = if (phase == CabinVoicePhase.Listening) CabinButtonStyle.Filled else CabinButtonStyle.Tonal,
    )
}

/**
 * Listening indicator: a row of bars sized from the host's input [level]
 * (0..1) while listening, flat otherwise. It does not animate on its own:
 * the bars move only as the level does. Read-only (`Glance`); the phase is
 * announced politely.
 */
@Composable
fun CabinListeningIndicator(
    phase: CabinVoicePhase,
    modifier: Modifier = Modifier,
    level: Float = 0f,
) {
    val look = CabinTheme.look
    val description = when (phase) {
        CabinVoicePhase.Listening -> stringResource(R.string.cabin_kit_voice_listening)
        CabinVoicePhase.Thinking -> stringResource(R.string.cabin_kit_voice_thinking)
        CabinVoicePhase.Speaking -> stringResource(R.string.cabin_kit_voice_speaking)
        CabinVoicePhase.Unavailable -> stringResource(R.string.cabin_kit_voice_unavailable)
        CabinVoicePhase.Idle -> ""
    }
    val heights = cabinListeningBarHeights(if (phase == CabinVoicePhase.Listening) level else 0f)
    val color = if (phase == CabinVoicePhase.Unavailable) look.colors.onSurfaceMuted else look.colors.primary
    Canvas(
        modifier
            .width(CabinVoiceMetrics.indicatorWidth)
            .height(CabinVoiceMetrics.indicatorHeight)
            .clearAndSetSemantics {
                contentDescription = description
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        val bar = CabinVoiceMetrics.bar.toPx()
        val gap = (size.width - bar * CabinListeningBars) / (CabinListeningBars - 1)
        heights.forEachIndexed { i, h ->
            val height = size.height * h
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (bar + gap), (size.height - height) / 2f),
                size = Size(bar, height),
                cornerRadius = CornerRadius(bar / 2f),
            )
        }
    }
}

/** Sizes of the voice pieces. */
object CabinVoiceMetrics {
    val indicatorWidth: Dp = CabinKitDimens.LISTENING_WIDTH.dp
    val indicatorHeight: Dp = CabinKitDimens.LISTENING_HEIGHT.dp
    val bar: Dp = CabinKitDimens.LISTENING_BAR.dp
}
