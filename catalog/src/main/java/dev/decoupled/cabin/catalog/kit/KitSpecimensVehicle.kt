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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinAmbientLightCard
import dev.decoupled.cabin.compose.kit.CabinDoorLockControl
import dev.decoupled.cabin.compose.kit.CabinDriveModeSelector
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinLightControl
import dev.decoupled.cabin.compose.kit.CabinMirrorControl
import dev.decoupled.cabin.compose.kit.CabinPositionControl
import dev.decoupled.cabin.compose.kit.CabinQuickControlTile
import dev.decoupled.cabin.compose.kit.CabinRegenSelector
import dev.decoupled.cabin.compose.kit.CabinSeatAdjust
import dev.decoupled.cabin.compose.kit.CabinSeatMemory
import dev.decoupled.cabin.compose.kit.CabinSteeringAdjust
import dev.decoupled.cabin.compose.kit.CabinTirePressureCard
import dev.decoupled.cabin.compose.kit.CabinTripComputerCard
import dev.decoupled.cabin.compose.kit.CabinTrunkControl
import dev.decoupled.cabin.compose.kit.CabinValetModeFlow
import dev.decoupled.cabin.compose.kit.CabinVehicleHotspots
import dev.decoupled.cabin.compose.kit.CabinVehicleModelSlot
import dev.decoupled.cabin.compose.kit.CabinVehicleStatusCard
import dev.decoupled.cabin.compose.kit.CabinWarningList
import dev.decoupled.cabin.compose.kit.CabinWindowControl
import dev.decoupled.cabin.compose.kit.CabinWiperSettings
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientColor
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientLightAction
import dev.decoupled.cabin.foundation.vehicle.CabinAmbientLightState
import dev.decoupled.cabin.foundation.vehicle.CabinDriveMode
import dev.decoupled.cabin.foundation.vehicle.CabinDriveModeState
import dev.decoupled.cabin.foundation.vehicle.CabinHotspot
import dev.decoupled.cabin.foundation.vehicle.CabinLightMode
import dev.decoupled.cabin.foundation.vehicle.CabinLightState
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorAction
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorSide
import dev.decoupled.cabin.foundation.vehicle.CabinMirrorState
import dev.decoupled.cabin.foundation.vehicle.CabinOpening
import dev.decoupled.cabin.foundation.vehicle.CabinPositionAxis
import dev.decoupled.cabin.foundation.vehicle.CabinPressureUnit
import dev.decoupled.cabin.foundation.vehicle.CabinRegenState
import dev.decoupled.cabin.foundation.vehicle.CabinSeatMemoryAction
import dev.decoupled.cabin.foundation.vehicle.CabinSeatMemoryState
import dev.decoupled.cabin.foundation.vehicle.CabinTire
import dev.decoupled.cabin.foundation.vehicle.CabinTirePosition
import dev.decoupled.cabin.foundation.vehicle.CabinTripStat
import dev.decoupled.cabin.foundation.vehicle.CabinValetAction
import dev.decoupled.cabin.foundation.vehicle.CabinValetState
import dev.decoupled.cabin.foundation.vehicle.CabinVehicleWarning
import dev.decoupled.cabin.foundation.vehicle.CabinWindow
import dev.decoupled.cabin.foundation.vehicle.CabinWiperSettingsAction
import dev.decoupled.cabin.foundation.vehicle.CabinWiperSettingsState
import dev.decoupled.cabin.views.kit.CabinDoorLockControlView
import dev.decoupled.cabin.views.kit.CabinDriveModeSelectorView

private const val AT = 0L

private val DriveModes = CabinDriveModeState(
    modes = listOf(CabinDriveMode("eco", "Eco"), CabinDriveMode("comfort", "Comfort"), CabinDriveMode("sport", "Sport")),
    selectedId = "comfort",
)

private val SeatAxes = listOf(
    CabinPositionAxis("fore-aft", "Fore and aft", "Move seat back", "Move seat forward", Signal.Value(55, AT)),
    CabinPositionAxis("height", "Height", "Lower seat", "Raise seat", Signal.Value(40, AT)),
    CabinPositionAxis("recline", "Recline", "Recline seat", "Raise seat back", Signal.Value(30, AT)),
)

/** Lumbar position isn't reported by this seat; the control still moves it. */
private val LumbarAxes = listOf(
    CabinPositionAxis("lumbar", "Lumbar", "Less lumbar support", "More lumbar support"),
    CabinPositionAxis("bolster", "Bolster", "Loosen bolster", "Tighten bolster", Signal.Unavailable),
)

private val SteeringAxes = listOf(
    CabinPositionAxis("reach", "Reach", "Move wheel in", "Move wheel out", Signal.Value(50, AT)),
    CabinPositionAxis("tilt", "Height", "Lower wheel", "Raise wheel", Signal.Value(60, AT)),
)

