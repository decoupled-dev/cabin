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

package dev.decoupled.cabin.foundation.notification

/** What a notification button does, for its icon. */
enum class CabinNotificationButtonKind {
    Default,

    /** Play, for car-extended notifications (CDD 3.8.3). */
    Play,

    /** Mute, for car-extended notifications (CDD 3.8.3). */
    Mute,
}

/** One notification action button. */
data class CabinNotificationButton(
    val id: String,
    val label: String,
    val kind: CabinNotificationButtonKind = CabinNotificationButtonKind.Default,
)

/**
 * One notification, as the card, heads-up and center show it.
 *
 * @property key stable id, echoed in every [CabinNotificationAction]
 * @property isMessage true when [text] is message content: it then shows
 *   only while the Restriction Engine allows message text (`NO_TEXT_MESSAGE`,
 *   parked only)
 */
data class CabinNotification(
    val key: String,
    val appName: String,
    val title: String,
    val text: String? = null,
    val isMessage: Boolean = false,
    val buttons: List<CabinNotificationButton> = emptyList(),
    val dismissible: Boolean = true,
)

sealed interface CabinNotificationAction {
    /** Tap on the notification body. */
    data class Open(val key: String) : CabinNotificationAction
    data class Dismiss(val key: String) : CabinNotificationAction
    data class Button(val key: String, val buttonId: String) : CabinNotificationAction

    /** From the notification center header. */
    data object ClearAll : CabinNotificationAction
}

/** Most buttons a heads-up notification shows. */
const val CabinHeadsUpMaxButtons: Int = 2
