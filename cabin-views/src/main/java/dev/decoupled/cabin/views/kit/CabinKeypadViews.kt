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
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * PIN progress: one cell per digit with a dot in each entered cell. Display
 * only; it never shows the digits. Pair it with [CabinNumericKeypadView].
 * The Views twin of the Compose `CabinPinField`.
 */
class CabinPinFieldView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private var length = 0
    private var filled = 0
    private var error = false

    init {
        orientation = HORIZONTAL
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }

    /**
     * @param filled how many digits have been entered
     * @param error draws the cells in the locked error color and announces the failure
     */
    @JvmOverloads
    fun bind(length: Int, filled: Int, error: Boolean = false) {
        require(length >= 0) { "length must not be negative" }
        if (length != this.length) {
            removeAllViews()
            repeat(length) { index ->
                val params = LayoutParams(px(CabinKitDimens.PIN_CELL_WIDTH), px(CabinKitDimens.PIN_CELL_HEIGHT))
                if (index > 0) params.marginStart = px(CabinKitDimens.gapSm)
                addView(PinCell(context), params)
            }
        }
        this.length = length
        this.filled = filled.coerceIn(0, length)
        this.error = error
        refresh()
    }

    /** True for each cell that shows a dot. */
    @get:VisibleForTesting
    internal val dots: List<Boolean> get() = (0 until childCount).map { (getChildAt(it) as PinCell).entered }

    private fun refresh() {
        val p = KitPalette(context)
        val mark = if (error) p.colors.error else p.colors.onSurface
        for (i in 0 until childCount) {
            val cell = getChildAt(i) as PinCell
            cell.entered = i < filled
            cell.mark = mark
            cell.background = if (error) {
                roundRect(p.look.surfaceContainerHigh, p.shape.cornerMediumPx, mark, px(CabinKitDimens.SELECTION_MARK_STROKE))
            } else {
                cell.surfaceBackground(p, p.look.surfaceContainerHigh, p.shape.cornerMediumPx)
            }
            cell.invalidate()
        }
        val progress = context.getString(R.string.cabin_views_kit_pin_progress, filled, length)
        contentDescription = if (error) "$progress. ${context.getString(R.string.cabin_views_kit_pin_error)}" else progress
    }

    private class PinCell(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var entered = false
        var mark = 0

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!entered) return
            paint.color = mark
            canvas.drawCircle(width / 2f, height / 2f, px(CabinKitDimens.PIN_DOT) / 2f, paint)
        }
    }
}

/**
 * Numeric keypad: 1–9, then an optional done key, 0 and delete. Keys keep
 * the telephone order in right-to-left layouts. The Views twin of the
 * Compose `CabinNumericKeypad`; every key is gated by one interaction.
 */
class CabinNumericKeypadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : KeyGridView(context, attrs, defStyleAttr) {

    /**
     * @param interaction what entering digits does, for the Restriction Engine
     * @param onDone shows a done key in the bottom row when given
     */
    @JvmOverloads
    fun bind(
        onDigit: (Int) -> Unit,
        onDelete: () -> Unit,
        interaction: CabinInteraction,
        onDone: (() -> Unit)? = null,
    ) {
        clearKeys()
        DigitRows.forEach { row ->
            addRow(
                row.map { key ->
                    val digit = key.digitToInt()
                    textKey(key.toString(), null, null, interaction) { onDigit(digit) }
                },
            )
        }
        val done = if (onDone != null) {
            val description = R.string.cabin_views_kit_keypad_done
            iconKey(R.drawable.cabin_ic_check, description, CabinButtonStyle.Filled, interaction, onDone)
        } else {
            View(context)
        }
        val delete = iconKey(
            R.drawable.cabin_ic_backspace,
            R.string.cabin_views_kit_keypad_delete,
            CabinButtonStyle.Plain,
            interaction,
            onDelete,
        )
        addRow(
            listOf(
                done,
                textKey("0", null, null, interaction) { onDigit(0) },
                delete,
            ),
        )
    }
}

/**
 * Telephone dial pad: 1–9, star, 0 and pound, with the letter groups under
 * the digits. Keys keep the telephone order in right-to-left layouts. The
 * Views twin of the Compose `CabinDialPad`.
 */
class CabinDialPadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : KeyGridView(context, attrs, defStyleAttr) {

    private val padGate = KitGate(this) { applyDialpad() }

