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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.adas.CabinAdasFeature
import dev.decoupled.cabin.foundation.adas.CabinAdasSetting
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.adas.CabinAttentionStage
import dev.decoupled.cabin.foundation.adas.CabinAutomationState
import dev.decoupled.cabin.foundation.adas.CabinCruiseState
import dev.decoupled.cabin.foundation.kit.CabinSeverity

/**
 * One assistance feature's state as a chip, in the shared vocabulary:
 * off, ready, active, override, fault, unavailable. Override uses the
 * locked warning color and fault the error color. Read-only (`Glance`).
 */
@Composable
fun CabinAdasStatusChip(feature: CabinAdasFeature, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val state = stringResource(feature.state.labelRes())
    val (container, content) = adasColors(feature.state)
    Surface(
        modifier = modifier
            .heightIn(min = CabinKitMetrics.touchMin)
            .clearAndSetSemantics {
                contentDescription = "${feature.label}: $state"
            },
        shape = look.shapes.control,
        color = container,
        contentColor = content,
        border = look.edgeBorder(),
    ) {
        Row(
            Modifier.padding(PaddingValues(horizontal = CabinKitMetrics.gapMd)),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CabinLabel(feature.label)
            Text(state, style = look.type.body)
        }
    }
}

@Composable
private fun adasColors(state: CabinAdasState): Pair<Color, Color> {
    val c = CabinTheme.look.colors
    return when (state) {
        CabinAdasState.Off, CabinAdasState.Unavailable -> c.surfaceHigh to c.onSurfaceMuted
        CabinAdasState.Enabled -> c.surfaceHigh to c.onSurface
        CabinAdasState.Active -> c.activeContainer to c.onActiveContainer
        CabinAdasState.DriverOverride -> c.warningContainer to c.warning
        CabinAdasState.Error -> c.errorContainer to c.error
    }
}

/**
 * The persistent automation bar: every feature that is not off, as chips,
 * and "Hands on the wheel" when the vehicle asks. Put it in the same place
 * on every screen. Changes are announced politely; read-only (`Glance`).
 */
@Composable
fun CabinAutomationStateBar(state: CabinAutomationState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val shown = state.features.filter { it.state != CabinAdasState.Off }
    Row(
        modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (shown.isEmpty()) {
            val none = stringResource(R.string.cabin_kit_automation_none)
            Text(none, style = look.type.body, color = look.colors.onSurfaceMuted)
        }
        shown.forEach { CabinAdasStatusChip(it) }
        if (state.handsOnRequired) {
            val handsOn = stringResource(R.string.cabin_kit_automation_hands_on)
            Text(handsOn, style = look.type.titleSmall, color = look.colors.warning)
        }
    }
}

/**
 * All assistance and alert settings in one shallow list: a switch per
 * feature that has one, its state, and its latest warning; plus one action
 * to apply the driver's own profile. Switches are `VehicleAdjust`.
 */
@Composable
fun CabinAdasSettingsList(
    settings: List<CabinAdasSetting>,
    onEnabledChange: (id: String, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onApplyProfile: (() -> Unit)? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        onApplyProfile?.let {
            CabinButton(it, CabinInteraction.VehicleAdjust, Modifier.fillMaxWidth()) {
                CabinLabel(stringResource(R.string.cabin_kit_adas_settings_profile))
            }
        }
        settings.forEach { setting ->
            val state = stringResource(setting.state.labelRes())
            val supporting = listOfNotNull(state, setting.warning).joinToString(" · ")
            val enabled = setting.enabled
            if (enabled != null) {
                CabinSwitchRow(
                    setting.label,
                    enabled,
                    { onEnabledChange(setting.id, it) },
                    CabinInteraction.VehicleAdjust,
                    supporting = supporting,
                )
            } else {
                CabinListItem(setting.label, supporting = supporting)
            }
        }
    }
}

/**
 * Driver attention alert at the host's escalation [stage]: a banner from
 * Visual (warning color) up to Audible (error color, announced
 * assertively); entering Haptic or Audible pulses haptics once. Sound is
 * the host's. Shows nothing at None.
 */
@Composable
fun CabinDriverAttentionAlert(
    stage: CabinAttentionStage,
    message: String,
    modifier: Modifier = Modifier,
) {
    if (stage == CabinAttentionStage.None) return
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(stage) {
        if (stage >= CabinAttentionStage.Haptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    CabinBanner(
        message,
        modifier,
        severity = if (stage == CabinAttentionStage.Audible) CabinSeverity.Error else CabinSeverity.Warning,
        title = stringResource(R.string.cabin_kit_attention_title),
    )
}

/** Cruise readout: state, set speed and following gap. Read-only (`Glance`). */
@Composable
fun CabinCruiseStatus(state: CabinCruiseState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val speed = cabinSignalText(state.setSpeedText) { it }
    val title = stringResource(R.string.cabin_kit_cruise_title)
    val status = stringResource(state.state.labelRes())
    val gap = state.gap?.let { stringResource(R.string.cabin_kit_cruise_gap, it, state.gapMax) }
    val spoken = listOfNotNull("$title: $status", speed.description, gap).joinToString(", ")
    Column(modifier.clearAndSetSemantics { contentDescription = spoken }) {
        Text("$title · $status", style = look.type.label, color = look.colors.onSurfaceVariant, maxLines = 1)
        Text(speed.text, style = look.type.numeralMedium, maxLines = 1)
        gap?.let { Text(it, style = look.type.body, maxLines = 1) }
    }
}

private fun CabinAdasState.labelRes(): Int = when (this) {
    CabinAdasState.Off -> R.string.cabin_kit_adas_off
    CabinAdasState.Enabled -> R.string.cabin_kit_adas_enabled
    CabinAdasState.Active -> R.string.cabin_kit_adas_active
    CabinAdasState.DriverOverride -> R.string.cabin_kit_adas_override
    CabinAdasState.Error -> R.string.cabin_kit_adas_error
    CabinAdasState.Unavailable -> R.string.cabin_kit_adas_unavailable
}
