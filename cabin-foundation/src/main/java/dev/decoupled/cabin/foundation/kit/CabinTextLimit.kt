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

/**
 * [text] cut to at most [max] characters, ending in an ellipsis when cut;
 * unchanged when [max] is null. Both kits apply it to the text the
 * Restriction Engine limits under `LIMIT_STRING_LENGTH`.
 */
fun cabinLimitText(text: CharSequence, max: Int?): CharSequence {
    if (max == null || text.length <= max) return text
    if (max <= 0) return ""
    var end = max - 1
    // Do not split a surrogate pair.
    if (end > 0 && Character.isHighSurrogate(text[end - 1])) end--
    return text.subSequence(0, end).toString() + Ellipsis
}

private const val Ellipsis = "…"
