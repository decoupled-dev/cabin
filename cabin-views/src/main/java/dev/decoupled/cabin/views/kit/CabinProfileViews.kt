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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.foundation.user.cabinInitials
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Profile avatar: initials in a circle, or the person icon for a guest.
 * Decorative. The Views twin of the Compose `CabinProfileAvatar`.
 */
class CabinProfileAvatarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val initials = TextView(context)
    private val icon = ImageView(context)

    /** Edge in dp. */
    var sizeDp: Float = CabinKitDimens.AVATAR
        set(value) {
            field = value
            requestLayout()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val p = KitPalette(context)
        initials.typeface = MediumTypeface
        initials.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        initials.setTextColor(p.look.onPrimaryContainer)
        icon.setImageDrawable(context.kitIcon(R.drawable.cabin_ic_person, p.look.onPrimaryContainer))
        addView(initials, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        bind(null)
    }

    fun bind(profile: CabinProfile?) {
        val text = profile?.takeUnless { it.isGuest }?.let { cabinInitials(it.name) }.orEmpty()
        initials.text = text
        initials.visibility = if (text.isEmpty()) GONE else VISIBLE
        icon.visibility = if (text.isEmpty()) VISIBLE else GONE
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val edge = px(sizeDp)
        val half = MeasureSpec.makeMeasureSpec(edge / 2, MeasureSpec.EXACTLY)
        icon.layoutParams = (icon.layoutParams as LayoutParams).apply {
            width = edge / 2
            height = edge / 2
        }
        background = roundRect(KitPalette(context).look.primaryContainer, edge / 2f)
        val exact = MeasureSpec.makeMeasureSpec(edge, MeasureSpec.EXACTLY)
        super.onMeasure(exact, exact)
        icon.measure(half, half)
    }

    @get:VisibleForTesting
    internal val initialsText: CharSequence get() = initials.text
}

/**
 * Current profile: avatar, name and an optional second line. Read-only
 * (`Glance`). The Views twin of the Compose `CabinProfileCard`.
 */
class CabinProfileCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val avatar = CabinProfileAvatarView(context)
    private val name = TextView(context)
    private val subtitle = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        val p = KitPalette(context)
        addView(avatar)
        val texts = LinearLayout(context).apply { orientation = VERTICAL }
        name.typeface = MediumTypeface
        name.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        name.setTextColor(p.colors.onSurface)
        subtitle.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        subtitle.setTextColor(p.look.onSurfaceVariant)
        listOf(name, subtitle).forEach {
            it.maxLines = 1
            it.ellipsize = TextUtils.TruncateAt.END
            it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            texts.addView(it)
        }
        addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = px(CabinKitDimens.gapMd) })
    }

    @JvmOverloads
    fun bind(profile: CabinProfile, subtitle: CharSequence? = null) {
        avatar.bind(profile)
        name.text = if (profile.isGuest) context.getString(R.string.cabin_views_kit_profile_guest) else profile.name
        this.subtitle.text = subtitle
        this.subtitle.visibility = if (subtitle == null) GONE else VISIBLE
        contentDescription = listOfNotNull(name.text, subtitle).joinToString(", ")
    }
}

/**
 * Profile switcher: one tile per profile with the current one marked, then
 * the guest entry the CDD requires, then "Add profile" when allowed.
 * Switching is `NavigateSimple`; adding is setup, gated `ParkedOnly`. The
 * Views twin of the Compose `CabinProfileSwitcher`.
 */
class CabinProfileSwitcherView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : HorizontalScrollView(context, attrs, defStyleAttr) {

    private val row = LinearLayout(context)
    private var host: CabinComplianceHost? = null
    private var last: (() -> Unit)? = null

    init {
        isFillViewport = false
        row.orientation = LinearLayout.HORIZONTAL
        addView(row)
    }

    fun bind(state: CabinProfileSwitcherState, onAction: (CabinProfileAction) -> Unit) {
        last = { bind(state, onAction) }
        row.removeAllViews()
        profileTiles(context, state, host, onAction).forEach { tile ->
            val params = LinearLayout.LayoutParams(px(TileWidth), LinearLayout.LayoutParams.WRAP_CONTENT)
            if (row.childCount > 0) params.marginStart = px(CabinKitDimens.gapLg)
            row.addView(tile, params)
        }
    }

