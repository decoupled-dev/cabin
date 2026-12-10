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
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.foundation.kit.cabinLimitText
import dev.decoupled.cabin.foundation.notification.CabinHeadsUpMaxButtons
import dev.decoupled.cabin.foundation.notification.CabinNotification
import dev.decoupled.cabin.foundation.notification.CabinNotificationAction
import dev.decoupled.cabin.foundation.notification.CabinNotificationButtonKind
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * One notification: app name, title, text, then its buttons. Tapping the
 * card opens it; everything is `NavigateSimple`. Message text
 * (`CabinNotification.isMessage`) shows only while the Restriction Engine
 * allows it; all text is cut to the engine's string limit. Play and mute
 * buttons get their icons (CDD 3.8.3). The Views twin of the Compose
 * `CabinNotificationCard`.
 */
open class CabinNotificationCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val card = CabinCardView(context)
    private val app = TextView(context)
    private val title = TextView(context)
    private val body = TextView(context)
    private val dismiss = CabinIconButtonView(context)
    private val buttonRow = LinearLayout(context)
    private var notification: CabinNotification? = null
    private var onAction: (CabinNotificationAction) -> Unit = {}
    private var host: CabinComplianceHost? = null

    /** Most buttons to show, in order. */
    var maxButtons: Int = Int.MAX_VALUE
        set(value) {
            field = value
            refresh()
        }

    init {
        val p = KitPalette(context)
        val top = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        app.labelStyle()
        app.setTextColor(p.look.onSurfaceMuted)
        title.typeface = MediumTypeface
        title.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        title.setTextColor(p.colors.onSurface)
        title.maxLines = 1
        body.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        body.setTextColor(p.look.onSurfaceVariant)
        body.maxLines = 2
        listOf(title, body).forEach { it.ellipsize = TextUtils.TruncateAt.END }
        listOf(app, title, body).forEach { texts.addView(it) }
        top.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        dismiss.interaction = CabinInteraction.NavigateSimple
        dismiss.style = CabinButtonStyle.Plain
        dismiss.setIcon(R.drawable.cabin_ic_close, context.getString(R.string.cabin_views_kit_notification_dismiss))
        top.addView(dismiss)
        card.addView(top, matchWidth())
        buttonRow.orientation = LinearLayout.HORIZONTAL
        card.addView(
            buttonRow,
            matchWidth().apply {
                topMargin = px(CabinKitDimens.gapMd)
            },
        )
        addView(card, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun bind(notification: CabinNotification, onAction: (CabinNotificationAction) -> Unit) {
        this.notification = notification
        this.onAction = onAction
        val key = notification.key
        card.bind({ onAction(CabinNotificationAction.Open(key)) }, CabinInteraction.NavigateSimple)
        dismiss.visibility = if (notification.dismissible) VISIBLE else GONE
        dismiss.setOnClickListener { onAction(CabinNotificationAction.Dismiss(key)) }
        refresh()
    }

    /** Uses [host] for the card, its text and its buttons instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        gate.setExplicit(host)
        card.setCompliance(host)
        dismiss.setCompliance(host)
        buttons.forEach { it.setCompliance(host) }
    }

    @get:VisibleForTesting
    internal val buttons: List<CabinButtonView>
        get() = (0 until buttonRow.childCount).map { buttonRow.getChildAt(it) as CabinButtonView }

    @get:VisibleForTesting
    internal val bodyText: CharSequence get() = body.text

    @get:VisibleForTesting
    internal val cardView: View get() = card

    @get:VisibleForTesting
    internal val dismissView: View get() = dismiss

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
        if (gate == null || buttonRow == null) return
        val n = notification ?: return
        val limit = gate.maxStringLength()
        app.text = n.appName
        title.text = cabinLimitText(n.title, limit)
        val text = n.text?.takeIf { !n.isMessage || gate.allowsMessageText() }
        body.text = when {
            text != null -> cabinLimitText(text, limit)
            n.isMessage -> context.getString(R.string.cabin_views_kit_message_new)
            else -> ""
        }
        body.visibility = if (body.text.isEmpty()) GONE else VISIBLE
        buttonRow.removeAllViews()
        val gap = px(CabinKitDimens.gapMd)
        n.buttons.take(maxButtons.coerceAtLeast(0)).forEachIndexed { i, b ->
            val button = CabinButtonView(context)
            button.interaction = CabinInteraction.NavigateSimple
            button.text = cabinLimitText(b.label, limit)
            val icon = when (b.kind) {
                CabinNotificationButtonKind.Play -> R.drawable.cabin_ic_play
                CabinNotificationButtonKind.Mute -> R.drawable.cabin_ic_volume
                CabinNotificationButtonKind.Default -> 0
            }
            if (icon != 0) {
                val size = px(CabinKitDimens.iconMd)
                val drawable = context.kitIcon(icon, button.currentTextColor).apply { setBounds(0, 0, size, size) }
                button.setCompoundDrawablesRelative(drawable, null, null, null)
                button.compoundDrawablePadding = px(CabinKitDimens.gapSm)
            }
            button.setCompliance(host)
            button.setOnClickListener { onAction(CabinNotificationAction.Button(n.key, b.id)) }
            buttonRow.addView(
                button,
                weightedButton(if (i > 0) gap else 0),
            )
        }
        buttonRow.visibility = if (buttonRow.childCount == 0) GONE else VISIBLE
    }
}

/**
 * Heads-up form of [CabinNotificationCardView]: two buttons at most,
 * announced politely. Panel-hostable; takes its width from its container.
 * The Views twin of the Compose `CabinHeadsUpNotification`.
 */
class CabinHeadsUpNotificationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinNotificationCardView(context, attrs, defStyleAttr) {
    init {
        maxButtons = CabinHeadsUpMaxButtons
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }
}

/**
 * Notification center: a header with clear all, then the cards, newest
 * first as given. Shows at most the engine's item limit (`LIMIT_CONTENT`),
 * then a "More when parked" hint. Empty shows a quiet empty state. The
 * Views twin of the Compose `CabinNotificationCenter`.
 */
class CabinNotificationCenterView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val header = CabinSectionHeaderView(context)
    private val scroll = ScrollView(context)
    private val list = LinearLayout(context)
    private val more = CabinRestrictedHintView(context)
    private val empty = CabinStateMessageView(context)
    private var notifications: List<CabinNotification> = emptyList()
    private var onAction: (CabinNotificationAction) -> Unit = {}
    private var host: CabinComplianceHost? = null

    init {
        orientation = VERTICAL
        header.title = context.getString(R.string.cabin_views_kit_notification_center)
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        list.orientation = VERTICAL
        scroll.addView(list)
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        empty.bind(CabinStateKind.Empty, context.getString(R.string.cabin_views_kit_notification_empty))
        addView(empty, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        more.text = context.getString(R.string.cabin_views_kit_list_more_when_parked)
    }

    fun bind(notifications: List<CabinNotification>, onAction: (CabinNotificationAction) -> Unit) {
        this.notifications = notifications
        this.onAction = onAction
        refresh()
    }

    /** Uses [host] for every card and the header instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        this.host = host
        gate.setExplicit(host)
        header.setCompliance(host)
        refresh()
    }

    @get:VisibleForTesting
    internal val cards: List<CabinNotificationCardView>
        get() = (0 until list.childCount).mapNotNull { list.getChildAt(it) as? CabinNotificationCardView }

    @get:VisibleForTesting
    internal val showsMoreHint: Boolean get() = more.parent != null

    @get:VisibleForTesting
    internal val showsEmpty: Boolean get() = empty.visibility == VISIBLE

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
        if (gate == null || list == null) return
        val all = notifications
        header.setAction(
            if (all.any { it.dismissible }) context.getString(ClearAllLabel) else null,
            { onAction(CabinNotificationAction.ClearAll) },
            CabinInteraction.NavigateSimple,
        )
        val limit = gate.maxContentItems()
        val shown = if (limit != null) all.take(limit) else all
        list.removeAllViews()
        val gap = px(CabinKitDimens.gapMd)
        shown.forEach { n ->
            val card = CabinNotificationCardView(context)
            card.setCompliance(host)
            card.bind(n, onAction)
            list.addView(card, stacked(gap))
        }
        if (shown.size < all.size) {
            list.addView(more, stacked(gap))
        }
        empty.visibility = if (all.isEmpty()) VISIBLE else GONE
        scroll.visibility = if (all.isEmpty()) GONE else VISIBLE
    }
}

private fun matchWidth() = LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.MATCH_PARENT,
    LinearLayout.LayoutParams.WRAP_CONTENT,
)

private fun weightedButton(start: Int) = LinearLayout.LayoutParams(
    0,
    LinearLayout.LayoutParams.WRAP_CONTENT,
    1f,
).apply {
    marginStart = start
}

private fun stacked(top: Int) = matchWidth().apply { topMargin = top }

private val ClearAllLabel = R.string.cabin_views_kit_notification_clear_all
