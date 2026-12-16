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

import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.decoupled.cabin.catalog.themedCatalogContext
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinLook
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver

/** Padding between a frame's edge and its specimen. */
private val FramePad = 24.dp

/** One look, scheme and vehicle state a specimen is drawn in. */
internal data class KitEnv(
    val look: CabinLook,
    val scheme: CabinColorScheme,
    val vehicle: VehicleUiState,
)

/** The Compose specimen on its look's background, themed by [env]. */
@Composable
internal fun KitComposeFrame(specimen: KitSpecimen, env: KitEnv, modifier: Modifier = Modifier) {
    val content = specimen.compose ?: return
    CabinTheme(colorScheme = env.scheme, look = env.look, vehicleState = env.vehicle) {
        Box(
            modifier = modifier
                .background(CabinTheme.look.colors.background)
                .padding(FramePad),
        ) {
            Box(Modifier.width(specimen.width).let { m -> specimen.height?.let { m.height(it) } ?: m }) {
                content()
            }
        }
    }
}

/**
 * The Views specimen on its look's background: a fresh view tree under
 * `Theme.Cabin`, the look's overlay and the scheme's night mode, with a
 * Restriction host holding [env]'s vehicle state. Rebuilt when the look or
 * scheme changes, since Views resolve theme attributes when they inflate.
 */
@Composable
internal fun KitViewsFrame(specimen: KitSpecimen, env: KitEnv, modifier: Modifier = Modifier) {
    val factory = specimen.views ?: return
    key(env.look, env.scheme) {
        val host = remember { CabinComplianceHost(initialState = env.vehicle) }
        AndroidView(
            modifier = modifier,
            factory = { context ->
                val themed = CabinThemeResolver.wrap(
                    themedCatalogContext(context, night = env.scheme == CabinColorScheme.Night),
                    env.look,
                )
                val density = themed.resources.displayMetrics.density
                val pad = (FramePad.value * density).toInt()
                FrameLayout(themed).apply {
                    setBackgroundColor(CabinThemeResolver.resolveLookColors(themed).background)
                    setPadding(pad, pad, pad, pad)
                    CabinComplianceHost.install(this, host)
                    val width = (specimen.width.value * density).toInt()
                    val height = specimen.height?.let { (it.value * density).toInt() } ?: ViewGroup.LayoutParams.WRAP_CONTENT
                    addView(factory(themed), FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.START))
                }
            },
            update = { host.updateState(env.vehicle) },
        )
    }
}

/**
 * Every look in both schemes, Compose beside Views: the page a reviewer reads
 * to see that the two stacks and the six looks agree. The golden for a row is
 * this page.
 */
@Composable
internal fun KitMatrix(specimen: KitSpecimen, vehicle: VehicleUiState, modifier: Modifier = Modifier) {
    Column(modifier.background(Color.White).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BasicText(specimen.row, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold))
        CabinLook.entries.forEach { look ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                BasicText(
                    look.name,
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    modifier = Modifier.width(88.dp).padding(top = 8.dp),
                )
                CabinColorScheme.entries.forEach { scheme ->
                    val env = KitEnv(look, scheme, vehicle)
                    if (specimen.compose != null) {
                        Captioned("Compose · ${scheme.name}") {
                            KitComposeFrame(specimen, env, Modifier.testTag("kit_compose_${look.name}_${scheme.name}"))
                        }
                    }
                    if (specimen.views != null) {
                        Captioned("Views · ${scheme.name}") {
                            KitViewsFrame(specimen, env, Modifier.testTag("kit_views_${look.name}_${scheme.name}"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Captioned(caption: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(caption, style = TextStyle(fontSize = 12.sp, color = Color.DarkGray))
        content()
    }
}
