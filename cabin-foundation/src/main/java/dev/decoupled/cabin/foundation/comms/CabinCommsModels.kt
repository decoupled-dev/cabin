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

package dev.decoupled.cabin.foundation.comms

import dev.decoupled.cabin.compliance.Signal

/** Where a call is. */
enum class CabinCallStatus {
    /** Incoming, not yet answered. */
    Ringing,

    /** Outgoing, not yet connected. */
    Dialing,
    Active,
    OnHold,
}

/**
 * One phone call, shared by the incoming call alert and the minimized call.
 *
 * @property caller contact name, or the number when there is no contact
 * @property detail a second line such as the number type ("Mobile") or the
 *   number under a contact name; unavailable to show nothing
 * @property elapsedSeconds time since the call connected; shown only while
 *   [status] is [CabinCallStatus.Active]
 */
data class CabinCallState(
    val caller: Signal<String>,
    val status: CabinCallStatus,
    val detail: Signal<String> = Signal.Unavailable,
    val elapsedSeconds: Signal<Long> = Signal.Unavailable,
    val muted: Boolean = false,
)

sealed interface CabinCallAction {
    data object Answer : CabinCallAction
    data object Decline : CabinCallAction
    data object ToggleMute : CabinCallAction
    data object End : CabinCallAction

    /** Open the full in-call screen. */
    data object Open : CabinCallAction
}

/**
 * A new message as a heads-up alert. [preview] shows only while the
 * Restriction Engine allows message text (`NO_TEXT_MESSAGE`, parked only);
 * read aloud and reply by voice stay available.
 *
 * @property source the messaging app's name, or unavailable
 */
data class CabinMessageAlertState(
    val sender: Signal<String>,
    val preview: Signal<String>,
    val source: Signal<String> = Signal.Unavailable,
    val canReadAloud: Boolean = true,
    val canReplyByVoice: Boolean = true,
)

sealed interface CabinMessageAlertAction {
    data object ReadAloud : CabinMessageAlertAction
    data object ReplyByVoice : CabinMessageAlertAction
    data object Dismiss : CabinMessageAlertAction
}

/** Call time as m:ss, or h:mm:ss from an hour; locale-free digits. */
fun cabinFormatCallTime(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / SecondsPerHour
    val m = (s % SecondsPerHour) / SecondsPerMinute
    val sec = s % SecondsPerMinute
    return if (h > 0) "$h:${two(m)}:${two(sec)}" else "$m:${two(sec)}"
}

private fun two(v: Long) = v.toString().padStart(2, '0')

private const val SecondsPerMinute = 60L
private const val SecondsPerHour = 3600L
