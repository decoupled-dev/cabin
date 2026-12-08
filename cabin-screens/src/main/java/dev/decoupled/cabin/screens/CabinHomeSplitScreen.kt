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

package dev.decoupled.cabin.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinButtonStyle
import dev.decoupled.cabin.compose.kit.CabinEnergyCard
import dev.decoupled.cabin.compose.kit.CabinEtaChip
import dev.decoupled.cabin.compose.kit.CabinIconButton
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinKitMetrics
import dev.decoupled.cabin.compose.kit.CabinNextTurnCard
import dev.decoupled.cabin.compose.kit.CabinNowPlayingCard
import dev.decoupled.cabin.compose.kit.CabinQuickControlTile
import dev.decoupled.cabin.compose.kit.edgeBorder
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState

/** A Home quick control (lock, defrost, lights, drive mode …). */
@Immutable
data class CabinQuickControl(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val on: Boolean,
    /** Single-tap body controls default to `VehicleQuick`; defrost-style controls use `HvacQuick`. */
    val interaction: CabinInteraction = CabinInteraction.VehicleQuick,
)

/**
 * Home, H1 Split (reference screen): map with next turn on the left,
 * now playing in the middle, battery and four quick controls on the right.
 * Place inside [CabinScreenFrame].
 *
 * @param map map slot; defaults to [CabinSampleMap]
 */
@Composable
fun CabinHomeSplitScreen(
    media: CabinMediaNowPlayingState,
    onMediaAction: (CabinMediaNowPlayingAction) -> Unit,
    energy: CabinEnergyState,
    quickControls: List<CabinQuickControl>,
    onQuickControlChange: (CabinQuickControl, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    nextTurn: CabinNextTurnState? = null,
    onRecenter: () -> Unit = {},
    map: @Composable BoxScope.() -> Unit = { CabinSampleMap() },
) {
    val look = CabinTheme.look
    val mapDescription = stringResource(R.string.cabin_screens_map)
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Below HomeNarrowWidth the map gives up width to the cards, and the quick
        // controls turn into a one-column list so labels never break mid-word.
        val narrow = maxWidth < HomeNarrowWidth
        val mapWeight = if (narrow) 380f else 980f
        val mediaWeight = if (narrow) 340f else 520f
        val sideWeight = if (narrow) 280f else 388f
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
            Box(
                Modifier
                    .weight(mapWeight)
                    .fillMaxHeight()
                    .clip(look.shapes.large)
                    .then(
                        look.edgeBorder()?.let { Modifier.border(it, look.shapes.large) } ?: Modifier,
                    )
                    .semantics { contentDescription = mapDescription },
            ) {
                map()
                if (nextTurn != null) {
                    CabinNextTurnCard(nextTurn, Modifier.align(Alignment.TopStart).padding(20.dp))
                    if (nextTurn.etaText != null && nextTurn.tripText != null) {
                        CabinEtaChip(
                            nextTurn.etaText!!,
                            nextTurn.tripText!!,
                            // Keep clear of the recenter button on narrow maps.
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                                .padding(end = CabinKitMetrics.controlLarge + 20.dp),
                        )
                    }
                }
                CabinIconButton(
                    icon = CabinIcons.Navigation,
                    contentDescription = stringResource(dev.decoupled.cabin.compose.R.string.cabin_kit_nav_recenter),
                    onClick = onRecenter,
                    interaction = CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Tonal,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                )
            }
            CabinNowPlayingCard(
                state = media,
                onAction = onMediaAction,
                modifier = Modifier
                    .weight(mediaWeight)
                    .fillMaxHeight(),
            )
            Column(
                Modifier
                    .weight(sideWeight)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            ) {
                CabinEnergyCard(energy, Modifier.fillMaxWidth(), compact = narrow)
                QuickControlGrid(
                    quickControls,
                    onQuickControlChange,
                    Modifier.weight(1f),
                    columns = if (narrow) 1 else 2,
                )
            }
        }
    }
}

/** Content width below which Home switches to its narrow arrangement. */
private val HomeNarrowWidth = 1400.dp

@Composable
private fun QuickControlGrid(
    controls: List<CabinQuickControl>,
    onChange: (CabinQuickControl, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        controls.take(4).chunked(columns).forEach { row ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                row.forEach { control ->
                    CabinQuickControlTile(
                        icon = control.icon,
                        label = control.label,
                        checked = control.on,
                        onCheckedChange = { onChange(control, it) },
                        interaction = control.interaction,
                        compact = columns == 1,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}
