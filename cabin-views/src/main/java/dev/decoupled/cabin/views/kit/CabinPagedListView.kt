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
import android.database.DataSetObserver
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.ListView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinTokens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/**
 * Vertical list with page-up and page-down buttons in a column at the start
 * edge and a slim position indicator between them; the Views twin of the
 * Compose `CabinPagedList` and car-ui-lib `CarUiRecyclerView` parity for
 * paging. Each button scrolls by one viewport and is disabled at its end of
 * the list. The buttons are gated as [CabinInteraction.NavigateSimple].
 *
 * Rows come from a platform [ListAdapter] (often [CabinListItemView]s), so
 * the view adds no dependency beyond the platform. [listView] is exposed for
 * item listeners and selection.
 *
 * When the adapter has more items than the limit, only that many are shown,
 * followed by a [CabinRestrictedHintView]. The limit is the smaller of
 * [contentLimit] and the Restriction Engine's item limit under
 * `LIMIT_CONTENT` (`CabinComplianceHost.maxContentItems`).
 */
class CabinPagedListView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** The list that holds the rows. Set the adapter through [adapter], not here. */
    val listView: ListView = ListView(context)

    private val pageUp = CabinIconButtonView(context)
    private val pageDown = CabinIconButtonView(context)
    private val indicator = PositionIndicatorView(context)
    private val limited = LimitedAdapter()
    private val gate = KitGate(this) {
        @Suppress("SENSELESS_COMPARISON") // the gate can call back before limited exists
        if (limited != null) limited.notifyDataSetChanged()
    }

    private val onScroll = ViewTreeObserver.OnScrollChangedListener { refreshPaging() }

    /** Row source; wrapped so [contentLimit] can cut it short. */
    var adapter: ListAdapter?
        get() = limited.source
        set(value) {
            limited.source = value
            refreshPaging()
        }

    /** Maximum rows to show, or null for no limit of the caller's own; the engine's limit still applies. */
    var contentLimit: Int? = null
        set(value) {
            require(value == null || value >= 0) { "contentLimit must not be negative" }
            field = value
            limited.notifyDataSetChanged()
        }

    /** Text of the row shown when the list is cut short. */
    var limitHint: CharSequence = context.getString(R.string.cabin_views_kit_list_more_when_parked)
        set(value) {
            field = value
            limited.notifyDataSetChanged()
        }

    init {
        orientation = HORIZONTAL
        val control = px(CabinKitDimens.control)
        val gapSm = px(CabinKitDimens.gapSm)
        val column = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
        }
        pageUp.setIcon(R.drawable.cabin_ic_chevron_up, context.getString(R.string.cabin_views_kit_list_page_up))
        pageDown.setIcon(R.drawable.cabin_ic_chevron_down, context.getString(R.string.cabin_views_kit_list_page_down))
        listOf(pageUp, pageDown).forEach { it.interaction = CabinInteraction.NavigateSimple }
        pageUp.setOnClickListener { page(-1) }
        pageDown.setOnClickListener { page(1) }
        column.addView(pageUp, LayoutParams(control, control))
        column.addView(
            indicator,
            LayoutParams(px(CabinKitDimens.TRACK_INSET), 0, 1f).apply {
                topMargin = gapSm
                bottomMargin = gapSm
            },
        )
        column.addView(pageDown, LayoutParams(control, control))
        addView(column, LayoutParams(control, LayoutParams.MATCH_PARENT).apply { marginEnd = px(CabinKitDimens.gapMd) })

        listView.divider = null
        listView.isVerticalScrollBarEnabled = false
        listView.overScrollMode = OVER_SCROLL_NEVER
        listView.adapter = limited
        addView(listView, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        limited.registerDataSetObserver(
            object : DataSetObserver() {
                override fun onChanged() = refreshPaging()
                override fun onInvalidated() = refreshPaging()
            },
        )
    }

    /** Uses [host] for the page buttons instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        gate.setExplicit(host)
        pageUp.setCompliance(host)
        pageDown.setCompliance(host)
    }

    /** True when the list is cut short by [contentLimit]. */
    val isLimited: Boolean get() = limited.isLimited

    @get:VisibleForTesting
    internal val pageUpButton: CabinIconButtonView get() = pageUp

    @get:VisibleForTesting
    internal val pageDownButton: CabinIconButtonView get() = pageDown

    /** Moves the list so row [index] is at the top; clamped to the rows shown. */
    fun jumpTo(index: Int) {
        val last = listView.count - 1
        if (last < 0) return
        listView.setSelection(index.coerceIn(0, last))
    }

    /** Scrolls one viewport up (-1) or down (1). */
    fun page(direction: Int) {
        val distance = direction.coerceIn(-1, 1) * listView.height
        if (distance == 0) return
        listView.smoothScrollBy(distance, CabinTokens.Motion.Medium.durationMs)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnScrollChangedListener(onScroll)
        gate.onAttached()
        refreshPaging()
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnScrollChangedListener(onScroll)
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        refreshPaging()
    }

    /** Re-reads scroll position: button availability and the indicator. */
    @VisibleForTesting
    internal fun refreshPaging() {
        // Product availability; the Restriction Engine gate is applied by the buttons.
        pageUp.isEnabled = listView.canScrollVertically(-1)
        pageDown.isEnabled = listView.canScrollVertically(1)
        val total = listView.count
        val window = if (total == 0 || listView.childCount == 0) {
            0f to 1f
        } else {
            val start = listView.firstVisiblePosition.toFloat() / total
            start to (listView.childCount.toFloat() / total).coerceAtMost(1f - start)
        }
        indicator.setWindow(window.first, window.second)
    }

    /** The source adapter, cut to [contentLimit] rows plus a hint row. */
    private inner class LimitedAdapter : BaseAdapter() {
        private val observer = object : DataSetObserver() {
            override fun onChanged() = notifyDataSetChanged()
            override fun onInvalidated() = notifyDataSetInvalidated()
        }

        var source: ListAdapter? = null
            set(value) {
                field?.unregisterDataSetObserver(observer)
                field = value
                value?.registerDataSetObserver(observer)
                notifyDataSetChanged()
            }

        private val sourceCount: Int get() = source?.count ?: 0

        private val limit: Int? get() = listOfNotNull(contentLimit, gate.maxContentItems()).minOrNull()

        val isLimited: Boolean get() = limit.let { it != null && sourceCount > it }

        private val shown: Int get() = if (isLimited) limit ?: sourceCount else sourceCount

        override fun getCount(): Int = shown + if (isLimited) 1 else 0

        override fun getItem(position: Int): Any? = if (position < shown) source?.getItem(position) else null

        override fun getItemId(position: Int): Long = if (position < shown) source?.getItemId(position) ?: position.toLong() else -1L

        override fun hasStableIds(): Boolean = source?.hasStableIds() ?: false

        override fun getViewTypeCount(): Int = (source?.viewTypeCount ?: 1) + 1

        override fun getItemViewType(position: Int): Int =
            if (position < shown) source?.getItemViewType(position) ?: 0 else getViewTypeCount() - 1

        override fun isEnabled(position: Int): Boolean = position < shown && source?.isEnabled(position) ?: false

        override fun areAllItemsEnabled(): Boolean = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            if (position < shown) return requireNotNull(source).getView(position, convertView, parent)
            val hint = convertView as? CabinRestrictedHintView ?: CabinRestrictedHintView(parent.context).apply {
                minimumHeight = px(CabinKitDimens.listItemMin)
                layoutParams = AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            }
            hint.text = limitHint
            return hint
        }
    }
}

/** Slim track with a thumb covering the visible share of the list. */
private class PositionIndicatorView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val palette = PaletteCache(this)
    private var start = 0f
    private var extent = 1f

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setWindow(start: Float, extent: Float) {
        if (start == this.start && extent == this.extent) return
        this.start = start
        this.extent = extent
        invalidate()
    }

    private fun onPaletteChanged() = Unit

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        palette.invalidate()
        onPaletteChanged()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        palette.invalidate()
        onPaletteChanged()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val p = palette.get()
        val corner = minOf(p.shape.cornerControlPx, width / 2f)
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        paint.color = p.look.surfaceContainerHigh
        canvas.drawRoundRect(rect, corner, corner, paint)
        paint.color = p.colors.primary
        rect.set(0f, height * start, width.toFloat(), height * (start + extent))
        canvas.drawRect(rect, paint)
    }
}
