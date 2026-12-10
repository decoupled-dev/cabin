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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.kit.CabinBanner
import dev.decoupled.cabin.compose.kit.CabinKitMetrics
import dev.decoupled.cabin.compose.kit.CabinSegmentedControl
import dev.decoupled.cabin.compose.kit.cabinSignalText
import dev.decoupled.cabin.compose.kit.icon
import dev.decoupled.cabin.compose.kit.valueOrNull
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import dev.decoupled.cabin.foundation.cluster.CabinClusterMode
import dev.decoupled.cabin.foundation.cluster.CabinTelltale
import dev.decoupled.cabin.foundation.cluster.CabinTelltaleColor
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimit
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.vehicle.CabinVehicleWarning
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinLook
import dev.decoupled.cabin.tokens.CabinLooks
import dev.decoupled.cabin.tokens.CabinTokens

/**
 * Secondary indicators in a row: lit ones in their ISO 2575 color (red
 * from the critical token, amber from warning, green from success, blue
 * from the ADAS-active token, white from the content color). An indicator
 * whose state is unknown is drawn muted and spoken as unknown, never
 * hidden. Text labels are never smaller than the label type role.
 *
 * @param icon the glyph for a telltale id; null shows its label instead
 */
@Composable
fun CabinTelltaleStrip(
    telltales: List<CabinTelltale>,
    icon: (id: String) -> ImageVector?,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val shown = telltales.filter { it.on !is Signal.Value || it.on.valueOrNull() == true }
    val unknownFormat = stringResource(R.string.cabin_gauges_telltale_unknown)
    val spoken = shown.joinToString(", ") {
        if (it.on.valueOrNull() == null) unknownFormat.format(it.label) else it.label
    }.ifEmpty { stringResource(R.string.cabin_gauges_telltales_none) }
    val labelStyle = telltaleLabelStyle(look.type.label)
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = spoken
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shown.forEach { telltale ->
            val lit = telltale.on.valueOrNull() == true
            val color = if (lit) telltaleColor(telltale.color) else look.colors.onSurfaceMuted
            val glyph = icon(telltale.id)
            if (glyph != null) {
                Icon(glyph, contentDescription = null, tint = color, modifier = Modifier.size(CabinKitMetrics.iconLg))
            } else {
                Text(telltale.label, style = labelStyle, color = color, maxLines = 1)
            }
        }
    }
}

/** [style], raised to the label role's size if a look set it smaller. */
internal fun telltaleLabelStyle(style: TextStyle): TextStyle {
    val minimum = CabinTokens.Type.Role.Label.size.value.sp
    return if (style.fontSize.isSp && style.fontSize < minimum) style.copy(fontSize = minimum) else style
}

@Composable
private fun telltaleColor(color: CabinTelltaleColor): Color {
    val c = LocalCabinColors.current
    return when (color) {
        CabinTelltaleColor.Red -> c.critical
        CabinTelltaleColor.Amber -> c.warning
        CabinTelltaleColor.Green -> c.success
        CabinTelltaleColor.Blue -> c.adasActive
        CabinTelltaleColor.White -> CabinTheme.look.colors.onSurface
    }
}

/** Next turn for the cluster: maneuver, distance and instruction. Read-only (`Glance`). */
@Composable
fun CabinClusterNavCard(state: CabinNextTurnState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    Row(
        modifier.clearAndSetSemantics { contentDescription = "${state.distanceText}, ${state.instruction}" },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(state.maneuver.icon(), contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
        Column {
            Text(state.distanceText, style = look.type.numeralSmall, maxLines = 1)
            Text(state.instruction, style = look.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** What is playing, one line, no controls (the cluster is not touched). Read-only (`Glance`). */
@Composable
fun CabinClusterMediaCard(state: CabinMediaNowPlayingState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val title = cabinSignalText(state.title) { it }
    val artist = cabinSignalText(state.artist) { it }
    val line = listOf(title.text, artist.text).joinToString(" · ")
    val spoken = stringResource(R.string.cabin_gauges_cluster_media, "${title.description}, ${artist.description}")
    Text(
        line,
        style = look.type.body,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    )
}

/**
 * The most urgent vehicle warning over the cluster, as a banner in its
 * severity color, announced assertively by the banner. Nothing when null.
 */
@Composable
fun CabinClusterWarningOverlay(warning: CabinVehicleWarning?, modifier: Modifier = Modifier) {
    if (warning == null) return
    CabinBanner(
        warning.detail ?: warning.title,
        modifier.fillMaxWidth(),
        severity = warning.severity,
        title = warning.title.takeIf { warning.detail != null },
    )
}

/**
 * Cluster mode choice (full, minimal, calm), for the center display or a
 * steering-wheel menu host (`NavigateSimple`).
 */
@Composable
fun CabinClusterModeSwitcher(
    mode: CabinClusterMode,
    onSelect: (CabinClusterMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val full = stringResource(R.string.cabin_gauges_cluster_mode_full)
    val minimal = stringResource(R.string.cabin_gauges_cluster_mode_minimal)
    val calm = stringResource(R.string.cabin_gauges_cluster_mode_calm)
    CabinSegmentedControl(
        options = CabinClusterMode.entries,
        selected = mode,
        onSelect = onSelect,
        interaction = CabinInteraction.NavigateSimple,
        label = {
            when (it) {
                CabinClusterMode.Full -> full
                CabinClusterMode.Minimal -> minimal
                CabinClusterMode.Calm -> calm
            }
        },
        modifier = modifier,
    )
}

/**
 * Head-up display pieces: speed, next turn and the limit. Nothing else
 * belongs on a HUD. Each draws in the content color on a transparent
 * background, for the HUD's combiner.
 */
object CabinHudPrimitives {

    /** Speed digits with the unit. */
    @Composable
    fun Speed(speed: Signal<Int>, unitLabel: String, modifier: Modifier = Modifier) {
        CabinSpeedDisplay(speed, unitLabel, modifier)
    }

    /** Maneuver and distance. */
    @Composable
    fun NextTurn(state: CabinNextTurnState, modifier: Modifier = Modifier) {
        val look = CabinTheme.look
        Row(
            modifier.clearAndSetSemantics { contentDescription = "${state.distanceText}, ${state.instruction}" },
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(state.maneuver.icon(), contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
            Text(state.distanceText, style = look.type.numeralSmall, maxLines = 1)
        }
    }

    /** The posted limit while one is known. */
    @Composable
    fun Limit(limit: Signal<CabinSpeedLimit>, modifier: Modifier = Modifier) {
        CabinSpeedLimitIndicator(limit, modifier)
    }
}

/**
 * The cluster's theme: any of the six looks, night scheme by default (a
 * cluster sits behind the wheel), and a vehicle state that is only read
 * for display (nothing on a cluster is touched).
 */
@Composable
fun CabinClusterTheme(
    look: CabinLook = CabinLooks.Default,
    colorScheme: CabinColorScheme = CabinColorScheme.Night,
    vehicleState: VehicleUiState = VehicleUiState.unknown(),
    content: @Composable () -> Unit,
) {
    CabinTheme(colorScheme = colorScheme, look = look, vehicleState = vehicleState, content = content)
}
