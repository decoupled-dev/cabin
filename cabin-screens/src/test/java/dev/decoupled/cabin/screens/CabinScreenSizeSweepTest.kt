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

package dev.decoupled.cabin.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.tokens.CabinColorScheme
import dev.decoupled.cabin.tokens.CabinLook
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the three reference screens at several window sizes into
 * build/size-sweep/ for review. Not a golden gate: it checks that every size
 * composes, and leaves images to look at.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class CabinScreenSizeSweepTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = "w1920dp-h720dp-mdpi")
    fun design1920x720() = sweep("1920x720")

    @Test
    @Config(qualifiers = "w1675dp-h851dp-mdpi")
    fun tablet1675x851() = sweep("1675x851")

    @Test
    @Config(qualifiers = "w1280dp-h720dp-mdpi")
    fun landscape1280x720() = sweep("1280x720")

    @Test
    @Config(qualifiers = "w1024dp-h768dp-mdpi")
    fun compact1024x768() = sweep("1024x768")

    private fun sweep(size: String) {
        var dest by mutableStateOf(CabinDestinations.Home)
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            CabinTheme(
                colorScheme = CabinColorScheme.Night,
                look = CabinLook.Quiet,
                vehicleState = VehicleUiState.moving(),
            ) {
                CabinScreenFrame(
                    status = CabinScreenSamples.status,
                    climate = CabinScreenSamples.climate,
                    onClimateAction = {},
                    dockItems = CabinDestinations.defaultDock(),
                    selectedDestination = dest,
                    onDestinationSelect = {},
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (dest) {
                        CabinDestinations.Media -> CabinMediaScreen(
                            CabinScreenSamples.media,
                            {},
                            CabinScreenSamples.queue,
                            {},
                        )
                        CabinDestinations.Climate -> CabinClimateScreen(CabinScreenSamples.climate, onAction = {})
                        else -> CabinHomeSplitScreen(
                            media = CabinScreenSamples.media,
                            onMediaAction = {},
                            energy = CabinScreenSamples.energy,
                            quickControls = CabinScreenSamples.quickControls,
                            onQuickControlChange = { _, _ -> },
                            nextTurn = CabinScreenSamples.nextTurn,
                        )
                    }
                }
            }
        }
        listOf(CabinDestinations.Home, CabinDestinations.Media, CabinDestinations.Climate).forEach { d ->
            dest = d
            shot("$size-$d".lowercase())
        }
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/size-sweep").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
