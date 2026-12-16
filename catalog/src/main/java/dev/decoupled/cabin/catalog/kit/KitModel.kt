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

import android.content.Context
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A row's status on one stack, as `tools/generate_cabin_catalog.py` reads it from the code. */
internal enum class KitStatus { Kit, Spec, New }

/** One catalog component (generated into [KitManifest]). */
internal data class KitRow(
    val label: String,
    val section: String,
    val gate: String,
    val compose: KitStatus?,
    val views: KitStatus?,
)

/**
 * How one catalog row is drawn in the kit browser and in its golden.
 *
 * [compose] and [views] draw the same component with the same sample data, so
 * the two stacks can be compared side by side. Each is null exactly when the
 * catalog says the row is not built on that stack (`KitCoverageTest`). Each draws inside a [width] by [height]
 * frame ([height] null means the component's own height), already themed with
 * the frame's look, scheme and vehicle state: never wrap a specimen in its own
 * `CabinTheme` or theme overlay.
 */
internal class KitSpecimen(
    val row: String,
    val width: Dp = KitSpecimenSize.Default,
    val height: Dp? = null,
    val views: ((Context) -> View)? = null,
    val compose: (@Composable () -> Unit)?,
)

/** Frame widths specimens pick from, so the browser and goldens stay regular. */
internal object KitSpecimenSize {
    val Narrow: Dp = 360.dp
    val Default: Dp = 520.dp
    val Wide: Dp = 760.dp
    val Full: Dp = 1100.dp
}
