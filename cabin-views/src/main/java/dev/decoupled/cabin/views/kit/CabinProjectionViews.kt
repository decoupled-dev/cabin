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
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.comms.CabinProjectionAction
import dev.decoupled.cabin.foundation.comms.CabinProjectionState
import dev.decoupled.cabin.foundation.comms.CabinProjectionStatus
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Phone projection as a card, so native climate and status stay visible
 * around it. While connected it shows [surfaceSlot] (the host's projected
 * view) and opens full screen on tap (`NavigateSimple`); otherwise it says
 * what is happening and, after a drop or failure, offers Reconnect. The
 * Views twin of the Compose `CabinProjectionCard`.
 */
class CabinProjectionCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val card = CabinCardView(context)
    private val title = TextView(context)
    private val status = TextView(context)

    /** Holds the projected view while connected. */
    val surfaceSlot = FrameLayout(context)

    /** Shown after a drop or a failure. */
    val reconnect = CabinButtonView(context)

    init {
        val p = KitPalette(context)
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val icon = ImageView(context)
        icon.setImageDrawable(context.kitIcon(R.drawable.cabin_ic_phone, p.colors.onSurface))
        icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        val iconEdge = px(CabinKitDimens.iconMd)
        header.addView(
            icon,
            LinearLayout.LayoutParams(iconEdge, iconEdge).apply { marginEnd = px(CabinKitDimens.gapSm) },
        )
        title.typeface = MediumTypeface
        title.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        title.setTextColor(p.colors.onSurface)
        title.maxLines = 1
        title.ellipsize = TextUtils.TruncateAt.END
        header.addView(title)
        status.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        status.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        reconnect.text = context.getString(R.string.cabin_views_kit_projection_reconnect)
        reconnect.interaction = CabinInteraction.NavigateSimple
        val gap = px(CabinKitDimens.gapMd)
        column.addView(header)
        listOf(surfaceSlot, status, reconnect).forEach { view ->
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            params.topMargin = gap
            if (view === surfaceSlot) params.width = LinearLayout.LayoutParams.MATCH_PARENT
            column.addView(view, params)
        }
        card.addView(column)
        addView(card)
    }

    fun bind(state: CabinProjectionState, onAction: (CabinProjectionAction) -> Unit) {
        val p = KitPalette(context)
        val connected = state.status == CabinProjectionStatus.Connected
        title.text = if (connected) {
            context.getString(R.string.cabin_views_kit_projection_open, state.serviceName)
        } else {
            state.serviceName
        }
        card.bind(
            if (connected) ({ onAction(CabinProjectionAction.Open) }) else null,
            if (connected) CabinInteraction.NavigateSimple else null,
        )
        surfaceSlot.visibility = if (connected) VISIBLE else GONE
        status.visibility = if (connected) GONE else VISIBLE
        status.text = context.getString(
            when (state.status) {
                CabinProjectionStatus.Connecting -> R.string.cabin_views_kit_projection_connecting
                CabinProjectionStatus.Failed -> R.string.cabin_views_kit_projection_failed
                else -> R.string.cabin_views_kit_projection_disconnected
            },
            state.deviceName,
        )
        status.setTextColor(
            if (state.status == CabinProjectionStatus.Failed) p.colors.error else p.look.onSurfaceVariant,
        )
        val canRetry = state.status == CabinProjectionStatus.Disconnected || state.status == CabinProjectionStatus.Failed
        reconnect.visibility = if (canRetry) VISIBLE else GONE
        reconnect.setOnClickListener { onAction(CabinProjectionAction.Reconnect) }
    }

    /** The card itself, for click and focus. */
    val cardView: CabinCardView get() = card
}
