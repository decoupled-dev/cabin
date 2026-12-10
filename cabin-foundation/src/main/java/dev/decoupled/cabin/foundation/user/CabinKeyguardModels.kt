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

/** How the keyguard asks for the credential. */
enum class CabinKeyguardMethod {
    /** Numeric PIN on a keypad; works with touch and rotary. */
    Pin,

    /** A path through a 3 by 3 grid of dots; touch only. */
    Pattern,
}

/**
 * What the keyguard shows. The host keeps the credential itself: the state
 * carries only how much has been entered, never the digits or cells.
 *
 * @param entered digits or pattern cells entered so far
 * @param pinLength the PIN's length when known, so the field shows that many
 *   cells and the host can check on the last digit; null shows a done key
 * @param error the last attempt was wrong
 * @param lockoutSeconds seconds until another attempt is allowed; 0 when not
 *   locked out
 * @param profile whose lock screen this is, or null to hide the header
 */
data class CabinKeyguardState(
    val method: CabinKeyguardMethod = CabinKeyguardMethod.Pin,
    val entered: Int = 0,
    val pinLength: Int? = null,
    val error: Boolean = false,
    val lockoutSeconds: Int = 0,
    val profile: CabinProfile? = null,
) {
    init {
        require(entered >= 0) { "entered must not be negative" }
        require(pinLength == null || pinLength > 0) { "pinLength must be positive" }
        require(lockoutSeconds >= 0) { "lockoutSeconds must not be negative" }
    }

    /** True while attempts are refused. */
    val lockedOut: Boolean get() = lockoutSeconds > 0

    /** Cells the PIN field shows: the known length, or at least four. */
    val pinCells: Int get() = pinLength ?: maxOf(CabinKeyguardMinPinCells, entered)
}

/** Fewest cells the PIN field shows when the length is unknown. */
const val CabinKeyguardMinPinCells: Int = 4

private val Digits = 0..9
private val Cells = 0..8

/** What the driver did on the keyguard. */
sealed interface CabinKeyguardAction {
    /** A PIN digit, 0 to 9. */
    data class Digit(val digit: Int) : CabinKeyguardAction {
        init {
            require(digit in Digits) { "digit must be 0 to 9" }
        }
    }

    /** Removes the last PIN digit. */
    data object Delete : CabinKeyguardAction

    /** Checks the PIN entered so far (the done key). */
    data object Submit : CabinKeyguardAction

    /** A new pattern began; the host clears what it holds. */
    data object PatternStart : CabinKeyguardAction

    /** The pattern passed through [cell], 0 to 8, row by row. */
    data class PatternCell(val cell: Int) : CabinKeyguardAction {
        init {
            require(cell in Cells) { "cell must be 0 to 8" }
        }
    }

    /** The finger lifted; the host checks the pattern. */
    data object PatternDone : CabinKeyguardAction
}
