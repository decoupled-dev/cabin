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

package dev.decoupled.cabin.views.bar

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.kit.CabinBadgeView
import dev.decoupled.cabin.views.kit.CabinProfileAvatarView
import dev.decoupled.cabin.views.kit.KitPalette
import dev.decoupled.cabin.views.kit.cabinText
import dev.decoupled.cabin.views.kit.px
import dev.decoupled.cabin.views.kit.setActiveBackground
import dev.decoupled.cabin.tokens.R as TokensR

/** Icon, optional badge and optional label: the view of a bar button element. */
internal class CabinBarButton(context: Context) : LinearLayout(context) {

    private val iconWell = FrameLayout(context)
    private val icon = ImageView(context)
    private val badge = CabinBadgeView(context)
    private val label = TextView(context)
    private var tint = true

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        isFocusable = true
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        val pad = resources.getDimensionPixelSize(TokensR.dimen.cabin_component_system_bar_gap)
        setPadding(pad, pad / 2, pad, pad / 2)
        val iconSize = resources.getDimensionPixelSize(TokensR.dimen.cabin_component_system_bar_iconSize)
        iconWell.addView(icon, FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER))
        iconWell.addView(
            badge,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END,
            ),
        )
        iconWell.clipChildren = false
        badge.visibility = GONE
        badge.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        label.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        label.cabinText(CabinTypeStep.Label)
        label.maxLines = 1
        label.visibility = GONE
        addView(iconWell, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        CabinFocus.installRing(this)
        refresh()
    }

    fun bind(drawable: Drawable?, text: CharSequence?, description: String, tint: Boolean = true) {
        this.tint = tint
        icon.setImageDrawable(drawable)
        label.text = text
        label.visibility = if (text.isNullOrBlank()) GONE else VISIBLE
        contentDescription = description
        refresh()
    }

    fun setBadge(count: Int?) {
        badge.visibility = if (count == null) GONE else VISIBLE
        if (count != null) badge.bind(count)
    }

    override fun setSelected(selected: Boolean) {
        super.setSelected(selected)
        refresh()
    }

    private fun refresh() {
        val p = KitPalette(context)
        val colors = p.active(isSelected, Color.TRANSPARENT, p.colors.onContainer)
        setActiveBackground(colors, p.shape.cornerControlPx)
        if (tint) icon.setColorFilter(colors.content) else icon.clearColorFilter()
        label.setTextColor(colors.content)
    }

    @get:VisibleForTesting
    internal val badgeShown: Boolean get() = badge.visibility == VISIBLE
}

/** Avatar and name: the view of the user element. */
internal class CabinBarUserPanel(context: Context) : LinearLayout(context) {

    private val avatar = CabinProfileAvatarView(context)
    private val name = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isFocusable = true
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        val gap = px(CabinKitDimens.gapSm)
        setPadding(gap, 0, gap, 0)
        avatar.sizeDp = CabinKitDimens.AVATAR_BAR
        name.cabinText(CabinTypeStep.Label)
        // A person's name keeps its own casing; the look's label caps would rewrite it.
        name.isAllCaps = false
        name.maxLines = 1
        name.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(avatar, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = gap })
        addView(name, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        CabinFocus.installRing(this)
        val p = KitPalette(context)
        name.setTextColor(p.colors.onContainer)
        setActiveBackground(p.active(false, Color.TRANSPARENT, p.colors.onContainer), p.shape.cornerControlPx)
    }

    fun bind(profile: CabinProfile) {
        avatar.bind(profile)
        name.text = profile.name
        contentDescription = context.getString(R.string.cabin_views_bar_user, profile.name)
    }

    @get:VisibleForTesting
    internal val nameText: CharSequence get() = name.text
}
