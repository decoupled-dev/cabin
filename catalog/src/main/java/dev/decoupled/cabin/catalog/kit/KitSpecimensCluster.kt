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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.cluster.CabinClusterAssistState
import dev.decoupled.cabin.foundation.cluster.CabinClusterMode
import dev.decoupled.cabin.foundation.cluster.CabinGaugeScale
import dev.decoupled.cabin.foundation.cluster.CabinGear
import dev.decoupled.cabin.foundation.cluster.CabinGearState
import dev.decoupled.cabin.foundation.cluster.CabinLaneSide
import dev.decoupled.cabin.foundation.cluster.CabinTelltale
import dev.decoupled.cabin.foundation.cluster.CabinTelltaleColor
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.maps.CabinManeuver
import dev.decoupled.cabin.foundation.maps.CabinNextTurnState
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimit
import dev.decoupled.cabin.foundation.maps.CabinSpeedLimitStyle
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.foundation.vehicle.CabinVehicleWarning
import dev.decoupled.cabin.gauges.CabinArcGauge
import dev.decoupled.cabin.gauges.CabinClusterAssistView
import dev.decoupled.cabin.gauges.CabinClusterMediaCard
import dev.decoupled.cabin.gauges.CabinClusterModeSwitcher
import dev.decoupled.cabin.gauges.CabinClusterNavCard
import dev.decoupled.cabin.gauges.CabinClusterTheme
import dev.decoupled.cabin.gauges.CabinClusterWarningOverlay
import dev.decoupled.cabin.gauges.CabinGearIndicator
import dev.decoupled.cabin.gauges.CabinHudPrimitives
import dev.decoupled.cabin.gauges.CabinLinearGauge
import dev.decoupled.cabin.gauges.CabinPowerMeter
import dev.decoupled.cabin.gauges.CabinRadialGauge
import dev.decoupled.cabin.gauges.CabinSpeedDisplay
import dev.decoupled.cabin.gauges.CabinSpeedLimitIndicator
import dev.decoupled.cabin.gauges.CabinTelltaleStrip

private fun <T> live(value: T): Signal<T> = Signal.Value(value, 0L)

private val GaugeSize = 200.dp
private val SpeedScale = CabinGaugeScale(min = 0f, max = 200f, majorStep = 40f, warningFrom = 130f, criticalFrom = 170f)
private val ChargeScale = CabinGaugeScale(min = 0f, max = 100f, majorStep = 25f, warningFrom = 80f)
private val PowerScale = CabinGaugeScale(min = -60f, max = 150f, majorStep = 30f)
private val NextTurn = CabinNextTurnState("300 m", "Turn left onto Harbor Road", CabinManeuver.TurnLeft, etaText = "14:32", tripText = "18 min")
private val NowPlaying = CabinMediaNowPlayingState(
    title = live("Weightless"),
    artist = live("Marconi Union"),
    sourceLabel = live("Radio"),
    isPlaying = true,
    artworkAvailable = false,
    positionMs = live(84_000L),
    durationMs = live(480_000L),
)
private val Telltales = listOf(
    CabinTelltale("beam", "High beam", CabinTelltaleColor.Blue, live(true)),
    CabinTelltale("lane", "Lane keeping", CabinTelltaleColor.Green, live(true)),
    CabinTelltale("fog", "Fog lights", CabinTelltaleColor.Green, live(false)),
    CabinTelltale("tpms", "Tire pressure", CabinTelltaleColor.Amber, Signal.Unavailable),
)

private fun telltaleIcon(id: String) = when (id) {
    "beam" -> CabinIcons.Lights
    "lane" -> CabinIcons.Car
    "tpms" -> CabinIcons.Warning
    else -> null
}

private fun percent(v: Float) = "${v.toInt()}%"

private fun kmh(v: Float) = "${v.toInt()}"

private fun kw(v: Float) = "${v.toInt()} kW"

