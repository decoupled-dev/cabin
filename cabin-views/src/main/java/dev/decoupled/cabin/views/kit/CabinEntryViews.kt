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
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.text.Editable
import android.text.InputFilter
import android.text.TextUtils
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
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

// Entry pieces for the Views kit, the twins of the Compose CabinTextField,
// CabinSearchField and CabinMenu. Text is hoisted: the field reports each
// edit and the caller binds the value again.

// ---------------------------------------------------------------- text fields

/**
 * Shared single-line field behind [CabinTextFieldView] and
 * [CabinSearchFieldView]. When the Restriction Engine does not allow its
 * interaction (declare `OpenKeyboard`), the field becomes read-only, drops
 * focus and the keyboard, shows the restricted hint in place of the
 * placeholder and, with a voice handler, offers a microphone button.
 */
sealed class CabinEntryFieldView(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val surface = LinearLayout(context)
    private val leadingIcon = ImageView(context)
    private val labelView = TextView(context)

    @get:VisibleForTesting
    internal val field = EditText(context)

    @get:VisibleForTesting
    internal val clearButton = CabinIconButtonView(context)

    @get:VisibleForTesting
    internal val voiceButton = CabinIconButtonView(context)

    private var interaction: CabinInteraction? = null
    private var onValueChange: ((String) -> Unit)? = null
    private var placeholder: CharSequence? = null
    private var maxLength: Int? = null

    /** Shows a microphone while typing is blocked; set before [bindField]. */
    internal var onVoiceRequest: (() -> Unit)? = null

    /** Replaces "Typing available when parked"; set before [bindField]. */
    internal var restrictedHint: CharSequence? = null
    private var binding = false

    /** True for the search variant: leading icon, clear button, search key. */
    internal abstract val search: Boolean

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        surface.orientation = HORIZONTAL
        surface.gravity = Gravity.CENTER_VERTICAL
        val iconMd = px(CabinKitDimens.iconMd)
        val gapMd = px(CabinKitDimens.gapMd)
        surface.addView(leadingIcon, LayoutParams(iconMd, iconMd).apply { marginEnd = gapMd })
        val labelParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        labelParams.marginEnd = gapMd
        surface.addView(labelView, labelParams)
        surface.addView(field, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        surface.addView(clearButton)
        addView(surface, LayoutParams(0, px(CabinKitDimens.touchMin), 1f))
        addView(
            voiceButton,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = px(CabinKitDimens.gapSm)
            },
        )
        leadingIcon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        leadingIcon.visibility = GONE
        labelView.labelStyle()
        labelView.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        labelView.visibility = GONE
        field.id = generateViewId()
        labelView.labelFor = field.id
        field.isSingleLine = true
        field.background = null
        field.setPadding(0, 0, 0, 0)
        field.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        field.ellipsize = TextUtils.TruncateAt.END
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable) {
                if (!binding) onValueChange?.invoke(s.toString())
                refreshClear()
            }
        })
        for (button in listOf(clearButton, voiceButton)) {
            button.style = CabinButtonStyle.Plain
            button.sizeDp = CabinKitDimens.touchMin
            button.iconSizeDp = CabinKitDimens.iconMd
            button.visibility = GONE
        }
        clearButton.setIcon(CabinIcons.Close, context.getString(R.string.cabin_views_kit_input_clear))
        clearButton.setOnClickListener { onValueChange?.invoke("") }
        voiceButton.style = CabinButtonStyle.Tonal
        voiceButton.interaction = CabinInteraction.NavigateSimple
        voiceButton.setIcon(CabinIcons.Mic, context.getString(R.string.cabin_views_kit_input_voice))
        voiceButton.setOnClickListener { onVoiceRequest?.invoke() }
        CabinFocus.installRing(surface)
    }

    internal fun bindField(
        value: CharSequence,
        onValueChange: (String) -> Unit,
        interaction: CabinInteraction,
        label: CharSequence?,
        placeholder: CharSequence?,
        maxLength: Int?,
    ) {
        require(maxLength == null || maxLength > 0) { "maxLength must be positive" }
        this.interaction = interaction
        this.onValueChange = onValueChange
        this.placeholder = placeholder
        clearButton.interaction = interaction
        labelView.text = label
        labelView.visibility = if (label == null) GONE else VISIBLE
        leadingIcon.visibility = if (search) VISIBLE else GONE
        this.maxLength = maxLength
        field.imeOptions = if (search) EditorInfo.IME_ACTION_SEARCH else EditorInfo.IME_ACTION_DONE
        val shown = if (maxLength != null && value.length > maxLength) value.subSequence(0, maxLength) else value
        if (field.text.toString() != shown.toString()) {
            binding = true
            field.setText(shown)
            field.setSelection(field.length())
            binding = false
        }
        refresh()
    }

    /** Called with the query when the driver presses the keyboard's search key. */
    internal fun onSearchKey(onSearch: (String) -> Unit) {
        field.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                onSearch(field.text.toString())
                true
            } else {
                false
            }
        }
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        gate.setExplicit(host)
        clearButton.setCompliance(host)
        voiceButton.setCompliance(host)
    }

    /** True when typing is allowed now. */
    val isActive: Boolean get() = gate.allows(interaction)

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
        val alpha = if (active) 1f else CabinKitDimens.DISABLED_ALPHA
        surface.background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        leadingIcon.setImageDrawable(context.kitIcon(CabinIcons.Search, withAlpha(p.look.onSurfaceVariant, alpha)))
        labelView.setTextColor(withAlpha(p.look.onSurfaceVariant, alpha))
        field.setTextColor(withAlpha(p.colors.onSurface, alpha))
        field.setHintTextColor(p.look.onSurfaceMuted)
        val hint = restrictedHint ?: context.getString(R.string.cabin_views_kit_input_when_parked)
        field.hint = if (active) placeholder else hint
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) field.stateDescription = if (active) null else hint
        field.isEnabled = active
        // The caller's cap, lowered by the engine's LIMIT_STRING_LENGTH; text already typed stays.
        val cap = listOfNotNull(maxLength, gate.maxStringLength()).minOrNull()
        field.filters = if (cap != null) arrayOf(InputFilter.LengthFilter(cap)) else emptyArray()
        if (!active && field.hasFocus()) {
            // Typing just became unavailable: take the keyboard away, not only the field.
            context.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(field.windowToken, 0)
            field.clearFocus()
        }
        voiceButton.visibility = if (!active && onVoiceRequest != null) VISIBLE else GONE
        refreshClear()
    }

    private fun refreshClear() {
        val clearable = search && field.length() > 0
        clearButton.visibility = if (clearable) VISIBLE else GONE
        val gapLg = px(CabinKitDimens.gapLg)
        surface.setPaddingRelative(gapLg, 0, if (clearable) 0 else gapLg, 0)
    }
}

