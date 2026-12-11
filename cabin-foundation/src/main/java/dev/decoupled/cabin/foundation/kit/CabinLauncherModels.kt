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

import dev.decoupled.cabin.compliance.CabinInteraction

/**
 * An app on the launcher.
 *
 * @param distractionOptimized the app is safe to use while driving; other
 *   apps open as `OpenComplexApp`, so the Restriction Engine greys them out
 *   while moving
 * @param available false greys the app out at all times, for example when
 *   its terms of service are not accepted or it is disabled
 */
data class CabinLauncherApp(
    val id: String,
    val label: String,
    val distractionOptimized: Boolean = true,
    val available: Boolean = true,
) {
    /** The gate opening this app goes through. */
    val interaction: CabinInteraction
        get() = if (distractionOptimized) CabinInteraction.NavigateSimple else CabinInteraction.OpenComplexApp
}

/** A recent task in the switcher. */
data class CabinRecentTask(val id: String, val label: String)

/** What the driver did in the recents switcher. */
sealed interface CabinRecentTaskAction {
    data class Open(val id: String) : CabinRecentTaskAction
    data class Dismiss(val id: String) : CabinRecentTaskAction
}

/**
 * Which side of the car the driver sits on. Driver-side UI mirrors with
 * it, not with the text direction: a right-hand-drive car in an English
 * locale puts the driving zone on the right.
 */
enum class CabinDriverSide { Left, Right }

/**
 * One home-screen widget slot.
 *
 * @param span columns the card takes in the widget host, at least 1
 * @param available false when the providing app is disabled or not
 *   distraction-optimized for the current state; the card says so
 */
data class CabinWidget(
    val id: String,
    val label: String,
    val span: Int = 1,
    val available: Boolean = true,
) {
    init {
        require(span >= 1) { "span must be at least 1" }
    }
}

/** What the driver did in widget edit mode. All are `ParkedOnly`. */
sealed interface CabinWidgetEditAction {
    data class Add(val id: String) : CabinWidgetEditAction
    data class Remove(val id: String) : CabinWidgetEditAction
    data class MoveEarlier(val id: String) : CabinWidgetEditAction
    data object Done : CabinWidgetEditAction
}

/** One wallpaper choice; the host draws its thumbnail. */
data class CabinWallpaper(val id: String, val label: String)