private val Windows = listOf(
    CabinWindow("fl", "Front left", Signal.Value(0, AT)),
    CabinWindow("fr", "Front right", Signal.Value(35, AT)),
    CabinWindow("rl", "Rear left", Signal.Value(0, AT)),
    CabinWindow("rr", "Rear right", Signal.Unavailable),
)

// Ambient light colors are physical LED colors, not theme colors.
private val AmbientColors = listOf(
    CabinAmbientColor("ice", "Ice", 0xFF9CCBFF.toInt()),
    CabinAmbientColor("amber", "Amber", 0xFFFFB45C.toInt()),
    CabinAmbientColor("rose", "Rose", 0xFFF28AA6.toInt()),
    CabinAmbientColor("mint", "Mint", 0xFF86DDB6.toInt()),
)

private val Tires = listOf(
    CabinTire(CabinTirePosition.FrontLeft, Signal.Value(240f, AT)),
    CabinTire(CabinTirePosition.FrontRight, Signal.Value(238f, AT)),
    CabinTire(CabinTirePosition.RearLeft, Signal.Value(196f, AT), low = true),
    CabinTire(CabinTirePosition.RearRight, Signal.Stale(241f, AT)),
)

private val Openings = listOf(
    CabinOpening("doors", "Doors", Signal.Value(false, AT)),
    CabinOpening("trunk", "Trunk", Signal.Value(true, AT)),
    CabinOpening("windows", "Windows", Signal.Value(false, AT)),
    CabinOpening("charge-port", "Charge port", Signal.Unavailable),
)

private val Warnings = listOf(
    CabinVehicleWarning("tire", "Rear left tire pressure low", "196 kPa, check soon", CabinSeverity.Warning),
    CabinVehicleWarning("service", "Service due in 800 km", "Book a visit", CabinSeverity.Info, service = true),
    CabinVehicleWarning("washer", "Washer fluid low", severity = CabinSeverity.Info),
)

private val TripStats = listOf(
    CabinTripStat("Distance", Signal.Value("142 km", AT)),
    CabinTripStat("Average", Signal.Value("15.8 kWh/100 km", AT)),
    CabinTripStat("Duration", Signal.Value("2 h 14 min", AT)),
    CabinTripStat("Average speed", Signal.Stale("63 km/h", AT)),
)

private val ValetLimits = listOf("Top speed 80 km/h", "Glovebox and trunk locked", "Saved places hidden")

private val Hotspots = listOf(
    CabinHotspot("lock", "Doors", 0.45f, 0.5f, CabinInteraction.VehicleQuick, active = true),
    CabinHotspot("frunk", "Front trunk", 0.12f, 0.5f, CabinInteraction.VehicleAdjust),
    CabinHotspot("trunk", "Trunk", 0.88f, 0.5f, CabinInteraction.VehicleAdjust),
    CabinHotspot("port", "Charge port", 0.75f, 0.2f, CabinInteraction.VehicleAdjust),
)

