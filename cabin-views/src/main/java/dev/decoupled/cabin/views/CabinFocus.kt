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

package dev.decoupled.cabin.views

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import androidx.annotation.ColorInt
import dev.decoupled.cabin.tokens.CabinTokens
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes

/**
 * Rotary and D-pad focus helpers shared by the hand-written Cabin Views.
 *
 * - **Focus ring:** a foreground drawable that strokes the theme's
 *   `cabin_colorFocusRing` at the token ring width (`cabin.focus.ring.width`)
 *   only while the view is focused. Nothing is drawn otherwise, so the
 *   resting look does not change.
 * - **Focus order:** explicit `nextFocus*` links so D-pad and rotary
 *   (`FOCUS_FORWARD` / `FOCUS_BACKWARD`) move in reading order, including
 *   between rows whose columns don't line up. Links to a view that can't
 *   take focus (disabled by the Restriction Engine, or gone) are skipped by
 *   the framework, which follows that view's own link onward.
 *
 * This is not car-ui-lib's `FocusArea` / `FocusParkingView`; see
 * `docs/platforms/rotary.md`.
 */
object CabinFocus {

    /** Focus ring width in pixels, from the token. */
    fun ringWidthPx(context: Context): Int =
        maxOf(1, (CabinTokens.Focus.Ring.width.dp * context.resources.displayMetrics.density).toInt())

    /**
     * Focus ring color: the theme's `cabin_colorFocusRing`, or the token
     * default when the host has not applied a Cabin theme yet.
     */
    @ColorInt
    fun ringColor(context: Context): Int =
        try {
            CabinThemeResolver.color(context, CabinThemes.Attr.colorFocusRing)
        } catch (_: IllegalArgumentException) {
            CabinTokens.Color.Semantic.focusRing.argb
        }

    /**
     * Drawable that shows the ring in the focused state and nothing in any
     * other state. Use it as a view's foreground.
     *
     * @param cornerRadiusPx ring corner radius; match the view's shape
     */
    fun ringDrawable(context: Context, cornerRadiusPx: Float): Drawable =
        StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_focused),
                GradientDrawable().apply {
                    setStroke(ringWidthPx(context), ringColor(context))
                    cornerRadius = cornerRadiusPx
                },
            )
        }

    /**
     * Sets [ringDrawable] as [view]'s foreground and turns off the
     * platform's default focus highlight, so focus shows once, in Cabin's
     * color.
     *
     * @param cornerRadiusPx ring corner radius; defaults to the look's
     *   control corner (or the medium corner token without a Cabin theme)
     */
    fun installRing(view: View, cornerRadiusPx: Float = controlCornerPx(view.context)) {
        view.foreground = ringDrawable(view.context, cornerRadiusPx)
        view.defaultFocusHighlightEnabled = false
    }

    /**
     * Links [views] (in reading order) for `FOCUS_FORWARD` / `FOCUS_BACKWARD`,
     * the order a rotary turn follows. Assigns view IDs where missing.
     */
    fun linkForward(views: List<View>) {
        views.forEach(::ensureId)
        views.zipWithNext { a, b -> a.nextFocusForwardId = b.id }
    }

    /**
     * Links one horizontal row for D-pad left / right. [views] are in
     * reading order; with [rtl] the row is laid out right to left, so the
     * next view is to the left.
     */
    fun linkRow(views: List<View>, rtl: Boolean) {
        views.forEach(::ensureId)
        val leftToRight = if (rtl) views.reversed() else views
        leftToRight.zipWithNext { left, right ->
            left.nextFocusRightId = right.id
            right.nextFocusLeftId = left.id
        }
    }

    /**
     * Links a grid: each row left / right ([linkRow]), each column up /
     * down by index, and everything forward in reading order. Rows may be
     * uneven; a column links only where both rows have a view.
     */
    fun linkGrid(rows: List<List<View>>, rtl: Boolean) {
        rows.forEach { linkRow(it, rtl) }
        rows.zipWithNext { upper, lower ->
            for (i in 0 until minOf(upper.size, lower.size)) {
                upper[i].nextFocusDownId = lower[i].id
                lower[i].nextFocusUpId = upper[i].id
            }
        }
        linkForward(rows.flatten())
    }

    private fun controlCornerPx(context: Context): Float =
        try {
            CabinThemeResolver.resolveShape(context).cornerControlPx
        } catch (_: IllegalArgumentException) {
            CabinTokens.Shape.Corner.md.dp * context.resources.displayMetrics.density
        }

    private fun ensureId(view: View) {
        if (view.id == View.NO_ID) view.id = View.generateViewId()
    }
}
