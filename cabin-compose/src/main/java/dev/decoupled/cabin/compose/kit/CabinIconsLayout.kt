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

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Chevron pointing up (page up). */
val CabinIcons.ChevronUp: ImageVector get() = LayoutIcons.chevronUp

/** Chevron pointing down (page down, expand). */
val CabinIcons.ChevronDown: ImageVector get() = LayoutIcons.chevronDown

/** Forward chevron for rows that open something; mirrors in right-to-left layouts. */
val CabinIcons.ChevronForward: ImageVector get() = LayoutIcons.chevronForward

/** Back arrow; mirrors in right-to-left layouts. */
val CabinIcons.ArrowBack: ImageVector get() = LayoutIcons.arrowBack

/** Close cross. */
val CabinIcons.Close: ImageVector get() = LayoutIcons.close

private object LayoutIcons {
    val chevronUp: ImageVector by lazy { line("ChevronUp", "M5 15l7-7 7 7") }
    val chevronDown: ImageVector by lazy { line("ChevronDown", "M5 9l7 7 7-7") }
    val chevronForward: ImageVector by lazy { line("ChevronForward", "M9 5l7 7-7 7", autoMirror = true) }
    val arrowBack: ImageVector by lazy { line("ArrowBack", "M20 12H4M11 5l-7 7 7 7", autoMirror = true) }
    val close: ImageVector by lazy { line("Close", "M6 6l12 12M18 6L6 18") }

    /** Same 24 × 24 round-stroke style as [CabinIcons] chevrons, plus [autoMirror]. */
    private fun line(name: String, path: String, autoMirror: Boolean = false): ImageVector =
        ImageVector.Builder(
            name = "Cabin.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror,
        ).addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.4f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}
