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

package dev.decoupled.cabin.foundation.status

/**
 * The status icon set an automotive status bar carries (Android CDD,
 * automotive status bar): Bluetooth, connectivity, location, media
 * volume, mobile signal, phone call and Wi-Fi. Ids are stable for OEM
 * ordering and overlays; [Default] is the reference order.
 */
object CabinStatusIconIds {
    const val BLUETOOTH: String = "bluetooth"
    const val CONNECTIVITY: String = "connectivity"
    const val LOCATION: String = "location"
    const val MEDIA_VOLUME: String = "media_volume"
    const val MOBILE_SIGNAL: String = "mobile_signal"
    const val PHONE_CALL: String = "phone_call"
    const val WIFI: String = "wifi"

    @JvmField
    val Default: List<String> = listOf(PHONE_CALL, LOCATION, MEDIA_VOLUME, BLUETOOTH, CONNECTIVITY, MOBILE_SIGNAL, WIFI)
}

/** Bluetooth radio state. Off shows nothing; on and connected show the icon. */
enum class CabinBluetoothStatus { Off, On, Connected }

/**
 * Data connectivity. Connected shows nothing (the signal icons carry it);
 * the others show one icon, since a missing connection is worth a glance.
 */
enum class CabinConnectivity { Connected, NoInternet, Offline, Airplane }

/**
 * A radio's signal strength in bars, 0..[max]. A radio that is off is
 * not a level: hosts pass null instead (nothing shows).
 */
data class CabinSignalLevel(val bars: Int, val max: Int = DEFAULT_MAX) {
    init {
        require(max > 0) { "max must be positive" }
        require(bars in 0..max) { "bars must be in 0..max" }
    }

    companion object {
        const val DEFAULT_MAX: Int = 4
    }
}
