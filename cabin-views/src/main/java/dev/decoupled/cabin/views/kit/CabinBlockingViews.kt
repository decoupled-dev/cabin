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
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Blocking screen shown over an app that is not distraction-optimized
 * while driving: a short notice that the app waits for parked, an optional
 * exit, and [controlsSlot] along the bottom that keeps media and call
 * controls reachable (add a [CabinMiniPlayerView] or
 * [CabinMinimizedCallView]). The host decides when to show it. The notice
 * is read-only (`Glance`); the exit is `NavigateSimple`. The Views twin of
 * the Compose `CabinBlockingScreen`.
 */
class CabinBlockingScreenView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val notice = object : LinearLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(capWidth(widthMeasureSpec, px(CabinKitDimens.STATE_MAX_WIDTH)), heightMeasureSpec)
        }
    }
    private val body = TextView(context)
    private val exit = CabinButtonView(context)

    /** Holds media or call controls; empty by default. */
    val controlsSlot = FrameLayout(context)

    init {
        orientation = VERTICAL
        val p = KitPalette(context)
        setBackgroundColor(p.look.background)
        val pad = px(CabinKitDimens.gapXl)
        setPadding(pad, pad, pad, pad)
        notice.orientation = VERTICAL
        notice.gravity = Gravity.CENTER_HORIZONTAL
        notice.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        val edge = px(CabinKitDimens.ICON_LG * 2)
        val icon = ImageView(context).apply {
            setImageDrawable(context.kitIcon(R.drawable.cabin_ic_car, p.look.onSurfaceVariant))
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        notice.addView(icon, LayoutParams(edge, edge))
        val title = TextView(context).apply {
            text = context.getString(R.string.cabin_views_kit_blocking_title)
            typeface = MediumTypeface
            textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
            setTextColor(p.colors.onSurface)
            gravity = Gravity.CENTER
            isAccessibilityHeading = true
        }
        body.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        body.setTextColor(p.look.onSurfaceVariant)
        body.gravity = Gravity.CENTER
        exit.interaction = CabinInteraction.NavigateSimple
        exit.text = context.getString(R.string.cabin_views_kit_blocking_exit)
        val gap = px(CabinKitDimens.gapLg)
        listOf(title, body, exit).forEach {
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            params.topMargin = gap
            notice.addView(it, params)
        }
        val center = FrameLayout(context)
        val centered = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        )
        center.addView(notice, centered)
        addView(center, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        addView(controlsSlot, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        bind()
    }

    /**
     * @param appName the blocked app's name, or null for a generic notice
     * @param onExit leaves the app, or null for no exit button
     */
    @JvmOverloads
    fun bind(appName: CharSequence? = null, onExit: (() -> Unit)? = null) {
        body.text = if (appName != null) {
            context.getString(R.string.cabin_views_kit_blocking_body_app, appName)
        } else {
            context.getString(R.string.cabin_views_kit_blocking_body)
        }
        exit.visibility = if (onExit == null) GONE else VISIBLE
        exit.setOnClickListener { onExit?.invoke() }
    }

    /** Uses [host] for the exit button instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = exit.setCompliance(host)

    @get:VisibleForTesting
    internal val bodyText: CharSequence get() = body.text

    @get:VisibleForTesting
    internal val exitButton: CabinButtonView get() = exit
}
