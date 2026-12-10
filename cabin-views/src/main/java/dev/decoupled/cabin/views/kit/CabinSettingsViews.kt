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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinSettingsPage

/**
 * Settings scaffold: the page menu and the open page. Wide (at least
 * [CabinKitDimens.SETTINGS_TWO_PANE_MIN] dp) it shows both side by side;
 * narrow it shows the menu until a page is open, then [detailSlot] alone
 * (the host's app bar carries the back button). Opening a page is
 * `NavigateSimple`. The Views twin of the Compose `CabinSettingsScaffold`.
 */
class CabinSettingsScaffoldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val menuScroll = ScrollView(context)
    private val menu = LinearLayout(context)
    private var selectedId: String? = null
    private var twoPane = true

    /** Holds the open page; the host swaps its content on selection. */
    val detailSlot = FrameLayout(context)

    init {
        orientation = HORIZONTAL
        menu.orientation = VERTICAL
        menuScroll.addView(menu)
        addView(menuScroll, LayoutParams(px(CabinKitDimens.SETTINGS_MENU_WIDTH), LayoutParams.MATCH_PARENT))
        addView(detailSlot, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
    }

    /** @param selectedId the open page, or null for the menu alone */
    fun bind(pages: List<CabinSettingsPage>, selectedId: String?, onSelect: (String) -> Unit) {
        this.selectedId = selectedId
        menu.removeAllViews()
        pages.forEach { page ->
            val row = CabinListItemView(context)
            row.bind(
                page.title,
                trailing = CabinListItemView.Trailing.Chevron,
                supporting = page.summary,
                onClick = { onSelect(page.id) },
                interaction = CabinInteraction.NavigateSimple,
                selected = page.id == selectedId,
            )
            menu.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        applyPanes()
    }

    /** The menu rows, in page order. */
    @get:VisibleForTesting
    internal val pageRows: List<CabinListItemView>
        get() = (0 until menu.childCount).map { menu.getChildAt(it) as CabinListItemView }

    /** True while menu and page show side by side. */
    val isTwoPane: Boolean get() = twoPane

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val wide = MeasureSpec.getSize(widthMeasureSpec) >= px(CabinKitDimens.SETTINGS_TWO_PANE_MIN)
        if (wide != twoPane) {
            twoPane = wide
            applyPanes()
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun applyPanes() {
        val open = selectedId != null
        menuScroll.visibility = if (twoPane || !open) VISIBLE else GONE
        detailSlot.visibility = if (twoPane || open) VISIBLE else GONE
        val params = menuScroll.layoutParams as LayoutParams
        if (twoPane) {
            params.width = px(CabinKitDimens.SETTINGS_MENU_WIDTH)
            params.weight = 0f
        } else {
            params.width = 0
            params.weight = 1f
        }
    }
}
