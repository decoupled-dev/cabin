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

package dev.decoupled.cabin.gauges

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.cluster.CabinClusterAssistState
import dev.decoupled.cabin.foundation.cluster.CabinClusterMode
import dev.decoupled.cabin.foundation.cluster.CabinLaneSide
import dev.decoupled.cabin.foundation.cluster.CabinTelltale
import dev.decoupled.cabin.foundation.cluster.CabinTelltaleColor
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.maps.CabinManeuver
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState
import dev.decoupled.cabin.foundation.vehicle.CabinVehicleWarning
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Telltales, cluster cards, warning overlay, mode switcher and HUD. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinClusterKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun telltaleLabels_neverGoBelowTheLabelRole() {
        assertEquals(16f, telltaleLabelStyle(TextStyle(fontSize = 10.sp)).fontSize.value, 0.01f)
        assertEquals(20f, telltaleLabelStyle(TextStyle(fontSize = 20.sp)).fontSize.value, 0.01f)
    }

    @Test
    fun cluster_showsLitAndUnknownTelltalesAndTheWarning() {
        var mode = CabinClusterMode.Full
        composeRule.setContent {
            CabinClusterTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    CabinTelltaleStrip(
                        listOf(
                            CabinTelltale("beam", "High beam", CabinTelltaleColor.Blue, Signal.Value(true, 0L)),
                            CabinTelltale("fog", "Fog lights", CabinTelltaleColor.Green, Signal.Value(false, 0L)),
                            CabinTelltale("tpms", "Tire pressure", CabinTelltaleColor.Amber, Signal.Unavailable),
                        ),
                        { if (it == "beam") CabinIcons.Lights else null },
                    )
                    CabinClusterNavCard(CabinNextTurnState("300 m", "Turn left onto Main St", CabinManeuver.TurnLeft))
                    CabinClusterWarningOverlay(
                        CabinVehicleWarning("w", "Low tire pressure", "Front left", CabinSeverity.Warning),
                    )
                    CabinClusterModeSwitcher(CabinClusterMode.Full, { mode = it })
                    CabinHudPrimitives.Limit(Signal.Unavailable)
                }
            }
        }
        composeRule.onNodeWithContentDescription("High beam, Tire pressure, status unknown").assertExists()
        composeRule.onNodeWithContentDescription("300 m, Turn left onto Main St").assertExists()
        composeRule.onNodeWithText("Low tire pressure", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Calm").performClick()
        assertEquals(CabinClusterMode.Calm, mode)
    }

    @Test
    fun leadDepth_movesOutWithTheGap() {
        assertEquals(0.25f, leadDepth(1, 4), 0.001f)
        assertEquals(0.75f, leadDepth(4, 4), 0.001f)
        assertEquals(0.5f, leadDepth(null, 4), 0.001f)
        assertEquals(0.25f, leadDepth(1, 1), 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun assistState_rejectsAGapOutsideTheScale() {
        assistState(gap = 5)
    }

    @Test
    fun assist_speaksLanesLeadAndDeparture() {
        composeRule.setContent {
            CabinClusterTheme {
                Column {
                    CabinClusterAssistView(assistState(gap = 2, departure = CabinLaneSide.Left))
                    CabinClusterAssistView(
                        assistState(left = Signal.Unavailable, lead = Signal.Unavailable, keeping = CabinAdasState.Off),
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription(
            "Lane keeping on, Both lane lines seen, Vehicle ahead, gap 2 of 4, Drifting over the left line",
        ).assertExists()
        composeRule.onNodeWithContentDescription("Lane lines unknown, Vehicle ahead unknown").assertExists()
    }

    private fun assistState(
        left: Signal<Boolean> = Signal.Value(true, 0L),
        lead: Signal<Boolean> = Signal.Value(true, 0L),
        keeping: CabinAdasState = CabinAdasState.Active,
        gap: Int? = null,
        departure: CabinLaneSide? = null,
    ) = CabinClusterAssistState(keeping, left, Signal.Value(true, 0L), lead, gap = gap, departure = departure)
}