/** Specimens for the "Cluster and gauges" catalog section (Compose only, cabin-gauges). */
internal fun clusterSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinArcGauge, CabinLinearGauge, CabinRadialGauge", width = KitSpecimenSize.Wide, views = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinArcGauge(live(72f), ChargeScale, "Charge", ::percent, Modifier.size(GaugeSize))
            CabinRadialGauge(live(88f), SpeedScale, "Speed", ::kmh, Modifier.size(GaugeSize))
            Column(Modifier.width(GaugeSize), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                CabinLinearGauge(live(72f), ChargeScale, "Charge", ::percent)
                CabinLinearGauge(Signal.Stale(64f, 0L), ChargeScale, "Coolant", ::percent)
                CabinLinearGauge(Signal.Unavailable, ChargeScale, "Fuel", ::percent)
            }
        }
    },
    KitSpecimen("CabinSpeedDisplay", width = KitSpecimenSize.Default, views = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinSpeedDisplay(live(88), "km/h")
            CabinSpeedDisplay(live(88), "km/h", Modifier.size(GaugeSize), dial = SpeedScale)
            CabinSpeedDisplay(Signal.Unavailable, "km/h")
        }
    },
    KitSpecimen("CabinPowerMeter", width = KitSpecimenSize.Default, views = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinPowerMeter(live(42f), PowerScale, ::kw, Modifier.size(GaugeSize))
            CabinPowerMeter(live(-18f), PowerScale, ::kw, Modifier.size(GaugeSize))
        }
    },
    KitSpecimen("CabinGearIndicator", width = KitSpecimenSize.Default, views = null) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinGearIndicator(CabinGearState(live(CabinGear.Drive)))
            CabinGearIndicator(CabinGearState(live(CabinGear.Park)))
            CabinGearIndicator(CabinGearState(Signal.Unavailable))
        }
    },
    KitSpecimen("CabinSpeedLimitIndicator", width = KitSpecimenSize.Narrow, views = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinSpeedLimitIndicator(live(CabinSpeedLimit(50, "km/h")))
            CabinSpeedLimitIndicator(live(CabinSpeedLimit(80, "km/h", exceeded = true)))
            CabinSpeedLimitIndicator(live(CabinSpeedLimit(35, "mph", CabinSpeedLimitStyle.Rectangle)))
        }
    },
    KitSpecimen("CabinTelltaleStrip", width = KitSpecimenSize.Default, views = null) {
        CabinTelltaleStrip(Telltales, ::telltaleIcon)
    },
    KitSpecimen("CabinClusterNavCard", width = KitSpecimenSize.Default, views = null) {
        CabinClusterNavCard(NextTurn)
    },
    KitSpecimen("CabinClusterMediaCard", width = KitSpecimenSize.Default, views = null) {
        CabinClusterMediaCard(NowPlaying)
    },
    KitSpecimen("CabinClusterAssistView", width = KitSpecimenSize.Wide, views = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinClusterAssistView(
                CabinClusterAssistState(CabinAdasState.Active, live(true), live(true), live(true), gap = 2),
                Modifier.weight(1f),
            )
            CabinClusterAssistView(
                CabinClusterAssistState(CabinAdasState.Enabled, live(true), live(true), live(false), departure = CabinLaneSide.Left),
                Modifier.weight(1f),
            )
            CabinClusterAssistView(
                CabinClusterAssistState(CabinAdasState.Off, Signal.Unavailable, live(true), Signal.Unavailable),
                Modifier.weight(1f),
            )
        }
    },
    KitSpecimen("CabinClusterWarningOverlay", width = KitSpecimenSize.Default, views = null) {
        // Drawn inline; on a cluster it sits over the gauges.
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinClusterWarningOverlay(CabinVehicleWarning("tpms", "Low tire pressure", "Front left 1.8 bar", CabinSeverity.Warning))
            CabinClusterWarningOverlay(CabinVehicleWarning("brake", "Brake fluid low", "Stop safely", CabinSeverity.Error, service = true))
        }
    },
    KitSpecimen("CabinClusterModeSwitcher", width = KitSpecimenSize.Default, views = null) {
        var mode by remember { mutableStateOf(CabinClusterMode.Full) }
        CabinClusterModeSwitcher(mode, { mode = it })
    },
    KitSpecimen("CabinHudPrimitives", width = KitSpecimenSize.Wide, views = null) {
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinHudPrimitives.Speed(live(88), "km/h")
            CabinHudPrimitives.NextTurn(NextTurn)
            CabinHudPrimitives.Limit(live(CabinSpeedLimit(100, "km/h")))
        }
    },
    KitSpecimen("CabinClusterTheme", width = KitSpecimenSize.Wide, views = null) {
        // The cluster theme forces night on the default look, whatever the frame around it.
        CabinClusterTheme {
            // The theme paints no backdrop; a cluster draws its own, here the look's background.
            Row(
                Modifier.background(CabinTheme.look.colors.background).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CabinSpeedDisplay(live(88), "km/h", Modifier.size(GaugeSize), dial = SpeedScale)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CabinGearIndicator(CabinGearState(live(CabinGear.Drive)))
                    CabinTelltaleStrip(Telltales.take(2), ::telltaleIcon)
                    CabinClusterNavCard(NextTurn)
                }
            }
        }
    },
)
