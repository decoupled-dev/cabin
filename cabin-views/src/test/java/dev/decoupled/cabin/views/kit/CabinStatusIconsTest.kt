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

package dev.decoupled.cabin.views.kit

import android.view.ContextThemeWrapper
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.status.CabinBluetoothStatus
import dev.decoupled.cabin.foundation.status.CabinConnectivity
import dev.decoupled.cabin.foundation.status.CabinSignalLevel
import dev.decoupled.cabin.foundation.status.CabinStatusIconIds
import dev.decoupled.cabin.views.CabinStatusBarView
import dev.decoupled.cabin.views.CabinStatusEmphasis
import dev.decoupled.cabin.views.StatusTone
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinStatusIconsTest {

    private val context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), CabinThemes.ThemeCabin)

    @Test
    fun offRadiosAndIdleStatesShowNothing() {
        assertNull(CabinStatusIcons.bluetooth(context, Signal.Value(CabinBluetoothStatus.Off, 0L)))
        assertNull(CabinStatusIcons.wifi(context, Signal.Value(null, 0L)))
        assertNull(CabinStatusIcons.connectivity(context, Signal.Value(CabinConnectivity.Connected, 0L)))
        assertNull(CabinStatusIcons.location(context, Signal.Value(false, 0L)))
        assertNull(CabinStatusIcons.mediaMuted(context, Signal.Value(false, 0L)))
        assertNull(CabinStatusIcons.phoneCall(context, Signal.Value(false, 0L)))
    }

    @Test
    fun activeStatesShowAnIconWithASpokenDetail() {
        val wifi = CabinStatusIcons.wifi(context, Signal.Value(CabinSignalLevel(3), 0L))
        assertEquals("Wi-Fi, 3 of 4 bars", wifi?.contentDescription)
        assertEquals(CabinStatusIconIds.WIFI, wifi?.id)
        assertNotNull(wifi?.icon)
        assertEquals(
            "Bluetooth connected",
            CabinStatusIcons.bluetooth(context, Signal.Value(CabinBluetoothStatus.Connected, 0L))?.contentDescription,
        )
        val offline = CabinStatusIcons.connectivity(context, Signal.Value(CabinConnectivity.Offline, 0L))
        assertEquals(CabinStatusEmphasis.Warning, offline?.emphasis)
        val airplane = CabinStatusIcons.connectivity(context, Signal.Value(CabinConnectivity.Airplane, 0L))
        assertEquals("Airplane mode", airplane?.contentDescription)
        assertEquals(CabinStatusEmphasis.None, airplane?.emphasis)
    }

    @Test
    fun unknownReadingStaysVisibleAsDegraded() {
        val bar = CabinStatusBarView(context)
        bar.setCompliance(CabinComplianceHost(initialState = VehicleUiState.parked()))
        val location = CabinStatusIcons.location(context, Signal.Unavailable)
        val bluetooth = CabinStatusIcons.bluetooth(context, Signal.Fault("hci"))
        bar.setItems(listOfNotNull(location, bluetooth))
        assertEquals(StatusTone.Degraded, bar.itemTone(CabinStatusIconIds.LOCATION))
        assertEquals(StatusTone.Fault, bar.itemTone(CabinStatusIconIds.BLUETOOTH))
        assertEquals(
            "Location in use unavailable",
            bar.findItemView(CabinStatusIconIds.LOCATION)?.contentDescription,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun signalLevelValidatesBars() {
        CabinSignalLevel(bars = 5, max = 4)
    }
}
