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
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinTokens
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

// Layout pieces for the Views kit, the twins of the Compose CabinPanel,
// CabinCard, CabinDivider, CabinSectionHeader, CabinScrim, CabinGrid,
// CabinKeyValueRow and CabinTabs.

// ---------------------------------------------------------------- panel, card

/**
 * A vertical container in the look's surface color, large corner and edge;
 * the Views twin of the Compose `CabinPanel`. Add children as with any
 * `LinearLayout`.
 */
open class CabinPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    init {
        orientation = VERTICAL
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, gapLg, gapLg, gapLg)
        paintPanel(selected = false, pressableOn = null)
    }

    internal fun paintPanel(selected: Boolean, pressableOn: Int?) {
        val p = KitPalette(context)
        val fill = if (selected) p.look.primaryContainer else p.colors.surface
        val corner = p.shape.cornerLargePx
        val shape = roundRect(fill, corner, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        background = if (pressableOn != null) pressable(shape, pressableOn, corner) else shape
    }
}

/**
 * A [CabinPanelView] that can be tapped and selected; the Views twin of the
 * Compose `CabinCard`. With a click action it needs an interaction; while
 * the Restriction Engine blocks it the card dims and ignores taps.
 */
class CabinCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPanelView(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var onClick: (() -> Unit)? = null
    private var interaction: CabinInteraction? = null
    private var chosen = false

    init {
        setOnClickListener { if (isActive) onClick?.invoke() }
        refresh()
    }

    /**
     * @param onClick what tapping does, or null for a read-only card
     * @param interaction required with [onClick]
     * @param selected fills the card with the primary container
     */
    @JvmOverloads
    fun bind(onClick: (() -> Unit)?, interaction: CabinInteraction? = null, selected: Boolean = false) {
        require(onClick == null || interaction != null) { "CabinCardView with onClick needs an interaction" }
        this.onClick = onClick
        this.interaction = interaction
        chosen = selected
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would act now. */
    val isActive: Boolean get() = onClick != null && gate.allows(interaction)

    /** Refuses while blocked; see [CabinButtonView.performClick]. */
    override fun performClick(): Boolean = isActive && super.performClick()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        if (onClick != null) info.className = Button::class.java.name
        if (chosen) info.isSelected = true
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val clickable = onClick != null
        val p = KitPalette(context)
        paintPanel(chosen, if (clickable) p.colors.onSurface else null)
        isClickable = clickable
        isFocusable = clickable
        if (clickable) CabinFocus.installRing(this, p.shape.cornerLargePx) else foreground = null
        val alpha = if (!clickable || isActive) 1f else CabinKitDimens.DISABLED_ALPHA
        for (i in 0 until childCount) getChildAt(i).alpha = alpha
        super.setEnabled(!clickable || isActive)
    }

    override fun onViewAdded(child: View) {
        super.onViewAdded(child)
        @Suppress("SENSELESS_COMPARISON")
        if (gate != null) refresh()
    }
}

// ---------------------------------------------------------------- divider, rows

/** Hairline between rows or groups, in the look's outline color; the twin of `CabinDivider`. */
class CabinDividerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val paint = Paint().apply { color = KitPalette(context).colors.outline }

    /** Space left clear at the start edge, in dp, to align with row text. */
    var insetDp: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, widthMeasureSpec), px(CabinKitDimens.HAIRLINE))
    }

    override fun onDraw(canvas: Canvas) {
        val inset = px(insetDp).toFloat()
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val left = if (rtl) 0f else inset
        val right = if (rtl) width - inset else width.toFloat()
        canvas.drawRect(left, 0f, right, height.toFloat(), paint)
    }
}

/**
 * Section heading above a group of rows, with an optional trailing action
 * ("Edit", "See all"); the Views twin of the Compose `CabinSectionHeader`.
 * The title is announced as a heading.
 */
