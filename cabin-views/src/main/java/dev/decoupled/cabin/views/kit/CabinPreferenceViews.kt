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

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.text.InputFilter
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListPopupWindow
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import kotlin.math.roundToInt
import dev.decoupled.cabin.tokens.R as TokensR

// The CabinPreference family for Views: settings rows with car-ui-lib
// preference parity, the twins of the Compose kit's CabinPreference
// composables. Every row that does something takes a CabinInteraction, so
// each one is UX-restrictable: when the Restriction Engine blocks it the row
// dims, ignores taps and shows a lock with "Available when parked" in place
// of car-ui-lib's restricted toast. State is hoisted: callbacks report the
// requested value and the caller binds again.

/**
 * A preference backed by one [CabinListItemView] row. The dialogs that list,
 * multi-select and edit-text preferences open use the same compliance host as
 * the row: the one given to [setCompliance], else the nearest installed one.
 */
sealed class CabinPreferenceRowView(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
) : FrameLayout(context, attrs, defStyleAttr) {

    @get:VisibleForTesting
    internal val row = CabinListItemView(context)

    private var explicitHost: CabinComplianceHost? = null

    init {
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    /** Uses [host] instead of the nearest installed one, for the row and its dialog. */
    fun setCompliance(host: CabinComplianceHost?) {
        explicitHost = host
        row.setCompliance(host)
    }

    /** True when the row's interaction can run now. */
    val isRowEnabled: Boolean get() = row.isRowEnabled

    internal val complianceHost: CabinComplianceHost?
        get() = explicitHost ?: CabinComplianceHost.nearest(this)
}

// ---------------------------------------------------------------- basic

/**
 * Basic preference row (car-ui-lib `CarUiPreference`). With `onClick` it opens
 * something and shows a chevron, or `value` when given; without it the row is
 * read-only.
 */
class CabinPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    /**
     * @param value current value shown at the end ("English", "12 km")
     * @param interaction what [onClick] does; required when [onClick] is set
     */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        summary: CharSequence? = null,
        @DrawableRes icon: Int = 0,
        value: CharSequence? = null,
        onClick: (() -> Unit)? = null,
        interaction: CabinInteraction? = null,
    ) {
        val trailing = when {
            value != null -> CabinListItemView.Trailing.Text(value)
            onClick != null -> CabinListItemView.Trailing.Chevron
            else -> CabinListItemView.Trailing.None
        }
        row.bind(title, trailing, summary, icon, onClick, interaction, maxLines = PreferenceMaxLines)
    }
}

/** Group heading above related preferences (`PreferenceCategory`); announced as a heading. */
class CabinPreferenceCategoryView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : TextView(context, attrs, defStyleAttr) {
    init {
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, 0, gapLg, 0)
        minHeight = px(CabinKitDimens.touchMin)
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        typeface = MediumTypeface
        textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        setTextColor(KitPalette(context).look.onSurfaceVariant)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        isAccessibilityHeading = true
    }
}

// ---------------------------------------------------------------- toggles

/** On/off preference; the whole row toggles (car-ui-lib `CarUiSwitchPreference`). */
class CabinSwitchPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    @JvmOverloads
    fun bind(
        title: CharSequence,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = null,
        @DrawableRes icon: Int = 0,
    ) {
        val trailing = CabinListItemView.Trailing.Switch(checked, onCheckedChange)
        row.bind(title, trailing, summary, icon, interaction = interaction, maxLines = PreferenceMaxLines)
    }
}

/** One choice of a group the caller manages (car-ui-lib `CarUiRadioButtonPreference`). */
class CabinRadioPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    @JvmOverloads
    fun bind(
        title: CharSequence,
        selected: Boolean,
        onClick: () -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = null,
        @DrawableRes icon: Int = 0,
    ) {
        val trailing = CabinListItemView.Trailing.Radio(selected)
        row.bind(title, trailing, summary, icon, onClick, interaction, maxLines = PreferenceMaxLines)
    }
}

/**
 * Master switch at the top of a settings page that turns a whole feature on
 * or off (car-ui-lib `CarUiPrimarySwitchPreference`). Larger than a row and
 * filled with the primary container while on. The whole bar toggles.
 */
class CabinPrimarySwitchPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val titleView = TextView(context)
    private val switchView = CabinSwitchView(context)
    private var checked = false
    private var interaction: CabinInteraction? = null
    private var onCheckedChange: ((Boolean) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val gapXl = px(CabinKitDimens.gapXl)
        val gapSm = px(CabinKitDimens.gapSm)
        setPadding(gapXl, gapSm, gapXl, gapSm)
        minimumHeight = px(CabinKitDimens.listItemMin + CabinKitDimens.gapMd)
        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        titleView.maxLines = PreferenceMaxLines
        titleView.ellipsize = TextUtils.TruncateAt.END
        addView(
            titleView,
            LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = px(CabinKitDimens.gapLg) },
        )
        addView(switchView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        isClickable = true
        isFocusable = true
        setOnClickListener { if (isActive) onCheckedChange?.invoke(!checked) }
        refresh()
    }

    fun bind(
        title: CharSequence,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        interaction: CabinInteraction,
    ) {
        titleView.text = title
        this.checked = checked
        this.interaction = interaction
        this.onCheckedChange = onCheckedChange
        switchView.interaction = interaction
        switchView.checked = checked
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        switchView.setCompliance(host)
        gate.setExplicit(host)
    }

    /** True when a tap would toggle now. */
    val isActive: Boolean get() = onCheckedChange != null && gate.allows(interaction)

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

    override fun getAccessibilityClassName(): CharSequence = Switch::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isCheckable = true
        info.isChecked = checked
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val state = if (checked) R.string.cabin_views_kit_state_on else R.string.cabin_views_kit_state_off
            info.stateDescription = context.getString(state)
        }
    }

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val fill = if (checked) p.look.primaryContainer else p.look.surfaceContainerHigh
        val content = if (checked) p.look.onPrimaryContainer else p.colors.onSurface
        val corner = p.shape.cornerLargePx
        background = pressable(roundRect(fill, corner), content, corner)
        CabinFocus.installRing(this, corner)
        titleView.setTextColor(content)
        titleView.alpha = if (gate.allows(interaction)) 1f else CabinKitDimens.DISABLED_ALPHA
        super.setEnabled(isActive)
    }
}

// ---------------------------------------------------------------- choices

/**
 * Single choice from a list, picked in a dialog (car-ui-lib
 * `CarUiListPreference`). The row shows the current entry as its summary;
 * the dialog applies the new choice on OK.
 */
class CabinListPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    /** The open dialog, if any. */
    @get:VisibleForTesting
    internal var dialog: Dialog? = null
        private set

    /**
     * @param selectedIndex index into [entries], or -1 for none
     * @param interaction what choosing does; gates the row and the OK action
     */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        entries: List<CharSequence>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = entries.getOrNull(selectedIndex),
        @DrawableRes icon: Int = 0,
        dialogTitle: CharSequence = title,
    ) {
        require(selectedIndex in -1 until entries.size) { "selectedIndex out of range" }
        row.bind(title, CabinListItemView.Trailing.Chevron, summary, icon, onClick = {
            var pending = selectedIndex
            val rows = entries.map { CabinListItemView(context) }
            fun bindRows(): Unit = rows.forEachIndexed { index, item ->
                val choose = {
                    pending = index
                    bindRows()
                }
                item.bind(
                    entries[index],
                    CabinListItemView.Trailing.Radio(index == pending),
                    onClick = choose,
                    interaction = interaction,
                    maxLines = PreferenceMaxLines,
                )
            }
            bindRows()
            dialog = showPreferenceDialog(dialogTitle, interaction, rows) {
                if (pending != selectedIndex && pending >= 0) onSelect(pending)
            }
        }, interaction = interaction, maxLines = PreferenceMaxLines)
    }
}

/**
 * Several choices from a list, picked in a dialog (car-ui-lib
 * `CarUiMultiSelectListPreference`). The row's summary lists the chosen
 * entries; the dialog applies the new set on OK.
 */
class CabinMultiSelectListPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    /** The open dialog, if any. */
    @get:VisibleForTesting
    internal var dialog: Dialog? = null
        private set

    /** @param selected indexes into [entries] */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        entries: List<CharSequence>,
        selected: Set<Int>,
        onSelectedChange: (Set<Int>) -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = selected.sorted().mapNotNull { entries.getOrNull(it) }.joinToString().ifEmpty { null },
        @DrawableRes icon: Int = 0,
        dialogTitle: CharSequence = title,
    ) {
        require(selected.all { it in entries.indices }) { "selected holds an index outside entries" }
        row.bind(title, CabinListItemView.Trailing.Chevron, summary, icon, onClick = {
            var pending = selected
            val rows = entries.map { CabinListItemView(context) }
            fun bindRows(): Unit = rows.forEachIndexed { index, item ->
                val toggle = { on: Boolean ->
                    pending = if (on) pending + index else pending - index
                    bindRows()
                }
                item.bind(
                    entries[index],
                    CabinListItemView.Trailing.Checkbox(index in pending, toggle),
                    interaction = interaction,
                    maxLines = PreferenceMaxLines,
                )
            }
            bindRows()
            dialog = showPreferenceDialog(dialogTitle, interaction, rows) {
                if (pending != selected) onSelectedChange(pending)
            }
        }, interaction = interaction, maxLines = PreferenceMaxLines)
    }
}

/**
 * Single choice from a short list, picked in a menu anchored to the row
 * (car-ui-lib `CarUiDropDownPreference`). Choosing applies at once. Shows at
 * most [CabinKitDimens.MENU_MAX_ITEMS] entries, like the Compose `CabinMenu`;
 * use [CabinListPreferenceView] for longer lists.
 */
class CabinDropDownPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    /** The open menu, if any. */
    @get:VisibleForTesting
    internal var menu: ListPopupWindow? = null
        private set

    @JvmOverloads
    fun bind(
        title: CharSequence,
        entries: List<CharSequence>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = null,
        @DrawableRes icon: Int = 0,
    ) {
        require(selectedIndex in -1 until entries.size) { "selectedIndex out of range" }
        val value = entries.getOrNull(selectedIndex)
        row.bind(title, CabinListItemView.Trailing.Text(value ?: ""), summary, icon, onClick = {
            menu = showMenu(entries.take(CabinKitDimens.MENU_MAX_ITEMS), selectedIndex, interaction, onSelect)
        }, interaction = interaction, maxLines = PreferenceMaxLines)
    }

    private fun showMenu(
        entries: List<CharSequence>,
        selectedIndex: Int,
        interaction: CabinInteraction,
        onSelect: (Int) -> Unit,
    ): ListPopupWindow {
        val p = KitPalette(context)
        val host = complianceHost
        val popup = ListPopupWindow(context)
        popup.setAdapter(object : BaseAdapter() {
            override fun getCount(): Int = entries.size
            override fun getItem(position: Int): Any = entries[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val item = convertView as? CabinListItemView ?: CabinListItemView(context)
                item.setCompliance(host)
                item.bind(
                    entries[position],
                    CabinListItemView.Trailing.Radio(position == selectedIndex),
                    onClick = {
                        popup.dismiss()
                        if (position != selectedIndex) onSelect(position)
                    },
                    interaction = interaction,
                )
                return item
            }
        })
        popup.anchorView = row
        popup.isModal = true
        popup.setBackgroundDrawable(
            roundRect(
                p.look.surfaceContainerHigh,
                p.shape.cornerLargePx,
                p.colors.outline,
                px(CabinKitDimens.HAIRLINE),
            ),
        )
        popup.show()
        return popup
    }
}

// ---------------------------------------------------------------- entry

/**
 * Text value edited in a dialog (car-ui-lib `CarUiEditTextPreference`). The
 * row shows the value as its summary. The dialog's field is gated as
 * `OpenKeyboard`: while typing is not allowed it is read-only and says
 * "Typing available when parked".
 */
class CabinEditTextPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPreferenceRowView(context, attrs, defStyleAttr) {

    /** The open dialog, if any. */
    @get:VisibleForTesting
    internal var dialog: Dialog? = null
        private set

    /** The open dialog's field, if any. */
    @get:VisibleForTesting
    internal var field: EditText? = null
        private set

    /** @param interaction what opening the editor does, for the Restriction Engine */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        value: CharSequence,
        onValueChange: (String) -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = value.ifEmpty { null },
        @DrawableRes icon: Int = 0,
        dialogTitle: CharSequence = title,
        placeholder: CharSequence? = null,
        maxLength: Int = 0,
    ) {
        row.bind(title, CabinListItemView.Trailing.Chevron, summary, icon, onClick = {
            val input = KitTextField(context, placeholder, maxLength)
            input.setText(value)
            input.setCompliance(complianceHost)
            field = input
            dialog = showPreferenceDialog(dialogTitle, interaction, listOf(input)) {
                val text = input.text.toString()
                if (text != value.toString()) onValueChange(text)
            }
        }, interaction = interaction, maxLines = PreferenceMaxLines)
    }
}

