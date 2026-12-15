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

package dev.decoupled.cabin.car

import android.car.CarOccupantZoneManager
import android.car.VehicleAreaSeat
import dev.decoupled.cabin.foundation.CabinOccupantZone

/**
 * One occupant zone of the vehicle.
 *
 * @param zoneId `OccupantZoneInfo.zoneId`
 * @param seat the `VehicleAreaSeat` flag of the zone's seat
 */
data class CabinCarOccupant(val zoneId: Int, val zone: CabinOccupantZone, val seat: Int)

/** Maps `CarOccupantZoneManager` occupant types and seats to [CabinOccupantZone]. */
object CabinCarOccupants {

    private val LeftRear = VehicleAreaSeat.SEAT_ROW_2_LEFT or VehicleAreaSeat.SEAT_ROW_3_LEFT
    private val RightRear = VehicleAreaSeat.SEAT_ROW_2_RIGHT or VehicleAreaSeat.SEAT_ROW_3_RIGHT

    /**
     * @param occupantType `OccupantZoneInfo.occupantType`
     * @param seat `OccupantZoneInfo.seat`
     */
    @JvmStatic
    fun zoneOf(occupantType: Int, seat: Int): CabinOccupantZone = when (occupantType) {
        CarOccupantZoneManager.OCCUPANT_TYPE_DRIVER -> CabinOccupantZone.Driver
        CarOccupantZoneManager.OCCUPANT_TYPE_FRONT_PASSENGER -> CabinOccupantZone.Passenger
        CarOccupantZoneManager.OCCUPANT_TYPE_REAR_PASSENGER -> when {
            seat and LeftRear != 0 -> CabinOccupantZone.RearLeft
            seat and RightRear != 0 -> CabinOccupantZone.RearRight
            else -> CabinOccupantZone.Unspecified
        }
        else -> CabinOccupantZone.Unspecified
    }
}
