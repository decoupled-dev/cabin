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

package dev.decoupled.cabin.catalog.sink

import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.CabinStatusEmphasis
import dev.decoupled.cabin.compose.CabinStatusGlyph
import dev.decoupled.cabin.compose.CabinStatusItem
import dev.decoupled.cabin.compose.CabinSystemBarEntry
import dev.decoupled.cabin.compose.CabinSystemBarSlots
import dev.decoupled.cabin.compose.StatusDeepLink
import dev.decoupled.cabin.foundation.hvac.CabinClimateTileState
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.media.CabinMediaSource
import dev.decoupled.cabin.foundation.media.CabinRadioBand
import dev.decoupled.cabin.foundation.media.CabinRadioState
import dev.decoupled.cabin.foundation.media.CabinRadioStation

internal object SinkFixtures {
    fun systemBarSlots(onAction: (String) -> Unit): CabinSystemBarSlots =
        CabinSystemBarSlots(
            leading = listOf(
                CabinSystemBarEntry(
                    id = "home",
                    label = "Home",
                    contentDescription = "Home",
                    interaction = CabinInteraction.NavigateSimple,
                    onActivate = { onAction("Home") },
                ),
            ),
            center = listOf(
                CabinSystemBarEntry(
                    id = "apps",
                    label = "Apps",
                    contentDescription = "Apps",
                    interaction = CabinInteraction.OpenComplexApp,
                    onActivate = { onAction("Apps") },
                ),
            ),
            trailing = listOf(
                CabinSystemBarEntry(
                    id = "media",
                    label = "Media",
                    contentDescription = "Media",
                    interaction = CabinInteraction.MediaTransport,
                    onActivate = { onAction("Media") },
                ),
            ),
        )

    fun statusItems(onAction: (String) -> Unit): List<CabinStatusItem> = listOf(
        CabinStatusGlyph(
            id = "range",
            contentDescription = "Range",
            text = "240 mi",
            signal = Signal.Value("240 mi", atMillis = 1L),
            deepLink = StatusDeepLink(
                opensSettings = false,
                onActivate = { onAction("Range") },
            ),
        ),
        CabinStatusGlyph(
            id = "charge",
            contentDescription = "Charge",
            text = "82%",
            signal = Signal.Value("82%", atMillis = 1L),
            emphasis = CabinStatusEmphasis.Charging,
        ),
        CabinStatusGlyph(
            id = "network",
            contentDescription = "Network",
            signal = Signal.Unavailable,
        ),
    )

    fun climateLive(): CabinClimateTileState = CabinClimateTileState(
        zoneLabel = "Driver",
        temperatureC = Signal.Value(21, atMillis = 1L),
        fanLevel = Signal.Value(2, atMillis = 1L),
        seatHeatLevel = Signal.Value(1, atMillis = 1L),
    )

    val mediaSources: List<CabinMediaSource> = listOf(
        CabinMediaSource("radio", "Radio", CabinMediaSource.Kind.Radio),
        CabinMediaSource("phone", "Phone", CabinMediaSource.Kind.Bluetooth, available = false),
        CabinMediaSource("usb", "USB", CabinMediaSource.Kind.Usb),
    )

    val radio: CabinRadioState = CabinRadioState(
        band = CabinRadioBand.Fm,
        station = CabinRadioStation("987", CabinRadioBand.Fm, "98.7", "Cabin Radio"),
        metadata = "Night Drive",
        presets = listOf(
            CabinRadioStation("987", CabinRadioBand.Fm, "98.7", "Cabin Radio"),
            CabinRadioStation("1011", CabinRadioBand.Fm, "101.1"),
        ),
    )

    fun mediaLive(): CabinMediaNowPlayingState = CabinMediaNowPlayingState(
        title = Signal.Value("Night Drive", atMillis = 1L),
        artist = Signal.Value("Cabin Radio", atMillis = 1L),
        sourceLabel = Signal.Value("FM 98.7", atMillis = 1L),
        isPlaying = true,
        artworkAvailable = false,
        positionMs = Signal.Value(90_000L, atMillis = 1L),
        durationMs = Signal.Value(240_000L, atMillis = 1L),
    )
}
