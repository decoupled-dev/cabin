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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme

/**
 * Privacy chip for the status bar: shows while the microphone or camera is
 * in use and draws nothing otherwise. Tapping opens the privacy panel
 * (`StatusDeepLinkInformational`). The visible pill is small; the touch
 * target keeps the Cabin minimum.
 */
@Composable
fun CabinPrivacyChip(
    microphone: Boolean,
    camera: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!microphone && !camera) return
    val look = CabinTheme.look
    val enabled = cabinGate(CabinInteraction.StatusDeepLinkInformational) == GateDisposition.Allow
    val description = stringResource(
        when {
            microphone && camera -> R.string.cabin_kit_privacy_both
            microphone -> R.string.cabin_kit_privacy_mic
            else -> R.string.cabin_kit_privacy_camera
        },
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .cabinFocusIndication(CircleShape)
            .sizeIn(minWidth = CabinKitMetrics.touchMin, minHeight = CabinKitMetrics.touchMin)
            .semantics { contentDescription = description },
        shape = CircleShape,
        color = Color.Transparent,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(look.colors.primaryContainer)
                    .padding(horizontal = CabinKitMetrics.gapMd, vertical = CabinKitMetrics.gapXs),
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tint = look.colors.onPrimaryContainer
                if (microphone) {
                    Icon(
                        CabinIcons.Mic,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(CabinKitMetrics.iconMd),
                    )
                }
                if (camera) {
                    Icon(
                        CabinIcons.Camera,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(CabinKitMetrics.iconMd),
                    )
                }
            }
        }
    }
}
