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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinDriverSide
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState

/**
 * Driving zone: the pinned driver-side column for speed, a warning and the
 * assistance state, high on the display. It sits on the driver's side
 * whatever the text direction, and nothing the host lays out may cover it.
 * Read-only (`Glance`); fills the height it is given.
 *
 * @param speedText the speed as the vehicle reports it, already formatted
 * @param warning the most urgent warning, such as a `CabinBanner`
 * @param assistance driver assistance state, such as lane keeping
 */
@Composable
fun CabinDrivingZone(
    speedText: String,
    unitLabel: String,
    modifier: Modifier = Modifier,
    driverSide: CabinDriverSide = CabinDriverSide.Left,
    warning: (@Composable () -> Unit)? = null,
    assistance: (@Composable () -> Unit)? = null,
) {
    val look = CabinTheme.look
    val spoken = stringResource(R.string.cabin_kit_driving_speed, speedText, unitLabel)
    // Physical side: in a right-to-left layout, Start is the right edge.
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val align = if ((driverSide == CabinDriverSide.Left) == ltr) Alignment.Start else Alignment.End
    Surface(
        modifier = modifier
            .width(CabinZoneMetrics.drivingZoneWidth)
            .fillMaxHeight(),
        color = look.colors.surface,
        contentColor = look.colors.onSurface,
    ) {
        Column(
            Modifier.padding(CabinKitMetrics.gapLg),
            horizontalAlignment = align,
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        ) {
            Column(
                Modifier.clearAndSetSemantics { contentDescription = spoken },
                horizontalAlignment = align,
            ) {
                Text(speedText, style = look.type.numeralLarge, maxLines = 1)
                Text(unitLabel, style = look.type.body, color = look.colors.onSurfaceVariant, maxLines = 1)
            }
            warning?.invoke()
            assistance?.invoke()
        }
    }
}

/**
 * Calm mode: a reduced screen with the time, one media line and the next
 * turn, nothing else. Read-only (`Glance`). The host leaves it on a tap.
 */
@Composable
fun CabinCalmMode(
    timeText: String,
    modifier: Modifier = Modifier,
    mediaLine: String? = null,
    nextTurn: CabinNextTurnState? = null,
) {
    val look = CabinTheme.look
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        ) {
            Text(timeText, style = look.type.numeralLarge, maxLines = 1)
            mediaLine?.let {
                Text(
                    it,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            nextTurn?.let { turn ->
                Row(
                    Modifier.semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(
                        turn.maneuver.icon(),
                        contentDescription = null,
                        tint = look.colors.primary,
                        modifier = Modifier.size(CabinKitMetrics.iconLg),
                    )
                    Text("${turn.distanceText} · ${turn.instruction}", style = look.type.titleSmall, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Header for an app, device or profile page in settings: a leading icon or
 * avatar, the title, an optional second line and up to two actions.
 * Read-only apart from the actions, which carry their own gates.
 */
@Composable
fun CabinEntityHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
) {
    val look = CabinTheme.look
    Row(
        modifier.padding(vertical = CabinKitMetrics.gapMd),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.let { Box(Modifier.size(CabinZoneMetrics.entityIcon), contentAlignment = Alignment.Center) { it() } }
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
        ) {
            Text(
                title,
                style = look.type.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            subtitle?.let {
                Text(
                    it,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions?.let { Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) { it() } }
    }
}

/** Sizes of the driving zone and entity header. */
object CabinZoneMetrics {
    val drivingZoneWidth: Dp = CabinKitDimens.DRIVING_ZONE_WIDTH.dp
    val entityIcon: Dp = CabinKitDimens.ENTITY_ICON.dp
}

/**
 * Home layout (H1 Split): the driving zone pinned on the driver's
 * physical side, a primary area (usually the map), and a fixed column of
 * [cardSlots] card slots. Slots are stable across updates: a slot whose
 * content is gone stays empty rather than letting the others move, so a
 * glance finds things where they were. Positions follow the car, not the
 * text direction; content inside keeps the locale's direction.
 *
 * @param card content for slot `index` (0 at the top); emit nothing to
 *   leave it empty
 */
@Composable
fun CabinHomeScaffold(
    primary: @Composable BoxScope.() -> Unit,
    card: @Composable BoxScope.(index: Int) -> Unit,
    modifier: Modifier = Modifier,
    cardSlots: Int = DefaultHomeCardSlots,
    driverSide: CabinDriverSide = CabinDriverSide.Left,
    drivingZone: (@Composable () -> Unit)? = null,
) {
    require(cardSlots >= 1) { "cardSlots must be at least 1" }
    val direction = LocalLayoutDirection.current
    val gap = CabinKitMetrics.gapMd
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                val zone: @Composable () -> Unit = { drivingZone?.invoke() }
                if (driverSide == CabinDriverSide.Left) zone()
                Box(
                    Modifier
                        .weight(HomePrimaryWeight)
                        .fillMaxHeight(),
                    content = primary,
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    repeat(cardSlots) { index ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) { card(index) }
                    }
                }
                if (driverSide == CabinDriverSide.Right) zone()
            }
        }
    }
}

private const val DefaultHomeCardSlots = 2
private const val HomePrimaryWeight = 1.6f
