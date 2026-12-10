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
import android.os.Build
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Switch
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.cabinLimitText
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * List row for the Views kit with a typed trailing element; the Views twin of
 * the Compose `CabinListItem`. At least [CabinKitDimens.listItemMin] tall.
 * car-ui-lib `CarUiContentListItem` parity: content, chevron, switch,
 * checkbox, radio and a second action.
 *
 * Call [bind] with everything the row shows. An activating row (one with
 * `onClick`, or a switch, checkbox or action trailing) needs an
 * `interaction`. When the Restriction Engine blocks it the row stays in place,
 * dims, and ignores taps; rows that open something show a lock in place of
 * the chevron and announce "Available when parked".
 *
 * For switch and checkbox rows the whole row toggles and `onClick` is unused.
 */
class CabinListItemView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** What a [CabinListItemView] shows at its end edge, and how the row behaves. */
    sealed interface Trailing {
        /** Nothing. */
        data object None : Trailing

        /** Forward chevron for rows that open something. */
        data object Chevron : Trailing

        /** Current value of the setting the row opens ("English", "12 km"). */
        data class Text(val value: CharSequence) : Trailing

        /** Switch; the whole row toggles. */
        data class Switch(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : Trailing

        /** Checkbox; the whole row toggles. */
        data class Checkbox(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : Trailing

        /** Radio mark; the row's `onClick` selects it. */
        data class Radio(val selected: Boolean) : Trailing

        /** A second, separate action on the row (remove, info). */
        data class Action(
            @DrawableRes val icon: Int,
            val description: CharSequence,
            val onClick: () -> Unit,
        ) : Trailing
    }

    private val gate = KitGate(this) { refresh() }

    private val iconWell = FrameLayout(context)
    private val leadingIcon = ImageView(context)
    private val headline = TextView(context)

    /** The headline as drawn, after any LIMIT_STRING_LENGTH cut. */
    @get:VisibleForTesting
    internal val headlineView: TextView get() = headline
    private val supporting = TextView(context)
    private val trailingBox = LinearLayout(context)
    private val trailingText = TextView(context)
    private val trailingIcon = ImageView(context)
    private val switchMark = SelectionMarkView(context, MarkKind.Switch)
    private val checkboxMark = SelectionMarkView(context, MarkKind.Checkbox)
    private val radioMark = SelectionMarkView(context, MarkKind.Radio)
    private val actionButton = CabinIconButtonView(context)
    private val trailingChildren: List<View> =
        listOf(trailingText, trailingIcon, switchMark, checkboxMark, radioMark, actionButton)

    /** The trailing element last bound. */
    var trailing: Trailing = Trailing.None
        private set

    private var onClick: (() -> Unit)? = null
    private var interaction: CabinInteraction? = null
    private var selectedRow = false

    // Bound text before the Restriction Engine's LIMIT_STRING_LENGTH cut.
    private var headlineText: CharSequence = ""
    private var supportingText: CharSequence? = null

    @DrawableRes
    private var leadingRes = 0

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val gapLg = px(CabinKitDimens.gapLg)
        val gapSm = px(CabinKitDimens.gapSm)
        setPadding(gapLg, gapSm, gapLg, gapSm)
        minimumHeight = px(CabinKitDimens.listItemMin)

        val well = px(CabinKitDimens.iconWell)
        val iconMd = px(CabinKitDimens.iconMd)
        iconWell.addView(leadingIcon, FrameLayout.LayoutParams(iconMd, iconMd, Gravity.CENTER))
        addView(iconWell, LayoutParams(well, well).apply { marginEnd = gapLg })

        val texts = LinearLayout(context).apply {
            orientation = VERTICAL
            addView(headline)
            addView(supporting)
        }
        headline.typeface = MediumTypeface
        headline.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        supporting.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        listOf(headline, supporting, trailingText).forEach { it.ellipsize = TextUtils.TruncateAt.END }
        addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        trailingBox.orientation = HORIZONTAL
        trailingBox.gravity = Gravity.CENTER_VERTICAL
        trailingText.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        trailingText.maxLines = 1
        trailingChildren.forEach { child ->
            val params = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            params.marginStart = gapSm
            trailingBox.addView(child, params)
        }
        trailingIcon.layoutParams = LayoutParams(iconMd, iconMd).apply { marginStart = gapSm }
        trailingIcon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        actionButton.style = CabinButtonStyle.Plain
        actionButton.sizeDp = CabinKitDimens.touchMin
        actionButton.iconSizeDp = CabinKitDimens.iconMd
        addView(
            trailingBox,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = gapLg },
        )

        setOnClickListener { activate() }
        refresh()
    }

    /**
     * Sets everything the row shows.
     *
     * @param interaction what activating the row does, for the Restriction Engine
     * @param selected draws the active style (current station, current page)
     * @param maxLines line limit for the headline and for the supporting text
     */
    @JvmOverloads
    fun bind(
        headline: CharSequence,
        trailing: Trailing = Trailing.None,
        supporting: CharSequence? = null,
        @DrawableRes leadingIcon: Int = 0,
        onClick: (() -> Unit)? = null,
        interaction: CabinInteraction? = null,
        selected: Boolean = false,
        maxLines: Int = 1,
    ) {
        val activating = onClick != null ||
            trailing is Trailing.Switch || trailing is Trailing.Checkbox || trailing is Trailing.Action
        require(!activating || interaction != null) { "An activating CabinListItemView needs an interaction" }
        require(maxLines >= 1) { "maxLines must be at least 1" }
        headlineText = headline
        supportingText = supporting
        this.headline.maxLines = maxLines
        this.supporting.maxLines = maxLines
        this.supporting.visibility = if (supporting == null) GONE else VISIBLE
        this.trailing = trailing
        this.onClick = onClick
        this.interaction = interaction
        this.selectedRow = selected
        leadingRes = leadingIcon
        actionButton.interaction = interaction
        if (trailing is Trailing.Action) {
            actionButton.setIcon(trailing.icon, trailing.description)
            actionButton.setOnClickListener { trailing.onClick() }
        }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one; also for the trailing action. */
    fun setCompliance(host: CabinComplianceHost?) {
        actionButton.setCompliance(host)
        gate.setExplicit(host)
    }

    /** True when the row (or its trailing action) can run now. */
    val isRowEnabled: Boolean get() = interaction == null || gate.allows(interaction)

    /** True when the trailing element is a lock (a blocked row that opens something). */
    @get:VisibleForTesting
    internal val showsLock: Boolean get() = trailingIcon.visibility == VISIBLE && locked

    private val locked: Boolean get() = onClick != null && !isRowEnabled

    private val rowActivates: Boolean
        get() = when (trailing) {
            is Trailing.Switch, is Trailing.Checkbox -> true
            is Trailing.Action -> false
            else -> onClick != null
        }

    private fun activate() {
        if (!rowActivates || !isRowEnabled) return
        when (val t = trailing) {
            is Trailing.Switch -> t.onCheckedChange(!t.checked)
            is Trailing.Checkbox -> t.onCheckedChange(!t.checked)
            else -> onClick?.invoke()
        }
    }

    /** Refuses while blocked; see [CabinButtonView.performClick]. */
    override fun performClick(): Boolean = rowActivates && isRowEnabled && super.performClick()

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
        when (val t = trailing) {
            is Trailing.Switch -> {
                info.className = Switch::class.java.name
                info.isCheckable = true
                info.isChecked = t.checked
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val state = if (t.checked) R.string.cabin_views_kit_state_on else R.string.cabin_views_kit_state_off
                    info.stateDescription = context.getString(state)
                }
            }
            is Trailing.Checkbox -> {
                info.className = CheckBox::class.java.name
                info.isCheckable = true
                info.isChecked = t.checked
            }
            is Trailing.Radio -> {
                info.className = RadioButton::class.java.name
                info.isCheckable = true
                info.isChecked = t.selected
            }
            else -> if (onClick != null) info.className = Button::class.java.name
        }
        if (selectedRow) info.isSelected = true
        if (locked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            info.stateDescription = context.getString(R.string.cabin_views_kit_when_parked)
        }
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val limit = gate.maxStringLength()
        headline.text = cabinLimitText(headlineText, limit)
        supporting.text = supportingText?.let { cabinLimitText(it, limit) }
        val alpha = if (isRowEnabled) 1f else CabinKitDimens.DISABLED_ALPHA
        refreshRow(p, alpha)
        refreshTrailing(p, alpha)
    }

    private fun refreshRow(p: KitPalette, alpha: Float) {
        val colors = p.active(selectedRow, Color.TRANSPARENT, p.colors.onSurface)
        val content = colors.content
        val corner = p.shape.cornerMediumPx
        setActiveBackground(colors, corner, pressable = rowActivates)
        isClickable = rowActivates
        isFocusable = rowActivates
        if (rowActivates) CabinFocus.installRing(this, corner) else foreground = null
        super.setEnabled(!rowActivates || isRowEnabled)

        iconWell.visibility = if (leadingRes == 0) GONE else VISIBLE
        if (leadingRes != 0) {
            iconWell.background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerControlPx)
            leadingIcon.setImageDrawable(context.kitIcon(leadingRes, p.colors.onSurface))
            iconWell.alpha = alpha
        }
        headline.setTextColor(content)
        supporting.setTextColor(if (selectedRow) content else p.look.onSurfaceVariant)
        headline.alpha = alpha
        supporting.alpha = alpha
    }

    private fun refreshTrailing(p: KitPalette, alpha: Float) {
        trailingChildren.forEach { it.visibility = GONE }
        when (val t = trailing) {
            Trailing.None -> Unit
            Trailing.Chevron -> trailingIcon.visibility = VISIBLE
            is Trailing.Text -> {
                trailingText.text = t.value
                trailingText.setTextColor(p.look.onSurfaceVariant)
                trailingText.alpha = alpha
                trailingText.visibility = VISIBLE
            }
            is Trailing.Switch -> switchMark.show(t.checked, alpha)
            is Trailing.Checkbox -> checkboxMark.show(t.checked, alpha)
            is Trailing.Radio -> radioMark.show(t.selected, alpha)
            is Trailing.Action -> actionButton.visibility = VISIBLE
        }
        if (locked) trailingIcon.visibility = VISIBLE
        if (trailingIcon.visibility == VISIBLE) {
            val icon = if (locked) R.drawable.cabin_ic_lock else R.drawable.cabin_ic_chevron_forward
            trailingIcon.setImageDrawable(context.kitIcon(icon, p.look.onSurfaceMuted))
        }
        val anyShown = trailingChildren.any { it.visibility == VISIBLE }
        trailingBox.visibility = if (anyShown) VISIBLE else GONE
    }

    private fun SelectionMarkView.show(on: Boolean, alpha: Float) {
        checked = on
        this.alpha = alpha
        visibility = View.VISIBLE
    }
}
