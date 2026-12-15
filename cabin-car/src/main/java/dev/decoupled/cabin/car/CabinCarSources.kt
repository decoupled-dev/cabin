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

import android.car.Car
import android.car.CarOccupantZoneManager
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.car.media.CarAudioManager
import android.content.Context
import android.os.SystemClock
import dev.decoupled.cabin.compliance.Signal

/**
 * The connection to the car service that the sources share. Compiled
 * against the optional `android.car` library, which Cabin does not
 * package: only construct it where `PackageManager.FEATURE_AUTOMOTIVE` is
 * present. Without a car service every source reports
 * [Signal.Unavailable]. Close it when the host goes away.
 */
class CabinCarConnection(context: Context) : AutoCloseable {

    private val car: Car? = runCatching { Car.createCar(context.applicationContext) }.getOrNull()

    /** Whether the car service answered. */
    val isConnected: Boolean get() = car?.isConnected == true

    internal fun manager(name: String): Any? = runCatching { car?.getCarManager(name) }.getOrNull()

    override fun close() {
        runCatching { car?.disconnect() }
    }
}

/**
 * [CabinPropertyReader] and [CabinPropertyWriter] over `CarPropertyManager`.
 * Unsupported properties read as [Signal.Unavailable], missing permissions
 * as a [CarPropertySignals.FAULT_PERMISSION] fault, and service errors as
 * a fault; nothing throws.
 */
class CarPropertySource(connection: CabinCarConnection) : CabinPropertyReader, CabinPropertyWriter {

    private val manager = connection.manager(Car.PROPERTY_SERVICE) as? CarPropertyManager

    override fun read(propertyId: Int, areaId: Int): Signal<Any> {
        val m = manager
        if (m == null || !supports(propertyId)) return Signal.Unavailable
        return try {
            m.getProperty<Any>(propertyId, areaId)?.let(::toSignal) ?: Signal.Unavailable
        } catch (_: SecurityException) {
            Signal.Fault(CarPropertySignals.FAULT_PERMISSION)
        } catch (_: IllegalArgumentException) {
            // The area or property is not supported after all.
            Signal.Unavailable
        } catch (_: IllegalStateException) {
            // PropertyNotAvailableException and its kin: not available now.
            Signal.Unavailable
        } catch (@Suppress("TooGenericExceptionCaught") _: RuntimeException) {
            // CarInternalErrorException and service failures.
            Signal.Fault(CarPropertySignals.FAULT_READ)
        }
    }

    override fun areaIds(propertyId: Int): IntArray = config(propertyId)?.areaIds ?: IntArray(0)

    override fun configArray(propertyId: Int): List<Int> = config(propertyId)?.configArray.orEmpty()

    override fun minValue(propertyId: Int, areaId: Int): Number? =
        runCatching { config(propertyId)?.getMinValue(areaId) as? Number }.getOrNull()

    override fun maxValue(propertyId: Int, areaId: Int): Number? =
        runCatching { config(propertyId)?.getMaxValue(areaId) as? Number }.getOrNull()

    override fun write(propertyId: Int, areaId: Int, value: Any): Boolean {
        val m = manager ?: return false
        return runCatching {
            when (value) {
                is Boolean -> m.setBooleanProperty(propertyId, areaId, value)
                is Int -> m.setIntProperty(propertyId, areaId, value)
                is Float -> m.setFloatProperty(propertyId, areaId, value)
                else -> return false
            }
        }.isSuccess
    }

    /**
     * Calls [onChange] with the property ID whenever one of [propertyIds]
     * changes or reports an error, until the handle is closed. Builders
     * then read the state again. Unsupported IDs are skipped.
     */
    fun observe(propertyIds: Collection<Int>, onChange: (propertyId: Int) -> Unit): AutoCloseable {
        val m = manager ?: return AutoCloseable {}
        val callback = object : CarPropertyManager.CarPropertyEventCallback {
            override fun onChangeEvent(value: CarPropertyValue<*>) = onChange(value.propertyId)
            override fun onErrorEvent(propertyId: Int, areaId: Int) = onChange(propertyId)
        }
        propertyIds.filter(::supports).forEach {
            runCatching { m.registerCallback(callback, it, CarPropertyManager.SENSOR_RATE_ONCHANGE) }
        }
        return AutoCloseable { runCatching { m.unregisterCallback(callback) } }
    }

    private fun config(propertyId: Int) = runCatching { manager?.getCarPropertyConfig(propertyId) }.getOrNull()

    private fun toSignal(value: CarPropertyValue<Any>): Signal<Any> = CarPropertySignals.toSignal(
        value.status,
        value.value,
        value.timestamp,
        SystemClock.elapsedRealtimeNanos(),
        System.currentTimeMillis(),
    )
}

/**
 * The vehicle's occupant zones, reported again when the zone
 * configuration changes. Close it when the host goes away.
 */
class CarOccupantZoneSource(
    connection: CabinCarConnection,
    private val onChange: (List<CabinCarOccupant>) -> Unit,
) : AutoCloseable {

    private val manager = connection.manager(Car.CAR_OCCUPANT_ZONE_SERVICE) as? CarOccupantZoneManager
    private val listener = CarOccupantZoneManager.OccupantZoneConfigChangeListener { onChange(current) }

    /** The zones now; empty without a car service. */
    val current: List<CabinCarOccupant>
        get() = runCatching { manager?.allOccupantZones }.getOrNull().orEmpty().map {
            CabinCarOccupant(it.zoneId, CabinCarOccupants.zoneOf(it.occupantType, it.seat), it.seat)
        }

    init {
        runCatching { manager?.registerOccupantZoneConfigChangeListener(listener) }
        onChange(current)
    }

    override fun close() {
        runCatching { manager?.unregisterOccupantZoneConfigChangeListener(listener) }
    }
}

/**
 * Tells the host when a volume group's level or mute changed, so it can
 * read the group again and rebuild its rows with [CabinCarAudio.group].
 * Close it when the host goes away.
 */
class CarVolumeEvents(
    connection: CabinCarConnection,
    private val onChange: (groupId: Int) -> Unit,
) : AutoCloseable {

    private val manager = connection.manager(Car.AUDIO_SERVICE) as? CarAudioManager
    private val callback = object : CarAudioManager.CarVolumeCallback() {
        override fun onGroupVolumeChanged(zoneId: Int, groupId: Int, flags: Int) = onChange(groupId)
        override fun onGroupMuteChanged(zoneId: Int, groupId: Int, flags: Int) = onChange(groupId)
    }

    init {
        runCatching { manager?.registerCarVolumeCallback(callback) }
    }

    override fun close() {
        runCatching { manager?.unregisterCarVolumeCallback(callback) }
    }
}
