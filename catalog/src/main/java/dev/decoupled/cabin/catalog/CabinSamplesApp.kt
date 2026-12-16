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

package dev.decoupled.cabin.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.decoupled.cabin.catalog.kit.KitBrowser
import dev.decoupled.cabin.catalog.showcase.ShowcaseApp
import dev.decoupled.cabin.catalog.sink.KitchenSinkApp
import dev.decoupled.cabin.catalog.sink.SinkRoute
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import dev.decoupled.cabin.foundation.CabinWindowSizeClass
import dev.decoupled.cabin.tokens.CabinColorScheme

/** Top-level sections of the one Cabin sample app. */
enum class SampleSection(val tag: String) {
    /** Live reference screens with look, scheme and drive controls. */
    Showcase("section_showcase"),

    /** Tokens, Views chrome and the hand-written kit. */
    Catalog("section_catalog"),

    /** Inventory browser, component inspector and composed screens. */
    Components("section_components"),

    /** Every hand-written component, Compose beside Views, in any look. */
    Kit("section_kit"),
}

/**
 * The Cabin sample app (sample only; not a product and not a SystemUI
 * dependency). Opens on the Showcase; the catalog and the component
 * inspector sit behind a section bar, and Back returns to the Showcase.
 */
@Composable
fun CabinSamplesApp(initialSection: SampleSection = SampleSection.Showcase) {
    var sectionName by rememberSaveable { mutableStateOf(initialSection.name) }
    val section = SampleSection.valueOf(sectionName)
    val go: (SampleSection) -> Unit = { sectionName = it.name }

    // State shared by the catalog and the inspector.
    var colorScheme by remember { mutableStateOf(CabinColorScheme.Day) }
    var vehicleState by remember { mutableStateOf(VehicleUiState.parked()) }
    var lastAction by remember { mutableStateOf<String?>(null) }
    var kitFamily by remember { mutableStateOf("action") }
    var sizeClass by remember { mutableStateOf(CabinWindowSizeClass.StandardLandscape) }
    var route by remember { mutableStateOf<SinkRoute>(SinkRoute.Home) }

    BackHandler(enabled = section != SampleSection.Showcase) { go(SampleSection.Showcase) }

    if (section == SampleSection.Showcase) {
        ShowcaseApp(onOpenLibrary = { go(SampleSection.Catalog) })
        return
    }

    Column(Modifier.fillMaxSize()) {
        CabinTheme(colorScheme = colorScheme) {
            SectionBar(section = section, onSelect = go)
        }
        Box(Modifier.weight(1f)) {
            when (section) {
                SampleSection.Catalog -> CatalogApp(
                    colorScheme = colorScheme,
                    onColorSchemeChange = { colorScheme = it },
                    vehicleState = vehicleState,
                    onVehicleStateChange = { vehicleState = it },
                    lastAction = lastAction,
                    onAction = { lastAction = it },
                    kitFamily = kitFamily,
                    onKitFamilyChange = { kitFamily = it },
                    sizeClass = sizeClass,
                    onSizeClassChange = { sizeClass = it },
                )
                SampleSection.Kit -> KitBrowser()
                else -> KitchenSinkApp(
                    colorScheme = colorScheme,
                    onColorSchemeChange = { colorScheme = it },
                    vehicleState = vehicleState,
                    onVehicleStateChange = { vehicleState = it },
                    route = route,
                    onRoute = { route = it },
                    lastAction = lastAction,
                    onAction = { lastAction = it },
                )
            }
        }
    }
}

@Composable
private fun SectionBar(section: SampleSection, onSelect: (SampleSection) -> Unit) {
    val colors = LocalCabinColors.current
    val labels = mapOf(
        SampleSection.Showcase to stringResource(R.string.samples_section_showcase),
        SampleSection.Catalog to stringResource(R.string.samples_section_catalog),
        SampleSection.Components to stringResource(R.string.samples_section_components),
        SampleSection.Kit to stringResource(R.string.samples_section_kit),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(colors.surface)
            .padding(horizontal = 20.dp)
            .testTag("section_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = stringResource(R.string.samples_app_name),
            style = TextStyle(color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(end = 16.dp),
        )
        SampleSection.entries.forEach { s ->
            val on = s == section
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .background(if (on) colors.container else colors.surface)
                    .clickable { onSelect(s) }
                    .padding(horizontal = 16.dp)
                    .testTag(s.tag),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = labels.getValue(s),
                    style = TextStyle(
                        color = if (on) colors.onContainer else colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                )
            }
        }
    }
}