/**
 * Value on a range, adjusted inline with a slider under the title (car-ui-lib
 * `CarUiSeekBarDialogPreference`, without the extra dialog). Rotary and arrow
 * keys move it one step at a time. Blocked, it keeps showing the value.
 */
class CabinSeekBarPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val titleView = TextView(context)
    private val summaryView = TextView(context)
    private val iconView = ImageView(context)
    private val valueView = TextView(context)

    /** The platform slider; exposed for tests. */
    @get:VisibleForTesting
    internal val seekBar = SeekBar(context)

    private var interaction: CabinInteraction? = null
    private var range: ClosedFloatingPointRange<Float> = 0f..1f
    private var onValueChange: ((Float) -> Unit)? = null
    private var onValueChangeFinished: (() -> Unit)? = null

    @DrawableRes
    private var iconRes = 0

    init {
        orientation = VERTICAL
        val gapLg = px(CabinKitDimens.gapLg)
        val gapSm = px(CabinKitDimens.gapSm)
        setPadding(gapLg, gapSm, gapLg, gapSm)
        minimumHeight = px(CabinKitDimens.listItemMin)
        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        summaryView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        valueView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        valueView.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        listOf(titleView, summaryView).forEach {
            it.maxLines = PreferenceMaxLines
            it.ellipsize = TextUtils.TruncateAt.END
        }
        addView(titleView)
        addView(summaryView)
        val track = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = px(CabinKitDimens.touchMin)
        }
        val iconMd = px(CabinKitDimens.iconMd)
        track.addView(iconView, LayoutParams(iconMd, iconMd).apply { marginEnd = gapLg })
        track.addView(seekBar, LayoutParams(0, px(CabinKitDimens.touchMin), 1f))
        track.addView(
            valueView,
            LayoutParams(px(CabinKitDimens.touchMin), LayoutParams.WRAP_CONTENT).apply { marginStart = gapSm },
        )
        iconView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        addView(track, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser && gate.allows(interaction)) onValueChange?.invoke(valueAt(progress))
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) {
                onValueChangeFinished?.invoke()
            }
        })
        refresh()
    }

    /**
     * @param steps ticks between the ends; 0 for a continuous slider
     * @param valueText formatted value shown at the end of the track and spoken
     */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        value: Float,
        onValueChange: (Float) -> Unit,
        interaction: CabinInteraction,
        summary: CharSequence? = null,
        @DrawableRes icon: Int = 0,
        valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
        steps: Int = 0,
        valueText: CharSequence? = null,
        onValueChangeFinished: (() -> Unit)? = null,
    ) {
        require(steps >= 0) { "steps must not be negative" }
        require(valueRange.endInclusive > valueRange.start) { "valueRange must not be empty" }
        titleView.text = title
        summaryView.text = summary
        summaryView.visibility = if (summary == null) GONE else VISIBLE
        valueView.text = valueText
        valueView.visibility = if (valueText == null) GONE else VISIBLE
        iconRes = icon
        this.interaction = interaction
        this.range = valueRange
        this.onValueChange = onValueChange
        this.onValueChangeFinished = onValueChangeFinished
        seekBar.max = if (steps > 0) steps + 1 else ContinuousTicks
        val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        seekBar.progress = (fraction * seekBar.max).roundToInt()
        seekBar.contentDescription = title
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) seekBar.stateDescription = valueText
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when the slider can move now. */
    val isActive: Boolean get() = gate.allows(interaction)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        gate.onAttached()
    }

    override fun onDetachedFromWindow() {
        gate.onDetached()
        super.onDetachedFromWindow()
    }

    private fun valueAt(progress: Int): Float =
        range.start + (range.endInclusive - range.start) * progress / seekBar.max

    private fun refresh() {
        @Suppress("SENSELESS_COMPARISON")
        if (gate == null) return
        val p = KitPalette(context)
        val active = isActive
        val alpha = if (active) 1f else CabinKitDimens.DISABLED_ALPHA
        val accent = if (active) p.colors.primary else p.look.onSurfaceMuted
        titleView.setTextColor(p.colors.onSurface)
        summaryView.setTextColor(p.look.onSurfaceVariant)
        valueView.setTextColor(p.colors.onSurface)
        listOf(titleView, summaryView, valueView, iconView).forEach { it.alpha = alpha }
        iconView.visibility = if (iconRes == 0) GONE else VISIBLE
        if (iconRes != 0) iconView.setImageDrawable(context.kitIcon(iconRes, p.look.onSurfaceVariant))
        seekBar.progressTintList = ColorStateList.valueOf(accent)
        seekBar.thumbTintList = ColorStateList.valueOf(accent)
        seekBar.progressBackgroundTintList = ColorStateList.valueOf(p.look.surfaceContainerHigh)
        seekBar.isEnabled = active
    }
}

