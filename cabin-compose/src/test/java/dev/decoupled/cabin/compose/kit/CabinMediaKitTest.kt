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

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp")
class CabinMediaKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun nowPlaying(hasSource: Boolean = true) = CabinMediaNowPlayingState(
        title = Signal.Value("Blue in Green", 0L),
        artist = Signal.Value("Miles Davis", 0L),
        sourceLabel = Signal.Value("Radio", 0L),
        isPlaying = false,
        artworkAvailable = false,
        positionMs = Signal.Value(60_000L, 0L),
        durationMs = Signal.Value(240_000L, 0L),
        hasSource = hasSource,
    )

    @Test
    fun miniPlayer_transportAndOpenWhileMoving() {
        val actions = mutableListOf<CabinMediaNowPlayingAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.moving()) {
                CabinMiniPlayer(nowPlaying(), { actions += it })
            }
        }
        composeRule.onNodeWithContentDescription("Play").performClick()
        composeRule.onNodeWithText("Blue in Green").performClick()
        assertEquals(listOf(CabinMediaNowPlayingAction.PlayPause, CabinMediaNowPlayingAction.OpenSource), actions)
    }

    @Test
    fun miniPlayer_withoutSourceSaysSo() {
        val actions = mutableListOf<CabinMediaNowPlayingAction>()
        composeRule.setContent {
            CabinTheme(vehicleState = VehicleUiState.parked()) {
                CabinMiniPlayer(nowPlaying(hasSource = false), { actions += it })
            }
        }
        composeRule.onNodeWithText("Nothing playing").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("Play").performClick()
        assertEquals(emptyList<CabinMediaNowPlayingAction>(), actions)
    }
}
