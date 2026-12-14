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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.user.CabinSetupAction
import dev.decoupled.cabin.foundation.user.CabinSetupStep

/**
 * Setup steps (onboarding, terms, account linking, privacy notice): step
 * count and progress, the step's title and [content], and Back, Skip and
 * Next (Finish on the last step). Every action is `ParkedOnly` (the
 * platform's NO_SETUP); while it is held the scaffold says to finish when
 * parked.
 */
@Composable
fun CabinSetupScaffold(
    steps: List<CabinSetupStep>,
    currentIndex: Int,
    onAction: (CabinSetupAction) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    require(currentIndex in steps.indices) { "currentIndex out of range" }
    val look = CabinTheme.look
    val step = steps[currentIndex]
    val last = currentIndex == steps.lastIndex
    val allowed = cabinGate(CabinInteraction.ParkedOnly) == GateDisposition.Allow
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        Text(
            stringResource(R.string.cabin_kit_setup_step, currentIndex + 1, steps.size),
            style = look.type.label,
            color = look.colors.onSurfaceVariant,
        )
        CabinProgressBar((currentIndex + 1) / steps.size.toFloat())
        Text(step.title, style = look.type.titleSmall, modifier = Modifier.semantics { heading() })
        Box(Modifier.weight(1f)) { content() }
        if (!allowed) {
            Text(stringResource(R.string.cabin_kit_setup_parked), style = look.type.body, color = look.colors.warning)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm)) {
            if (currentIndex > 0) {
                CabinButton({ onAction(CabinSetupAction.Back) }, CabinInteraction.ParkedOnly) {
                    CabinLabel(stringResource(R.string.cabin_kit_setup_back))
                }
            }
            Spacer(Modifier.weight(1f))
            if (step.skippable) {
                CabinButton({ onAction(CabinSetupAction.Skip) }, CabinInteraction.ParkedOnly) {
                    CabinLabel(stringResource(R.string.cabin_kit_setup_skip))
                }
            }
            val next = step.nextLabel
                ?: stringResource(if (last) R.string.cabin_kit_setup_finish else R.string.cabin_kit_setup_next)
            val forward = { onAction(CabinSetupAction.Next) }
            CabinButton(forward, CabinInteraction.ParkedOnly, style = CabinButtonStyle.Filled) {
                CabinLabel(next)
            }
        }
    }
}