// ---------------------------------------------------------------- footer

/**
 * Explanatory text at the end of a settings page (car-ui-lib
 * `CarUiFooterPreference`). Not interactive.
 */
class CabinFooterPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val iconView = ImageView(context)
    private val textView = TextView(context)

    init {
        orientation = HORIZONTAL
        val gapLg = px(CabinKitDimens.gapLg)
        val gapMd = px(CabinKitDimens.gapMd)
        setPadding(gapLg, gapMd, gapLg, gapMd)
        val iconMd = px(CabinKitDimens.iconMd)
        addView(iconView, LayoutParams(iconMd, iconMd).apply { marginEnd = gapMd })
        addView(textView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        iconView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        textView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        textView.setTextColor(KitPalette(context).look.onSurfaceVariant)
        bind("")
    }

    /** @param icon leading icon, or 0 for none */
    @JvmOverloads
    fun bind(text: CharSequence, @DrawableRes icon: Int = R.drawable.cabin_ic_info) {
        textView.text = text
        iconView.visibility = if (icon == 0) GONE else VISIBLE
        if (icon != 0) iconView.setImageDrawable(context.kitIcon(icon, KitPalette(context).look.onSurfaceMuted))
    }
}

// ---------------------------------------------------------------- two-action

/**
 * Row with a main action and a separate second control behind a divider
 * (car-ui-lib `CarUiTwoActionPreference` and its icon, switch and text
 * variants). With no [Secondary] it is the plain variant: the second control
 * is hidden and the row looks like a [CabinPreferenceView].
 */
class CabinTwoActionPreferenceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** The second control. */
    sealed interface Secondary {
        /** Icon button (car-ui-lib `CarUiTwoActionIconPreference`). */
        data class Icon(
            @DrawableRes val icon: Int,
            val description: CharSequence,
            val onClick: () -> Unit,
        ) : Secondary

        /** Switch (car-ui-lib `CarUiTwoActionSwitchPreference`). */
        data class Switch(
            val checked: Boolean,
            val onCheckedChange: (Boolean) -> Unit,
            val description: CharSequence,
        ) : Secondary

        /** Text button (car-ui-lib `CarUiTwoActionTextPreference`). */
        data class Text(val label: CharSequence, val onClick: () -> Unit) : Secondary
    }

    @get:VisibleForTesting
    internal val row = CabinListItemView(context)
    private val divider = View(context)

    @get:VisibleForTesting
    internal val iconButton = CabinIconButtonView(context)

    @get:VisibleForTesting
    internal val switchView = CabinSwitchView(context)

    @get:VisibleForTesting
    internal val textButton = CabinButtonView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(row, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        val gapSm = px(CabinKitDimens.gapSm)
        addView(
            divider,
            LayoutParams(px(CabinKitDimens.HAIRLINE), px(CabinKitDimens.iconWell)).apply {
                marginStart = gapSm
                marginEnd = gapSm
            },
        )
        divider.setBackgroundColor(KitPalette(context).colors.outline)
        iconButton.style = CabinButtonStyle.Plain
        iconButton.sizeDp = CabinKitDimens.touchMin
        iconButton.iconSizeDp = CabinKitDimens.iconMd
        textButton.style = CabinButtonStyle.Plain
        listOf(iconButton, switchView, textButton).forEach {
            addView(it, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }
        bind("", null, CabinInteraction.Glance)
    }

    /**
     * @param interaction what [onClick] does
     * @param secondaryInteraction what the second control does; gated on its own
     */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        secondary: Secondary?,
        interaction: CabinInteraction,
        summary: CharSequence? = null,
        @DrawableRes icon: Int = 0,
        onClick: (() -> Unit)? = null,
        secondaryInteraction: CabinInteraction = interaction,
    ) {
        val trailing = if (onClick != null) CabinListItemView.Trailing.Chevron else CabinListItemView.Trailing.None
        val rowInteraction = if (onClick != null) interaction else null
        row.bind(title, trailing, summary, icon, onClick, rowInteraction, maxLines = PreferenceMaxLines)
        listOf(divider, iconButton, switchView, textButton).forEach { it.visibility = GONE }
        if (secondary != null) divider.visibility = VISIBLE
        when (secondary) {
            null -> Unit
            is Secondary.Icon -> {
                iconButton.interaction = secondaryInteraction
                iconButton.setIcon(secondary.icon, secondary.description)
                iconButton.setOnClickListener { secondary.onClick() }
                iconButton.visibility = VISIBLE
            }
            is Secondary.Switch -> {
                switchView.interaction = secondaryInteraction
                switchView.checked = secondary.checked
                switchView.contentDescription = secondary.description
                switchView.setOnCheckedChangeListener(secondary.onCheckedChange)
                switchView.visibility = VISIBLE
            }
            is Secondary.Text -> {
                textButton.interaction = secondaryInteraction
                textButton.text = secondary.label
                textButton.setOnClickListener { secondary.onClick() }
                textButton.visibility = VISIBLE
            }
        }
    }

    /** Uses [host] instead of the nearest installed one, for both actions. */
    fun setCompliance(host: CabinComplianceHost?) {
        row.setCompliance(host)
        iconButton.setCompliance(host)
        switchView.setCompliance(host)
        textButton.setCompliance(host)
    }
}

