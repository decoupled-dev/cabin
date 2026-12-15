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

package dev.decoupled.cabin.views.kit

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.status.CabinBluetoothStatus
import dev.decoupled.cabin.foundation.status.CabinConnectivity
import dev.decoupled.cabin.foundation.status.CabinSignalLevel
import dev.decoupled.cabin.foundation.status.CabinStatusIconIds
import dev.decoupled.cabin.views.CabinStatusEmphasis
import dev.decoupled.cabin.views.CabinStatusGlyph
import dev.decoupled.cabin.views.R

/**
 * Status icons for the automotive set, as [CabinStatusGlyph]s for
 * `CabinStatusBarView`. Each returns null when there is nothing to show
 * (a radio off, no call), and keeps an unknown, stale or faulted reading
 * visible as degraded rather than hiding it: never a fake "off". Icon
 * only; the spoken description carries the detail. The bar tints the
 * icon by tone. Compose twin: `dev.decoupled.cabin.compose.kit.CabinStatusIcons`.
 */
object CabinStatusIcons {

    @JvmStatic
    fun bluetooth(context: Context, status: Signal<CabinBluetoothStatus>): CabinStatusGlyph? {
        val value = status.liveOrLast()
        if (value == CabinBluetoothStatus.Off) return null
        val description = when (value) {
            CabinBluetoothStatus.Connected -> R.string.cabin_views_kit_status_bluetooth_connected
            CabinBluetoothStatus.On -> R.string.cabin_views_kit_status_bluetooth_on
            else -> R.string.cabin_views_kit_status_bluetooth
        }
        return glyph(
            context,
            CabinStatusIconIds.BLUETOOTH,
            R.drawable.cabin_ic_bluetooth,
            context.getString(description),
            status,
        )
    }

    @JvmStatic
    fun wifi(context: Context, level: Signal<CabinSignalLevel?>): CabinStatusGlyph? =
        radio(context, CabinStatusIconIds.WIFI, R.drawable.cabin_ic_wifi, R.string.cabin_views_kit_status_wifi, level)

    @JvmStatic
    fun mobileSignal(context: Context, level: Signal<CabinSignalLevel?>): CabinStatusGlyph? = radio(
        context,
        CabinStatusIconIds.MOBILE_SIGNAL,
        R.drawable.cabin_ic_signal,
        R.string.cabin_views_kit_status_mobile,
        level,
    )

    @JvmStatic
    fun connectivity(context: Context, state: Signal<CabinConnectivity>): CabinStatusGlyph? {
        val (icon, text) = when (state.liveOrLast()) {
            CabinConnectivity.Connected -> return null
            CabinConnectivity.NoInternet -> R.drawable.cabin_ic_signal to R.string.cabin_views_kit_status_no_internet
            CabinConnectivity.Offline -> R.drawable.cabin_ic_signal to R.string.cabin_views_kit_status_offline
            CabinConnectivity.Airplane -> R.drawable.cabin_ic_airplane to R.string.cabin_views_kit_status_airplane
            null -> R.drawable.cabin_ic_signal to R.string.cabin_views_kit_status_connectivity
        }
        val warn = state is Signal.Value && state.value != CabinConnectivity.Airplane
        return glyph(context, CabinStatusIconIds.CONNECTIVITY, icon, context.getString(text), state, warn)
    }

    @JvmStatic
    fun location(context: Context, inUse: Signal<Boolean>): CabinStatusGlyph? = flag(
        context,
        CabinStatusIconIds.LOCATION,
        R.drawable.cabin_ic_location,
        R.string.cabin_views_kit_status_location,
        inUse,
    )

    @JvmStatic
    fun mediaMuted(context: Context, muted: Signal<Boolean>): CabinStatusGlyph? = flag(
        context,
        CabinStatusIconIds.MEDIA_VOLUME,
        R.drawable.cabin_ic_volume_off,
        R.string.cabin_views_kit_status_media_muted,
        muted,
    )

    @JvmStatic
    fun phoneCall(context: Context, active: Signal<Boolean>): CabinStatusGlyph? = flag(
        context,
        CabinStatusIconIds.PHONE_CALL,
        R.drawable.cabin_ic_phone,
        R.string.cabin_views_kit_status_call,
        active,
    )

    private fun radio(
        context: Context,
        id: String,
        @DrawableRes icon: Int,
        @StringRes label: Int,
        level: Signal<CabinSignalLevel?>,
    ): CabinStatusGlyph? {
        val value = level.liveOrLast()
        if (level.isKnown() && value == null) return null
        val name = context.getString(label)
        val description = if (value == null) {
            name
        } else {
            context.getString(R.string.cabin_views_kit_status_bars, name, value.bars, value.max)
        }
        return glyph(context, id, icon, description, level)
    }

    private fun flag(
        context: Context,
        id: String,
        @DrawableRes icon: Int,
        @StringRes label: Int,
        on: Signal<Boolean>,
    ): CabinStatusGlyph? {
        if (on.isKnown() && on.liveOrLast() != true) return null
        return glyph(context, id, icon, context.getString(label), on)
    }

    private fun glyph(
        context: Context,
        id: String,
        @DrawableRes icon: Int,
        description: String,
        signal: Signal<*>,
        warning: Boolean = false,
    ) = CabinStatusGlyph(
        id = id,
        contentDescription = description,
        icon = requireNotNull(context.getDrawable(icon)) { "Missing drawable $icon" }.mutate(),
        text = "",
        signal = signal,
        emphasis = if (warning) CabinStatusEmphasis.Warning else CabinStatusEmphasis.None,
    )

    private fun <T> Signal<T>.liveOrLast(): T? = when (this) {
        is Signal.Value -> value
        is Signal.Stale -> last
        else -> null
    }

    private fun Signal<*>.isKnown(): Boolean = this is Signal.Value || this is Signal.Stale
}
