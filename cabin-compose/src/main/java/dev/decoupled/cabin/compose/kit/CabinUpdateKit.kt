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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.controls.CabinUpdatePhase
import dev.decoupled.cabin.foundation.controls.CabinUpdateState

/**
 * A software update from download to the plain "what changed" card:
 * progress while downloading or installing, Install when ready
 * (`ParkedOnly`), Try again after a failure, and after it is done what
 * changed and which settings were carried over. The status is announced
 * politely.
 */
@Composable
fun CabinUpdateProgress(
    state: CabinUpdateState,
    modifier: Modifier = Modifier,
    onInstall: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val look = CabinTheme.look
    val title = stringResource(
        when (state.phase) {
            CabinUpdatePhase.Downloading -> R.string.cabin_kit_update_downloading
            CabinUpdatePhase.ReadyToInstall -> R.string.cabin_kit_update_ready
            CabinUpdatePhase.Installing -> R.string.cabin_kit_update_installing
            CabinUpdatePhase.Done -> R.string.cabin_kit_update_done
            CabinUpdatePhase.Failed -> R.string.cabin_kit_update_failed
        },
        state.versionText,
    )
    CabinCard(modifier) {
        Text(
            title,
            style = look.type.titleSmall,
            color = if (state.phase == CabinUpdatePhase.Failed) look.colors.error else look.colors.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        val inProgress = state.phase == CabinUpdatePhase.Downloading || state.phase == CabinUpdatePhase.Installing
        val percent = state.percent
        if (inProgress && percent != null) {
            CabinProgressBar(percent.coerceIn(0, PercentMax) / PercentMax.toFloat())
        }
        when (state.phase) {
            CabinUpdatePhase.ReadyToInstall -> {
                Text(stringResource(R.string.cabin_kit_update_install_note), style = look.type.body)
                CabinButton(onInstall, CabinInteraction.ParkedOnly, style = CabinButtonStyle.Filled) {
                    CabinLabel(stringResource(R.string.cabin_kit_update_install))
                }
            }
            CabinUpdatePhase.Failed -> CabinButton(onRetry, CabinInteraction.ParkedOnly) {
                CabinLabel(stringResource(R.string.cabin_kit_update_retry))
            }
            CabinUpdatePhase.Done -> {
                UpdateList(stringResource(R.string.cabin_kit_update_changes), state.changes)
                UpdateList(stringResource(R.string.cabin_kit_update_carried_over), state.carriedOver)
            }
            else -> Unit
        }
    }
}

@Composable
private fun UpdateList(title: String, lines: List<String>) {
    if (lines.isEmpty()) return
    val look = CabinTheme.look
    Column(verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs)) {
        Text(title, style = look.type.label, color = look.colors.onSurfaceVariant)
        lines.forEach { Text(it, style = look.type.body) }
    }
}

private const val PercentMax = 100
