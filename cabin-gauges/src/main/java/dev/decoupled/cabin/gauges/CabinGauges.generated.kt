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

package dev.decoupled.cabin.gauges

/** GENERATED from components/cabin.components.yaml. Do not edit by hand — run python3 tools/generate_cabin_components.py. */

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.decoupled.cabin.gauges.scaffold.CabinGaugeHost
import dev.decoupled.cabin.foundation.components.gauges.*

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinSegmentedGauge(
    state: CabinSegmentedGaugeState = CabinSegmentedGaugeState(),
    onAction: (CabinSegmentedGaugeAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Segmented gauge" },
        testTag = "cabin_segmented_gauge",
        interaction = CabinSegmentedGaugeInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinSegmentedGaugeAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinSpeedometer(
    state: CabinSpeedometerState = CabinSpeedometerState(),
    onAction: (CabinSpeedometerAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Speedometer" },
        testTag = "cabin_speedometer",
        interaction = CabinSpeedometerInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinSpeedometerAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinTachometer(
    state: CabinTachometerState = CabinTachometerState(),
    onAction: (CabinTachometerAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Tachometer" },
        testTag = "cabin_tachometer",
        interaction = CabinTachometerInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinTachometerAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinGForce(
    state: CabinGForceState = CabinGForceState(),
    onAction: (CabinGForceAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "G-force display" },
        testTag = "cabin_g_force",
        interaction = CabinGForceInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinGForceAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinNeedle(
    state: CabinNeedleState = CabinNeedleState(),
    onAction: (CabinNeedleAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Needle primitive" },
        testTag = "cabin_needle",
        interaction = CabinNeedleInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinNeedleAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinTickScale(
    state: CabinTickScaleState = CabinTickScaleState(),
    onAction: (CabinTickScaleAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Tick / scale primitive" },
        testTag = "cabin_tick_scale",
        interaction = CabinTickScaleInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinTickScaleAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinDigitalSpeed(
    state: CabinDigitalSpeedState = CabinDigitalSpeedState(),
    onAction: (CabinDigitalSpeedAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Digital speed" },
        testTag = "cabin_digital_speed",
        interaction = CabinDigitalSpeedInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinDigitalSpeedAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinTelltaleStrip(
    state: CabinTelltaleStripState = CabinTelltaleStripState(),
    onAction: (CabinTelltaleStripAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Telltale strip" },
        testTag = "cabin_telltale_strip",
        interaction = CabinTelltaleStripInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinTelltaleStripAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinWarningOverlay(
    state: CabinWarningOverlayState = CabinWarningOverlayState(),
    onAction: (CabinWarningOverlayAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Warning overlay" },
        testTag = "cabin_warning_overlay",
        interaction = CabinWarningOverlayInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinWarningOverlayAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinClusterInfoPanel(
    state: CabinClusterInfoPanelState = CabinClusterInfoPanelState(),
    onAction: (CabinClusterInfoPanelAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Cluster info panel" },
        testTag = "cabin_cluster_info_panel",
        interaction = CabinClusterInfoPanelInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinClusterInfoPanelAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinClusterModeSwitcher(
    state: CabinClusterModeSwitcherState = CabinClusterModeSwitcherState(),
    onAction: (CabinClusterModeSwitcherAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Cluster mode switcher" },
        testTag = "cabin_cluster_mode_switcher",
        interaction = CabinClusterModeSwitcherInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinClusterModeSwitcherAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinHudPrimitive(
    state: CabinHudPrimitiveState = CabinHudPrimitiveState(),
    onAction: (CabinHudPrimitiveAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "HUD primitive" },
        testTag = "cabin_hud_primitive",
        interaction = CabinHudPrimitiveInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinHudPrimitiveAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}

@dev.decoupled.cabin.foundation.CabinScaffold
@Composable
fun CabinClusterThemeSet(
    state: CabinClusterThemeSetState = CabinClusterThemeSetState(),
    onAction: (CabinClusterThemeSetAction) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    CabinGaugeHost(
        title = state.label.ifBlank { "Cluster theme set" },
        testTag = "cabin_cluster_theme_set",
        interaction = CabinClusterThemeSetInteraction,
        ui = state.ui,
        onActivate = { onAction(CabinClusterThemeSetAction.Activate) },
        modifier = modifier,
        family = "gauges",
    )
}
