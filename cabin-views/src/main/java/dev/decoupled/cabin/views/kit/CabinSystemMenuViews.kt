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
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.controls.CabinPowerOption
import dev.decoupled.cabin.foundation.controls.CabinUpdatePhase
import dev.decoupled.cabin.foundation.controls.CabinUpdateState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Power menu content for SystemUI: one row per option the host offers
 * (turn off screen, restart, power off), each `ParkedOnly`. The host owns
 * the window and performs the option.
 */
class CabinPowerMenuView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = VERTICAL
    }

    fun bind(options: List<CabinPowerOption>, onSelect: (CabinPowerOption) -> Unit) {
        removeAllViews()
        val p = KitPalette(context)
        addView(
            TextView(context).apply {
                labelStyle()
                setText(R.string.cabin_views_kit_power_title)
                setTextColor(p.look.onSurfaceVariant)
            },
        )
        options.forEach { option ->
            val label = context.getString(
                when (option) {
                    CabinPowerOption.ScreenOff -> R.string.cabin_views_kit_power_screen_off
                    CabinPowerOption.Restart -> R.string.cabin_views_kit_power_restart
                    CabinPowerOption.PowerOff -> R.string.cabin_views_kit_power_off
                },
            )
            val row = CabinListItemView(context)
            row.bind(label, onClick = { onSelect(option) }, interaction = CabinInteraction.ParkedOnly)
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    @get:VisibleForTesting
    internal val rows: List<CabinListItemView>
        get() = (0 until childCount).mapNotNull { getChildAt(it) as? CabinListItemView }
}

/**
 * A software update from download to the "what changed" card. The Views
 * twin of the Compose `CabinUpdateProgress`; Install and Try again are
 * `ParkedOnly`.
 */
class CabinUpdateProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val title = TextView(context)
    private val progress = CabinProgressBarView(context)
    private val details = LinearLayout(context)
    private val action = CabinButtonView(context)

    init {
        orientation = VERTICAL
        val pad = px(CabinKitDimens.gapLg)
        setPadding(pad, pad, pad, pad)
        title.typeface = MediumTypeface
        title.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        title.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        details.orientation = VERTICAL
        action.interaction = CabinInteraction.ParkedOnly
        val gap = px(CabinKitDimens.gapSm)
        listOf(title, progress, details, action).forEachIndexed { index, view ->
            val params = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            if (index > 0) params.topMargin = gap
            addView(view, params)
        }
    }

    fun bind(state: CabinUpdateState, onInstall: () -> Unit = {}, onRetry: () -> Unit = {}) {
        val p = KitPalette(context)
        val edge = px(CabinKitDimens.HAIRLINE)
        background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerLargePx, p.colors.outline, edge)
        title.text = context.getString(state.phase.titleRes(), state.versionText)
        title.setTextColor(if (state.phase == CabinUpdatePhase.Failed) p.colors.error else p.colors.onSurface)
        val inProgress = state.phase == CabinUpdatePhase.Downloading || state.phase == CabinUpdatePhase.Installing
        progress.visibility = if (inProgress && state.percent != null) VISIBLE else GONE
        progress.fraction = (state.percent ?: 0) / PercentMax
        details.removeAllViews()
        if (state.phase == CabinUpdatePhase.Done) {
            addList(R.string.cabin_views_kit_update_changes, state.changes, p)
            addList(R.string.cabin_views_kit_update_carried_over, state.carriedOver, p)
        }
        if (state.phase == CabinUpdatePhase.ReadyToInstall) {
            addLine(context.getString(R.string.cabin_views_kit_update_install_note), p)
        }
        action.visibility = when (state.phase) {
            CabinUpdatePhase.ReadyToInstall, CabinUpdatePhase.Failed -> VISIBLE
            else -> GONE
        }
        val installing = state.phase == CabinUpdatePhase.ReadyToInstall
        action.setText(
            if (installing) R.string.cabin_views_kit_update_install else R.string.cabin_views_kit_update_retry,
        )
        action.setOnClickListener { if (installing) onInstall() else onRetry() }
    }

    private fun addList(header: Int, lines: List<String>, p: KitPalette) {
        if (lines.isEmpty()) return
        details.addView(
            TextView(context).apply {
                labelStyle()
                setText(header)
                setTextColor(p.look.onSurfaceVariant)
            },
        )
        lines.forEach { addLine(it, p) }
    }

    private fun addLine(text: CharSequence, p: KitPalette) {
        details.addView(
            TextView(context).apply {
                this.text = text
                textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
                setTextColor(p.colors.onSurface)
            },
        )
    }

    @get:VisibleForTesting
    internal val titleText: CharSequence get() = title.text

    @get:VisibleForTesting
    internal val actionButton: CabinButtonView get() = action
}

private fun CabinUpdatePhase.titleRes(): Int = when (this) {
    CabinUpdatePhase.Downloading -> R.string.cabin_views_kit_update_downloading
    CabinUpdatePhase.ReadyToInstall -> R.string.cabin_views_kit_update_ready
    CabinUpdatePhase.Installing -> R.string.cabin_views_kit_update_installing
    CabinUpdatePhase.Done -> R.string.cabin_views_kit_update_done
    CabinUpdatePhase.Failed -> R.string.cabin_views_kit_update_failed
}

private const val PercentMax = 100f
