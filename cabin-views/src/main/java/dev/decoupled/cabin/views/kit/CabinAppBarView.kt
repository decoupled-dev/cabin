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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Screen header for the Views kit: navigation control, title, optional tabs
 * and up to [CabinKitDimens.APP_BAR_MAX_ACTIONS] icon actions, with an
 * optional progress line along the bottom. The Views twin of the Compose
 * `CabinAppBar`; car-ui-lib `ToolbarController` parity for navigation modes,
 * title, tabs, menu items, progress and search mode ([setSearch]).
 *
 * Draws no container; it sits on the screen's backdrop or panel.
 */
class CabinAppBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** Navigation control at the start of the bar. */
    sealed interface Nav {
        /** No control: a top-level screen. */
        data object None : Nav

        /** Back arrow, drawn as a [CabinBackButtonView]. */
        data class Back(val onBack: () -> Unit) : Nav

        /** Close cross, for screens opened as a task. */
        data class Close(val onClose: () -> Unit) : Nav
    }

    /** Icon action at the end of the bar. */
    data class Action(
        @DrawableRes val icon: Int,
        val description: CharSequence,
        val onClick: () -> Unit,
        val interaction: CabinInteraction,
    )

    private val row = LinearLayout(context)
    private val back = CabinBackButtonView(context)
    private val close = CabinIconButtonView(context)
    private val titleView = TextView(context)
    private val tabsSlot = FrameLayout(context)
    private val searchSlot = FrameLayout(context)
    private var hasTabs = false
    private val actionsRow = LinearLayout(context)
    private val progressView = CabinProgressBarView(context)
    private var host: CabinComplianceHost? = null
    private var hostSet = false

    /** Screen title; announced as a heading. */
    var title: CharSequence
        get() = titleView.text
        set(value) {
            titleView.text = value
        }

    /** The navigation control last set. */
    var navigation: Nav = Nav.None
        private set

    init {
        val gapLg = px(CabinKitDimens.gapLg)
        val gapMd = px(CabinKitDimens.gapMd)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(gapLg, 0, gapLg, 0)

        close.interaction = CabinInteraction.NavigateSimple
        close.setIcon(R.drawable.cabin_ic_close, context.getString(R.string.cabin_views_kit_bar_close))

        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        titleView.setTextColor(KitPalette(context).colors.onSurface)
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.isAccessibilityHeading = true

        actionsRow.orientation = LinearLayout.HORIZONTAL
        actionsRow.gravity = Gravity.CENTER_VERTICAL

        fun gapped() = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
            .apply { marginEnd = gapMd }
        row.addView(back, gapped())
        row.addView(close, gapped())
        row.addView(titleView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(tabsSlot, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(searchSlot, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(
            actionsRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        progressView.thicknessDp = CabinKitDimens.appBarProgress
        addView(progressView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))

        setNavigation(Nav.None)
        setTabs(null)
        setSearch(null)
        setProgress(null)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(px(CabinKitDimens.appBar), MeasureSpec.EXACTLY))
    }

    fun setNavigation(nav: Nav) {
        navigation = nav
        back.visibility = if (nav is Nav.Back) VISIBLE else GONE
        close.visibility = if (nav is Nav.Close) VISIBLE else GONE
        back.setOnBackListener((nav as? Nav.Back)?.onBack)
        close.setOnClickListener((nav as? Nav.Close)?.let { c -> View.OnClickListener { c.onClose() } })
    }

    /**
     * Also handle the system back action with the back control; see
     * [CabinBackButtonView.handleSystemBack].
     */
    var handleSystemBack: Boolean
        get() = back.handleSystemBack
        set(value) {
            back.handleSystemBack = value
        }

    /** Icon actions at the end edge; only the first three are shown. */
    fun setActions(actions: List<Action>) {
        actionsRow.removeAllViews()
        actions.take(CabinKitDimens.APP_BAR_MAX_ACTIONS).forEach { action ->
            val button = CabinIconButtonView(context).apply {
                style = CabinButtonStyle.Plain
                interaction = action.interaction
                setIcon(action.icon, action.description)
                setOnClickListener { action.onClick() }
                if (hostSet) setCompliance(host)
            }
            actionsRow.addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
                    .apply { marginStart = px(CabinKitDimens.gapMd) },
            )
        }
    }

    /** Tabs between the title and the actions (often a row of tabs), or null. */
    fun setTabs(tabs: View?) {
        tabsSlot.removeAllViews()
        if (tabs != null) {
            tabsSlot.addView(
                tabs,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER),
            )
        }
        hasTabs = tabs != null
        tabsSlot.visibility = if (hasTabs && !isSearching) VISIBLE else GONE
        // With tabs the title shares the row; without, it takes the free space.
        (titleView.layoutParams as LinearLayout.LayoutParams).apply {
            width = if (tabs == null) 0 else LinearLayout.LayoutParams.WRAP_CONTENT
            weight = if (tabs == null) 1f else 0f
        }
        titleView.requestLayout()
    }

    /**
     * Search mode: [search] (usually a [CabinSearchFieldView]) takes the
     * place of the title and tabs; the navigation control and actions stay.
     * Null leaves search mode. car-ui-lib `Toolbar.State.SEARCH` parity.
     */
    fun setSearch(search: View?) {
        searchSlot.removeAllViews()
        if (search != null) {
            searchSlot.addView(
                search,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL),
            )
        }
        searchSlot.visibility = if (search == null) GONE else VISIBLE
        titleView.visibility = if (search == null) VISIBLE else GONE
        tabsSlot.visibility = if (hasTabs && search == null) VISIBLE else GONE
    }

    /** True while [setSearch] holds a search view. */
    val isSearching: Boolean get() = searchSlot.childCount > 0

    /** 0..1 to show a thin progress line along the bottom, or null to hide it. */
    fun setProgress(progress: Float?) {
        progressView.visibility = if (progress == null) GONE else VISIBLE
        if (progress != null) progressView.fraction = progress
    }

    /** Uses [host] for every control instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        hostSet = true
        back.setCompliance(host)
        close.setCompliance(host)
        for (i in 0 until actionsRow.childCount) (actionsRow.getChildAt(i) as CabinIconButtonView).setCompliance(host)
    }

    @get:VisibleForTesting
    internal val actionButtons: List<CabinIconButtonView>
        get() = (0 until actionsRow.childCount).map { actionsRow.getChildAt(it) as CabinIconButtonView }

    @get:VisibleForTesting
    internal val backButton: CabinBackButtonView get() = back

    @get:VisibleForTesting
    internal val closeButton: CabinIconButtonView get() = close
}
