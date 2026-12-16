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

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.kit.CabinButton
import dev.decoupled.cabin.compose.kit.CabinDisplayLock
import dev.decoupled.cabin.compose.kit.CabinHandoffAction
import dev.decoupled.cabin.compose.kit.CabinPassengerScaffold
import dev.decoupled.cabin.compose.kit.CabinZoneMediaControl
import dev.decoupled.cabin.foundation.CabinOccupantZone
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.passenger.CabinHandoffTarget
import dev.decoupled.cabin.foundation.passenger.CabinZoneDisplay
import dev.decoupled.cabin.screens.CabinScreenSamples
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.kit.CabinButtonView
import dev.decoupled.cabin.views.kit.CabinDisplayLockView
import dev.decoupled.cabin.views.kit.CabinPassengerScaffoldView

private val Displays = listOf(
    CabinZoneDisplay("passenger", CabinOccupantZone.Passenger, "Passenger display", locked = false),
    CabinZoneDisplay("rear-left", CabinOccupantZone.RearLeft, "Rear left display", locked = true),
)
private const val ScaffoldHeight = 320
private const val MovieLabel = "Watch a movie"

/** Specimens for the "Passenger and rear displays" catalog section. */
internal fun passengerSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinPassengerScaffold", width = KitSpecimenSize.Wide, height = ScaffoldHeight.dp, views = ::scaffoldViews) {
        // The passenger zone is parked even while the car drives, so its parked-only button stays live.
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinPassengerScaffold("Passenger", VehicleUiState.parked(), Modifier.weight(1f)) {
                CabinButton(onClick = {}, interaction = CabinInteraction.ParkedOnly) { Text(MovieLabel) }
            }
            CabinPassengerScaffold("Rear left", VehicleUiState.parked(), Modifier.weight(1f), locked = true) {
                CabinButton(onClick = {}, interaction = CabinInteraction.ParkedOnly) { Text(MovieLabel) }
            }
        }
    },
    KitSpecimen("CabinZoneMediaControl", width = KitSpecimenSize.Wide, views = null) {
        var playing by remember { mutableStateOf(CabinScreenSamples.media) }
        var volume by remember { mutableFloatStateOf(0.4f) }
        CabinZoneMediaControl(
            "Rear left",
            playing,
            volume,
            onAction = { if (it == CabinMediaNowPlayingAction.PlayPause) playing = playing.copy(isPlaying = !playing.isPlaying) },
            onVolumeChange = { volume = it },
        )
    },
    KitSpecimen("CabinDisplayLock", views = ::displayLockViews) {
        var displays by remember { mutableStateOf(Displays) }
        CabinDisplayLock(displays, onLockChange = { id, locked ->
            displays = displays.map { if (it.id == id) it.copy(locked = locked) else it }
        })
    },
    KitSpecimen("CabinHandoffAction", width = KitSpecimenSize.Wide, views = null) {
        CabinHandoffAction(
            listOf(
                CabinHandoffTarget("passenger", "Passenger", CabinOccupantZone.Passenger),
                CabinHandoffTarget("rear", "Rear seats", CabinOccupantZone.RearLeft),
            ),
            onSend = {},
        )
    },
)

private fun scaffoldViews(c: Context): View {
    fun zone(label: String, locked: Boolean) = CabinPassengerScaffoldView(c).apply {
        bind(label, CabinComplianceHost(initialState = VehicleUiState.parked()), locked)
        contentSlot.addView(
            CabinButtonView(c).apply {
                text = MovieLabel
                interaction = CabinInteraction.ParkedOnly
            },
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT),
        )
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
    }
    return c.kitRow(zone("Passenger", locked = false), zone("Rear left", locked = true), gapDp = 24)
}

private fun displayLockViews(c: Context): View = CabinDisplayLockView(c).apply {
    fun bindTo(displays: List<CabinZoneDisplay>) {
        bind(displays, onLockChange = { id, locked ->
            bindTo(displays.map { if (it.id == id) it.copy(locked = locked) else it })
        })
    }
    bindTo(Displays)
}
