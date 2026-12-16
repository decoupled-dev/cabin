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

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import dev.decoupled.cabin.compliance.VehicleUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * One golden per specimen: [KitMatrix], every look in day and night, Compose
 * beside Views, parked. A change to a shared base shows up in every row that
 * draws through it; a change to one component shows up only in its row.
 *
 * -Dcabin.kit.only=<section> limits a record or verify run to one catalog
 * section while iterating.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE], qualifiers = "w5200dp-h6400dp-mdpi")
class KitGoldensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val options = RoborazziOptions(
        // Allow anti-aliasing noise, not a changed color or moved element.
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = GoldenChangeThreshold),
    )

    @Test
    fun everySpecimenInEveryLookAndScheme() {
        val only = System.getProperty("cabin.kit.only")
        val sectionOf = KitManifest.rows.associate { it.label to it.section }
        val specimens = KitSpecimens.all.filter { only == null || sectionOf[it.row] == only }
        var current by mutableStateOf(specimens.firstOrNull() ?: return)
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                key(current.row) {
                    KitMatrix(
                        current,
                        VehicleUiState.parked(),
                        Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).testTag(GoldenTag),
                    )
                }
            }
        }
        specimens.forEach { specimen ->
            current = specimen
            compose.waitForIdle()
            compose.onNodeWithTag(GoldenTag).captureRoboImage(
                filePath = "$GoldenDir/${slug(specimen.row)}.png",
                roborazziOptions = options,
            )
        }
    }

    private fun slug(row: String): String = row.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
}

private const val GoldenTag = "kit_golden"
private const val GoldenDir = "src/test/screenshots/kit"

/** Fraction of pixels allowed to differ (0.1 percent). */
private const val GoldenChangeThreshold = 0.001f
