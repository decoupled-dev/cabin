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

package dev.decoupled.cabin.foundation.bar

/**
 * Stable keys of the standard system bar elements. OEM overlays and
 * layouts name elements by key, so a key never changes once shipped. An
 * OEM element picks its own key, prefixed with its brand, for example
 * `northwind:drive_modes`; dock slots use [dockSlot].
 */
object CabinBarKeys {
    const val HOME: String = "home"
    const val PASSENGER_HOME: String = "passenger_home"
    const val APP_GRID: String = "app_grid"
    const val ASSISTANT: String = "assistant"
    const val CONTROL_CENTER: String = "control_center"
    const val NOTIFICATIONS: String = "notifications"
    const val SPLIT: String = "split"
    const val USER: String = "user"
    const val VOLUME: String = "volume"

    /** Key of the dock slot holding [id], such as `dock_slot:maps`. */
    @JvmStatic
    fun dockSlot(id: String): String = "$DOCK_SLOT_PREFIX$id"

    /** Prefix shared by every dock slot key. */
    const val DOCK_SLOT_PREFIX: String = "dock_slot:"
}

/** Where an element sits in the bar. */
enum class CabinBarSlot { Start, Center, End }

/**
 * Element order in each slot of the system bar, by key. The host shows
 * an element only when the layout names its key, in the order given; a
 * key with no element is skipped, so one layout serves trims that lack
 * some elements. On Views the layout comes from three string-array
 * resources an RRO can replace; on Compose it is passed in.
 */
data class CabinBarLayout(
    val start: List<String>,
    val center: List<String>,
    val end: List<String>,
) {
    init {
        val all = start + center + end
        require(all.size == all.toSet().size) { "a key may appear only once in a bar layout" }
    }

    /** The keys of [slot], in order. */
    fun keys(slot: CabinBarSlot): List<String> = when (slot) {
        CabinBarSlot.Start -> start
        CabinBarSlot.Center -> center
        CabinBarSlot.End -> end
    }

    /** The slot that names [key], or null when the layout leaves it out. */
    fun slotOf(key: String): CabinBarSlot? = CabinBarSlot.entries.firstOrNull { key in keys(it) }

    companion object {
        /**
         * Cabin's default order: home and the app grid at the start,
         * dock slots and the split control in the center, then the
         * assistant, notifications, control center, volume and the user
         * at the end. Positions never move while driving.
         */
        @JvmField
        val Default: CabinBarLayout = CabinBarLayout(
            start = listOf(CabinBarKeys.HOME, CabinBarKeys.PASSENGER_HOME, CabinBarKeys.APP_GRID),
            center = listOf(CabinBarKeys.SPLIT),
            end = listOf(
                CabinBarKeys.ASSISTANT,
                CabinBarKeys.NOTIFICATIONS,
                CabinBarKeys.CONTROL_CENTER,
                CabinBarKeys.VOLUME,
                CabinBarKeys.USER,
            ),
        )

        /**
         * Builds a layout from resource arrays, dropping blank entries
         * and any repeat of a key already placed (the first one wins), so
         * a careless overlay cannot crash the bar.
         */
        @JvmStatic
        fun fromArrays(start: Array<String>, center: Array<String>, end: Array<String>): CabinBarLayout {
            val seen = mutableSetOf<String>()
            fun clean(keys: Array<String>) = keys.map(String::trim).filter { it.isNotEmpty() && seen.add(it) }
            return CabinBarLayout(clean(start), clean(center), clean(end))
        }
    }
}
