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

package dev.decoupled.cabin.foundation.kit

/** One top-level settings page in the menu (Display, Sound, Connections …). */
data class CabinSettingsPage(
    val id: String,
    val title: String,
    val summary: String? = null,
)

/**
 * One settings search hit.
 *
 * @param path where the setting lives, outermost first ("Display",
 *   "Brightness"), so the driver can tell same-named settings apart
 */
data class CabinSettingsSearchResult(
    val id: String,
    val title: String,
    val path: List<String> = emptyList(),
)

/** The seven display-unit vehicle properties (`*_DISPLAY_UNITS`). */
enum class CabinUnitProperty { Distance, Speed, Temperature, FuelVolume, FuelConsumption, TirePressure, EvBattery }

/** One unit choice, such as "km" or "mi". */
data class CabinUnitOption(val id: String, val label: String)

/**
 * One display-unit property with the units the vehicle supports (from
 * the property's config array) and the one in use.
 */
data class CabinUnitSetting(
    val property: CabinUnitProperty,
    val options: List<CabinUnitOption>,
    val selectedId: String?,
)
