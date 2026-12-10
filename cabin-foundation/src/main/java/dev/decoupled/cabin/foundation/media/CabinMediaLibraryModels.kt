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

package dev.decoupled.cabin.foundation.media

/** One entry in the play queue. */
data class CabinMediaQueueItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
)

/** What the driver did in the queue. */
sealed interface CabinMediaQueueAction {
    /** Play [id] now. */
    data class Play(val id: String) : CabinMediaQueueAction
}

/**
 * A media source: an app, Bluetooth audio, radio or USB.
 *
 * @param available false greys the source out (for example a phone that is
 *   not connected); it stays listed so the driver can see it exists
 */
data class CabinMediaSource(
    val id: String,
    val label: String,
    val kind: Kind = Kind.App,
    val available: Boolean = true,
) {
    /** Picks the source icon. */
    enum class Kind { App, Bluetooth, Radio, Usb }
}

/** Broadcast band. */
enum class CabinRadioBand { Fm, Am, Dab }

/**
 * A tuned or saved station.
 *
 * @param frequency the display frequency or channel ("101.1", "11C")
 * @param name the station name when broadcast
 */
data class CabinRadioStation(
    val id: String,
    val band: CabinRadioBand,
    val frequency: String,
    val name: String? = null,
)

/**
 * The radio card's state.
 *
 * @param bands bands this tuner offers, in display order
 * @param station the tuned station, or null while none is tuned
 * @param metadata now-playing text from RDS or DAB, when broadcast
 */
data class CabinRadioState(
    val band: CabinRadioBand,
    val station: CabinRadioStation?,
    val bands: List<CabinRadioBand> = listOf(CabinRadioBand.Fm, CabinRadioBand.Am),
    val metadata: String? = null,
    val presets: List<CabinRadioStation> = emptyList(),
    val playing: Boolean = true,
) {
    init {
        require(band in bands) { "band must be one of bands" }
    }
}

/** What the driver did on the radio. */
sealed interface CabinRadioAction {
    data class SelectBand(val band: CabinRadioBand) : CabinRadioAction
    data object SeekDown : CabinRadioAction
    data object SeekUp : CabinRadioAction
    data object PlayPause : CabinRadioAction

    /** Tune to a saved station. */
    data class PlayPreset(val id: String) : CabinRadioAction
}

/** Most presets one row shows; more belong in a station list. */
const val CabinRadioMaxPresets: Int = 6

/**
 * How a media app asks for its items to be shown: the content-style hints
 * (`CONTENT_STYLE_BROWSABLE_HINT`, `CONTENT_STYLE_PLAYABLE_HINT`).
 */
enum class CabinContentStyle { List, Grid }

/** One item in a media browse level: a folder, a playable item, or both. */
data class CabinMediaItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val browsable: Boolean = false,
    val playable: Boolean = true,
)

/**
 * One level of a media app's browse tree.
 *
 * @param path titles from the root to this level; empty at the root
 * @param browsableStyle how folders show, from the app's hint
 * @param playableStyle how playable items show, from the app's hint
 */
data class CabinMediaBrowseState(
    val path: List<String>,
    val items: List<CabinMediaItem>,
    val browsableStyle: CabinContentStyle = CabinContentStyle.List,
    val playableStyle: CabinContentStyle = CabinContentStyle.List,
    val loading: Boolean = false,
)

/** What the driver did while browsing. */
sealed interface CabinMediaBrowseAction {
    /** Open a folder. */
    data class Open(val id: String) : CabinMediaBrowseAction

    /** Play an item. */
    data class Play(val id: String) : CabinMediaBrowseAction

    /** Up one level. */
    data object Back : CabinMediaBrowseAction
}
