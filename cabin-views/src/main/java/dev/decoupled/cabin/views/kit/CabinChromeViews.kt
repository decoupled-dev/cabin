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
import android.graphics.Color
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinTokens
import dev.decoupled.cabin.tokens.CabinTypeStep
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.compliance.CabinComplianceHost

/**
 * App dock (pill dock): icons only, the selected destination expands to
 * show its label in the look's active style. Each item is gated by its own
 * interaction. The Views twin of the Compose `CabinDock`.
 */
class CabinDockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** One destination. Opening most is simple navigation; app launchers may be complex. */
    data class Item(
        val key: String,
        val label: CharSequence,
        @DrawableRes val icon: Int,
        val interaction: CabinInteraction = CabinInteraction.NavigateSimple,
    )

    private var host: CabinComplianceHost? = null
    private var hostSet = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val inset = px(CabinKitDimens.TRACK_INSET)
        setPadding(inset, 0, inset, 0)
        val p = KitPalette(context)
        background = surfaceBackground(p, p.surface, p.shape.cornerControlPx)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.barControl), MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, height)
    }

    /** @param compact icon-only selected item and tighter items, for narrow bars */
    @JvmOverloads
    fun bind(items: List<Item>, selectedKey: String?, onSelect: (Item) -> Unit, compact: Boolean = false) {
        removeAllViews()
        items.forEachIndexed { index, item ->
            val view = DockItemView(context, item, item.key == selectedKey, compact) { onSelect(item) }
            if (hostSet) view.gate.setExplicit(host)
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, px(CabinKitDimens.touchMin + CabinKitDimens.gapXs))
            if (index > 0) params.marginStart = px(CabinKitDimens.gapXs)
            addView(view, params)
        }
    }

    /** Uses [host] for every item instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        hostSet = true
        itemViews.forEach { it.gate.setExplicit(host) }
    }

    @get:VisibleForTesting
    internal val itemViews: List<DockItemView> get() = (0 until childCount).map { getChildAt(it) as DockItemView }

    /** One dock destination: icon, plus the label when selected and not compact. */
    internal class DockItemView(
        context: Context,
        private val item: Item,
        private val selectedItem: Boolean,
        private val compact: Boolean,
        private val onSelect: () -> Unit,
    ) : LinearLayout(context) {
        val gate = KitGate(this) { refresh() }
        private val icon = ImageView(context)
        val labelView = TextView(context)

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            minimumWidth = px(if (compact) CabinKitDimens.touchMin else CabinKitDimens.controlLarge)
            val side = if (selectedItem && !compact) px(CabinKitDimens.DOCK_SELECTED_PADDING) else 0
            setPadding(side, 0, side, 0)
            icon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            labelView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            labelView.cabinText(CabinTypeStep.Label)
            labelView.maxLines = 1
            labelView.ellipsize = TextUtils.TruncateAt.END
            labelView.text = item.label
            labelView.visibility = if (selectedItem && !compact) VISIBLE else GONE
            addView(icon, LayoutParams(px(CabinKitDimens.DOCK_ICON), px(CabinKitDimens.DOCK_ICON)))
            addView(
                labelView,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    marginStart = px(CabinKitDimens.DOCK_LABEL_GAP)
                },
            )
            contentDescription = item.label
            isClickable = true
            isFocusable = true
            isSelected = selectedItem
            setOnClickListener { if (isActive) onSelect() }
            CabinFocus.installRing(this)
            refresh()
        }

        val isActive: Boolean get() = gate.allows(item.interaction)

        override fun performClick(): Boolean = isActive && super.performClick()

        override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

        override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.isSelected = selectedItem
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
            if (gate == null) return
            val p = KitPalette(context)
            val colors = p.active(selectedItem, Color.TRANSPARENT, p.look.onSurfaceVariant)
            val active = isActive
            val content = if (active) colors.content else withAlpha(colors.content, CabinKitDimens.DISABLED_ALPHA)
            setActiveBackground(colors, p.shape.cornerControlPx)
            icon.setImageDrawable(context.kitIcon(item.icon, content))
            labelView.setTextColor(content)
            isEnabled = active
        }
    }
}

/** Edge a [CabinSheetView] slides in from. */
enum class CabinSheetSide {
    /** Full-height panel at the end edge (right in left-to-right layouts). */
    End,

    /** Full-width panel at the bottom edge. */
    Bottom,
}

/**
 * Panel that slides in over a [CabinScrimView] from the end or bottom edge.
 * Fills its parent; add it last to the screen's root. Not a dialog window,
 * so the host keeps control of the bars. Put content in [panel]. The Views
 * twin of the Compose `CabinSheet`.
 */
class CabinSheetView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val scrim = CabinScrimView(context)

    /** The sliding panel; add the sheet's content here. */
    val panel = CabinPanelView(context)

    /** Edge the panel slides in from. */
    var side: CabinSheetSide = CabinSheetSide.End
        set(value) {
            field = value
            layoutPanel()
        }

    /** Panel width for [CabinSheetSide.End], in dp. */
    var sheetWidthDp: Float = CabinKitDimens.SHEET_WIDTH
        set(value) {
            field = value
            layoutPanel()
        }

    /** Panel height for [CabinSheetSide.Bottom], in dp. */
    var sheetHeightDp: Float = CabinKitDimens.SHEET_HEIGHT
        set(value) {
            field = value
            layoutPanel()
        }

    /** True while the sheet is shown (or showing). */
    var isOpen: Boolean = false
        private set

    init {
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(panel)
        scrim.visibility = GONE
        panel.visibility = GONE
        layoutPanel()
    }

    /** Called when the scrim is tapped (gated as `NavigateSimple`). */
    fun setOnDismissListener(listener: (() -> Unit)?) = scrim.setOnDismissListener(listener)

    /** Slides the panel in or out over the token medium duration. */
    fun setShown(shown: Boolean) {
        if (shown == isOpen) return
        isOpen = shown
        scrim.setShown(shown)
        panel.animate().cancel()
        val duration = CabinTokens.Motion.Medium.durationMs.toLong()
        if (shown) {
            panel.visibility = VISIBLE
            offscreen()
            panel.animate().translationX(0f).translationY(0f).setDuration(duration).start()
        } else {
            val (x, y) = offscreenOffset()
            panel.animate().translationX(x).translationY(y).setDuration(duration)
                .withEndAction { panel.visibility = GONE }.start()
        }
    }

    /** Uses [host] for the scrim instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = scrim.setCompliance(host)

    @get:VisibleForTesting
    internal val scrimView: CabinScrimView get() = scrim

    private fun layoutPanel() {
        panel.layoutParams = when (side) {
            CabinSheetSide.End -> LayoutParams(px(sheetWidthDp), LayoutParams.MATCH_PARENT, Gravity.END)
            CabinSheetSide.Bottom -> LayoutParams(LayoutParams.MATCH_PARENT, px(sheetHeightDp), Gravity.BOTTOM)
        }
    }

    private fun offscreen() {
        val (x, y) = offscreenOffset()
        panel.translationX = x
        panel.translationY = y
    }

    // End is the left edge in right-to-left layouts.
    private fun offscreenOffset(): Pair<Float, Float> = when (side) {
        CabinSheetSide.End -> {
            val toward = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) -1f else 1f
            toward * px(sheetWidthDp) to 0f
        }
        CabinSheetSide.Bottom -> 0f to px(sheetHeightDp).toFloat()
    }
}
