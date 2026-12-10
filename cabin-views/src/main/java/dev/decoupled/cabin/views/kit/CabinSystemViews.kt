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
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

// The platform surfaces below are content only: SystemUI owns their windows
// (type, insets, focus and lifetime) and adds these views to them.

/**
 * System dialog content: the look's scrim with a [CabinDialogView] panel in
 * the middle. Unlike an app dialog, a tap on the scrim and Back both ask to
 * dismiss (the scrim tap is gated `NavigateSimple`). SystemUI puts it in
 * its own dialog window sized to the app area, so it never covers the dock
 * or the climate bar.
 */
class CabinSystemDialogView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val scrim = CabinScrimView(context)
    private var onDismissRequest: (() -> Unit)? = null

    /** The panel; bind it through [bind]. */
    val panel = CabinDialogView(context)

    init {
        isFocusableInTouchMode = true
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val gap = px(CabinKitDimens.gapXl)
        val centered = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        centered.setMargins(gap, gap, gap, gap)
        addView(panel, centered)
    }

    /**
     * Sets the panel and the dismiss request that the scrim and Back send.
     * The actions do not dismiss by themselves.
     */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        confirm: CabinDialogView.Action,
        onDismissRequest: () -> Unit,
        text: CharSequence? = null,
        dismiss: CabinDialogView.Action? = null,
        body: View? = null,
    ) {
        this.onDismissRequest = onDismissRequest
        panel.bind(title, confirm, text, dismiss, body)
        scrim.setOnDismissListener(onDismissRequest)
    }

    /** Uses [host] for the scrim and both actions. */
    fun setCompliance(host: CabinComplianceHost?) {
        scrim.setCompliance(host)
        panel.setCompliance(host)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && onDismissRequest != null) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onDismissRequest?.invoke()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @get:VisibleForTesting
    internal val scrimView: CabinScrimView get() = scrim
}

/**
 * System toast content: the posting app's icon and a message of at most two
 * lines, for the platform `Toast` that SystemUI draws. Read-only (`Glance`)
 * and a polite live region; no actions. SystemUI owns the window, its
 * position above the dock and the timing.
 */
class CabinSystemToastView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val icon = ImageView(context)
    private val message = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = px(CabinKitDimens.touchMin)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        val p = KitPalette(context)
        val info = p.severity(CabinSeverity.Info)
        background = roundRect(info.container, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val gapLg = px(CabinKitDimens.gapLg)
        val gapSm = px(CabinKitDimens.gapSm)
        setPaddingRelative(gapLg, gapSm, gapLg, gapSm)
        val iconSize = px(CabinKitDimens.iconMd)
        val iconParams = LayoutParams(iconSize, iconSize)
        iconParams.marginEnd = px(CabinKitDimens.gapMd)
        icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(icon, iconParams)
        message.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        message.setTextColor(info.content)
        message.maxLines = 2
        message.ellipsize = TextUtils.TruncateAt.END
        message.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(message, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        bind("")
    }

    /** @param appIcon the posting app's icon, or null for none */
    @JvmOverloads
    fun bind(text: CharSequence, appIcon: Drawable? = null) {
        message.text = text
        icon.setImageDrawable(appIcon)
        icon.visibility = if (appIcon == null) GONE else VISIBLE
        contentDescription = text
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(capWidth(widthMeasureSpec, px(CabinKitDimens.TOAST_MAX_WIDTH)), heightMeasureSpec)
    }
}

/**
 * Full-screen user switcher: a grid of profile tiles (the current one
 * marked, the guest entry, and "Add profile" gated `ParkedOnly`), and the
 * transition shown while the platform switches users. Switching is
 * `NavigateSimple`. SystemUI owns the window.
 */
class CabinUserSwitcherView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val chooser = LinearLayout(context)
    private val grid = CabinGridView(context)
    private val transition = LinearLayout(context)
    private val switchingAvatar = CabinProfileAvatarView(context)
    private val switchingText = TextView(context)
    private var host: CabinComplianceHost? = null
    private var last: (() -> Unit)? = null
    private var tileCount = 0

    init {
        val p = KitPalette(context)
        setBackgroundColor(p.look.background)
        val pad = px(CabinKitDimens.gapXl)
        setPadding(pad, pad, pad, pad)
        chooser.orientation = LinearLayout.VERTICAL
        val title = TextView(context).apply {
            text = context.getString(R.string.cabin_views_kit_user_switcher_title)
            typeface = MediumTypeface
            textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
            setTextColor(p.colors.onSurface)
            isAccessibilityHeading = true
        }
        chooser.addView(title)
        val scroll = ScrollView(context)
        scroll.addView(grid)
        val scrollParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        scrollParams.topMargin = px(CabinKitDimens.gapLg)
        chooser.addView(scroll, scrollParams)
        addView(chooser, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        transition.orientation = LinearLayout.VERTICAL
        transition.gravity = Gravity.CENTER_HORIZONTAL
        transition.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        switchingAvatar.sizeDp = CabinKitDimens.AVATAR_LARGE
        transition.addView(switchingAvatar)
        switchingText.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        switchingText.setTextColor(p.colors.onSurface)
        switchingText.gravity = Gravity.CENTER
        val textParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        textParams.topMargin = px(CabinKitDimens.gapLg)
        transition.addView(switchingText, textParams)
        transition.visibility = GONE
        addView(transition, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }

    /** @param columns tiles per row */
    @JvmOverloads
    fun bind(state: CabinProfileSwitcherState, onAction: (CabinProfileAction) -> Unit, columns: Int = DefaultColumns) {
        last = { bind(state, onAction, columns) }
        val tiles = profileTiles(context, state, host, onAction)
        tileCount = tiles.size
        grid.bind(tiles.size, columns) { tiles[it] }
    }

    /**
     * Shows the transition for [profile] in place of the grid, or the grid
     * again for null. The platform calls this when a switch starts and ends.
     */
    fun showSwitching(profile: CabinProfile?) {
        chooser.visibility = if (profile == null) VISIBLE else GONE
        transition.visibility = if (profile == null) GONE else VISIBLE
        if (profile == null) return
        switchingAvatar.bind(profile)
        val name = if (profile.isGuest) context.getString(R.string.cabin_views_kit_profile_guest) else profile.name
        switchingText.text = context.getString(R.string.cabin_views_kit_user_switching, name)
    }

    /** Uses [host] for every tile instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        last?.invoke()
    }

    @get:VisibleForTesting
    internal val tiles: List<View> get() = grid.cells(tileCount)

    @get:VisibleForTesting
    internal val switchingLabel: CharSequence? get() = switchingText.text.takeIf { transition.visibility == VISIBLE }

    private companion object {
        const val DefaultColumns = 4
    }
}
