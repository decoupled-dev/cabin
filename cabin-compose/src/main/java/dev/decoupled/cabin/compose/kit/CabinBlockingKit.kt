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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme

/**
 * Blocking screen shown over an app that is not distraction-optimized
 * while driving: a short notice that the app waits for parked, an optional
 * exit, and a [controls] slot along the bottom that keeps media and call
 * controls reachable (put a `CabinMiniPlayer` or `CabinMinimizedCall`
 * there). The host decides when to show it; the notice itself is
 * read-only (`Glance`), the exit is `NavigateSimple`.
 *
 * @param appName the blocked app's name, or null for a generic notice
 * @param onExit leaves the app, or null for no exit button
 */
@Composable
fun CabinBlockingScreen(
    modifier: Modifier = Modifier,
    appName: String? = null,
    onExit: (() -> Unit)? = null,
    controls: (@Composable () -> Unit)? = null,
) {
    val look = CabinTheme.look
    Column(
        modifier
            .fillMaxSize()
            .background(look.colors.background)
            .padding(CabinKitMetrics.gapXl),
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = CabinFeedbackMetrics.stateMaxWidth)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
            ) {
                Icon(
                    CabinIcons.Car,
                    contentDescription = null,
                    tint = look.colors.onSurfaceVariant,
                    modifier = Modifier.size(CabinKitMetrics.iconLg * 2),
                )
                Text(
                    stringResource(R.string.cabin_kit_blocking_title),
                    style = look.type.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    if (appName != null) {
                        stringResource(R.string.cabin_kit_blocking_body_app, appName)
                    } else {
                        stringResource(R.string.cabin_kit_blocking_body)
                    },
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                onExit?.let { exit ->
                    CabinButton(onClick = exit, interaction = CabinInteraction.NavigateSimple) {
                        CabinLabel(stringResource(R.string.cabin_kit_blocking_exit))
                    }
                }
            }
        }
        controls?.let { Box(Modifier.fillMaxWidth()) { it() } }
    }
}
