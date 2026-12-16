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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.decoupled.cabin.catalog.CatalogDemoStates
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinLook

/**
 * The kit browser: every catalog row by section, its Compose and Views
 * specimens side by side in one look, scheme and drive state, and a page that
 * puts one row in all six looks and both schemes. The rows come from
 * [KitManifest] (generated from the catalog), the drawings from [KitSpecimens].
 *
 * The browser's own chrome is a plain harness in the Quiet day scheme and is
 * never gated; only the specimens follow the chosen drive state.
 */
@Composable
fun KitBrowser(modifier: Modifier = Modifier) {
    var section by rememberSaveable { mutableStateOf(KitManifest.sections.first()) }
    var lookName by rememberSaveable { mutableStateOf(CabinLook.Quiet.name) }
    var schemeName by rememberSaveable { mutableStateOf(CabinColorScheme.Day.name) }
    var driveTag by rememberSaveable { mutableStateOf("parked") }
    var compare by rememberSaveable { mutableStateOf<String?>(null) }

    val vehicle = CatalogDemoStates.all.first { it.tag == driveTag }.state
    val env = KitEnv(CabinLook.valueOf(lookName), CabinColorScheme.valueOf(schemeName), vehicle)

    CabinTheme(colorScheme = CabinColorScheme.Day, look = CabinLook.Quiet) {
        val colors = LocalCabinColors.current
        Column(modifier.fillMaxSize().background(colors.surface).testTag("kit_browser")) {
            ControlBar(
                look = env.look,
                onLook = { lookName = it.name },
                scheme = env.scheme,
                onScheme = { schemeName = it.name },
                driveTag = driveTag,
                onDrive = { driveTag = it },
            )
            val open = compare?.let { KitSpecimens.forRow(it) }
            if (open != null) {
                BackHandler { compare = null }
                MatrixPage(open, env, onClose = { compare = null })
            } else {
                Row(Modifier.fillMaxSize()) {
                    SectionRail(section, onSection = { section = it })
                    RowList(section, env, onCompare = { compare = it })
                }
            }
        }
    }
}

@Composable
private fun ControlBar(
    look: CabinLook,
    onLook: (CabinLook) -> Unit,
    scheme: CabinColorScheme,
    onScheme: (CabinColorScheme) -> Unit,
    driveTag: String,
    onDrive: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinLook.entries.forEach { HarnessChip(it.name, it == look, "kit_look_${it.name}") { onLook(it) } }
        Spacer(Modifier.width(16.dp))
        CabinColorScheme.entries.forEach { HarnessChip(it.name, it == scheme, "kit_scheme_${it.name}") { onScheme(it) } }
        Spacer(Modifier.width(16.dp))
        CatalogDemoStates.all.forEach { HarnessChip(it.label, it.tag == driveTag, "kit_drive_${it.tag}") { onDrive(it.tag) } }
    }
}

@Composable
private fun SectionRail(current: String, onSection: (String) -> Unit) {
    val colors = LocalCabinColors.current
    Column(
        Modifier
            .width(280.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, bottom = 24.dp),
    ) {
        KitManifest.sections.forEach { name ->
            val rows = KitManifest.rows.filter { it.section == name }
            val drawn = rows.count { KitSpecimens.forRow(it.label) != null }
            val on = name == current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (on) colors.container else Color.Transparent)
                    .clickable { onSection(name) }
                    .semantics { role = Role.Tab; selected = on }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("kit_section_$name"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    name,
                    style = TextStyle(
                        color = if (on) colors.onContainer else colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    modifier = Modifier.weight(1f),
                )
                BasicText("$drawn/${rows.size}", style = TextStyle(color = colors.outline, fontSize = 13.sp))
            }
        }
    }
}

@Composable
private fun RowList(section: String, env: KitEnv, onCompare: (String) -> Unit) {
    val rows = KitManifest.rows.filter { it.section == section }
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("kit_rows"),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 8.dp, end = 20.dp, bottom = 40.dp),
    ) {
        items(rows, key = { it.label }) { row -> RowCard(row, env, onCompare) }
    }
}

@Composable
private fun RowCard(row: KitRow, env: KitEnv, onCompare: (String) -> Unit) {
    val colors = LocalCabinColors.current
    val specimen = KitSpecimens.forRow(row.label)
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, colors.outline.copy(alpha = 0.4f))
            .padding(16.dp)
            .testTag("kit_row_${row.label}"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BasicText(row.label, style = TextStyle(color = colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
            BasicText(
                "Gate ${row.gate} · Compose ${row.compose.text()} · Views ${row.views.text()}",
                style = TextStyle(color = colors.outline, fontSize = 13.sp),
                modifier = Modifier.weight(1f),
            )
            if (specimen != null) HarnessChip("Compare looks", false, "kit_compare_${row.label}") { onCompare(row.label) }
        }
        when {
            specimen != null -> Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (specimen.compose != null) Captioned("Compose") { KitComposeFrame(specimen, env) }
                if (specimen.views != null) Captioned("Views") { KitViewsFrame(specimen, env) }
            }
            row.compose == KitStatus.Kit || row.views == KitStatus.Kit ->
                BasicText("Built, but no specimen yet.", style = TextStyle(color = colors.error, fontSize = 14.sp))
            else -> BasicText("Planned: not built on either stack.", style = TextStyle(color = colors.outline, fontSize = 14.sp))
        }
    }
}

@Composable
private fun MatrixPage(specimen: KitSpecimen, env: KitEnv, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            HarnessChip("Back", false, "kit_matrix_back", onClose)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .testTag("kit_matrix"),
        ) {
            KitMatrix(specimen, env.vehicle)
        }
    }
}

@Composable
private fun HarnessChip(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val colors = LocalCabinColors.current
    Box(
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, if (on) colors.primary else colors.outline)
            .background(if (on) colors.container else colors.surface)
            .clickable(onClick = onClick)
            .semantics { role = Role.Button; selected = on }
            .padding(horizontal = 14.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            label,
            style = TextStyle(
                color = if (on) colors.onContainer else colors.onSurface,
                fontSize = 14.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
            ),
        )
    }
}

private fun KitStatus?.text(): String = when (this) {
    KitStatus.Kit -> "built"
    KitStatus.Spec -> "spec only"
    KitStatus.New -> "new"
    null -> "none"
}