/**
 * Single-line text field; the Views twin of the Compose `CabinTextField`.
 * Declare `OpenKeyboard`: while typing is not allowed the field is
 * read-only, says "Typing available when parked" and, with
 * `onVoiceRequest`, offers a microphone button instead.
 */
class CabinTextFieldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinEntryFieldView(context, attrs, defStyleAttr) {

    override val search: Boolean get() = false

    /**
     * @param label short name shown before the text and spoken with the field
     * @param maxLength longest accepted input; extra characters are dropped
     * @param onVoiceRequest starts the host's voice input; the kit ships no recognizer
     * @param restrictedHint replaces "Typing available when parked"
     */
    @JvmOverloads
    fun bind(
        value: CharSequence,
        onValueChange: (String) -> Unit,
        interaction: CabinInteraction,
        label: CharSequence? = null,
        placeholder: CharSequence? = null,
        maxLength: Int? = null,
        onVoiceRequest: (() -> Unit)? = null,
        restrictedHint: CharSequence? = null,
    ) {
        this.onVoiceRequest = onVoiceRequest
        this.restrictedHint = restrictedHint
        bindField(value, onValueChange, interaction, label, placeholder, maxLength)
    }
}

/**
 * Search field: a text field with a leading search icon, a clear button
 * while there is text, and a search key on the keyboard; the Views twin of
 * the Compose `CabinSearchField`. Voice first: keyboard only when allowed.
 */
class CabinSearchFieldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinEntryFieldView(context, attrs, defStyleAttr) {

    override val search: Boolean get() = true

    /** @param onSearch called with the query when the driver submits it */
    @JvmOverloads
    fun bind(
        query: CharSequence,
        onQueryChange: (String) -> Unit,
        onSearch: (String) -> Unit,
        interaction: CabinInteraction,
        placeholder: CharSequence = context.getString(R.string.cabin_views_kit_input_search),
        maxLength: Int? = null,
        onVoiceRequest: (() -> Unit)? = null,
        restrictedHint: CharSequence? = null,
    ) {
        onSearchKey(onSearch)
        this.onVoiceRequest = onVoiceRequest
        this.restrictedHint = restrictedHint
        bindField(query, onQueryChange, interaction, null, placeholder, maxLength)
    }
}

// ---------------------------------------------------------------- menu

