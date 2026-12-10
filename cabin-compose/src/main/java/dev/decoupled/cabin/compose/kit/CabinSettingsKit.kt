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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinSettingsPage
import dev.decoupled.cabin.foundation.kit.CabinSettingsSearchResult
import dev.decoupled.cabin.foundation.kit.CabinStateKind

/**
 * Settings scaffold: the page menu and the selected page. Wide displays
 * show both side by side; narrow ones show the menu until a page is
 * selected, then the page with a back button that calls [onBack]. Opening
 * a page is `NavigateSimple`; what a page allows while moving is up to its
 * own controls.
 *
 * @param selectedId the open page, or null for the menu alone (narrow) or
 *   an empty detail pane (wide)
 * @param detail the open page's content
 */
@Composable
fun CabinSettingsScaffold(
    title: String,
    pages: List<CabinSettingsPage>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    search: (@Composable () -> Unit)? = null,
    detail: @Composable (CabinSettingsPage) -> Unit,
) {
    val selected = pages.firstOrNull { it.id == selectedId }
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= CabinSettingsMetrics.twoPaneMin) {
            Row(Modifier.fillMaxSize()) {
                val menuWidth = Modifier.width(CabinSettingsMetrics.menuWidth)
                SettingsMenu(title, pages, selected?.id, onSelect, search, menuWidth)
                Column(Modifier.fillMaxHeight().weight(1f)) {
                    if (selected != null) {
                        CabinAppBar(selected.title)
                        detail(selected)
                    }
                }
            }
        } else if (selected == null) {
            SettingsMenu(title, pages, null, onSelect, search, Modifier.fillMaxWidth())
        } else {
            Column(Modifier.fillMaxSize()) {
                CabinAppBar(selected.title, navigation = CabinAppBarNav.Back(onBack))
                detail(selected)
            }
        }
    }
}

@Composable
private fun SettingsMenu(
    title: String,
    pages: List<CabinSettingsPage>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    search: (@Composable () -> Unit)?,
    modifier: Modifier,
) {
    val look = CabinTheme.look
    Column(modifier.fillMaxHeight()) {
        CabinAppBar(title, search = search)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
            items(pages, key = { it.id }) { page ->
                val highlight = if (page.id == selectedId) {
                    Modifier.background(look.colors.surfaceHigh, look.shapes.medium)
                } else {
                    Modifier
                }
                CabinListItem(
                    page.title,
                    onClick = { onSelect(page.id) },
                    interaction = CabinInteraction.NavigateSimple,
                    modifier = highlight,
                    supporting = page.summary,
                    showChevron = selectedId == null,
                )
            }
        }
    }
}

/**
 * Settings search: the query field and the hits, each with the path to
 * where it lives. Typing is `OpenKeyboard`, held while moving (voice stays
 * available through [onVoiceRequest]); opening a hit is `NavigateSimple`.
 * Shows an empty state when a query finds nothing.
 */
@Composable
fun CabinSettingsSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<CabinSettingsSearchResult>,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    onVoiceRequest: (() -> Unit)? = null,
) {
    val limit = CabinTheme.compliance.maxContentItems()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        CabinSearchField(
            query,
            onQueryChange,
            onSearch = {},
            interaction = CabinInteraction.OpenKeyboard,
            placeholder = stringResource(R.string.cabin_kit_settings_search),
            onVoiceRequest = onVoiceRequest,
        )
        if (query.isNotBlank() && results.isEmpty()) {
            CabinStateMessage(
                CabinStateKind.Empty,
                stringResource(R.string.cabin_kit_settings_no_results),
                message = stringResource(R.string.cabin_kit_settings_no_results_message),
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
                items(results.take(limit ?: results.size), key = { it.id }) { hit ->
                    CabinListItem(
                        hit.title,
                        onClick = { onOpen(hit.id) },
                        interaction = CabinInteraction.NavigateSimple,
                        supporting = hit.path.joinToString(" › ").ifEmpty { null },
                    )
                }
            }
        }
    }
}

/** Sizes of the settings scaffold. */
object CabinSettingsMetrics {
    val twoPaneMin: Dp = CabinKitDimens.SETTINGS_TWO_PANE_MIN.dp
    val menuWidth: Dp = CabinKitDimens.SETTINGS_MENU_WIDTH.dp
}
