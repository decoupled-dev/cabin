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
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Dialog panel for the Views kit: a title, optional supporting text, an
 * optional body (a short select list) and at most two actions. The confirm
 * action is Filled and sits at the end; the dismiss action is Tonal. The Views
 * twin of the Compose `CabinDialog`; car-ui-lib `AlertDialogBuilder` parity
 * for alert, confirm and list-select.
 *
 * Use [CabinDialog.show] to put it in a window over the look's scrim, or
 * place the panel yourself (for example in a Scalable UI panel).
 */
class CabinDialogView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    /** One dialog action; the Restriction Engine gates it by [interaction]. */
    data class Action(val label: CharSequence, val onClick: () -> Unit, val interaction: CabinInteraction)

    private val titleView = TextView(context)
    private val textView = TextView(context)
    private val bodySlot = FrameLayout(context)
    private val actionsRow = LinearLayout(context)
    private val confirmButton = CabinButtonView(context)
    private val dismissButton = CabinButtonView(context)

    init {
        orientation = VERTICAL
        val p = KitPalette(context)
        val gapXl = px(CabinKitDimens.gapXl)
        val gapMd = px(CabinKitDimens.gapMd)
        setPadding(gapXl, gapXl, gapXl, gapXl)
        background = roundRect(p.colors.container, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))

        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        titleView.setTextColor(p.colors.onSurface)
        titleView.maxLines = 2
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.isAccessibilityHeading = true
        textView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        textView.setTextColor(p.look.onSurfaceVariant)

        actionsRow.orientation = HORIZONTAL
        actionsRow.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        confirmButton.style = CabinButtonStyle.Filled
        dismissButton.style = CabinButtonStyle.Tonal
        listOf(confirmButton, dismissButton).forEach { it.minWidthDp = CabinKitDimens.DIALOG_ACTION_MIN_WIDTH }
        actionsRow.addView(
            dismissButton,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = gapMd },
        )
        actionsRow.addView(confirmButton, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        fun spaced() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = gapMd }
        addView(titleView, spaced())
        addView(textView, spaced())
        addView(bodySlot, spaced())
        addView(
            actionsRow,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = px(CabinKitDimens.gapSm) },
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val max = px(CabinKitDimens.DIALOG_MAX_WIDTH)
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val spec = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED || width > max) {
            MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST)
        } else {
            widthMeasureSpec
        }
        super.onMeasure(spec, heightMeasureSpec)
    }

    /**
     * Sets everything the panel shows. [confirm] is required; [dismiss],
     * [text] and [body] are optional.
     */
    @JvmOverloads
    fun bind(
        title: CharSequence,
        confirm: Action,
        text: CharSequence? = null,
        dismiss: Action? = null,
        body: View? = null,
    ) {
        titleView.text = title
        textView.text = text
        textView.visibility = if (text == null) GONE else VISIBLE
        bodySlot.removeAllViews()
        if (body != null) {
            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            )
            bodySlot.addView(body, params)
        }
        bodySlot.visibility = if (body == null) GONE else VISIBLE
        confirmButton.bindAction(confirm)
        dismissButton.visibility = if (dismiss == null) GONE else VISIBLE
        if (dismiss != null) dismissButton.bindAction(dismiss)
    }

    /** Uses [host] for both actions instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        confirmButton.setCompliance(host)
        dismissButton.setCompliance(host)
    }

    @get:VisibleForTesting
    internal val confirm: CabinButtonView get() = confirmButton

    @get:VisibleForTesting
    internal val dismiss: CabinButtonView get() = dismissButton

    private fun CabinButtonView.bindAction(action: Action) {
        text = action.label
        interaction = action.interaction
        setOnClickListener { action.onClick() }
    }
}

/** Shows a [CabinDialogView] in a window. */
object CabinDialog {
    /**
     * Shows a modal dialog: the panel centered over the look's scrim, which
     * replaces the platform window dim. Back calls [onDismissRequest];
     * tapping the scrim does nothing. The actions do not dismiss the dialog
     * by themselves; call [Dialog.dismiss] from them.
     *
     * [context] must carry a Cabin theme. [host] gates the actions; without it
     * the nearest host installed on the dialog's root applies, and with none
     * the actions are blocked (fail closed).
     */
    @JvmStatic
    @JvmOverloads
    fun show(
        context: Context,
        title: CharSequence,
        confirm: CabinDialogView.Action,
        onDismissRequest: () -> Unit,
        text: CharSequence? = null,
        dismiss: CabinDialogView.Action? = null,
        body: View? = null,
        host: CabinComplianceHost? = null,
    ): Dialog {
        val panel = CabinDialogView(context).apply {
            bind(title, confirm, text, dismiss, body)
            if (host != null) setCompliance(host)
        }
        val scrim = FrameLayout(context).apply {
            setBackgroundColor(KitPalette(context).colors.scrim)
            val gapXl = px(CabinKitDimens.gapXl)
            setPadding(gapXl, gapXl, gapXl, gapXl)
            addView(
                panel,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
        }
        return Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(scrim)
            window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setDimAmount(0f)
            }
            setCanceledOnTouchOutside(false)
            setOnCancelListener { onDismissRequest() }
            show()
        }
    }
}
