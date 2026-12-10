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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.foundation.media.CabinMediaQueueAction
import dev.decoupled.cabin.foundation.media.CabinMediaQueueItem
import dev.decoupled.cabin.foundation.media.CabinMediaSource
import dev.decoupled.cabin.foundation.media.CabinRadioAction
import dev.decoupled.cabin.foundation.media.CabinRadioBand
import dev.decoupled.cabin.foundation.media.CabinRadioMaxPresets
import dev.decoupled.cabin.foundation.media.CabinRadioState
import dev.decoupled.cabin.foundation.media.CabinRadioStation

/**
 * Play queue: one row per item, the current one marked "Now playing".
 * Rows are `MediaComplex`; under `LIMIT_CONTENT` the Restriction Engine
 * caps how many show.
 */
@Composable
fun CabinQueueList(
    items: List<CabinMediaQueueItem>,
    currentId: String?,
    onAction: (CabinMediaQueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val limit = CabinTheme.compliance.maxContentItems()
    val shown = if (limit != null) items.take(limit) else items
    val nowPlaying = stringResource(R.string.cabin_kit_media_now_playing)
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        items(shown, key = { it.id }) { item ->
            val current = item.id == currentId
            CabinListItem(
                headline = item.title,
                onClick = { onAction(CabinMediaQueueAction.Play(item.id)) },
                interaction = CabinInteraction.MediaComplex,
                modifier = Modifier.semantics {
                    selected = current
                    if (current) stateDescription = nowPlaying
                },
                supporting = item.subtitle,
                leadingIcon = if (current) CabinIcons.Play else null,
                showChevron = false,
            )
        }
    }
}

/**
 * Media source switcher: one pill per source with the current one marked.
 * A source that is not available (a phone that is not connected) stays
 * listed but greyed. Switching is `NavigateSimple`.
 */
@Composable
fun CabinSourceSwitcher(
    sources: List<CabinMediaSource>,
    currentId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val allowed = cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        sources.forEach { source ->
            val chosen = source.id == currentId
            val enabled = allowed && source.available
            val description = if (source.available) {
                source.label
            } else {
                stringResource(R.string.cabin_kit_media_source_unavailable, source.label)
            }
            Surface(
                onClick = { onSelect(source.id) },
                enabled = enabled,
                modifier = Modifier
                    .cabinFocusIndication(look.shapes.control)
                    .heightIn(min = CabinKitMetrics.control)
                    .semantics {
                        role = Role.RadioButton
                        selected = chosen
                        contentDescription = description
                    },
                shape = look.shapes.control,
                color = if (chosen) look.colors.primaryContainer else look.colors.surfaceHigh,
                contentColor = when {
                    !enabled -> look.colors.onSurface.copy(alpha = DisabledAlpha)
                    chosen -> look.colors.onPrimaryContainer
                    else -> look.colors.onSurface
                },
            ) {
                Row(
                    Modifier.padding(horizontal = CabinKitMetrics.gapLg),
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val iconSize = Modifier.size(CabinKitMetrics.iconMd)
                    Icon(source.kind.icon(), contentDescription = null, modifier = iconSize)
                    Text(source.label, style = look.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Icon for a media source kind. */
fun CabinMediaSource.Kind.icon(): ImageVector = when (this) {
    CabinMediaSource.Kind.App -> CabinIcons.Music
    CabinMediaSource.Kind.Bluetooth -> CabinIcons.Bluetooth
    CabinMediaSource.Kind.Radio -> CabinIcons.Signal
    CabinMediaSource.Kind.Usb -> CabinIcons.Source
}

/**
 * Radio card: band selector, the tuned frequency and station name, the
 * broadcast now-playing line, seek and play controls, then the presets.
 * Every control is `MediaTransport`, so the radio stays usable while
 * driving.
 */
@Composable
fun CabinRadioCard(
    state: CabinRadioState,
    onAction: (CabinRadioAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    CabinCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
            if (state.bands.size > 1) {
                val bandLabels = state.bands.associateWith { stringResource(it.labelRes()) }
                CabinSegmentedControl(
                    options = state.bands,
                    selected = state.band,
                    onSelect = { onAction(CabinRadioAction.SelectBand(it)) },
                    interaction = CabinInteraction.MediaTransport,
                    label = { bandLabels.getValue(it) },
                )
            }
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                val station = state.station
                Text(
                    station?.frequency ?: stringResource(R.string.cabin_kit_radio_no_station),
                    style = look.type.numeralMedium,
                    maxLines = 1,
                )
                station?.name?.let { Text(it, style = look.type.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                state.metadata?.let {
                    Text(
                        it,
                        style = look.type.body,
                        color = look.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                CabinIconButton(
                    CabinIcons.Previous,
                    stringResource(R.string.cabin_kit_radio_seek_down),
                    { onAction(CabinRadioAction.SeekDown) },
                    CabinInteraction.MediaTransport,
                )
                val playLabel = if (state.playing) R.string.cabin_kit_media_pause else R.string.cabin_kit_media_play
                CabinIconButton(
                    if (state.playing) CabinIcons.Pause else CabinIcons.Play,
                    stringResource(playLabel),
                    { onAction(CabinRadioAction.PlayPause) },
                    CabinInteraction.MediaTransport,
                    style = CabinButtonStyle.Filled,
                )
                CabinIconButton(
                    CabinIcons.Next,
                    stringResource(R.string.cabin_kit_radio_seek_up),
                    { onAction(CabinRadioAction.SeekUp) },
                    CabinInteraction.MediaTransport,
                )
            }
            if (state.presets.isNotEmpty()) {
                CabinRadioPresets(state.presets, state.station?.id) { onAction(CabinRadioAction.PlayPreset(it)) }
            }
        }
    }
}

/**
 * Saved stations as one row of buttons, at most [CabinRadioMaxPresets];
 * the tuned one is filled. `MediaTransport`.
 */
@Composable
fun CabinRadioPresets(
    presets: List<CabinRadioStation>,
    currentId: String?,
    modifier: Modifier = Modifier,
    onPlay: (String) -> Unit,
) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
    ) {
        presets.take(CabinRadioMaxPresets).forEach { station ->
            val chosen = station.id == currentId
            CabinButton(
                onClick = { onPlay(station.id) },
                interaction = CabinInteraction.MediaTransport,
                modifier = Modifier
                    .widthIn(min = CabinKitMetrics.control)
                    .semantics { selected = chosen },
                style = if (chosen) CabinButtonStyle.Filled else CabinButtonStyle.Tonal,
            ) { CabinLabel(station.name ?: station.frequency) }
        }
    }
}

/**
 * Media error or sign-in state (CDD 3.14): what went wrong and at most one
 * resolution action, such as "Sign in" or "Open app". The action opens the
 * app's own resolution screen and is `NavigateSimple` unless given
 * otherwise; that screen applies its own gates.
 */
@Composable
fun CabinMediaErrorState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: CabinStateAction? = null,
    kind: CabinStateKind = CabinStateKind.Error,
) {
    CabinStateMessage(kind = kind, title = title, modifier = modifier, message = message, action = action)
}

private fun CabinRadioBand.labelRes(): Int = when (this) {
    CabinRadioBand.Fm -> R.string.cabin_kit_radio_band_fm
    CabinRadioBand.Am -> R.string.cabin_kit_radio_band_am
    CabinRadioBand.Dab -> R.string.cabin_kit_radio_band_dab
}
