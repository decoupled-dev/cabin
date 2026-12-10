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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.foundation.maps.CabinPlace
import dev.decoupled.cabin.foundation.maps.CabinPlaceAction
import dev.decoupled.cabin.foundation.maps.CabinPoiCategory

/**
 * Destination search. Voice comes first: when [onVoiceRequest] is given, a
 * full-width "Say a destination" button leads, and it works while moving.
 * Typing is `OpenKeyboard`, held while moving. With an empty query the list
 * shows [recents]; otherwise [results]. Picking a place starts navigation
 * (`NavigateSimple`). The list is capped by the engine's content limit.
 */
@Composable
fun CabinNavSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<CabinPlace>,
    onAction: (CabinPlaceAction) -> Unit,
    modifier: Modifier = Modifier,
    recents: List<CabinPlace> = emptyList(),
    categories: List<CabinPoiCategory> = emptyList(),
    selectedCategoryId: String? = null,
    onCategory: (String?) -> Unit = {},
    onVoiceRequest: (() -> Unit)? = null,
) {
    val look = CabinTheme.look
    val limit = CabinTheme.compliance.maxContentItems()
    val searching = query.isNotBlank() || selectedCategoryId != null
    val places = if (searching) results else recents
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        onVoiceRequest?.let { voice ->
            val wide = Modifier.fillMaxWidth()
            CabinButton(voice, CabinInteraction.NavigateSimple, wide, style = CabinButtonStyle.Filled) {
                Icon(CabinIcons.Mic, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                CabinLabel(stringResource(R.string.cabin_kit_nav_search_voice))
            }
        }
        CabinSearchField(
            query,
            onQueryChange,
            onSearch = {},
            interaction = CabinInteraction.OpenKeyboard,
            placeholder = stringResource(R.string.cabin_kit_nav_search_hint),
        )
        if (categories.isNotEmpty()) CabinPoiChips(categories, selectedCategoryId, onCategory)
        if (searching && places.isEmpty()) {
            CabinStateMessage(CabinStateKind.Empty, stringResource(R.string.cabin_kit_nav_search_none))
            return@Column
        }
        if (!searching && places.isNotEmpty()) {
            Text(
                stringResource(R.string.cabin_kit_nav_search_recent),
                style = look.type.label,
                color = look.colors.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
            items(places.take(limit ?: places.size), key = { it.id }) { place ->
                CabinListItem(
                    place.name,
                    onClick = { onAction(CabinPlaceAction.Navigate(place.id)) },
                    interaction = CabinInteraction.NavigateSimple,
                    supporting = listOfNotNull(place.distanceText, place.address).joinToString(" · ").ifEmpty { null },
                    leadingIcon = CabinIcons.Location,
                    showChevron = false,
                )
            }
        }
    }
}
