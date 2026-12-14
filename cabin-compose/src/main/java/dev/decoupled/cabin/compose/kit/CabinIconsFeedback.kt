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

package dev.decoupled.cabin.compose.kit

import androidx.compose.ui.graphics.vector.ImageVector

/** Close / dismiss cross. */
val CabinIcons.Close: ImageVector get() = FeedbackIcons.close

/** Check in a circle: a completed or successful state. */
val CabinIcons.Success: ImageVector get() = FeedbackIcons.success

/** Empty tray: nothing to show yet. */
val CabinIcons.Empty: ImageVector get() = FeedbackIcons.empty

/** Cloud with a slash: no connection. */
val CabinIcons.Offline: ImageVector get() = FeedbackIcons.offline

/** Person outline: no signed-in profile. */
val CabinIcons.SignedOut: ImageVector get() = FeedbackIcons.signedOut

/** Clock: a plan or trial that has ended. */
val CabinIcons.PlanExpired: ImageVector get() = FeedbackIcons.planExpired

/** Shield with a bar: a permission that has not been granted. */
val CabinIcons.NoPermission: ImageVector get() = FeedbackIcons.noPermission

private object FeedbackIcons {
    val close by lazy { CabinIcons.line("Close", "M6 6l12 12M18 6L6 18", width = 2.4f) }
    val success by lazy { CabinIcons.line("Success", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM8 12.5l3 3 5-6") }
    val empty by lazy { CabinIcons.line("Empty", "M4 13l3-8h10l3 8v6H4zM4 13h5a3 3 0 0 0 6 0h5") }
    val offline by lazy {
        CabinIcons.line("Offline", "M7 18a4 4 0 0 1-.5-8A6 6 0 0 1 18 11a3.5 3.5 0 0 1 0 7zM4 4l16 16")
    }
    val signedOut by lazy { CabinIcons.line("SignedOut", "M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4 21a8 8 0 0 1 16 0") }
    val planExpired by lazy { CabinIcons.line("PlanExpired", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 3") }
    val noPermission by lazy {
        CabinIcons.line("NoPermission", "M12 3l8 3v6c0 4.5-3.5 8-8 9-4.5-1-8-4.5-8-9V6zM9 12h6")
    }
}
