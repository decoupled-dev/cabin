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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout

/** Pixels for [dp] in [context]. */
internal fun Context.px(dp: Number): Int = (dp.toFloat() * resources.displayMetrics.density).toInt()

/**
 * A vertical stack of [children] with [gapDp] between them: the Views twin of
 * the Column most specimens use. Children keep their own layout params when
 * they have them; otherwise they fill the width and wrap their height.
 */
internal fun Context.kitColumn(vararg children: View, gapDp: Int = 16): LinearLayout = kitStack(LinearLayout.VERTICAL, children, gapDp)

/** A horizontal stack of [children] with [gapDp] between them; children wrap. */
internal fun Context.kitRow(vararg children: View, gapDp: Int = 16): LinearLayout = kitStack(LinearLayout.HORIZONTAL, children, gapDp)

private fun Context.kitStack(orientation: Int, children: Array<out View>, gapDp: Int): LinearLayout =
    LinearLayout(this).apply {
        this.orientation = orientation
        children.forEachIndexed { i, child ->
            val lp = (child.layoutParams as? LinearLayout.LayoutParams) ?: if (orientation == LinearLayout.VERTICAL) {
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            } else {
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            }
            if (i > 0) {
                if (orientation == LinearLayout.VERTICAL) lp.topMargin = px(gapDp) else lp.marginStart = px(gapDp)
            }
            addView(child, lp)
        }
    }

/** [view] with fixed layout params of [widthDp] by [heightDp] (null wraps). */
internal fun <T : View> Context.sized(view: T, widthDp: Int?, heightDp: Int? = null): T = view.apply {
    layoutParams = LinearLayout.LayoutParams(
        widthDp?.let { px(it) } ?: ViewGroup.LayoutParams.WRAP_CONTENT,
        heightDp?.let { px(it) } ?: ViewGroup.LayoutParams.WRAP_CONTENT,
    )
}
