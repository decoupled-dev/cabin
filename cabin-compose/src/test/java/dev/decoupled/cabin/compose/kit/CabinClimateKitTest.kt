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

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinClimateKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val driver = CabinClimateZone("driver", "Driver", Signal.Value(21f, 0L), Signal.Value(2, 0L))
    private val passenger = CabinClimateZone("passenger", "Passenger", Signal.Value(22f, 0L), Signal.Value(0, 0L))

    private fun climate(
        mirror: Signal<Boolean>? = null,
        rear: Signal<Boolean> = Signal.Value(false, 0L),
    ) = CabinClimateState(
        zones = listOf(driver, passenger),
        fanLevel = Signal.Value(2, 0L),
        fanAuto = Signal.Value(false, 0L),
        acOn = Signal.Value(true, 0L),
        recirculationOn = Signal.Value(false, 0L),
        frontDefrostOn = Signal.Value(false, 0L),
        rearDefrostOn = rear,
        zonesSynced = Signal.Value(false, 0L),
        mirrorHeatOn = mirror,
    )

    @Test
    fun defrost_mirrorHeatOnlyWhenPresentAndAllowedWhileMoving() {
        val actions = mutableListOf<CabinClimateAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinDefrostControls(climate(mirror = Signal.Value(false, 0L)), { actions += it })
            }
        }
        composeRule.onAllNodesWithText("Max").assertCountEqualsZero()
        composeRule.onNodeWithText("Mirrors").performClick()
        assertEquals(listOf<CabinClimateAction>(CabinClimateAction.ToggleMirrorHeat), actions)
    }

    @Test
    fun defrost_unknownSwitchIsUnavailableNotOff() {
        val actions = mutableListOf<CabinClimateAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinDefrostControls(climate(rear = Signal.Unavailable), { actions += it })
            }
        }
        composeRule.onNode(hasText("Rear") and hasStateDescription("Unavailable")).assertIsNotEnabled()
        composeRule.onNode(hasText("Rear")).performClick()
        assertTrue("an unknown switch does not act", actions.isEmpty())
    }

    @Test
    fun climateBar_driverStaysLeftInRtl() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CabinClimateBar(climate(), {}, Modifier.width(1800.dp))
                }
            }
        }
        val left = composeRule.onNodeWithContentDescription("Driver seat heat, level 2 of 3").getBoundsInRoot().left
        val right = composeRule.onNodeWithContentDescription("Passenger seat heat, off").getBoundsInRoot().left
        assertTrue("driver zone stays on the left", left < right)
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEqualsZero() {
        assertEquals(0, fetchSemanticsNodes().size)
    }
}
