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

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.CabinStatusEmphasis
import dev.decoupled.cabin.compose.CabinStatusGlyph
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.foundation.status.CabinBluetoothStatus
import dev.decoupled.cabin.foundation.status.CabinConnectivity
import dev.decoupled.cabin.foundation.status.CabinSignalLevel
import dev.decoupled.cabin.foundation.status.CabinStatusIconIds

/**
 * Status icons for the automotive set, as [CabinStatusGlyph]s for
 * `CabinStatusBar`. Each returns null when there is nothing to show (a
 * radio off, no call), and keeps an unknown, stale or faulted reading
 * visible as degraded rather than hiding it: never a fake "off". Icon
 * only; the spoken description carries the detail. Views twin:
 * `dev.decoupled.cabin.views.kit.CabinStatusIcons`.
 */
object CabinStatusIcons {

    @Composable
    fun bluetooth(status: Signal<CabinBluetoothStatus>): CabinStatusGlyph? {
        val value = status.liveOrLast()
        if (value == CabinBluetoothStatus.Off) return null
        val description = stringResource(
            when (value) {
                CabinBluetoothStatus.Connected -> R.string.cabin_kit_status_bluetooth_connected
                CabinBluetoothStatus.On -> R.string.cabin_kit_status_bluetooth_on
                else -> R.string.cabin_kit_status_bluetooth
            },
        )
        return glyph(CabinStatusIconIds.BLUETOOTH, CabinIcons.Bluetooth, description, status)
    }

    @Composable
    fun wifi(level: Signal<CabinSignalLevel?>): CabinStatusGlyph? =
        radio(CabinStatusIconIds.WIFI, CabinIcons.Wifi, R.string.cabin_kit_status_wifi, level)

    @Composable
    fun mobileSignal(level: Signal<CabinSignalLevel?>): CabinStatusGlyph? =
        radio(CabinStatusIconIds.MOBILE_SIGNAL, CabinIcons.Signal, R.string.cabin_kit_status_mobile, level)

    @Composable
    fun connectivity(state: Signal<CabinConnectivity>): CabinStatusGlyph? {
        val (icon, text) = when (state.liveOrLast()) {
            CabinConnectivity.Connected -> return null
            CabinConnectivity.NoInternet -> CabinIcons.Signal to R.string.cabin_kit_status_no_internet
            CabinConnectivity.Offline -> CabinIcons.Signal to R.string.cabin_kit_status_offline
            CabinConnectivity.Airplane -> CabinIcons.Airplane to R.string.cabin_kit_status_airplane
            null -> CabinIcons.Signal to R.string.cabin_kit_status_connectivity
        }
        val warn = state is Signal.Value && state.value != CabinConnectivity.Airplane
        return glyph(CabinStatusIconIds.CONNECTIVITY, icon, stringResource(text), state, warn)
    }

    @Composable
    fun location(inUse: Signal<Boolean>): CabinStatusGlyph? =
        flag(CabinStatusIconIds.LOCATION, CabinIcons.Location, R.string.cabin_kit_status_location, inUse)

    @Composable
    fun mediaMuted(muted: Signal<Boolean>): CabinStatusGlyph? =
        flag(CabinStatusIconIds.MEDIA_VOLUME, CabinIcons.VolumeOff, R.string.cabin_kit_status_media_muted, muted)

    @Composable
    fun phoneCall(active: Signal<Boolean>): CabinStatusGlyph? =
        flag(CabinStatusIconIds.PHONE_CALL, CabinIcons.Phone, R.string.cabin_kit_status_call, active)

    @Composable
    private fun radio(id: String, icon: ImageVector, label: Int, level: Signal<CabinSignalLevel?>): CabinStatusGlyph? {
        val value = level.liveOrLast()
        if (level.isKnown() && value == null) return null
        val description = if (value == null) {
            stringResource(label)
        } else {
            stringResource(R.string.cabin_kit_status_bars, stringResource(label), value.bars, value.max)
        }
        return glyph(id, icon, description, level)
    }

    @Composable
    private fun flag(id: String, icon: ImageVector, label: Int, on: Signal<Boolean>): CabinStatusGlyph? {
        if (on.isKnown() && on.liveOrLast() != true) return null
        return glyph(id, icon, stringResource(label), on)
    }

    @Composable
    private fun glyph(
        id: String,
        icon: ImageVector,
        description: String,
        signal: Signal<*>,
        warning: Boolean = false,
    ) = CabinStatusGlyph(
        id = id,
        contentDescription = description,
        icon = rememberVectorPainter(icon),
        text = "",
        signal = signal,
        emphasis = if (warning) CabinStatusEmphasis.Warning else CabinStatusEmphasis.None,
    )
}

private fun <T> Signal<T>.liveOrLast(): T? = when (this) {
    is Signal.Value -> value
    is Signal.Stale -> last
    else -> null
}

private fun Signal<*>.isKnown(): Boolean = this is Signal.Value || this is Signal.Stale
