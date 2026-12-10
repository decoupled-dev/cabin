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

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp-mdpi")
class CabinNavKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun appBar_titleIsHeadingAndBackFires() {
        var backs = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinAppBar(title = "Sound", navigation = CabinAppBarNav.Back { backs++ })
            }
        }
        composeRule.onNodeWithText("Sound").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithContentDescription("Back").assertIsEnabled().performClick()
        assertEquals(1, backs)
    }

    @Test
    fun appBar_searchModeReplacesTitleAndKeepsNavigation() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinAppBar(
                    title = "Contacts",
                    navigation = CabinAppBarNav.Back {},
                    search = {
                        CabinSearchField(
                            query = "",
                            onQueryChange = {},
                            onSearch = {},
                            interaction = CabinInteraction.OpenKeyboard,
                            placeholder = "Search contacts",
                        )
                    },
                )
            }
        }
        composeRule.onNodeWithText("Contacts").assertDoesNotExist()
        composeRule.onNodeWithText("Search contacts").assertExists()
        composeRule.onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun backButton_handlesSystemBackOnlyWhenAllowed() {
        var backs = 0
        var state by mutableStateOf(VehicleUiState.parked())
        lateinit var dispatcher: OnBackPressedDispatcher
        composeRule.setContent {
            dispatcher = requireNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            CabinTheme(vehicleState = state) {
                CabinBackButton(
                    onBack = { backs++ },
                    interaction = CabinInteraction.ParkedOnly,
                    handleSystemBack = true,
                )
            }
        }
        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        assertEquals(1, backs)
        state = VehicleUiState.moving()
        composeRule.waitForIdle()
        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        assertEquals(1, backs)
    }

    @Test
    fun appBar_closeFires() {
        var closes = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinAppBar(title = "Add stop", navigation = CabinAppBarNav.Close { closes++ })
            }
        }
        composeRule.onNodeWithContentDescription("Close").performClick()
        assertEquals(1, closes)
    }

    @Test
    fun appBar_showsAtMostThreeActions_andGatesEach() {
        val fired = mutableListOf<String>()
        fun action(name: String, interaction: CabinInteraction) =
            CabinAppBarAction(CabinIcons.Info, name, { fired += name }, interaction)
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinAppBar(
                    title = "Media",
                    actions = listOf(
                        action("Queue", CabinInteraction.NavigateSimple),
                        action("Search", CabinInteraction.OpenKeyboard),
                        action("Source", CabinInteraction.NavigateSimple),
                        action("Settings", CabinInteraction.NavigateSimple),
                    ),
                    progress = 0.4f,
                )
            }
        }
        composeRule.onAllNodesWithContentDescription("Settings").assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Queue").assertIsEnabled().performClick()
        composeRule.onNodeWithContentDescription("Search").assertIsNotEnabled().performClick()
        assertEquals(listOf("Queue"), fired)
    }

    @Test
    fun backButton_absentCompliance_failsClosed() {
        var backs = 0
        composeRule.setContent {
            CabinBackButton(onBack = { backs++ })
        }
        composeRule.onNodeWithContentDescription("Back").assertIsNotEnabled().performClick()
        assertEquals(0, backs)
    }

    @Test
    fun tabs_parked_selectsAndAnnouncesSelection() {
        var selected by mutableIntStateOf(0)
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinTabs(
                    tabs = listOf("Display", "Sound", "Vehicle"),
                    selectedIndex = selected,
                    onSelect = { selected = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Display").assert(tabRole).assertIsSelected()
        composeRule.onNodeWithText("Sound").assert(tabRole).assertIsNotSelected().performClick()
        assertEquals(1, selected)
        composeRule.onNodeWithText("Sound").assertIsSelected()
    }

    @Test
    fun tabs_moving_blocksComplexSwitch() {
        var selected = 0
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinTabs(
                    tabs = listOf("Display", "Sound"),
                    selectedIndex = selected,
                    onSelect = { selected = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Sound").assertIsNotEnabled().performClick()
        assertEquals(0, selected)
    }

    @Test
    fun tabs_moreThanFive_isRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent {
                CabinTheme {
                    CabinTabs(List(6) { "Tab $it" }, 0, {}, CabinInteraction.NavigateSimple)
                }
            }
        }
    }

    @Test
    fun pageIndicator_announcesPosition() {
        composeRule.setContent {
            CabinTheme { CabinPageIndicator(pageCount = 4, currentPage = 1) }
        }
        composeRule.onNodeWithContentDescription("Page 2 of 4").assertExists()
    }

    @Test
    fun pager_allowed_swipesToNextPage() {
        val state = PagerState { 3 }
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinPager(state, Modifier.fillMaxSize().testTag("pager")) { page -> Text("Page body $page") }
            }
        }
        composeRule.onNodeWithText("Page body 0").assertExists()
        composeRule.onNodeWithTag("pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(1, state.currentPage)
    }

    @Test
    fun pager_absentCompliance_staysOnPage() {
        val state = PagerState { 3 }
        composeRule.setContent {
            CabinPager(state, Modifier.fillMaxSize().testTag("pager")) { page -> Text("Page body $page") }
        }
        composeRule.onNodeWithTag("pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(0, state.currentPage)
    }

    @Test
    fun navigationRail_selectsWhenAllowedOnly() {
        var selected by mutableIntStateOf(0)
        var vehicle by mutableStateOf(VehicleUiState.parked())
        composeRule.setContent {
            CabinTheme(vehicleState = vehicle) {
                CabinNavigationRail(
                    items = listOf(
                        CabinRailItem(CabinIcons.Home, "Home"),
                        CabinRailItem(CabinIcons.Music, "Media"),
                        CabinRailItem(CabinIcons.Car, "Car"),
                    ),
                    selectedIndex = selected,
                    onSelect = { selected = it },
                    interaction = CabinInteraction.OpenComplexApp,
                )
            }
        }
        composeRule.onNodeWithText("Home").assert(tabRole).assertIsSelected()
        composeRule.onNodeWithText("Media").assertIsNotSelected().performClick()
        assertEquals(1, selected)

        vehicle = VehicleUiState.moving()
        composeRule.onNodeWithText("Car").assertIsNotEnabled().performClick()
        assertEquals(1, selected)
    }
}
