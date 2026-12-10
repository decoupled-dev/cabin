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

package dev.decoupled.cabin.foundation.user

/** One user profile (an Android user on the car). */
data class CabinProfile(
    val id: String,
    val name: String,
    val isGuest: Boolean = false,
)

/**
 * Profiles to switch between. The switcher always offers a guest entry
 * (CDD): it switches to the guest profile in [profiles] when there is one,
 * and starts a guest session otherwise.
 *
 * @property canAddProfile shows "Add profile"; adding is setup, so it is
 *   gated as `ParkedOnly` (`NO_SETUP`)
 */
data class CabinProfileSwitcherState(
    val profiles: List<CabinProfile>,
    val currentId: String?,
    val canAddProfile: Boolean = false,
)

sealed interface CabinProfileAction {
    data class Switch(val id: String) : CabinProfileAction
    data object StartGuest : CabinProfileAction
    data object AddProfile : CabinProfileAction
}

/**
 * Up to two initials from [name]: the first letter of the first and last
 * words, uppercased. Works by code point, so letters outside the BMP stay
 * whole. Empty for a blank name.
 */
fun cabinInitials(name: String): String {
    val words = name.trim().split(Whitespace).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    val picks = if (words.size == 1) listOf(words[0]) else listOf(words.first(), words.last())
    return picks.joinToString("") { word ->
        val cp = word.codePointAt(0)
        String(Character.toChars(Character.toUpperCase(cp)))
    }
}

private val Whitespace = Regex("\\s+")
