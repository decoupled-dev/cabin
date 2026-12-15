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

/** Bell, for the notification chip. */
val CabinIcons.Notifications: ImageVector get() = BarIcons.notifications

/** Two panes side by side, for the split-screen control. */
val CabinIcons.Split: ImageVector get() = BarIcons.split

/** Sliders, for the control center. */
val CabinIcons.ControlCenter: ImageVector get() = BarIcons.controlCenter

/** Airplane, for airplane mode in the status bar. */
val CabinIcons.Airplane: ImageVector get() = BarIcons.airplane

/** Speaker with a cross, for muted media volume. */
val CabinIcons.VolumeOff: ImageVector get() = BarIcons.volumeOff

private object BarIcons {
    val airplane: ImageVector by lazy {
        line("Airplane", "M12 3v7l8 4v2l-8-2v4l2 2v1l-2-.5-2 .5v-1l2-2v-4l-8 2v-2l8-4")
    }
    val volumeOff: ImageVector by lazy { line("VolumeOff", "M4 9h4l5-4v14l-5-4H4zM16 9.5l5 5M21 9.5l-5 5") }
    val notifications: ImageVector by lazy { line("Notifications", "M6 17v-6a6 6 0 0 1 12 0v6l2 2H4zM10 21h4") }
    val split: ImageVector by lazy { line("Split", "M4 5h16v14H4zM12 5v14") }
    val controlCenter: ImageVector by lazy {
        line("ControlCenter", "M4 7h10M18 7h2M4 17h4M12 17h8M16 5v4M10 15v4")
    }

    /** Same 24 × 24 round-stroke style as the other [CabinIcons]. */
    private fun line(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = "Cabin.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.4f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}
