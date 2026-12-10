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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.maps.CabinLane
import dev.decoupled.cabin.foundation.maps.CabinLaneDirection
import dev.decoupled.cabin.foundation.maps.CabinMaxRouteOptions
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState
import dev.decoupled.cabin.foundation.maps.CabinPlace
import dev.decoupled.cabin.foundation.maps.CabinPlaceAction
import dev.decoupled.cabin.foundation.maps.CabinPoiCategory
import dev.decoupled.cabin.foundation.maps.CabinRouteAction
import dev.decoupled.cabin.foundation.maps.CabinRouteOption
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimit
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimitStyle
import dev.decoupled.cabin.foundation.maps.CabinTripSummaryState

/**
 * Map screen frame: the OEM's map fills the container as a backdrop, and
 * up to four corner slots float over it inside [contentPadding]. Pass the
 * bars' insets in [contentPadding] so cards never sit under the dock or
 * the status bar; the container reads no window insets of its own.
 */
@Composable
fun CabinMapContainer(
    map: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CabinKitMetrics.gapLg),
    topStart: (@Composable () -> Unit)? = null,
    topEnd: (@Composable () -> Unit)? = null,
    bottomStart: (@Composable () -> Unit)? = null,
    bottomEnd: (@Composable () -> Unit)? = null,
) {
    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize(), content = map)
        Box(
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            topStart?.let { Box(Modifier.align(Alignment.TopStart)) { it() } }
            topEnd?.let { Box(Modifier.align(Alignment.TopEnd)) { it() } }
            bottomStart?.let { Box(Modifier.align(Alignment.BottomStart)) { it() } }
            bottomEnd?.let { Box(Modifier.align(Alignment.BottomEnd)) { it() } }
        }
    }
}

/**
 * Lane guidance: one arrow group per lane, left to right in every locale;
 * the lanes the route uses are drawn in the primary color. Read-only.
 */
@Composable
fun CabinLaneGuidance(
    lanes: List<CabinLane>,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val recommended = lanes.withIndex().filter { it.value.recommended }.joinToString(", ") { (it.index + 1).toString() }
    val description = stringResource(R.string.cabin_kit_nav_lanes, recommended, lanes.size)
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        shape = look.shapes.medium,
        color = look.colors.surface,
        border = look.edgeBorder(),
    ) {
        Row(
            Modifier.padding(CabinKitMetrics.gapSm),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
        ) {
            lanes.forEach { lane ->
                val muted = look.colors.onSurfaceVariant.copy(alpha = DisabledAlpha)
                val tint = if (lane.recommended) look.colors.primary else muted
                Box(Modifier.size(CabinKitMetrics.iconLg)) {
                    lane.directions.forEach { direction ->
                        val fill = Modifier.fillMaxSize()
                        Icon(direction.icon(), contentDescription = null, tint = tint, modifier = fill)
                    }
                }
            }
        }
    }
}

private fun CabinLaneDirection.icon() = when (this) {
    CabinLaneDirection.Left -> CabinIcons.TurnLeft
    CabinLaneDirection.Straight -> CabinIcons.Straight
    CabinLaneDirection.Right -> CabinIcons.TurnRight
}

/**
 * Posted speed limit in the regional sign shape. Over the limit, the ring
 * doubles and the number turns to the error color: visual first, no sound
 * by default. Read-only.
 */
