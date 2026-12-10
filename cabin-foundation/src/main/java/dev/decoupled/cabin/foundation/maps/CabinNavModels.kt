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

package dev.decoupled.cabin.foundation.maps

// Navigation chrome state. Strings arrive formatted and localized by the
// navigation provider; Cabin draws them and never computes routes.

/** Where a lane leads. */
enum class CabinLaneDirection { Left, Straight, Right }

/**
 * One lane, counted from the left.
 *
 * @param recommended the route uses this lane
 */
data class CabinLane(
    val directions: Set<CabinLaneDirection>,
    val recommended: Boolean = false,
) {
    init {
        require(directions.isNotEmpty()) { "a lane leads somewhere" }
    }
}

/** How the regional speed-limit sign looks. */
enum class CabinSpeedLimitStyle {
    /** Round with a red ring (Vienna Convention). */
    Ring,

    /** Upright rectangle with a black border (MUTCD). */
    Rectangle,
}

/**
 * Posted speed limit.
 *
 * @param unitLabel "km/h" or "mph", spoken after the value
 * @param exceeded the vehicle is above the limit; the badge is emphasized
 *   visually only, with no sound by default
 */
data class CabinSpeedLimit(
    val value: Int,
    val unitLabel: String,
    val style: CabinSpeedLimitStyle = CabinSpeedLimitStyle.Ring,
    val exceeded: Boolean = false,
) {
    init {
        require(value > 0) { "value must be positive" }
    }
}

/**
 * One route option.
 *
 * @param durationText "24 min"
 * @param distanceText "18 km"
 * @param summary "via A10", or a trait such as "Fastest" or "Tolls"
 */
data class CabinRouteOption(
    val id: String,
    val durationText: String,
    val distanceText: String,
    val summary: String? = null,
)

/** Most route options a route card shows. */
const val CabinMaxRouteOptions: Int = 3

/** What the driver did on the route card. */
sealed interface CabinRouteAction {
    data class Select(val id: String) : CabinRouteAction
    data object Start : CabinRouteAction
}

/**
 * Trip summary.
 *
 * @param arrivalText arrival clock time, "14:32"
 * @param remainingText time left, "24 min"
 * @param arrivalChargeText battery at arrival for an EV, "42%"
 */
data class CabinTripSummaryState(
    val arrivalText: String,
    val remainingText: String,
    val distanceText: String,
    val arrivalChargeText: String? = null,
)

/** A place: a search result, a saved place or a point of interest. */
data class CabinPlace(
    val id: String,
    val name: String,
    val address: String? = null,
    val distanceText: String? = null,
    val phone: String? = null,
)

/** What the driver did on a place. */
sealed interface CabinPlaceAction {
    data class Navigate(val id: String) : CabinPlaceAction
    data class Call(val id: String) : CabinPlaceAction
}

/** A point-of-interest category, such as charging or food. */
data class CabinPoiCategory(val id: String, val label: String)

/**
 * One stop on a route.
 *
 * @param charging the stop is a charging stop
 */
data class CabinWaypoint(
    val id: String,
    val name: String,
    val detail: String? = null,
    val etaText: String? = null,
    val charging: Boolean = false,
)

/** What the waypoint list asks the host to do. */
sealed interface CabinWaypointAction {
    data class Open(val id: String) : CabinWaypointAction
    data class Move(val id: String, val toIndex: Int) : CabinWaypointAction
    data class Remove(val id: String) : CabinWaypointAction
}
