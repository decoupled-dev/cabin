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

package dev.decoupled.cabin.compose.launcher

/** GENERATED from components/cabin.components.yaml. Do not edit by hand — run python3 tools/generate_cabin_components.py. */

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.decoupled.cabin.compose.scaffold.CabinScaffoldHost
import dev.decoupled.cabin.foundation.components.launcher.*

/**
 * Experimental scaffold: Launcher scaffold.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinLauncherScaffold(
    state: CabinLauncherScaffoldState = CabinLauncherScaffoldState(),
    onAction: (CabinLauncherScaffoldAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Launcher scaffold" },
        family = "launcher",
        testTag = "cabin_launcher_scaffold",
        interaction = CabinLauncherScaffoldInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinLauncherScaffoldAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Shortcut tile.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinShortcutTile(
    state: CabinShortcutTileState = CabinShortcutTileState(),
    onAction: (CabinShortcutTileAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Shortcut tile" },
        family = "launcher",
        testTag = "cabin_shortcut_tile",
        interaction = CabinShortcutTileInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinShortcutTileAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Home template.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinHomeTemplate(
    state: CabinHomeTemplateState = CabinHomeTemplateState(),
    onAction: (CabinHomeTemplateAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Home template" },
        family = "launcher",
        testTag = "cabin_home_template",
        interaction = CabinHomeTemplateInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinHomeTemplateAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Screensaver / idle.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinScreensaver(
    state: CabinScreensaverState = CabinScreensaverState(),
    onAction: (CabinScreensaverAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Screensaver / idle" },
        family = "launcher",
        testTag = "cabin_screensaver",
        interaction = CabinScreensaverInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinScreensaverAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Welcome screen.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinWelcomeScreen(
    state: CabinWelcomeScreenState = CabinWelcomeScreenState(),
    onAction: (CabinWelcomeScreenAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Welcome screen" },
        family = "launcher",
        testTag = "cabin_welcome_screen",
        interaction = CabinWelcomeScreenInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinWelcomeScreenAction.Activate) },
        modifier = modifier,
    )
}

/**
 * Experimental scaffold: Wallpaper picker.
 * Restriction-aware; token-driven host. Not a production visual.
 */
@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinWallpaperPicker(
    state: CabinWallpaperPickerState = CabinWallpaperPickerState(),
    onAction: (CabinWallpaperPickerAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinScaffoldHost(
        title = state.label.ifBlank { "Wallpaper picker" },
        family = "launcher",
        testTag = "cabin_wallpaper_picker",
        interaction = CabinWallpaperPickerInteraction,
        ui = state.ui,
        variant = state.variant,
        onActivate = { onAction(CabinWallpaperPickerAction.Activate) },
        modifier = modifier,
    )
}
