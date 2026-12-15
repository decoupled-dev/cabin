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

package dev.decoupled.cabin.car

import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the adapters against the device's real car service and vehicle HAL.
 * Skipped on a device without the automotive feature.
 */
@RunWith(AndroidJUnit4::class)
class CabinCarDeviceTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var connection: CabinCarConnection
    private lateinit var car: CarPropertySource

    @Before
    fun connect() {
        assumeTrue(context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE))
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, "android.car.permission.CAR_ENERGY")
        connection = CabinCarConnection(context)
        car = CarPropertySource(connection)
    }

    @After
    fun close() {
        if (::connection.isInitialized) connection.close()
    }

    @Test
    fun displayUnitsReadAsASetting() {
        val distance = CabinCarUnits.current(car, CabinUnitProperty.Distance)
        assertTrue("distance unit is live: $distance", distance is Signal.Value)
        assertNotNull(CabinCarUnits.setting(car, CabinUnitProperty.Distance) { it.name })
    }

    @Test
    fun batteryAndRangeReadLive() {
        val battery = CabinCarEnergy.batteryPercent(car)
        assertTrue("battery is live: $battery", battery is Signal.Value)
        assertTrue((battery as Signal.Value).value in 0..100)
        assertTrue("range is live", CabinCarEnergy.rangeMeters(car) is Signal.Value)
    }

    @Test
    fun deniedClimateNeverReadsAsAValue() {
        // No climate permission: every switch must be unknown, never a fake "off".
        val state = CabinCarClimate.state(car) { "zone $it" }
        listOf(state.acOn, state.fanAuto, state.recirculationOn, state.zonesSynced, state.frontDefrostOn).forEach {
            assertFalse("denied switch read as a value: $it", it is Signal.Value)
        }
        assertFalse(CabinCarClimate.apply(car, car, dev.decoupled.cabin.foundation.hvac.CabinClimateAction.ToggleAc))
    }
}
