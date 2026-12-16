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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compose.kit.CabinChargingStopCard
import dev.decoupled.cabin.compose.kit.CabinEtaChip
import dev.decoupled.cabin.compose.kit.CabinLaneGuidance
import dev.decoupled.cabin.compose.kit.CabinMapContainer
import dev.decoupled.cabin.compose.kit.CabinNavSearch
import dev.decoupled.cabin.compose.kit.CabinNavWidget
import dev.decoupled.cabin.compose.kit.CabinNextTurnCard
import dev.decoupled.cabin.compose.kit.CabinPlaceCard
import dev.decoupled.cabin.compose.kit.CabinPoiChips
import dev.decoupled.cabin.compose.kit.CabinRouteCard
import dev.decoupled.cabin.compose.kit.CabinSpeedLimitBadge
import dev.decoupled.cabin.compose.kit.CabinTripSummary
import dev.decoupled.cabin.compose.kit.CabinWaypointList
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.ev.CabinChargingStop
import dev.decoupled.cabin.foundation.maps.CabinLane
import dev.decoupled.cabin.foundation.maps.CabinLaneDirection
import dev.decoupled.cabin.foundation.maps.CabinPlace
import dev.decoupled.cabin.foundation.maps.CabinPoiCategory
import dev.decoupled.cabin.foundation.maps.CabinRouteAction
import dev.decoupled.cabin.foundation.maps.CabinRouteOption
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimit
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimitStyle
import dev.decoupled.cabin.foundation.maps.CabinTripSummaryState
import dev.decoupled.cabin.foundation.maps.CabinWaypoint
import dev.decoupled.cabin.foundation.maps.CabinWaypointAction
import dev.decoupled.cabin.screens.CabinScreenSamples

private val NextTurn = CabinScreenSamples.nextTurn

private val Lanes = listOf(
    CabinLane(setOf(CabinLaneDirection.Left)),
    CabinLane(setOf(CabinLaneDirection.Straight)),
    CabinLane(setOf(CabinLaneDirection.Straight, CabinLaneDirection.Right), recommended = true),
    CabinLane(setOf(CabinLaneDirection.Right), recommended = true),
)

private val Routes = listOf(
    CabinRouteOption("fastest", "18 min", "14.2 km", "Via Harbor Road"),
    CabinRouteOption("eco", "21 min", "12.8 km", "Fewer stops"),
    CabinRouteOption("no-tolls", "24 min", "15.1 km", "No tolls"),
)

private val Cafe = CabinPlace("cafe", "Harbor Coffee", "12 Quay Street", "1.2 km", "+1 555 0142")

private val SearchResults = listOf(
    Cafe,
    CabinPlace("harbor-park", "Harbor Park Garage", "3 Dock Lane", "1.8 km"),
    CabinPlace("harbor-market", "Harbor Market", "48 Pier Road", "2.6 km"),
)

private val Recents = listOf(
    CabinPlace("home", "Home", "7 Elm Row", "9.4 km"),
    CabinPlace("work", "Work", "200 Mill Street", "14.2 km"),
)

private val PoiCategories = listOf(
    CabinPoiCategory("charging", "Charging"),
    CabinPoiCategory("parking", "Parking"),
    CabinPoiCategory("food", "Food"),
    CabinPoiCategory("coffee", "Coffee"),
)

private val Waypoints = listOf(
    CabinWaypoint("cafe", "Harbor Coffee", "12 Quay Street", "10:20"),
    CabinWaypoint("north-gate", "North Gate Charging", "22 min", "10:42", charging = true),
    CabinWaypoint("work", "Work", "200 Mill Street", "10:58"),
)

private val ChargingStop = CabinChargingStop("North Gate Charging", 18, 70, "22 min", "Arrive 10:42")

