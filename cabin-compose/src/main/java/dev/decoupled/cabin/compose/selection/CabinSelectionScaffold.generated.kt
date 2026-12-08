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

@file:OptIn(dev.decoupled.cabin.foundation.CabinScaffold::class)

package dev.decoupled.cabin.compose.selection

/** GENERATED from components/cabin.components.yaml. Do not edit by hand — run python3 tools/generate_cabin_components.py. */

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.decoupled.cabin.compose.scaffold.CabinScaffoldHost
import dev.decoupled.cabin.foundation.components.selection.*

/**
 * Experimental scaffold: Selection card.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinSelectionCard(
    state: CabinSelectionCardState = CabinSelectionCardState(),
    onAction: (CabinSelectionCardAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Selection card" },
        family = "selection",
        testTag = "cabin_selection_card",
        interaction = CabinSelectionCardInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinSelectionCardAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Multi-select toolbar.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinMultiSelectToolbar(
    state: CabinMultiSelectToolbarState = CabinMultiSelectToolbarState(),
    onAction: (CabinMultiSelectToolbarAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Multi-select toolbar" },
        family = "selection",
        testTag = "cabin_multi_select_toolbar",
        interaction = CabinMultiSelectToolbarInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinMultiSelectToolbarAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Toggle tile.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinToggleTile(
    state: CabinToggleTileState = CabinToggleTileState(),
    onAction: (CabinToggleTileAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Toggle tile" },
        family = "selection",
        testTag = "cabin_toggle_tile",
        interaction = CabinToggleTileInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinToggleTileAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Tri-state toggle.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinTriStateToggle(
    state: CabinTriStateToggleState = CabinTriStateToggleState(),
    onAction: (CabinTriStateToggleAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Tri-state toggle" },
        family = "selection",
        testTag = "cabin_tri_state_toggle",
        interaction = CabinTriStateToggleInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinTriStateToggleAction.Activate) },
        modifier = modifier,
    )
}
