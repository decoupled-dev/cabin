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

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.bar.CabinBarKeys
import dev.decoupled.cabin.foundation.bar.CabinBarLayout
import dev.decoupled.cabin.foundation.user.CabinProfile
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinSystemBarHostKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun host_showsOnlyLaidOutItemsAndClicksWhileAllowed() {
        val clicks = mutableListOf<String>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSystemBarHost(
                    items = listOf(
                        CabinBarItems.home { clicks += "home" },
                        CabinBarItems.notifications(3) { clicks += "notifications" },
                        CabinBarItems.user(CabinProfile("1", "Robin Ito")) { clicks += "user" },
                        CabinBarItems.volume { clicks += "volume" },
                    ),
                    layout = CabinBarLayout(listOf("home"), emptyList(), listOf("notifications", "user")),
                    selectedKey = CabinBarKeys.HOME,
                )
            }
        }
        composeRule.onNodeWithContentDescription("Home").assertIsSelected().performClick()
        composeRule.onNodeWithContentDescription("Notifications, 3 new").performClick()
        composeRule.onNodeWithContentDescription("Profile, Robin Ito").performClick()
        composeRule.onNodeWithContentDescription("Volume").assertDoesNotExist()
        assertEquals(listOf("home", "notifications", "user"), clicks)
    }

    @Test
    fun host_gatesCustomItemsByTheirInteraction() {
        var opened = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinSystemBarHost(
                    items = listOf(
                        CabinBarItems.extension("northwind:store", CabinInteraction.OpenComplexApp) {
                            Text("Store", Modifier.testTag("store").clickable { opened++ })
                        },
                    ),
                    layout = CabinBarLayout(emptyList(), listOf("northwind:store"), emptyList()),
                )
            }
        }
        composeRule.onNodeWithTag("store").performClick()
        assertEquals(0, opened)
    }

    @Test
    fun noComplianceHost_failsClosed() {
        var clicks = 0
        composeRule.setContent {
            CabinSystemBarHost(listOf(CabinBarItems.home { clicks++ }), layout = CabinBarLayout.Default)
        }
        composeRule.onNodeWithContentDescription("Home").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }
}
