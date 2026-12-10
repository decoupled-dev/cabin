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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.foundation.media.CabinContentStyle
import dev.decoupled.cabin.foundation.media.CabinMediaBrowseAction
import dev.decoupled.cabin.foundation.media.CabinMediaBrowseState
import dev.decoupled.cabin.foundation.media.CabinMediaItem

/**
 * One level of a media app's browse tree. Folders and playable items each
 * follow the app's content-style hint, as a list or a grid of cards; runs
 * of the same style group together in the app's order. Browsing is
 * `MediaComplex`: while the engine holds it, only a hint shows (playback
 * controls elsewhere keep working). Items are capped by the engine's
 * content limit.
 *
 * @param artwork the host's artwork for an item; a placeholder otherwise
 */
@Composable
fun CabinMediaBrowse(
    state: CabinMediaBrowseState,
    onAction: (CabinMediaBrowseAction) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = DefaultBrowseColumns,
    artwork: (@Composable (CabinMediaItem) -> Unit)? = null,
) {
    val title = state.path.lastOrNull() ?: stringResource(R.string.cabin_kit_media_browse)
    val nav = if (state.path.isEmpty()) {
        CabinAppBarNav.None
    } else {
        CabinAppBarNav.Back { onAction(CabinMediaBrowseAction.Back) }
    }
    val allowed = cabinGate(CabinInteraction.MediaComplex) == GateDisposition.Allow
    val limit = CabinTheme.compliance.maxContentItems()
    Column(modifier) {
        CabinAppBar(title, navigation = nav)
        when {
            !allowed -> CabinRestrictedHint(stringResource(R.string.cabin_kit_media_browse_when_parked))
            state.loading -> CabinSkeletonLines(lines = SkeletonLines)
            state.items.isEmpty() -> CabinStateMessage(
                CabinStateKind.Empty,
                stringResource(R.string.cabin_kit_media_browse_empty),
            )
            else -> BrowseLevel(state, limit, columns, onAction, artwork)
        }
    }
}

@Composable
private fun BrowseLevel(
    state: CabinMediaBrowseState,
    limit: Int?,
    columns: Int,
    onAction: (CabinMediaBrowseAction) -> Unit,
    artwork: (@Composable (CabinMediaItem) -> Unit)?,
) {
    val shown = state.items.take(limit ?: state.items.size)
    val rows = browseRows(shown, columns) { if (it.browsable) state.browsableStyle else state.playableStyle }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
        items(rows, key = { row -> row.items.joinToString("|") { it.id } }) { row ->
            if (row.style == CabinContentStyle.List) {
                BrowseListRow(row.items.single(), onAction)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                    row.items.forEach { BrowseTile(it, onAction, artwork, Modifier.weight(1f)) }
                    repeat(columns - row.items.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun BrowseListRow(item: CabinMediaItem, onAction: (CabinMediaBrowseAction) -> Unit) {
    CabinListItem(
        item.title,
        onClick = { onAction(item.action()) },
        interaction = item.interaction(),
        supporting = item.subtitle,
        leadingIcon = if (item.browsable) CabinIcons.Queue else CabinIcons.Play,
        showChevron = item.browsable,
    )
}

@Composable
private fun BrowseTile(
    item: CabinMediaItem,
    onAction: (CabinMediaBrowseAction) -> Unit,
    artwork: (@Composable (CabinMediaItem) -> Unit)?,
    modifier: Modifier,
) {
    val look = CabinTheme.look
    CabinCard(modifier, onClick = { onAction(item.action()) }, interaction = item.interaction()) {
        val art = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
        if (artwork != null) Box(art) { artwork(item) } else CabinArtworkPlaceholder(art)
        Text(item.title, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        item.subtitle?.let {
            Text(
                it,
                style = look.type.body,
                color = look.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A row of the browse level: one list item, or up to `columns` tiles. */
internal data class BrowseRow(val style: CabinContentStyle, val items: List<CabinMediaItem>)

/** Groups items into list rows and grid rows, keeping the app's order. */
internal fun browseRows(
    items: List<CabinMediaItem>,
    columns: Int,
    styleOf: (CabinMediaItem) -> CabinContentStyle,
): List<BrowseRow> {
    require(columns >= 1) { "columns must be at least 1" }
    val rows = mutableListOf<BrowseRow>()
    items.forEach { item ->
        val style = styleOf(item)
        val last = rows.lastOrNull()
        if (style == CabinContentStyle.Grid && last?.style == CabinContentStyle.Grid && last.items.size < columns) {
            rows[rows.lastIndex] = last.copy(items = last.items + item)
        } else {
            rows += BrowseRow(style, listOf(item))
        }
    }
    return rows
}

private fun CabinMediaItem.action(): CabinMediaBrowseAction =
    if (browsable) CabinMediaBrowseAction.Open(id) else CabinMediaBrowseAction.Play(id)

// Opening a folder is browsing; playing an item is a transport action.
private fun CabinMediaItem.interaction(): CabinInteraction =
    if (browsable) CabinInteraction.MediaComplex else CabinInteraction.MediaTransport

private const val DefaultBrowseColumns = 4
private const val SkeletonLines = 4
