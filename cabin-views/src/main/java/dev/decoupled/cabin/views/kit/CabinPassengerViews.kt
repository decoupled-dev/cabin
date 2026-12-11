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
import dev.decoupled.cabin.foundation.passenger.CabinZoneDisplay
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Chrome for a passenger or rear display. Kit views in [contentSlot] are
 * gated by the zone's own compliance host (the state the platform reports
 * for this display's occupant zone), not the driver's. While locked by the
 * driver, a lock panel covers the content. The Views twin of the Compose
 * `CabinPassengerScaffold`.
 */
class CabinPassengerScaffoldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val zone = TextView(context)
    private val body = FrameLayout(context)
    private val lockPanel = LinearLayout(context)

    /** Put the passenger content here. */
    val contentSlot = FrameLayout(context)

    init {
        orientation = VERTICAL
        zone.labelStyle()
        addView(zone, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        body.addView(
            contentSlot,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
        lockPanel.orientation = VERTICAL
        lockPanel.gravity = Gravity.CENTER
        lockPanel.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        val icon = ImageView(context)
        val size = px(CabinKitDimens.ICON_LG)
        lockPanel.addView(icon, LayoutParams(size, size))
        lockPanel.addView(
            TextView(context).apply {
                setText(R.string.cabin_views_kit_passenger_locked)
                typeface = MediumTypeface
                textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
            },
        )
        lockPanel.visibility = GONE
        body.addView(
            lockPanel,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT),
        )
        addView(body, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = px(CabinKitDimens.gapMd) })
    }

    /** @param zoneHost the compliance host for this display's occupant zone */
    fun bind(zoneLabel: CharSequence, zoneHost: CabinComplianceHost, locked: Boolean) {
        val p = KitPalette(context)
        zone.text = zoneLabel
        zone.setTextColor(p.look.onSurfaceVariant)
        CabinComplianceHost.install(contentSlot, zoneHost)
        (lockPanel.getChildAt(0) as ImageView).setImageDrawable(context.kitIcon(CabinIcons.Lock, p.colors.onSurface))
        (lockPanel.getChildAt(1) as TextView).setTextColor(p.colors.onSurface)
        lockPanel.visibility = if (locked) VISIBLE else GONE
        contentSlot.visibility = if (locked) INVISIBLE else VISIBLE
        contentSlot.importantForAccessibility =
            if (locked) IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS else IMPORTANT_FOR_ACCESSIBILITY_AUTO
    }

    @get:VisibleForTesting
    internal val lockShown: Boolean get() = lockPanel.visibility == VISIBLE
}

/**
 * The driver's switch per passenger display (`NavigateSimple`). The Views
 * twin of the Compose `CabinDisplayLock`.
 */
class CabinDisplayLockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = VERTICAL
    }

    fun bind(displays: List<CabinZoneDisplay>, onLockChange: (id: String, locked: Boolean) -> Unit) {
        removeAllViews()
        val p = KitPalette(context)
        addView(
            TextView(context).apply {
                labelStyle()
                setText(R.string.cabin_views_kit_display_lock_title)
                setTextColor(p.look.onSurfaceVariant)
            },
        )
        displays.forEach { display ->
            val state = if (display.locked) {
                R.string.cabin_views_kit_display_lock_state_locked
            } else {
                R.string.cabin_views_kit_display_lock_state_unlocked
            }
            val row = CabinSwitchPreferenceView(context)
            row.bind(
                display.label,
                display.locked,
                { onLockChange(display.id, it) },
                CabinInteraction.NavigateSimple,
                summary = context.getString(state),
            )
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    @get:VisibleForTesting
    internal val rows: List<CabinSwitchPreferenceView>
        get() = (0 until childCount).mapNotNull { getChildAt(it) as? CabinSwitchPreferenceView }
}