@Composable
fun CabinSpeedLimitBadge(
    limit: CabinSpeedLimit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val description = stringResource(
        if (limit.exceeded) R.string.cabin_kit_nav_speed_limit_exceeded else R.string.cabin_kit_nav_speed_limit,
        limit.value,
        limit.unitLabel,
    )
    val ring = CabinNavMetrics.speedLimitRing * if (limit.exceeded) 2 else 1
    val shape = if (limit.style == CabinSpeedLimitStyle.Ring) CircleShape else look.shapes.medium
    val edge = if (limit.style == CabinSpeedLimitStyle.Ring) look.colors.error else look.colors.onSurface
    Box(
        modifier
            .size(CabinNavMetrics.speedLimit)
            .clip(shape)
            .background(look.colors.surface)
            .border(ring, edge, shape)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            limit.value.toString(),
            style = look.type.titleSmall,
            color = if (limit.exceeded) look.colors.error else look.colors.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * Route options, at most [CabinMaxRouteOptions], with the chosen one
 * outlined, then Start. Choosing and starting are `NavigateSimple`.
 */
@Composable
fun CabinRouteCard(
    options: List<CabinRouteOption>,
    selectedId: String?,
    onAction: (CabinRouteAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow
    CabinCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            options.take(CabinMaxRouteOptions).forEach { option ->
                val chosen = option.id == selectedId
                Surface(
                    onClick = { onAction(CabinRouteAction.Select(option.id)) },
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .cabinFocusIndication(look.shapes.medium)
                        .semantics(mergeDescendants = true) {
                            role = Role.RadioButton
                            selected = chosen
                        },
                    shape = look.shapes.medium,
                    color = Color.Transparent,
                    border = BorderStroke(
                        CabinKitMetrics.outlineStroke,
                        if (chosen) look.colors.primary else look.colors.outline,
                    ),
                ) {
                    Column(Modifier.padding(CabinKitMetrics.gapMd)) {
                        Text(option.durationText, style = look.type.titleSmall, maxLines = 1)
                        val detail = listOfNotNull(option.distanceText, option.summary).joinToString(" · ")
                        Text(
                            detail,
                            style = look.type.body,
                            color = look.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            CabinButton(
                onClick = { onAction(CabinRouteAction.Start) },
                interaction = CabinInteraction.NavigateSimple,
                modifier = Modifier.fillMaxWidth(),
                style = CabinButtonStyle.Filled,
            ) { CabinLabel(stringResource(R.string.cabin_kit_nav_route_start)) }
        }
    }
}

/** Trip summary: arrival time, time and distance left, and battery at arrival for an EV. Read-only. */
@Composable
fun CabinTripSummary(
    state: CabinTripSummaryState,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXl)) {
        TripStat(stringResource(R.string.cabin_kit_nav_trip_arrival), state.arrivalText)
        TripStat(stringResource(R.string.cabin_kit_nav_trip_remaining), state.remainingText)
        TripStat(stringResource(R.string.cabin_kit_nav_trip_distance), state.distanceText)
        state.arrivalChargeText?.let { TripStat(stringResource(R.string.cabin_kit_nav_trip_charge), it) }
    }
}

@Composable
private fun TripStat(label: String, value: String) {
    val look = CabinTheme.look
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(value, style = look.type.numeralSmall, maxLines = 1)
        Text(label, style = look.type.body, color = look.colors.onSurfaceVariant, maxLines = 1)
    }
}

/**
 * A place: name, address and distance, with Go and, when there is a phone
 * number, Call. Both are `NavigateSimple`.
 */
@Composable
fun CabinPlaceCard(
    place: CabinPlace,
    onAction: (CabinPlaceAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    CabinCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(place.name, style = look.type.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = listOfNotNull(place.distanceText, place.address).joinToString(" · ")
                if (detail.isNotEmpty()) {
                    Text(
                        detail,
                        style = look.type.body,
                        color = look.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
                CabinButton(
                    onClick = { onAction(CabinPlaceAction.Navigate(place.id)) },
                    interaction = CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Filled,
                ) { CabinLabel(stringResource(R.string.cabin_kit_nav_place_go)) }
                if (place.phone != null) {
                    CabinButton(
                        onClick = { onAction(CabinPlaceAction.Call(place.id)) },
                        interaction = CabinInteraction.NavigateSimple,
                        style = CabinButtonStyle.Tonal,
                    ) { CabinLabel(stringResource(R.string.cabin_kit_nav_place_call)) }
                }
            }
        }
    }
}

/**
 * Point-of-interest categories as single-select chips (`FilterOrSort`).
 * Tapping the selected chip clears it.
 */
@Composable
fun CabinPoiChips(
    categories: List<CabinPoiCategory>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        categories.forEach { category ->
            CabinChip(
                label = category.label,
                selected = category.id == selectedId,
                onSelectedChange = { onSelect(if (it) category.id else null) },
                interaction = CabinInteraction.FilterOrSort,
            )
        }
    }
}

/**
 * Navigation home card. During guidance it shows the next turn and the
 * time left; otherwise "Where to?" with saved places as shortcuts. Opening
 * the app and each shortcut are `NavigateSimple`.
 */
@Composable
fun CabinNavWidget(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    nextTurn: CabinNextTurnState? = null,
    shortcuts: List<CabinPlace> = emptyList(),
    onPlace: (CabinPlace) -> Unit = {},
) {
    val look = CabinTheme.look
    CabinCard(modifier, onClick = onOpen, interaction = CabinInteraction.NavigateSimple) {
        if (nextTurn != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    nextTurn.maneuver.icon(),
                    contentDescription = null,
                    tint = look.colors.primary,
                    modifier = Modifier.size(CabinKitMetrics.iconLg),
                )
                Column {
                    Text(nextTurn.distanceText, style = look.type.numeralSmall, maxLines = 1)
                    Text(nextTurn.instruction, style = look.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    nextTurn.etaText?.let {
                        Text(it, style = look.type.body, color = look.colors.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(CabinIcons.Search, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                    Text(stringResource(R.string.cabin_kit_nav_where_to), style = look.type.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
                    shortcuts.take(NavWidgetShortcuts).forEach { place ->
                        CabinButton(
                            onClick = { onPlace(place) },
                            interaction = CabinInteraction.NavigateSimple,
                            style = CabinButtonStyle.Tonal,
                        ) { CabinLabel(place.name) }
                    }
                }
            }
        }
    }
}

private const val NavWidgetShortcuts = 2

/** Sizes of the navigation chrome pieces. */
object CabinNavMetrics {
    val speedLimit: Dp = CabinKitDimens.SPEED_LIMIT.dp
    val speedLimitRing: Dp = CabinKitDimens.SPEED_LIMIT_RING.dp
}