    /** @param onKey called with '0'–'9', '*' or '#' */
    fun bind(onKey: (Char) -> Unit, interaction: CabinInteraction) {
        clearKeys()
        val letters = mapOf(
            '0' to R.string.cabin_views_kit_dial_letters_0,
            '2' to R.string.cabin_views_kit_dial_letters_2,
            '3' to R.string.cabin_views_kit_dial_letters_3,
            '4' to R.string.cabin_views_kit_dial_letters_4,
            '5' to R.string.cabin_views_kit_dial_letters_5,
            '6' to R.string.cabin_views_kit_dial_letters_6,
            '7' to R.string.cabin_views_kit_dial_letters_7,
            '8' to R.string.cabin_views_kit_dial_letters_8,
            '9' to R.string.cabin_views_kit_dial_letters_9,
        )
        val spoken = mapOf('*' to R.string.cabin_views_kit_dial_star, '#' to R.string.cabin_views_kit_dial_pound)
        DialRows.forEach { row ->
            addRow(
                row.map { key ->
                    textKey(
                        key.toString(),
                        letters[key]?.let(context::getString),
                        spoken[key]?.let(context::getString),
                        interaction,
                    ) { onKey(key) }
                },
            )
        }
        applyDialpad()
    }

    override fun onCompliance(host: CabinComplianceHost?) = padGate.setExplicit(host)

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        padGate.onAttached()
    }

    override fun onDetachedFromWindow() {
        padGate.onDetached()
        super.onDetachedFromWindow()
    }

    /** `NO_DIALPAD` turns every key off, on top of each key's own gate. */
    private fun applyDialpad() {
        @Suppress("SENSELESS_COMPARISON")
        if (padGate == null) return
        val allowed = padGate.allowsDialpad()
        keys.forEach { it.isEnabled = allowed }
    }
}

/** Rows of fixed-size keys, always laid out left to right. */
sealed class KeyGridView(
    context: Context,
    attrs: AttributeSet?,
    defStyleAttr: Int,
) : LinearLayout(context, attrs, defStyleAttr) {

    private var host: CabinComplianceHost? = null
    private var hostSet = false

    init {
        orientation = VERTICAL
        // Telephone order in every locale.
        layoutDirection = LAYOUT_DIRECTION_LTR
    }

    /** Uses [host] for every key instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        hostSet = true
        keys.forEach { key ->
            when (key) {
                is CabinButtonView -> key.setCompliance(host)
                is CabinIconButtonView -> key.setCompliance(host)
            }
        }
        onCompliance(host)
    }

    /** Called after [setCompliance] passes [host] to the keys. */
    internal open fun onCompliance(host: CabinComplianceHost?) = Unit

    /** The keys, row by row, without fillers. */
    @get:VisibleForTesting
    internal val keys: List<View>
        get() = (0 until childCount)
            .map { getChildAt(it) as LinearLayout }
            .flatMap { row -> (0 until row.childCount).map(row::getChildAt) }
            .filter { it is CabinButtonView || it is CabinIconButtonView }

    internal fun clearKeys() = removeAllViews()

    internal fun addRow(views: List<View>) {
        val gap = px(CabinKitDimens.gapSm)
        val row = LinearLayout(context).apply { orientation = HORIZONTAL }
        views.forEachIndexed { index, view ->
            val params = LayoutParams(px(CabinKitDimens.keyWidth), px(CabinKitDimens.keyHeight))
            if (index > 0) params.marginStart = gap
            row.addView(view, params)
        }
        val rowParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        if (childCount > 0) rowParams.topMargin = gap
        addView(row, rowParams)
    }

    internal fun textKey(
        text: String,
        sublabel: String?,
        spoken: String?,
        interaction: CabinInteraction,
        onClick: () -> Unit,
    ): CabinButtonView = key(interaction, CabinButtonStyle.Tonal, onClick).apply {
        textSizeFrom(TokensR.dimen.cabin_type_role_display_size)
        isAllCaps = false
        this.text = if (sublabel == null) text else "$text\n$sublabel"
        maxLines = if (sublabel == null) 1 else 2
        contentDescription = spoken ?: text
    }

    internal fun iconKey(
        @DrawableRes icon: Int,
        @StringRes description: Int,
        style: CabinButtonStyle,
        interaction: CabinInteraction,
        onClick: () -> Unit,
    ): CabinIconButtonView = CabinIconButtonView(context).apply {
        this.style = style
        this.interaction = interaction
        iconSizeDp = CabinKitDimens.ICON_LG
        setIcon(icon, context.getString(description))
        setOnClickListener { onClick() }
        if (hostSet) setCompliance(host)
    }

    private fun key(interaction: CabinInteraction, style: CabinButtonStyle, onClick: () -> Unit) =
        CabinButtonView(context).apply {
            this.style = style
            this.interaction = interaction
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 0)
            setOnClickListener { onClick() }
            if (hostSet) setCompliance(host)
        }
}

private val DigitRows: List<String> = listOf("123", "456", "789")
private val DialRows: List<String> = listOf("123", "456", "789", "*0#")
