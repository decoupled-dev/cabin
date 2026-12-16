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

import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinArtworkPlaceholder
import dev.decoupled.cabin.compose.kit.CabinAudioSettingsPanel
import dev.decoupled.cabin.compose.kit.CabinMediaBrowse
import dev.decoupled.cabin.compose.kit.CabinMediaBrowseEntry
import dev.decoupled.cabin.compose.kit.CabinMediaErrorState
import dev.decoupled.cabin.compose.kit.CabinMediaProgress
import dev.decoupled.cabin.compose.kit.CabinMediaTransport
import dev.decoupled.cabin.compose.kit.CabinMiniPlayer
import dev.decoupled.cabin.compose.kit.CabinNowPlayingCard
import dev.decoupled.cabin.compose.kit.CabinQueueList
import dev.decoupled.cabin.compose.kit.CabinRadioCard
import dev.decoupled.cabin.compose.kit.CabinRadioPresets
import dev.decoupled.cabin.compose.kit.CabinSourceSwitcher
import dev.decoupled.cabin.compose.kit.CabinStateAction
import dev.decoupled.cabin.compose.kit.CabinTrackInfo
import dev.decoupled.cabin.compose.kit.CabinVideoPlayerChrome
import dev.decoupled.cabin.foundation.media.CabinAudioSettingsAction
import dev.decoupled.cabin.foundation.media.CabinAudioSettingsState
import dev.decoupled.cabin.foundation.media.CabinContentStyle
import dev.decoupled.cabin.foundation.media.CabinEqBand
import dev.decoupled.cabin.foundation.media.CabinMediaBrowseAction
import dev.decoupled.cabin.foundation.media.CabinMediaBrowseState
import dev.decoupled.cabin.foundation.media.CabinMediaItem
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.media.CabinMediaQueueAction
import dev.decoupled.cabin.foundation.media.CabinMediaQueueItem
import dev.decoupled.cabin.foundation.media.CabinMediaSource
import dev.decoupled.cabin.foundation.media.CabinRadioAction
import dev.decoupled.cabin.foundation.media.CabinRadioBand
import dev.decoupled.cabin.foundation.media.CabinRadioState
import dev.decoupled.cabin.foundation.media.CabinRadioStation
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.screens.CabinScreenSamples
import dev.decoupled.cabin.views.kit.CabinMiniPlayerView
import dev.decoupled.cabin.views.kit.CabinSourceSwitcherView

private val Playing: CabinMediaNowPlayingState = CabinScreenSamples.media

private val Queue = listOf(
    CabinMediaQueueItem("1", "Harbor Road", "The Quiet Hours"),
    CabinMediaQueueItem("2", "Slow Coast", "Mira Vale"),
    CabinMediaQueueItem("3", "Paper Moons", "The Quiet Hours"),
    CabinMediaQueueItem("4", "Long Light", "North Of Here"),
)

private val Sources = listOf(
    CabinMediaSource("podcasts", "Podcasts"),
    CabinMediaSource("phone", "Pixel 9", CabinMediaSource.Kind.Bluetooth),
    CabinMediaSource("radio", "Radio", CabinMediaSource.Kind.Radio),
    CabinMediaSource("usb", "USB", CabinMediaSource.Kind.Usb, available = false),
)

private val Presets = listOf(
    CabinRadioStation("p1", CabinRadioBand.Fm, "101.1", "Coast FM"),
    CabinRadioStation("p2", CabinRadioBand.Fm, "94.7", "City Jazz"),
    CabinRadioStation("p3", CabinRadioBand.Fm, "88.3"),
    CabinRadioStation("p4", CabinRadioBand.Fm, "104.9", "News 24"),
)

private val Radio = CabinRadioState(
    band = CabinRadioBand.Fm,
    station = Presets[0],
    metadata = "Morning drive with Ana Ruiz",
    presets = Presets,
)

private val Browse = CabinMediaBrowseState(
    path = listOf("Library", "Albums"),
    items = listOf(
        CabinMediaItem("a1", "Northern Lights", "The Quiet Hours", browsable = true),
        CabinMediaItem("a2", "Slow Coast", "Mira Vale", browsable = true),
        CabinMediaItem("a3", "Long Light", "North Of Here", browsable = true),
        CabinMediaItem("a4", "Harbor Road", "The Quiet Hours", browsable = true),
    ),
    browsableStyle = CabinContentStyle.Grid,
)

private val Audio = CabinAudioSettingsState(
    fade = 0f,
    balance = 0f,
    bands = listOf(CabinEqBand("Bass", 2), CabinEqBand("Mid", 0), CabinEqBand("Treble", -1)),
)

private fun reduce(state: CabinMediaNowPlayingState, action: CabinMediaNowPlayingAction): CabinMediaNowPlayingState = when (action) {
    CabinMediaNowPlayingAction.PlayPause -> state.copy(isPlaying = !state.isPlaying)
    is CabinMediaNowPlayingAction.SeekTo -> state.copy(positionMs = Signal.Value(action.positionMs, 0L))
    else -> state
}

private fun reduce(state: CabinRadioState, action: CabinRadioAction): CabinRadioState = when (action) {
    is CabinRadioAction.SelectBand -> state.copy(band = action.band)
    CabinRadioAction.PlayPause -> state.copy(playing = !state.playing)
    is CabinRadioAction.PlayPreset -> state.copy(station = state.presets.firstOrNull { it.id == action.id } ?: state.station)
    else -> state
}