/** Specimens for the "Navigation chrome" catalog section. */
internal fun navigationSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinMapContainer", width = KitSpecimenSize.Full, height = 480.dp) {
        // The map is the provider's surface; a flat fill stands in for it here.
        val look = CabinTheme.look
        CabinMapContainer(
            map = {
                Box(Modifier.fillMaxSize().background(look.colors.surfaceHigh), contentAlignment = Alignment.Center) {
                    Text("Map provider surface", color = look.colors.onSurfaceMuted)
                }
            },
            topStart = { Box(Modifier.width(480.dp)) { CabinNextTurnCard(NextTurn) } },
            topEnd = { CabinSpeedLimitBadge(CabinSpeedLimit(50, "km/h")) },
            bottomStart = { CabinEtaChip("18 min", "14.2 km · 10:58") },
            bottomEnd = { CabinLaneGuidance(Lanes) },
        )
    },
    KitSpecimen("CabinNextTurnCard") {
        CabinNextTurnCard(NextTurn)
    },
    KitSpecimen("CabinEtaChip", width = KitSpecimenSize.Narrow) {
        CabinEtaChip("18 min", "14.2 km · 10:58")
    },
    KitSpecimen("CabinLaneGuidance") {
        CabinLaneGuidance(Lanes)
    },
    KitSpecimen("CabinSpeedLimitBadge") {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinSpeedLimitBadge(CabinSpeedLimit(50, "km/h"))
            CabinSpeedLimitBadge(CabinSpeedLimit(35, "MPH", CabinSpeedLimitStyle.Rectangle))
            CabinSpeedLimitBadge(CabinSpeedLimit(80, "km/h", exceeded = true))
        }
    },
    KitSpecimen("CabinRouteCard") {
        var selected by remember { mutableStateOf("fastest") }
        CabinRouteCard(Routes, selected, onAction = { if (it is CabinRouteAction.Select) selected = it.id })
    },
    KitSpecimen("CabinTripSummary", width = KitSpecimenSize.Wide) {
        CabinTripSummary(CabinTripSummaryState("10:58", "18 min", "14.2 km", arrivalChargeText = "64%"))
    },
    KitSpecimen("CabinPlaceCard") {
        CabinPlaceCard(Cafe, onAction = {})
    },
    KitSpecimen("CabinPoiChips", width = KitSpecimenSize.Wide) {
        var selected by remember { mutableStateOf<String?>("charging") }
        CabinPoiChips(PoiCategories, selected, onSelect = { selected = it })
    },
    KitSpecimen("CabinNavSearch", width = KitSpecimenSize.Wide, height = 560.dp) {
        var query by remember { mutableStateOf("Harbor") }
        var category by remember { mutableStateOf<String?>(null) }
        CabinNavSearch(
            query = query,
            onQueryChange = { query = it },
            results = if (query.isBlank()) emptyList() else SearchResults,
            onAction = {},
            recents = Recents,
            categories = PoiCategories,
            selectedCategoryId = category,
            onCategory = { category = it },
            onVoiceRequest = {},
        )
    },
    KitSpecimen("CabinWaypointList", width = KitSpecimenSize.Wide) {
        var stops by remember { mutableStateOf(Waypoints) }
        CabinWaypointList(
            stops,
            onAction = { action ->
                stops = when (action) {
                    is CabinWaypointAction.Move -> stops.toMutableList().apply {
                        val stop = first { it.id == action.id }
                        remove(stop)
                        add(action.toIndex.coerceIn(0, size), stop)
                    }
                    is CabinWaypointAction.Remove -> stops.filterNot { it.id == action.id }
                    is CabinWaypointAction.Open -> stops
                }
            },
        )
    },
    KitSpecimen("CabinChargingStopCard", width = KitSpecimenSize.Wide) {
        CabinChargingStopCard(ChargingStop)
    },
    KitSpecimen("CabinNavWidget", width = KitSpecimenSize.Wide) {
        // Left: guidance active. Right: no route, saved places as shortcuts.
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) { CabinNavWidget(onOpen = {}, nextTurn = NextTurn) }
            Column(Modifier.weight(1f)) { CabinNavWidget(onOpen = {}, shortcuts = Recents, onPlace = {}) }
        }
    },
)