    /** Uses [host] for every tile instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        last?.invoke()
    }

    @get:VisibleForTesting
    internal val tiles: List<View> get() = (0 until row.childCount).map { row.getChildAt(it) }

    internal class ProfileTile(
        context: Context,
        label: String,
        private val chosen: Boolean,
        private val interaction: CabinInteraction,
        profile: CabinProfile?,
    ) : LinearLayout(context) {
        val gate = KitGate(this) { refresh() }
        private val text = TextView(context)

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isClickable = true
            isFocusable = true
            CabinFocus.installRing(this)
            val pad = px(CabinKitDimens.gapMd)
            setPadding(pad, pad, pad, pad)
            val p = KitPalette(context)
            if (profile != null) {
                val avatar = CabinProfileAvatarView(context)
                avatar.sizeDp = CabinKitDimens.AVATAR_LARGE
                avatar.bind(profile)
                addView(avatar)
            } else {
                val edge = px(CabinKitDimens.AVATAR_LARGE)
                val well = FrameLayout(context).apply {
                    val stroke = px(CabinKitDimens.OUTLINE_STROKE)
                    // cabin-rules: allow CR010 — the add-profile well is an outline affordance, not the look's edge.
                    background = roundRect(android.graphics.Color.TRANSPARENT, edge / 2f, p.colors.outline, stroke)
                    val icon = ImageView(context).apply {
                        setImageDrawable(context.kitIcon(R.drawable.cabin_ic_person_add, p.colors.onSurface))
                    }
                    addView(icon, LayoutParams(edge / 2, edge / 2, Gravity.CENTER))
                    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                }
                addView(well, LayoutParams(edge, edge))
            }
            text.text = label
            text.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
            text.setTextColor(p.colors.onSurface)
            text.maxLines = 1
            text.ellipsize = TextUtils.TruncateAt.END
            text.gravity = Gravity.CENTER
            text.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            val textParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            textParams.topMargin = px(CabinKitDimens.gapSm)
            addView(text, textParams)
            contentDescription = if (chosen) context.getString(R.string.cabin_views_kit_profile_current, label) else label
            refresh()
        }

        val isActive: Boolean get() = gate.allows(interaction)

        override fun performClick(): Boolean = isActive && super.performClick()

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.isSelected = chosen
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
            if (gate == null || text == null) return
            val p = KitPalette(context)
            val stroke = if (chosen) p.colors.primary else null
            val radius = p.shape.cornerLargePx
            background = pressable(
                roundRect(android.graphics.Color.TRANSPARENT, radius, stroke, px(CabinKitDimens.OUTLINE_STROKE)),
                p.colors.onSurface,
                radius,
            )
            alpha = if (isActive) 1f else CabinKitDimens.DISABLED_ALPHA
            isEnabled = isActive
        }
    }
}

/**
 * One tile per profile with the current one marked, then the guest entry,
 * then "Add profile" when allowed; shared by the switcher and the
 * full-screen user switcher.
 */
internal fun profileTiles(
    context: Context,
    state: CabinProfileSwitcherState,
    host: CabinComplianceHost?,
    onAction: (CabinProfileAction) -> Unit,
): List<View> {
    val tiles = mutableListOf<View>()
    fun add(
        label: String,
        selected: Boolean,
        interaction: CabinInteraction,
        profile: CabinProfile?,
        onClick: () -> Unit,
    ) {
        val tile = CabinProfileSwitcherView.ProfileTile(context, label, selected, interaction, profile)
        tile.gate.setExplicit(host)
        tile.setOnClickListener { if (tile.isActive) onClick() }
        tiles += tile
    }
    val guest = state.profiles.firstOrNull { it.isGuest }
    state.profiles.filterNot { it.isGuest }.forEach { profile ->
        add(profile.name, profile.id == state.currentId, CabinInteraction.NavigateSimple, profile) {
            onAction(CabinProfileAction.Switch(profile.id))
        }
    }
    add(
        context.getString(R.string.cabin_views_kit_profile_guest),
        guest != null && guest.id == state.currentId,
        CabinInteraction.NavigateSimple,
        guest ?: CabinProfile("", "", isGuest = true),
    ) { onAction(guest?.let { CabinProfileAction.Switch(it.id) } ?: CabinProfileAction.StartGuest) }
    if (state.canAddProfile) {
        add(context.getString(R.string.cabin_views_kit_profile_add), false, CabinInteraction.ParkedOnly, null) {
            onAction(CabinProfileAction.AddProfile)
        }
    }
    return tiles
}

/** Switcher tile width: the large avatar plus padding, as in the Compose kit. */
private val TileWidth = CabinKitDimens.AVATAR_LARGE + CabinKitDimens.gapMd * 2 + CabinKitDimens.gapXl
