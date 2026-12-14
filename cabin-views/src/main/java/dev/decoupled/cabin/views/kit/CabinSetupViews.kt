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
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinSetupAction
import dev.decoupled.cabin.foundation.user.CabinSetupStep
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Setup steps with step count and progress, the step's title, a
 * [contentSlot], and Back, Skip and Next (Finish on the last step). Every
 * action is `ParkedOnly` (the platform's NO_SETUP). The Views twin of the
 * Compose `CabinSetupScaffold`.
 */
class CabinSetupScaffoldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val count = TextView(context)
    private val progress = CabinProgressBarView(context)
    private val title = TextView(context)
    private val back = CabinButtonView(context)
    private val skip = CabinButtonView(context)
    private val next = CabinButtonView(context)

    /** Put the step's content here. */
    val contentSlot = FrameLayout(context)

    init {
        orientation = VERTICAL
        count.labelStyle()
        title.typeface = MediumTypeface
        title.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        title.isAccessibilityHeading = true
        listOf(back, skip, next).forEach { it.interaction = CabinInteraction.ParkedOnly }
        next.style = CabinButtonStyle.Filled
        back.setText(R.string.cabin_views_kit_setup_back)
        skip.setText(R.string.cabin_views_kit_setup_skip)
        val gap = px(CabinKitDimens.gapSm)
        val buttons = LinearLayout(context).apply {
            orientation = HORIZONTAL
            addView(back)
            addView(View(context), LayoutParams(0, 0, 1f))
            addView(skip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = gap })
            addView(next)
        }
        val wide = { LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = gap } }
        addView(count, wide())
        addView(progress, wide())
        addView(title, wide())
        addView(contentSlot, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = gap })
        addView(buttons, wide())
    }

    fun bind(steps: List<CabinSetupStep>, currentIndex: Int, onAction: (CabinSetupAction) -> Unit) {
        require(currentIndex in steps.indices) { "currentIndex out of range" }
        val p = KitPalette(context)
        val step = steps[currentIndex]
        val last = currentIndex == steps.lastIndex
        count.text = context.getString(R.string.cabin_views_kit_setup_step, currentIndex + 1, steps.size)
        count.setTextColor(p.look.onSurfaceVariant)
        progress.fraction = (currentIndex + 1) / steps.size.toFloat()
        title.text = step.title
        title.setTextColor(p.colors.onSurface)
        back.visibility = if (currentIndex > 0) VISIBLE else GONE
        skip.visibility = if (step.skippable) VISIBLE else GONE
        next.text = step.nextLabel
            ?: context.getString(if (last) R.string.cabin_views_kit_setup_finish else R.string.cabin_views_kit_setup_next)
        back.setOnClickListener { onAction(CabinSetupAction.Back) }
        skip.setOnClickListener { onAction(CabinSetupAction.Skip) }
        next.setOnClickListener { onAction(CabinSetupAction.Next) }
    }

    @get:VisibleForTesting
    internal val nextButton: CabinButtonView get() = next

    @get:VisibleForTesting
    internal val countText: CharSequence get() = count.text
}