open class CabinSectionHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    @get:VisibleForTesting
    internal val titleView = TextView(context)

    @get:VisibleForTesting
    internal val actionButton = CabinButtonView(context)

    var title: CharSequence
        get() = titleView.text
        set(value) {
            titleView.text = value
        }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, 0, gapLg, 0)
        minimumHeight = px(CabinKitDimens.touchMin)
        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        titleView.setTextColor(KitPalette(context).look.onSurfaceVariant)
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.isAccessibilityHeading = true
        addView(titleView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        actionButton.style = CabinButtonStyle.Plain
        actionButton.visibility = GONE
        addView(actionButton, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }

    /** Shows a plain text action at the end, or hides it when [label] is null. */
    @JvmOverloads
    fun setAction(label: CharSequence?, onClick: (() -> Unit)? = null, interaction: CabinInteraction? = null) {
        actionButton.visibility = if (label == null) GONE else VISIBLE
        actionButton.text = label
        actionButton.interaction = interaction
        actionButton.setOnClickListener { onClick?.invoke() }
    }

    /** Uses [host] for the action instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = actionButton.setCompliance(host)
}

/**
 * Read-only label and value on one line (range, tire pressure, version);
 * the Views twin of the Compose `CabinKeyValueRow`. Announced as one item.
 */
class CabinKeyValueRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    private val labelView = TextView(context)
    private val valueView = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, 0, gapLg, 0)
        minimumHeight = px(CabinKitDimens.touchMin)
        val p = KitPalette(context)
        labelView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        labelView.setTextColor(p.look.onSurfaceVariant)
        valueView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        valueView.typeface = MediumTypeface
        valueView.gravity = Gravity.END
        listOf(labelView, valueView).forEach {
            it.maxLines = 1
            it.ellipsize = TextUtils.TruncateAt.END
        }
        addView(labelView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = gapLg })
        addView(valueView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        isScreenReaderFocusable = true
        bind("", "")
    }

    /** @param valueColor value text color; defaults to the look's `onSurface` */
    @JvmOverloads
    fun bind(label: CharSequence, value: CharSequence, @ColorInt valueColor: Int? = null) {
        labelView.text = label
        valueView.text = value
        valueView.setTextColor(valueColor ?: KitPalette(context).colors.onSurface)
    }
}

// ---------------------------------------------------------------- scrim

/**
 * Full-size dim layer behind a sheet or panel, in the theme's scrim color;
 * the Views twin of the Compose `CabinScrim`. It blocks touches to what is
 * behind it. With a dismiss listener, a tap dismisses, gated as
 * `NavigateSimple`.
 */
class CabinScrimView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var onDismiss: (() -> Unit)? = null

    init {
        setBackgroundColor(KitPalette(context).colors.scrim)
        isClickable = true
        setOnClickListener { if (isActive) onDismiss?.invoke() }
        refresh()
    }

    /** Called when the driver taps the scrim; null makes taps do nothing. */
    fun setOnDismissListener(listener: (() -> Unit)?) {
        onDismiss = listener
        refresh()
    }

    /** Fades in or out over the token medium duration. */
    fun setShown(shown: Boolean) {
        animate().cancel()
        if (shown) {
            if (visibility != VISIBLE) alpha = 0f
            visibility = VISIBLE
            animate().alpha(1f).setDuration(CabinTokens.Motion.Medium.durationMs.toLong()).start()
        } else {
            animate().alpha(0f).setDuration(CabinTokens.Motion.Medium.durationMs.toLong())
                .withEndAction { visibility = GONE }.start()
        }
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would dismiss now. */
    val isActive: Boolean get() = onDismiss != null && gate.allows(CabinInteraction.NavigateSimple)

    override fun performClick(): Boolean = isActive && super.performClick()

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
        if (gate == null) return
        contentDescription = if (onDismiss != null) context.getString(R.string.cabin_views_kit_scrim_dismiss) else null
        importantForAccessibility = if (onDismiss != null) IMPORTANT_FOR_ACCESSIBILITY_YES else IMPORTANT_FOR_ACCESSIBILITY_NO
    }
}

// ---------------------------------------------------------------- grid

/**
 * Fixed grid with equal-width cells, filled row by row; the Views twin of
 * the Compose `CabinGrid`. Not recycled: meant for a screenful of tiles.
 */
class CabinGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = VERTICAL
    }

    /**
     * Replaces the cells.
     *
     * @param columns cells per row; at least 1
     * @param cell builds the view for one index
     */
    fun bind(itemCount: Int, columns: Int, cell: (index: Int) -> View) {
        require(columns > 0) { "columns must be at least 1" }
        require(itemCount >= 0) { "itemCount must not be negative" }
        removeAllViews()
        val gap = px(CabinKitDimens.gapMd)
        for (rowStart in 0 until itemCount step columns) {
            val row = LinearLayout(context).apply { orientation = HORIZONTAL }
            for (index in rowStart until rowStart + columns) {
                val child = if (index < itemCount) cell(index) else View(context)
                val params = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                if (index < rowStart + columns - 1) params.marginEnd = gap
                row.addView(child, params)
            }
            val rowParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            if (rowStart > 0) rowParams.topMargin = gap
            addView(row, rowParams)
        }
    }

    /** Cell views in index order, without row fillers. */
    @VisibleForTesting
    internal fun cells(itemCount: Int): List<View> =
        (0 until childCount)
            .map { getChildAt(it) as LinearLayout }
            .flatMap { row -> (0 until row.childCount).map(row::getChildAt) }
            .take(itemCount)
}

/**
 * Default [CabinGridView] tile for an app or media source: icon over label;
 * the Views twin of the Compose `CabinGridCell`. Gated by its interaction.
 */
