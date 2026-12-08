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

package dev.decoupled.cabin.catalog.sink

import dev.decoupled.cabin.catalog.CatalogActivity
import dev.decoupled.cabin.catalog.CatalogRegistry
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.decoupled.cabin.foundation.CabinScaffold
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(CabinScaffold::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE], qualifiers = "w1280dp-h800dp-mdpi")
class KitchenSinkTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<CatalogActivity>()

    /** The app opens on the Showcase; the inspector is the Components section. */
    @Before
    fun openComponentsSection() {
        composeRule.onNodeWithTag("showcase_library").performClick()
        composeRule.onNodeWithTag("section_components").performClick()
    }

    @Test
    fun activity_launches() {
        composeRule.onNodeWithTag("sink_home").assertIsDisplayed()
    }

    @Test
    fun home_opensComponentsAndScreens() {
        composeRule.onNodeWithTag("sink_home").assertIsDisplayed()
        composeRule.onNodeWithTag("sink_open_components").assertIsDisplayed()
        composeRule.onNodeWithTag("sink_open_screens").assertIsDisplayed()

        composeRule.onNodeWithTag("sink_open_components").performClick()
        composeRule.onNodeWithTag("sink_browser").assertIsDisplayed()

        composeRule.onNodeWithTag("sink_back").performClick()
        composeRule.onNodeWithTag("sink_open_screens").performClick()
        composeRule.onNodeWithTag("sink_screens").assertIsDisplayed()
    }

    @Test
    fun inspector_showsFabScaffold() {
        composeRule.onNodeWithTag("sink_open_components").performClick()
        composeRule.onNodeWithTag("entry_fab").performScrollTo().performClick()
        composeRule.onNodeWithTag("sink_inspector").assertIsDisplayed()
        composeRule.onNodeWithTag("cabin_fab").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cabin_fab_mark").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun dashboard_composesChromeAndTiles() {
        composeRule.onNodeWithTag("sink_open_screens").performClick()
        composeRule.onNodeWithTag("screen_dashboard").performClick()
        composeRule.onNodeWithTag("sink_screen_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("cabin_system_bar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cabin_climate_tile").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun registry_coversInventory() {
        assertTrue(CatalogRegistry.entries.size > 100)
        assertTrue(CatalogRegistry.entries.any { it.id == "button" })
        assertTrue(CatalogRegistry.entries.any { it.id == "climate-tile" && it.handwritten })
    }
}
