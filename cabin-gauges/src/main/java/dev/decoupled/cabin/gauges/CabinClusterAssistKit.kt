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

package dev.decoupled.cabin.gauges

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinKitMetrics
import dev.decoupled.cabin.compose.kit.valueOrNull
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.cluster.CabinClusterAssistState
import dev.decoupled.cabin.foundation.cluster.CabinLaneSide

/**
 * The cluster's assistance picture, kept minimal: the two edges of the
 * ego lane in perspective and the lead vehicle at its following gap.
 * Seen edges are drawn in the content color, or in the ADAS-active color
 * while lane keeping is active. An edge being crossed turns the warning
 * color. An edge that is not seen is faint, and an unknown one is dashed
 * and muted, never hidden. Read-only (`Glance`); spoken politely.
 */
@Composable
fun CabinClusterAssistView(state: CabinClusterAssistState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val spoken = assistDescription(state)
    val seen = if (state.laneKeeping == CabinAdasState.Active) LocalCabinColors.current.adasActive else look.colors.onSurface
    val colors = AssistColors(
        seen = seen,
        unseen = look.colors.surfaceHigh,
        unknown = look.colors.onSurfaceMuted,
        warning = look.colors.warning,
        lead = look.colors.onSurface,
    )
    Canvas(
        modifier
            .fillMaxWidth()
            .height(CabinKitMetrics.control * AssistHeightInControls)
            .clearAndSetSemantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        val stroke = CabinKitMetrics.gapXs.toPx()
        drawEdge(state.leftLane, state.departure == CabinLaneSide.Left, -1f, stroke, colors)
        drawEdge(state.rightLane, state.departure == CabinLaneSide.Right, 1f, stroke, colors)
        state.leadVehicle.valueOrNull()?.takeIf { it }?.let {
            drawLead(leadDepth(state.gap, state.gapMax), stroke, colors.lead)
        }
    }
}

/** Depth of the lead vehicle, 0 at the near edge and 1 at the horizon. */
internal fun leadDepth(gap: Int?, gapMax: Int): Float {
    if (gap == null) return MidDepth
    if (gapMax <= 1) return NearDepth
    return NearDepth + (FarDepth - NearDepth) * (gap - 1) / (gapMax - 1)
}

@Composable
private fun assistDescription(state: CabinClusterAssistState): String {
    val parts = mutableListOf<String>()
    if (state.laneKeeping == CabinAdasState.Active) parts += stringResource(R.string.cabin_gauges_assist_keeping)
    val left = state.leftLane
    val right = state.rightLane
    parts += when {
        left !is Signal.Value || right !is Signal.Value -> stringResource(R.string.cabin_gauges_assist_lanes_unknown)
        left.value && right.value -> stringResource(R.string.cabin_gauges_assist_lanes_both)
        left.value -> stringResource(R.string.cabin_gauges_assist_lane_left)
        right.value -> stringResource(R.string.cabin_gauges_assist_lane_right)
        else -> stringResource(R.string.cabin_gauges_assist_lanes_none)
    }
    when (state.leadVehicle.valueOrNull()) {
        true -> parts += state.gap?.let { stringResource(R.string.cabin_gauges_assist_lead_gap, it, state.gapMax) }
            ?: stringResource(R.string.cabin_gauges_assist_lead)
        null -> parts += stringResource(R.string.cabin_gauges_assist_lead_unknown)
        false -> Unit
    }
    when (state.departure) {
        CabinLaneSide.Left -> parts += stringResource(R.string.cabin_gauges_assist_departure_left)
        CabinLaneSide.Right -> parts += stringResource(R.string.cabin_gauges_assist_departure_right)
        null -> Unit
    }
    return parts.joinToString(", ")
}

private class AssistColors(
    val seen: Color,
    val unseen: Color,
    val unknown: Color,
    val warning: Color,
    val lead: Color,
)

/** One lane edge from the near corner toward the horizon; [side] is -1 left, 1 right. */
private fun DrawScope.drawEdge(
    edge: Signal<Boolean>,
    crossing: Boolean,
    side: Float,
    stroke: Float,
    colors: AssistColors,
) {
    val known = edge.valueOrNull()
    val color = when {
        crossing -> colors.warning
        known == null -> colors.unknown
        known -> colors.seen
        else -> colors.unseen
    }
    val center = size.width / 2f
    val near = Offset(center + side * size.width * NearHalfWidth, size.height)
    val far = Offset(center + side * size.width * FarHalfWidth, 0f)
    val dash = if (known == null && !crossing) PathEffect.dashPathEffect(floatArrayOf(stroke * 2, stroke * 2)) else null
    drawLine(color, near, far, strokeWidth = stroke, cap = StrokeCap.Round, pathEffect = dash)
}

/** The lead vehicle as a block between the edges, smaller with distance. */
private fun DrawScope.drawLead(depth: Float, stroke: Float, color: Color) {
    val halfLane = NearHalfWidth + (FarHalfWidth - NearHalfWidth) * depth
    val height = size.height * LeadHeight * (1f - depth * LeadShrink)
    val width = minOf(size.width * halfLane * LeadWidthOfLane * 2f, height / LeadAspect)
    val bottom = size.height * (1f - depth)
    drawRoundRect(
        color,
        topLeft = Offset(size.width / 2f - width / 2f, bottom - height),
        size = Size(width, height),
        cornerRadius = CornerRadius(stroke, stroke),
    )
}

private const val AssistHeightInControls = 3
private const val NearHalfWidth = 0.3f
private const val FarHalfWidth = 0.08f
private const val NearDepth = 0.25f
private const val MidDepth = 0.5f
private const val FarDepth = 0.75f
private const val LeadWidthOfLane = 0.6f
private const val LeadAspect = 0.55f
private const val LeadHeight = 0.2f
private const val LeadShrink = 0.6f