class CabinGridCellView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val iconView = ImageView(context)
    private val labelView = TextView(context)
    private var interaction: CabinInteraction? = null
    private var onClick: (() -> Unit)? = null

    @DrawableRes
    private var iconRes = 0

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        val gapMd = px(CabinKitDimens.gapMd)
        setPadding(gapMd, gapMd, gapMd, gapMd)
        minimumHeight = px(CabinKitDimens.touchMin + CabinKitDimens.gapXl + CabinKitDimens.gapSm)
        val icon = px(CabinKitDimens.ICON_LG)
        addView(iconView, LayoutParams(icon, icon).apply { bottomMargin = px(CabinKitDimens.gapSm) })
        addView(labelView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        iconView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        labelView.typeface = MediumTypeface
        labelView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        labelView.maxLines = 1
        labelView.ellipsize = TextUtils.TruncateAt.END
        isClickable = true
        isFocusable = true
        setOnClickListener { if (isActive) onClick?.invoke() }
        refresh()
    }

    fun bind(label: CharSequence, @DrawableRes icon: Int, onClick: () -> Unit, interaction: CabinInteraction) {
        labelView.text = label
        iconRes = icon
        this.onClick = onClick
        this.interaction = interaction
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when a tap would act now. */
    val isActive: Boolean get() = onClick != null && gate.allows(interaction)

    override fun performClick(): Boolean = isActive && super.performClick()

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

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
        if (gate == null) return
        val p = KitPalette(context)
        val corner = p.shape.cornerMediumPx
        val tile = roundRect(p.look.surfaceContainerHigh, corner, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        background = pressable(tile, p.colors.onSurface, corner)
        CabinFocus.installRing(this, corner)
        val active = isActive
        val content = if (active) p.colors.onSurface else withAlpha(p.colors.onSurface, CabinKitDimens.DISABLED_ALPHA)
        labelView.setTextColor(content)
        iconView.setImageDrawable(if (iconRes == 0) null else context.kitIcon(iconRes, content))
        super.setEnabled(active)
    }
}

// ---------------------------------------------------------------- tabs

/**
 * Row of text tabs, the selected one filled with the primary color; the
 * Views twin of the Compose `CabinTabs`. At most
 * [CabinKitDimens.TABS_MAX] tabs, so each stays glanceable.
 */
class CabinTabsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private var interaction: CabinInteraction? = null
    private var selectedIndex = -1

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    /** @param interaction what switching tabs does, for the Restriction Engine */
    fun bind(tabs: List<CharSequence>, selectedIndex: Int, onSelect: (Int) -> Unit, interaction: CabinInteraction) {
        require(tabs.size <= CabinKitDimens.TABS_MAX) { "CabinTabsView shows at most ${CabinKitDimens.TABS_MAX} tabs" }
        require(selectedIndex in -1 until tabs.size) { "selectedIndex out of range" }
        this.interaction = interaction
        this.selectedIndex = selectedIndex
        while (childCount > tabs.size) removeViewAt(childCount - 1)
        while (childCount < tabs.size) {
            addView(
                Tab(context),
                LayoutParams(
                    LayoutParams.WRAP_CONTENT,
                    LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = px(CabinKitDimens.gapXs) },
            )
        }
        tabs.forEachIndexed { index, label ->
            (getChildAt(index) as Tab).apply {
                text = label
                setOnClickListener {
                    if (isActive && index != this@CabinTabsView.selectedIndex) onSelect(index)
                }
            }
        }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when switching tabs would act now. */
    val isActive: Boolean get() = gate.allows(interaction)

    /** The tab views, in order. */
    @get:VisibleForTesting
    internal val tabViews: List<TextView> get() = (0 until childCount).map { getChildAt(it) as TextView }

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
        if (gate == null) return
        val p = KitPalette(context)
        val corner = p.shape.cornerControlPx
        val active = isActive
        tabViews.forEachIndexed { index, tab ->
            val on = index == selectedIndex
            val content = if (on) p.colors.onPrimary else p.look.onSurfaceVariant
            val fill = if (on) p.colors.primary else Color.TRANSPARENT
            tab.background = pressable(roundRect(fill, corner), content, corner)
            tab.setTextColor(if (active) content else withAlpha(content, CabinKitDimens.DISABLED_ALPHA))
            tab.isSelected = on
            tab.isEnabled = active
        }
    }

    /** One tab: a centered label at least the touch minimum tall. */
    private class Tab(context: Context) : TextView(context) {
        init {
            gravity = Gravity.CENTER
            typeface = MediumTypeface
            textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            val gapLg = px(CabinKitDimens.gapLg)
            setPadding(gapLg, 0, gapLg, 0)
            minHeight = px(CabinKitDimens.touchMin)
            minWidth = px(CabinKitDimens.controlLarge)
            isClickable = true
            isFocusable = true
            CabinFocus.installRing(this)
        }

        override fun performClick(): Boolean = isEnabled && super.performClick()

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name
    }
}
