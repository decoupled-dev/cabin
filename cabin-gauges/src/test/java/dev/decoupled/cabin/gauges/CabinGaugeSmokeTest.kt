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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.kit.CabinKitMetrics
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.cluster.CabinGaugeScale
import dev.decoupled.cabin.foundation.cluster.CabinGear
import dev.decoupled.cabin.foundation.cluster.CabinGearState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gauges speak what they show and survive missing signals. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinGaugeSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val speedScale = CabinGaugeScale(0f, 200f, 20f, criticalFrom = 180f)

    @Test
    fun scale_fractionAndTicks() {
        assertEquals(0.5f, speedScale.fraction(100f), 0.001f)
        assertEquals(1f, speedScale.fraction(250f), 0.001f)
        assertEquals(11, speedScale.majorTicks().size)
    }

    @Test
    fun gauges_speakValuesAndUnavailable() {
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                Column {
                    val size = Modifier.size(CabinKitMetrics.control * 3)
                    CabinRadialGauge(Signal.Value(82f, 0L), speedScale, "Motor speed", { "${it.toInt()} km/h" }, size)
                    CabinArcGauge(Signal.Unavailable, speedScale, "Battery temperature", { "$it" }, size)
                    val power = CabinGaugeScale(-60f, 150f, 30f)
                    CabinPowerMeter(Signal.Value(-30f, 0L), power, { "${it.toInt()} kW" }, size)
                    val fuel = CabinGaugeScale(0f, 100f, 25f)
                    CabinLinearGauge(Signal.Value(40f, 0L), fuel, "Fuel", { "${it.toInt()}%" })
                    CabinSpeedDisplay(Signal.Value(82, 0L), "km/h")
                    CabinGearIndicator(CabinGearState(Signal.Value(CabinGear.Drive, 0L)))
                    CabinSpeedLimitIndicator(Signal.Unavailable)
                }
            }
        }
        composeRule.onNodeWithContentDescription("Motor speed: 82 km/h").assertExists()
        composeRule.onNodeWithContentDescription("Speed: 82 km/h").assertExists()
        composeRule.onNodeWithContentDescription("Battery temperature: Unavailable").assertExists()
        composeRule.onNodeWithContentDescription("Regenerating: -30 kW").assertExists()
        composeRule.onNodeWithContentDescription("Fuel: 40%").assertExists()
        composeRule.onNodeWithText("82", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Gear: Drive").assertExists()
        composeRule.onNodeWithContentDescription("No speed limit known").assertExists()
    }
}
