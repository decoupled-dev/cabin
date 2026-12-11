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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.kit.CabinWallpaper
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.vehicle.CabinValetAction
import dev.decoupled.cabin.foundation.vehicle.CabinValetState

/**
 * Chrome around a video picture. The picture ([surface]) shows only while
 * the Restriction Engine allows `ParkedOnly`; otherwise it is removed (not
 * covered) and a "available when parked" panel takes its place, while the
 * mini player keeps audio controls (`MediaTransport`).
 */
@Composable
fun CabinVideoPlayerChrome(
    state: CabinMediaNowPlayingState,
    onAction: (CabinMediaNowPlayingAction) -> Unit,
    modifier: Modifier = Modifier,
    surface: @Composable () -> Unit,
) {
    val look = CabinTheme.look
    val videoAllowed = cabinGate(CabinInteraction.ParkedOnly) == GateDisposition.Allow
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(VideoAspect)
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            if (videoAllowed) {
                surface()
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(CabinIcons.Lock, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
                    Text(stringResource(R.string.cabin_kit_video_parked_only), style = look.type.titleSmall)
                }
            }
        }
        CabinMiniPlayer(state, onAction)
    }
}

/**
 * Valet mode: what it limits, and turning it on (`ParkedOnly`). While on,
 * a warning banner says so and Turn off asks the host for its PIN check.
 */
@Composable
fun CabinValetModeFlow(
    state: CabinValetState,
    onAction: (CabinValetAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        if (state.active) {
            CabinBanner(
                stringResource(R.string.cabin_kit_valet_on),
                severity = CabinSeverity.Warning,
            )
        } else {
            Text(stringResource(R.string.cabin_kit_valet_title), style = look.type.titleSmall)
        }
        if (state.limits.isNotEmpty()) {
            val header = stringResource(R.string.cabin_kit_valet_limits)
            Text(header, style = look.type.label, color = look.colors.onSurfaceVariant)
            state.limits.forEach { Text(it, style = look.type.body) }
        }
        if (state.active) {
            CabinButton({ onAction(CabinValetAction.RequestDisable) }, CabinInteraction.ParkedOnly) {
                CabinLabel(stringResource(R.string.cabin_kit_valet_disable))
            }
        } else {
            val enable = { onAction(CabinValetAction.Enable) }
            CabinButton(enable, CabinInteraction.ParkedOnly, style = CabinButtonStyle.Filled) {
                CabinLabel(stringResource(R.string.cabin_kit_valet_enable))
            }
        }
    }
}

/**
 * Wallpapers as selectable cards in rows, the host drawing each
 * [thumbnail] (`ParkedOnly`).
 */
@Composable
fun CabinWallpaperPicker(
    wallpapers: List<CabinWallpaper>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = DefaultWallpaperColumns,
    thumbnail: @Composable (id: String) -> Unit,
) {
    val look = CabinTheme.look
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        val title = stringResource(R.string.cabin_kit_wallpaper_title)
        Text(title, style = look.type.label, color = look.colors.onSurfaceVariant)
        wallpapers.chunked(columns.coerceAtLeast(1)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
                row.forEach { wallpaper ->
                    CabinCard(
                        Modifier.weight(1f),
                        onClick = { onSelect(wallpaper.id) },
                        interaction = CabinInteraction.ParkedOnly,
                        selected = wallpaper.id == selectedId,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(VideoAspect),
                        ) { thumbnail(wallpaper.id) }
                        Text(wallpaper.label, style = look.type.body, maxLines = 1)
                    }
                }
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

private const val VideoAspect = 16f / 9f
private const val DefaultWallpaperColumns = 3
