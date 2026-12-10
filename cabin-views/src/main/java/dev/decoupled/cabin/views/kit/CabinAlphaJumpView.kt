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

package dev.decoupled.cabin.views.kit

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinAlphaBucket
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Alphabet jump for a long sorted list: a grid of the letters the list
 * holds, from `cabinAlphaBuckets`. Choosing one calls the jump listener with
 * the first row for that letter; pass it to [CabinPagedListView.jumpTo].
 * The Views twin of the Compose `CabinAlphaJump`; car-ui-lib alpha jump
 * parity. Each letter is gated by the interaction given to [bind].
 */
class CabinAlphaJumpView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val grid = CabinGridView(context)
    private var host: CabinComplianceHost? = null
    private var hostSet = false

    init {
        addView(grid, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    /**
     * @param onJump called with the first row index of the chosen letter
     * @param interaction what jumping does, for the Restriction Engine
     * @param columns letters per row; at least 1
     */
    @JvmOverloads
    fun bind(
        buckets: List<CabinAlphaBucket>,
        onJump: (index: Int) -> Unit,
        interaction: CabinInteraction = CabinInteraction.NavigateSimple,
        columns: Int = CabinKitDimens.ALPHA_JUMP_COLUMNS,
    ) {
        grid.bind(buckets.size, columns) { index ->
            val bucket = buckets[index]
            CabinButtonView(context).apply {
                style = CabinButtonStyle.Plain
                this.interaction = interaction
                text = bucket.label
                textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
                setPadding(0, 0, 0, 0)
                setOnClickListener { onJump(bucket.firstIndex) }
                if (hostSet) setCompliance(host)
            }
        }
        letterCount = buckets.size
    }

    private var letterCount = 0

    /** Uses [host] for every letter instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        hostSet = true
        letters.forEach { it.setCompliance(host) }
    }

    /** The letter buttons, in order. */
    @get:VisibleForTesting
    internal val letters: List<CabinButtonView>
        get() = grid.cells(letterCount).map { it as CabinButtonView }
}