// ---------------------------------------------------------------- shared

/**
 * Text field for the edit-text preference dialog, gated as `OpenKeyboard`:
 * read-only with a "when parked" hint while typing is not allowed.
 */
// Created in code by CabinEditTextPreferenceView only; never inflated from XML.
@android.annotation.SuppressLint("ViewConstructor")
internal class KitTextField(
    context: Context,
    private val placeholder: CharSequence?,
    maxLength: Int,
) : EditText(context) {

    private val gate = KitGate(this) { refresh() }

    init {
        isSingleLine = true
        textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, 0, gapLg, 0)
        if (maxLength > 0) filters = arrayOf(InputFilter.LengthFilter(maxLength))
        refresh()
    }

    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when typing is allowed now. */
    val isActive: Boolean get() = gate.allows(CabinInteraction.OpenKeyboard)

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
        val active = isActive
        background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        minHeight = gate.touchMinPx()
        setTextColor(if (active) p.colors.onSurface else withAlpha(p.colors.onSurface, CabinKitDimens.DISABLED_ALPHA))
        setHintTextColor(p.look.onSurfaceMuted)
        hint = if (active) placeholder else context.getString(R.string.cabin_views_kit_input_when_parked)
        isEnabled = active
    }
}

/** Shows the list, multi-select or edit-text dialog: [body] rows plus Cancel and OK. */
private fun CabinPreferenceRowView.showPreferenceDialog(
    title: CharSequence,
    interaction: CabinInteraction,
    body: List<View>,
    onConfirm: () -> Unit,
): Dialog {
    val host = complianceHost
    val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    body.forEach { view ->
        // The dialog window is outside this view's tree, so pass the host down.
        if (view is CabinListItemView) view.setCompliance(host)
        column.addView(
            view,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
    }
    val scroll = ScrollView(context).apply { addView(column) }
    lateinit var dialog: Dialog
    val ok = CabinDialogView.Action(context.getString(R.string.cabin_views_kit_preference_ok), {
        dialog.dismiss()
        onConfirm()
    }, interaction)
    val cancel = CabinDialogView.Action(
        context.getString(R.string.cabin_views_kit_preference_cancel),
        { dialog.dismiss() },
        CabinInteraction.NavigateSimple,
    )
    dialog = CabinDialog.show(context, title, ok, onDismissRequest = {}, dismiss = cancel, body = scroll, host = host)
    return dialog
}

/** Title and summary line limit in preference rows. */
private const val PreferenceMaxLines = 2

/** Slider resolution when no steps are set. */
private const val ContinuousTicks = 1000
