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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinAdasSettingsList
import dev.decoupled.cabin.compose.kit.CabinAdasStatusChip
import dev.decoupled.cabin.compose.kit.CabinAutomationStateBar
import dev.decoupled.cabin.compose.kit.CabinCameraView
import dev.decoupled.cabin.compose.kit.CabinCruiseStatus
import dev.decoupled.cabin.compose.kit.CabinDriverAttentionAlert
import dev.decoupled.cabin.compose.kit.CabinParkingSensorOverlay
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.adas.CabinAdasFeature
import dev.decoupled.cabin.foundation.adas.CabinAdasSetting
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.adas.CabinAttentionStage
import dev.decoupled.cabin.foundation.adas.CabinAutomationState
import dev.decoupled.cabin.foundation.adas.CabinCamera
import dev.decoupled.cabin.foundation.adas.CabinCameraState
import dev.decoupled.cabin.foundation.adas.CabinCruiseState
import dev.decoupled.cabin.foundation.adas.CabinParkingSensorState
import dev.decoupled.cabin.views.kit.CabinAdasStatusChipView
import dev.decoupled.cabin.views.kit.CabinAutomationStateBarView
import dev.decoupled.cabin.views.kit.CabinCameraChromeView
import dev.decoupled.cabin.views.kit.CabinDriverAttentionAlertView
import dev.decoupled.cabin.views.theme.CabinThemeResolver

private val Chips = listOf(
    CabinAdasFeature("acc", "Adaptive cruise", CabinAdasState.Active),
    CabinAdasFeature("lka", "Lane keeping", CabinAdasState.Enabled),
    CabinAdasFeature("bsm", "Blind spot", CabinAdasState.Off),
    CabinAdasFeature("aeb", "Emergency braking", CabinAdasState.Error),
)
private val Automation = CabinAutomationState(
    features = listOf(
        CabinAdasFeature("acc", "Adaptive cruise", CabinAdasState.Active),
        CabinAdasFeature("lka", "Lane centering", CabinAdasState.Active),
        CabinAdasFeature("bsm", "Blind spot", CabinAdasState.Off),
    ),
    handsOnRequired = true,
)
private const val AttentionMessage = "Keep your eyes on the road"
private val Cameras = listOf(CabinCamera("rear", "Rear"), CabinCamera("front", "Front"), CabinCamera("surround", "Surround"))
private const val CameraHeight = 360

/** Specimens for the "Driver assistance and cameras" catalog section. */
internal fun adasSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinAdasStatusChip", width = KitSpecimenSize.Wide, views = ::chipViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Chips.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { pair.forEach { CabinAdasStatusChip(it) } }
            }
        }
    },
    KitSpecimen("CabinAutomationStateBar", width = KitSpecimenSize.Wide, views = ::automationViews) {
        CabinAutomationStateBar(Automation)
    },
    KitSpecimen("CabinAdasSettingsList", views = null) {
        var settings by remember {
            mutableStateOf(
                listOf(
                    CabinAdasSetting("lka", "Lane keeping", enabled = true, state = CabinAdasState.Enabled),
                    CabinAdasSetting("bsm", "Blind spot warning", enabled = false, state = CabinAdasState.Off),
                    CabinAdasSetting("aeb", "Emergency braking", enabled = null, state = CabinAdasState.Active, warning = "Always on"),
                ),
            )
        }
        CabinAdasSettingsList(
            settings,
            onEnabledChange = { id, on ->
                settings = settings.map {
                    if (it.id == id) it.copy(enabled = on, state = if (on) CabinAdasState.Enabled else CabinAdasState.Off) else it
                }
            },
            onApplyProfile = {},
        )
    },
    KitSpecimen("CabinDriverAttentionAlert", views = ::attentionViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinDriverAttentionAlert(CabinAttentionStage.Visual, AttentionMessage)
            CabinDriverAttentionAlert(CabinAttentionStage.Audible, AttentionMessage)
        }
    },
    KitSpecimen("CabinCruiseStatus", views = null) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinCruiseStatus(CabinCruiseState(CabinAdasState.Active, Signal.Value("110 km/h", 0L), gap = 3))
            CabinCruiseStatus(CabinCruiseState(CabinAdasState.Enabled, Signal.Stale("100 km/h", 0L)))
            CabinCruiseStatus(CabinCruiseState(CabinAdasState.Off, Signal.Unavailable))
        }
    },
    KitSpecimen("CabinCameraView", height = CameraHeight.dp, views = ::cameraViews) {
        var selected by remember { mutableStateOf("rear") }
        // The host draws the Camera2 picture in the surface slot; a plain fill stands in for it.
        CabinCameraView(CabinCameraState(Cameras, selected), onSelect = { selected = it }) {
            Box(Modifier.fillMaxSize().background(CabinTheme.look.colors.surfaceHigh))
        }
    },
    KitSpecimen("CabinParkingSensorOverlay", views = null) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinParkingSensorOverlay(
                CabinParkingSensorState(front = listOf(0, 0, 1, 0), rear = listOf(1, 3, 2, null), nearestText = Signal.Value("0.4 m", 0L)),
            )
            CabinParkingSensorOverlay(
                CabinParkingSensorState(front = listOf(null, null, null, null), rear = listOf(null, null, null, null), nearestText = Signal.Unavailable),
            )
        }
    },
)

private fun chipViews(c: Context): View = c.kitColumn(
    *Chips.chunked(2).map { pair ->
        c.kitRow(*pair.map { feature -> CabinAdasStatusChipView(c).apply { bind(feature) } }.toTypedArray())
    }.toTypedArray(),
)

private fun automationViews(c: Context): View = CabinAutomationStateBarView(c).apply { bind(Automation) }

private fun attentionViews(c: Context): View = c.kitColumn(
    CabinDriverAttentionAlertView(c).apply { bind(CabinAttentionStage.Visual, AttentionMessage) },
    CabinDriverAttentionAlertView(c).apply { bind(CabinAttentionStage.Audible, AttentionMessage) },
)

private fun cameraViews(c: Context): View = CabinCameraChromeView(c).apply {
    surfaceSlot.addView(
        View(c).apply { setBackgroundColor(CabinThemeResolver.resolveLookColors(c).surfaceContainerHigh) },
    )
    fun bindTo(id: String) {
        bind(CabinCameraState(Cameras, id), onSelect = { bindTo(it) })
    }
    bindTo("rear")
}
