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
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.media.CabinMediaSource
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/**
 * Media source switcher: one pill per source with the current one marked.
 * A source that is not available stays listed but greyed. Switching is
 * `NavigateSimple`. The Views twin of the Compose `CabinSourceSwitcher`.
 */
class CabinSourceSwitcherView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : HorizontalScrollView(context, attrs, defStyleAttr) {

    private val row = LinearLayout(context)
    private var host: CabinComplianceHost? = null
    private var last: (() -> Unit)? = null

    init {
        row.orientation = LinearLayout.HORIZONTAL
        addView(row)
    }

    fun bind(sources: List<CabinMediaSource>, currentId: String?, onSelect: (String) -> Unit) {
        last = { bind(sources, currentId, onSelect) }
        row.removeAllViews()
        sources.forEach { source ->
            val pill = SourcePill(context, source, source.id == currentId)
            pill.gate.setExplicit(host)
            pill.setOnClickListener { if (pill.isActive) onSelect(source.id) }
            val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, px(CabinKitDimens.control))
            if (row.childCount > 0) params.marginStart = px(CabinKitDimens.gapSm)
            row.addView(pill, params)
        }
    }

    /** Uses [host] for every pill instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        last?.invoke()
    }

    @get:VisibleForTesting
    internal val pills: List<View> get() = (0 until row.childCount).map { row.getChildAt(it) }

    private class SourcePill(context: Context, private val source: CabinMediaSource, private val chosen: Boolean) :
        LinearLayout(context) {
        val gate = KitGate(this) { refresh() }
        private val icon = ImageView(context)
        private val label = TextView(context)

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            CabinFocus.installRing(this)
            val pad = px(CabinKitDimens.gapLg)
            setPaddingRelative(pad, 0, pad, 0)
            val size = px(CabinKitDimens.iconMd)
            val iconParams = LayoutParams(size, size)
            iconParams.marginEnd = px(CabinKitDimens.gapSm)
            icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(icon, iconParams)
            label.cabinText(CabinTypeStep.Label)
            label.text = source.label
            label.maxLines = 1
            label.ellipsize = TextUtils.TruncateAt.END
            label.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(label)
            contentDescription = if (source.available) {
                source.label
            } else {
                context.getString(R.string.cabin_views_kit_media_source_unavailable, source.label)
            }
            refresh()
        }

        val isActive: Boolean get() = source.available && gate.allows(CabinInteraction.NavigateSimple)

        override fun performClick(): Boolean = isActive && super.performClick()

        override fun getAccessibilityClassName(): CharSequence = RadioButton::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.isCheckable = true
            info.isChecked = chosen
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            gate.onAttached()
        }

        override fun onDetachedFromWindow() {
            gate.onDetached()
            super.onDetachedFromWindow()
        }

        private fun refresh() {
            @Suppress("SENSELESS_COMPARISON")
            if (gate == null || label == null) return
            val p = KitPalette(context)
            val fill = if (chosen) p.look.primaryContainer else p.look.surfaceContainerHigh
            val content = if (chosen) p.look.onPrimaryContainer else p.colors.onSurface
            val radius = p.shape.cornerControlPx
            background = pressable(roundRect(fill, radius), content, radius)
            label.setTextColor(content)
            icon.setImageDrawable(context.kitIcon(source.kind.iconRes(), content))
            alpha = if (isActive) 1f else CabinKitDimens.DISABLED_ALPHA
            isEnabled = isActive
        }
    }
}

/** Icon for a media source kind. */
@DrawableRes
fun CabinMediaSource.Kind.iconRes(): Int = when (this) {
    CabinMediaSource.Kind.App -> R.drawable.cabin_ic_music
    CabinMediaSource.Kind.Bluetooth -> R.drawable.cabin_ic_bluetooth
    CabinMediaSource.Kind.Radio -> R.drawable.cabin_ic_signal
    CabinMediaSource.Kind.Usb -> R.drawable.cabin_ic_source
}