private fun reduce(state: CabinAudioSettingsState, action: CabinAudioSettingsAction): CabinAudioSettingsState = when (action) {
    is CabinAudioSettingsAction.SetFade -> state.copy(fade = action.fade)
    is CabinAudioSettingsAction.SetBalance -> state.copy(balance = action.balance)
    is CabinAudioSettingsAction.SetBand -> state.copy(bands = state.bands.mapIndexed { i, b -> if (i == action.index) b.copy(gainDb = action.gainDb) else b })
    CabinAudioSettingsAction.Reset -> Audio
}

/** Specimens for the "Media" catalog section. */
internal fun mediaSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinNowPlayingCard", width = KitSpecimenSize.Wide, height = 360.dp) {
        var state by remember { mutableStateOf(Playing) }
        CabinNowPlayingCard(state, { state = reduce(state, it) }, Modifier.fillMaxSize())
    },
    KitSpecimen("CabinMiniPlayer", width = KitSpecimenSize.Wide, views = ::miniPlayerViews) {
        var state by remember { mutableStateOf(Playing) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinMiniPlayer(state, { state = reduce(state, it) })
            CabinMiniPlayer(CabinMediaNowPlayingState.empty(), {})
        }
    },
    KitSpecimen("CabinMediaTransport", width = KitSpecimenSize.Wide) {
        var playing by remember { mutableStateOf(true) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinMediaTransport(playing, { if (it == CabinMediaNowPlayingAction.PlayPause) playing = !playing })
            CabinMediaTransport(isPlaying = false, onAction = {}, enabled = false)
        }
    },
    KitSpecimen("CabinMediaProgress") {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinMediaProgress(Playing, Modifier.fillMaxWidth())
            CabinMediaProgress(Playing.copy(positionMs = Signal.Stale(92_000L, 0L)), Modifier.fillMaxWidth())
        }
    },
    KitSpecimen("CabinTrackInfo and CabinArtwork") {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                // CabinArtworkPlaceholder stands in when the source has no artwork; it paints past its bounds unless clipped.
                Box(Modifier.size(120.dp).clip(CabinTheme.look.shapes.medium)) { CabinArtworkPlaceholder(Modifier.fillMaxSize()) }
                CabinTrackInfo(Playing, large = true)
            }
            CabinTrackInfo(Playing.copy(title = Signal.Unavailable, artist = Signal.Unavailable))
        }
    },
    KitSpecimen("CabinMediaBrowse", width = KitSpecimenSize.Wide, height = 520.dp) {
        var state by remember { mutableStateOf(Browse) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinMediaBrowseEntry(onBrowse = {})
            CabinMediaBrowse(state, { if (it is CabinMediaBrowseAction.Back) state = state.copy(path = state.path.dropLast(1)) }, Modifier.weight(1f), columns = 3)
        }
    },
    KitSpecimen("CabinQueueList", height = 400.dp) {
        var current by remember { mutableStateOf("2") }
        CabinQueueList(Queue, current, { if (it is CabinMediaQueueAction.Play) current = it.id }, Modifier.fillMaxSize())
    },
    KitSpecimen("CabinSourceSwitcher", width = KitSpecimenSize.Wide, views = ::sourceSwitcherViews) {
        var current by remember { mutableStateOf("phone") }
        CabinSourceSwitcher(Sources, current, { current = it })
    },
    KitSpecimen("CabinRadioCard", width = KitSpecimenSize.Wide) {
        var state by remember { mutableStateOf(Radio) }
        CabinRadioCard(state, { state = reduce(state, it) })
    },
    KitSpecimen("CabinRadioPresets", width = KitSpecimenSize.Wide) {
        var current by remember { mutableStateOf("p1") }
        CabinRadioPresets(Presets, current, onPlay = { current = it })
    },
    KitSpecimen("CabinAudioSettingsPanel", width = KitSpecimenSize.Wide) {
        var state by remember { mutableStateOf(Audio) }
        CabinAudioSettingsPanel(state, { state = reduce(state, it) })
    },
    KitSpecimen("CabinMediaErrorState") {
        CabinMediaErrorState(
            "Can't play this episode",
            message = "Podcasts lost its connection.",
            action = CabinStateAction("Try again", {}, CabinInteraction.NavigateSimple),
        )
    },
    KitSpecimen("CabinVideoPlayerChrome", width = KitSpecimenSize.Wide) {
        // The video surface is the host's; the placeholder stands in for it.
        var state by remember { mutableStateOf(Playing) }
        CabinVideoPlayerChrome(state, { state = reduce(state, it) }) {
            CabinArtworkPlaceholder(Modifier.fillMaxSize().clipToBounds())
        }
    },
)

private fun miniPlayerViews(c: Context): View {
    val live = CabinMiniPlayerView(c)
    fun bindAt(state: CabinMediaNowPlayingState) {
        live.bind(state) { bindAt(reduce(state, it)) }
    }
    bindAt(Playing)
    return c.kitColumn(live, CabinMiniPlayerView(c).apply { bind(CabinMediaNowPlayingState.empty()) {} })
}

private fun sourceSwitcherViews(c: Context): View = CabinSourceSwitcherView(c).apply {
    fun bindAt(current: String) {
        bind(Sources, current) { bindAt(it) }
    }
    bindAt("phone")
}