/** Specimens for the "Vehicle controls" catalog section. */
internal fun vehicleSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinQuickControlTile", width = KitSpecimenSize.Wide) {
        var locked by remember { mutableStateOf(true) }
        var defrost by remember { mutableStateOf(false) }
        var lights by remember { mutableStateOf(true) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinQuickControlTile(CabinIcons.Lock, "Locked", locked, { locked = it }, CabinInteraction.VehicleQuick, Modifier.size(160.dp))
            CabinQuickControlTile(CabinIcons.Defrost, "Defrost", defrost, { defrost = it }, CabinInteraction.VehicleQuick, Modifier.size(160.dp))
            CabinQuickControlTile(
                CabinIcons.Lights,
                "Lights auto",
                lights,
                { lights = it },
                CabinInteraction.VehicleQuick,
                Modifier.width(240.dp),
                compact = true,
            )
        }
    },
    KitSpecimen("CabinPositionControl") {
        CabinPositionControl(LumbarAxes, onAction = {}, interaction = CabinInteraction.VehicleAdjust)
    },
    KitSpecimen("CabinDoorLockControl", views = ::doorLockViews) {
        var locked by remember { mutableStateOf(true) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinDoorLockControl(Signal.Value(locked, AT), onLockedChange = { locked = it })
            CabinDoorLockControl(Signal.Unavailable, onLockedChange = {})
        }
    },
    KitSpecimen("CabinWindowControl") {
        var lockOn by remember { mutableStateOf(false) }
        CabinWindowControl(Windows, onMove = {}, lockOn = lockOn, onLockChange = { lockOn = it })
    },
    KitSpecimen("CabinMirrorControl") {
        var state by remember { mutableStateOf(CabinMirrorState(CabinMirrorSide.Left, Signal.Value(false, AT))) }
        CabinMirrorControl(state, onAction = { action ->
            state = when (action) {
                is CabinMirrorAction.Select -> state.copy(selected = action.side)
                CabinMirrorAction.ToggleFold -> state.copy(folded = Signal.Value((state.folded as? Signal.Value)?.value != true, AT))
                is CabinMirrorAction.Move -> state
            }
        })
    },
    KitSpecimen("CabinTrunkControl") {
        var trunkOpen by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinTrunkControl("Trunk", Signal.Value(trunkOpen, AT), onToggle = { trunkOpen = it })
            CabinTrunkControl("Front trunk", Signal.Unavailable, onToggle = {})
        }
    },
    KitSpecimen("CabinLightControl") {
        var mode by remember { mutableStateOf(CabinLightMode.Auto) }
        CabinLightControl(CabinLightState(mode, Signal.Value(mode != CabinLightMode.Off, AT)), onSelect = { mode = it })
    },
    KitSpecimen("CabinWiperSettings") {
        var state by remember { mutableStateOf(CabinWiperSettingsState(autoWipers = true, rearWithReverse = false, serviceMode = false)) }
        CabinWiperSettings(state, onAction = { action ->
            state = when (action) {
                is CabinWiperSettingsAction.SetAuto -> state.copy(autoWipers = action.on)
                is CabinWiperSettingsAction.SetRearWithReverse -> state.copy(rearWithReverse = action.on)
                is CabinWiperSettingsAction.SetServiceMode -> state.copy(serviceMode = action.on)
            }
        })
    },
    KitSpecimen("CabinDriveModeSelector", views = ::driveModeViews) {
        var selected by remember { mutableStateOf(DriveModes.selectedId) }
        CabinDriveModeSelector(DriveModes.copy(selectedId = selected), onSelect = { selected = it })
    },
    KitSpecimen("CabinRegenSelector") {
        var level by remember { mutableStateOf<Int?>(1) }
        CabinRegenSelector(CabinRegenState(listOf("Low", "Standard", "One pedal"), level), onSelect = { level = it })
    },
    KitSpecimen("CabinSeatAdjust and CabinSeatMemory") {
        var memory by remember { mutableStateOf(CabinSeatMemoryState(slots = 3, active = 1)) }
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinSeatAdjust(SeatAxes, onAction = {})
            CabinSeatMemory(memory, onAction = { action ->
                if (action is CabinSeatMemoryAction.Recall) memory = memory.copy(active = action.slot)
                if (action is CabinSeatMemoryAction.Save) memory = memory.copy(active = action.slot)
            })
        }
    },
    KitSpecimen("CabinSteeringAdjust") {
        CabinSteeringAdjust(SteeringAxes, onAction = {})
    },
    KitSpecimen("CabinAmbientLightCard") {
        var state by remember { mutableStateOf(CabinAmbientLightState(true, AmbientColors, "ice", 60, followLook = false)) }
        CabinAmbientLightCard(state, onAction = { action ->
            state = when (action) {
                is CabinAmbientLightAction.SetOn -> state.copy(on = action.on)
                is CabinAmbientLightAction.Select -> state.copy(selectedId = action.id)
                is CabinAmbientLightAction.SetBrightness -> state.copy(brightnessPercent = action.percent)
                is CabinAmbientLightAction.SetFollowLook -> state.copy(followLook = action.on)
            }
        })
    },
    KitSpecimen("CabinTirePressureCard") {
        CabinTirePressureCard(Tires, CabinPressureUnit.Kpa)
    },
    KitSpecimen("CabinVehicleStatusCard") {
        CabinVehicleStatusCard(Openings)
    },
    KitSpecimen("CabinWarningList") {
        CabinWarningList(Warnings, onOpen = {})
    },
    KitSpecimen("CabinTripComputerCard") {
        CabinTripComputerCard("Since last charge", TripStats, onReset = {})
    },
    KitSpecimen("CabinValetModeFlow", width = KitSpecimenSize.Full) {
        // Left: interactive (off, then on). Right: already on.
        var active by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f)) {
                CabinValetModeFlow(CabinValetState(active, ValetLimits), onAction = { active = it == CabinValetAction.Enable })
            }
            Column(Modifier.weight(1f)) {
                CabinValetModeFlow(CabinValetState(true, ValetLimits), onAction = {})
            }
        }
    },
    KitSpecimen("CabinVehicleModelSlot") {
        // No model supplied: the slot draws its neutral outline placeholder.
        CabinVehicleModelSlot()
    },
    KitSpecimen("CabinVehicleHotspots") {
        CabinVehicleModelSlot(overlay = { CabinVehicleHotspots(Hotspots, onTap = {}) })
    },
)

private fun doorLockViews(c: Context): View {
    val live = CabinDoorLockControlView(c)
    fun bindLive(locked: Boolean) {
        live.bind(Signal.Value(locked, AT), onLockedChange = { bindLive(it) })
    }
    bindLive(true)
    val unavailable = CabinDoorLockControlView(c).apply { bind(Signal.Unavailable, onLockedChange = {}) }
    return c.kitColumn(live, unavailable)
}

private fun driveModeViews(c: Context): View = CabinDriveModeSelectorView(c).apply {
    fun bindAt(id: String?) {
        bind(DriveModes.copy(selectedId = id), onSelect = { bindAt(it) })
    }
    bindAt(DriveModes.selectedId)
}
