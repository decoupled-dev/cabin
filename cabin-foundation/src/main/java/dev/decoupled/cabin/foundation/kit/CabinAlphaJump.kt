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

/** One alphabet-jump target: the letter shown and the first row that starts with it. */
data class CabinAlphaBucket(val label: String, val firstIndex: Int)

/**
 * Buckets for an alphabet jump over [labels], which should already be
 * sorted. Each row goes in the bucket of its first letter, upper-cased
 * without locale rules; rows that start with anything else go in "#".
 * Buckets keep the order in which they first appear, so the jump grid
 * matches the list. car-ui-lib `AlphaJumpBucketer` parity.
 */
fun cabinAlphaBuckets(labels: List<CharSequence>): List<CabinAlphaBucket> {
    val seen = LinkedHashMap<String, Int>()
    labels.forEachIndexed { index, label ->
        seen.getOrPut(bucketOf(label)) { index }
    }
    return seen.map { (label, first) -> CabinAlphaBucket(label, first) }
}

private fun bucketOf(label: CharSequence): String {
    val text = label.trimStart()
    if (text.isEmpty()) return OtherBucket
    val codePoint = Character.codePointAt(text, 0)
    return if (Character.isLetter(codePoint)) {
        String(Character.toChars(Character.toUpperCase(codePoint)))
    } else {
        OtherBucket
    }
}

private const val OtherBucket = "#"
