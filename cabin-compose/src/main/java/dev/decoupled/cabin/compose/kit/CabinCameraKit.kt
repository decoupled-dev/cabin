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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.adas.CabinCameraState
import dev.decoupled.cabin.foundation.adas.CabinParkingSensorState

/**
 * Chrome around a camera picture: a view selector when there is more than
 * one camera, the host's Camera2 [surface] filling the rest, and a
 * [guidelines] slot drawn over it (centered for a hitch view). Switching
 * cameras is single-tap (`VehicleQuick`), so it works while reversing.
 */
@Composable
fun CabinCameraView(
    state: CabinCameraState,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    guidelines: @Composable BoxScope.() -> Unit = {},
    surface: @Composable () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        if (state.cameras.size > 1) {
            CabinSegmentedControl(
                options = state.cameras.map { it.id },
                selected = state.selectedId,
                onSelect = onSelect,
                interaction = CabinInteraction.VehicleQuick,
                label = { id -> state.cameras.first { it.id == id }.label },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            surface()
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = if (state.hitch) Alignment.Center else Alignment.BottomCenter,
                content = guidelines,
            )
        }
    }
}

/**
 * Parking sensor proximity, front zones above and rear zones below, each
 * zone a segment that fills and warms as an obstacle nears: warning
 * color, then error at the closest level. Speaks the nearest distance and
 * announces changes politely. Read-only (`Glance`).
 */
@Composable
fun CabinParkingSensorOverlay(state: CabinParkingSensorState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val nearest = cabinSignalText(state.nearestText) { it }
    val anyNear = (state.front + state.rear).any { (it ?: 0) > 0 }
    val spoken = if (anyNear) {
        stringResource(R.string.cabin_kit_parking_nearest, nearest.description)
    } else {
        stringResource(R.string.cabin_kit_parking_clear)
    }
    val idle = look.colors.surfaceHigh
    val near = look.colors.warning
    val closest = look.colors.error
    Canvas(
        modifier
            .fillMaxWidth()
            .height(CabinKitMetrics.control * 2)
            .clearAndSetSemantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        val rowHeight = size.height / SensorRows
        drawZones(state.front, state.levelMax, 0f, rowHeight, idle, near, closest)
        drawZones(state.rear, state.levelMax, size.height - rowHeight, rowHeight, idle, near, closest)
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawZones(
    zones: List<Int?>,
    levelMax: Int,
    top: Float,
    rowHeight: Float,
    idle: Color,
    near: Color,
    closest: Color,
) {
    if (zones.isEmpty()) return
    val gap = CabinKitMetrics.gapXs.toPx()
    val width = (size.width - gap * (zones.size - 1)) / zones.size
    val radius = CornerRadius(gap, gap)
    zones.forEachIndexed { index, level ->
        val x = index * (width + gap)
        drawRoundRect(idle, Offset(x, top), Size(width, rowHeight), radius)
        val value = level ?: return@forEachIndexed
        if (value <= 0) return@forEachIndexed
        val fill = rowHeight * value.coerceAtMost(levelMax) / levelMax
        val color = if (value >= levelMax) closest else near
        drawRoundRect(color, Offset(x, top + rowHeight - fill), Size(width, fill), radius)
    }
}

private const val SensorRows = 3f