/**
 * Short action menu: at most [CabinKitDimens.MENU_MAX_ITEMS] rows, no
 * scrolling (a longer list is a page, not a menu); the Views twin of the
 * Compose `CabinMenu`. Show it anchored to a control with [show], which
 * dismisses the popup after a choice.
 */
class CabinMenuView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** One row: a label with an optional leading icon. */
    data class Item(val label: CharSequence, val onClick: () -> Unit, @DrawableRes val icon: Int = 0)

    private val gate = KitGate(this) { refresh() }
    private var interaction: CabinInteraction? = null
    private var items: List<Item> = emptyList()
    private var onChosen: (() -> Unit)? = null

    init {
        orientation = VERTICAL
        val gapXs = px(CabinKitDimens.gapXs)
        setPadding(0, gapXs, 0, gapXs)
        minimumWidth = px(CabinKitDimens.MENU_MIN_WIDTH)
        refresh()
    }

    /**
     * @param interaction what choosing an item does, for the Restriction Engine
     * @param maxItems rows shown; the rest are dropped. The Restriction
     *   Engine's item limit under `LIMIT_CONTENT` lowers it further.
     */
    @JvmOverloads
    fun bind(items: List<Item>, interaction: CabinInteraction, maxItems: Int = CabinKitDimens.MENU_MAX_ITEMS) {
        this.items = items.take(maxItems)
        this.interaction = interaction
        removeAllViews()
        this.items.forEach { item ->
            val row = MenuRow(context)
            row.text = item.label
            row.setOnClickListener {
                if (isActive) {
                    item.onClick()
                    onChosen?.invoke()
                }
            }
            addView(row, LayoutParams(LayoutParams.MATCH_PARENT, px(CabinKitDimens.touchMin)))
        }
        refresh()
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = gate.setExplicit(host)

    /** True when choosing an item would act now. */
    val isActive: Boolean get() = gate.allows(interaction)

    /** The row views, in order. */
    @get:VisibleForTesting
    internal val rows: List<TextView> get() = (0 until childCount).map { getChildAt(it) as TextView }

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
        background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val active = isActive
        val content = if (active) p.colors.onSurface else withAlpha(p.colors.onSurface, CabinKitDimens.DISABLED_ALPHA)
        val corner = p.shape.cornerMediumPx
        val iconPx = px(CabinKitDimens.iconMd)
        val shown = gate.maxContentItems() ?: Int.MAX_VALUE
        val textLimit = gate.maxStringLength()
        rows.forEachIndexed { index, row ->
            row.visibility = if (index < shown) VISIBLE else GONE
            items.getOrNull(index)?.let { row.text = cabinLimitText(it.label, textLimit) }
            row.setTextColor(content)
            row.background = pressable(roundRect(Color.TRANSPARENT, corner), p.colors.onSurface, corner)
            CabinFocus.installRing(row, corner)
            val res = items.getOrNull(index)?.icon ?: 0
            val icon = if (res == 0) null else context.kitIcon(res, content).apply { setBounds(0, 0, iconPx, iconPx) }
            row.setCompoundDrawablesRelative(icon, null, null, null)
            row.isEnabled = active
        }
    }

    /** One menu row: icon and label, the touch minimum tall. */
    private class MenuRow(context: Context) : TextView(context) {
        init {
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            val gapLg = px(CabinKitDimens.gapLg)
            setPaddingRelative(gapLg, 0, gapLg, 0)
            compoundDrawablePadding = px(CabinKitDimens.gapMd)
            isClickable = true
            isFocusable = true
        }

        override fun performClick(): Boolean = isEnabled && super.performClick()

        override fun getAccessibilityClassName(): CharSequence = android.widget.Button::class.java.name
    }

    companion object {
        /**
         * Shows a menu of [items] below [anchor] in a popup that closes on
         * an outside tap or after a choice. The popup is outside the
         * anchor's view tree, so it uses [host] (by default the anchor's
         * nearest installed one).
         */
        @JvmStatic
        @JvmOverloads
        fun show(
            anchor: View,
            items: List<Item>,
            interaction: CabinInteraction,
            onDismiss: (() -> Unit)? = null,
            host: CabinComplianceHost? = CabinComplianceHost.nearest(anchor),
            maxItems: Int = CabinKitDimens.MENU_MAX_ITEMS,
        ): PopupWindow {
            val menu = CabinMenuView(anchor.context)
            menu.setCompliance(host)
            menu.bind(items, interaction, maxItems)
            val popup =
                PopupWindow(menu, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, true)
            // A background lets the popup close on outside taps; the menu draws its own panel.
            popup.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            popup.setOnDismissListener { onDismiss?.invoke() }
            menu.onChosen = { popup.dismiss() }
            popup.showAsDropDown(anchor)
            return popup
        }
    }
}
