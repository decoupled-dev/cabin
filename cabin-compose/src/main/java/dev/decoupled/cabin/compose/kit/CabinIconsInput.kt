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

// Icons for the selection and entry kits, in the same 24 × 24, 2 dp line
// style as CabinIcons.

private val CloseIcon: ImageVector by lazy { CabinIcons.line("Close", "M6 6l12 12M18 6L6 18", width = 2.4f) }
private val SearchIcon: ImageVector by lazy {
    CabinIcons.line("Search", "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM16 16l5 5")
}
private val BackspaceIcon: ImageVector by lazy {
    CabinIcons.line("Backspace", "M9 5h11a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H9l-6-7zM12 9.5l5 5M17 9.5l-5 5")
}
private val ChevronUpIcon: ImageVector by lazy { CabinIcons.line("ChevronUp", "M5 15l7-7 7 7", width = 2.4f) }
private val ChevronDownIcon: ImageVector by lazy { CabinIcons.line("ChevronDown", "M5 9l7 7 7-7", width = 2.4f) }
private val EditIcon: ImageVector by lazy { CabinIcons.line("Edit", "M4 20h4L19 9l-4-4L4 16zM13 7l4 4") }

/** Close or clear: a diagonal cross. */
val CabinIcons.Close: ImageVector get() = CloseIcon

/** Search: a magnifying glass. */
val CabinIcons.Search: ImageVector get() = SearchIcon

/** Delete the last character. */
val CabinIcons.Backspace: ImageVector get() = BackspaceIcon

/** Step to the previous value in a picker. */
val CabinIcons.ChevronUp: ImageVector get() = ChevronUpIcon

/** Step to the next value in a picker. */
val CabinIcons.ChevronDown: ImageVector get() = ChevronDownIcon

/** Edit: a pencil. */
val CabinIcons.Edit: ImageVector get() = EditIcon
