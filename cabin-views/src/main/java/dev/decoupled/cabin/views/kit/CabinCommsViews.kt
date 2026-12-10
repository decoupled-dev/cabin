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
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCallStatus
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertAction
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertState
import dev.decoupled.cabin.foundation.comms.cabinFormatCallTime
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.cabinLimitText
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Incoming call as a heads-up card: caller, a second line, then decline
 * and answer, nothing else. Both are `NavigateSimple`, allowed in every
 * drive state. The caller line is a polite live region. The Views twin of
 * the Compose `CabinIncomingCallAlert`.
 */
class CabinIncomingCallAlertView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPanelView(context, attrs, defStyleAttr) {

    private val lines = CallerLines(context)
    private val decline = CallButton(context)
    private val answer = CallButton(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val p = KitPalette(context)
        val gap = px(CabinKitDimens.gapMd)
        addView(CallBadge(context, R.drawable.cabin_ic_phone))
        lines.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        addView(lines, weighted(gap))
        decline.paint(R.drawable.cabin_ic_call_end, p.look.errorContainer, p.colors.error)
        decline.contentDescription = context.getString(R.string.cabin_views_kit_call_decline)
        answer.paint(R.drawable.cabin_ic_phone, p.colors.primary, p.colors.onPrimary)
        answer.contentDescription = context.getString(R.string.cabin_views_kit_call_answer)
        addView(decline, callButtonParams(gap))
        addView(answer, callButtonParams(gap))
    }

    fun bind(state: CabinCallState, onAction: (CabinCallAction) -> Unit) {
        lines.bind(state)
        decline.setOnClickListener { onAction(CabinCallAction.Decline) }
        answer.setOnClickListener { onAction(CabinCallAction.Answer) }
    }

    /** Uses [host] for both buttons instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        decline.gate.setExplicit(host)
        answer.gate.setExplicit(host)
    }

    @get:VisibleForTesting
    internal val buttons: List<View> get() = listOf(decline, answer)

    @get:VisibleForTesting
    internal val statusText: CharSequence get() = lines.status.text
}

/**
 * Minimized call bar, hostable as a panel like the mini player: caller and
 * call time, mute, and end call. Tapping the caller opens the in-call
 * screen. Everything is `NavigateSimple`. Takes its width from its
 * container. The Views twin of the Compose `CabinMinimizedCall`.
 */
class CabinMinimizedCallView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val area = OpenArea(context)
    private val lines = CallerLines(context)
    private val mute = CabinIconButtonView(context)
    private val end = CallButton(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val p = KitPalette(context)
        background = roundRect(p.colors.surface, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val gap = px(CabinKitDimens.gapMd)
        setPadding(gap, 0, gap, 0)
        area.addView(CallBadge(context, R.drawable.cabin_ic_phone))
        area.addView(lines, weighted(gap))
        addView(area, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        mute.interaction = CabinInteraction.NavigateSimple
        addView(mute, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = gap })
        end.paint(R.drawable.cabin_ic_call_end, p.look.errorContainer, p.colors.error)
        end.contentDescription = context.getString(R.string.cabin_views_kit_call_end)
        addView(end, callButtonParams(gap))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.MINI_PLAYER), MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, height)
    }

    fun bind(state: CabinCallState, onAction: (CabinCallAction) -> Unit) {
        lines.bind(state)
        val muteLabel = if (state.muted) R.string.cabin_views_kit_call_unmute else R.string.cabin_views_kit_call_mute
        mute.setIcon(
            if (state.muted) R.drawable.cabin_ic_mic_off else R.drawable.cabin_ic_mic,
            context.getString(muteLabel),
        )
        mute.style = if (state.muted) CabinButtonStyle.Filled else CabinButtonStyle.Tonal
        mute.setOnClickListener { onAction(CabinCallAction.ToggleMute) }
        end.setOnClickListener { onAction(CabinCallAction.End) }
        area.setOnClickListener { if (area.isActive) onAction(CabinCallAction.Open) }
    }

    /** Uses [host] for every control instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        area.gate.setExplicit(host)
        mute.setCompliance(host)
        end.gate.setExplicit(host)
    }

    @get:VisibleForTesting
    internal val controls: List<View> get() = listOf(area, mute, end)

    @get:VisibleForTesting
    internal val statusText: CharSequence get() = lines.status.text
}

/**
 * New message as a heads-up card: sender, the message text only while the
 * Restriction Engine allows it (`NO_TEXT_MESSAGE`, parked only; otherwise
 * "New message"), then read aloud and reply by voice, two actions at most.
 * Actions are `NavigateSimple`. The Views twin of the Compose
 * `CabinMessageAlert`.
 */
class CabinMessageAlertView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CabinPanelView(context, attrs, defStyleAttr) {

    private val gate = KitGate(this) { refresh() }
    private val sender = TextView(context)
    private val body = TextView(context)
    private val source = TextView(context)
    private val dismiss = CabinIconButtonView(context)
    private val readAloud = CabinButtonView(context)
    private val reply = CabinButtonView(context)
    private val actions = LinearLayout(context)
    private var state: CabinMessageAlertState? = null

    init {
        val p = KitPalette(context)
        val gap = px(CabinKitDimens.gapMd)
        val top = LinearLayout(context).apply { orientation = HORIZONTAL }
        top.addView(CallBadge(context, R.drawable.cabin_ic_message))
        val texts = LinearLayout(context).apply {
            orientation = VERTICAL
            accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        }
        sender.typeface = MediumTypeface
        sender.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        sender.setTextColor(p.colors.onSurface)
        sender.maxLines = 1
        sender.ellipsize = TextUtils.TruncateAt.END
        body.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        body.setTextColor(p.look.onSurfaceVariant)
        body.maxLines = 2
        body.ellipsize = TextUtils.TruncateAt.END
        source.labelStyle()
        source.setTextColor(p.look.onSurfaceMuted)
        listOf(sender, body, source).forEach { texts.addView(it) }
        top.addView(texts, weighted(gap))
        dismiss.interaction = CabinInteraction.NavigateSimple
        dismiss.style = CabinButtonStyle.Plain
        dismiss.setIcon(R.drawable.cabin_ic_close, context.getString(R.string.cabin_views_kit_message_dismiss))
        top.addView(dismiss)
        addView(top, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        actions.orientation = HORIZONTAL
        readAloud.text = context.getString(R.string.cabin_views_kit_message_read_aloud)
        reply.text = context.getString(R.string.cabin_views_kit_message_reply)
        reply.style = CabinButtonStyle.Filled
        listOf(readAloud, reply).forEachIndexed { i, b ->
            b.interaction = CabinInteraction.NavigateSimple
            actions.addView(
                b,
                LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { if (i > 0) marginStart = gap },
            )
        }
        addView(actions, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = gap })
    }

    fun bind(state: CabinMessageAlertState, onAction: (CabinMessageAlertAction) -> Unit) {
        this.state = state
        val name = context.signalText(state.sender) { it }
        sender.text = name.text
        sender.contentDescription = name.description
        val label = state.source
        source.text = if (label is Signal.Value) label.value else ""
        source.visibility = if (label is Signal.Value) VISIBLE else GONE
        readAloud.visibility = if (state.canReadAloud) VISIBLE else GONE
        reply.visibility = if (state.canReplyByVoice) VISIBLE else GONE
        actions.visibility = if (state.canReadAloud || state.canReplyByVoice) VISIBLE else GONE
        readAloud.setOnClickListener { onAction(CabinMessageAlertAction.ReadAloud) }
        reply.setOnClickListener { onAction(CabinMessageAlertAction.ReplyByVoice) }
        dismiss.setOnClickListener { onAction(CabinMessageAlertAction.Dismiss) }
        refresh()
    }

    /** Uses [host] for the text and every control instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        gate.setExplicit(host)
        dismiss.setCompliance(host)
        readAloud.setCompliance(host)
        reply.setCompliance(host)
    }

    @get:VisibleForTesting
    internal val bodyText: CharSequence get() = body.text

    @get:VisibleForTesting
    internal val actionButtons: List<View> get() = listOf(readAloud, reply, dismiss)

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
        val preview = state?.preview
        body.text = if (gate.allowsMessageText() && preview is Signal.Value) {
            cabinLimitText(preview.value, gate.maxStringLength())
        } else {
            context.getString(R.string.cabin_views_kit_message_new)
        }
    }
}

/** Caller name over the status line: call time, calling, on hold or incoming. */
private class CallerLines(context: Context) : LinearLayout(context) {
    val name = TextView(context)
    val status = TextView(context)

    init {
        orientation = VERTICAL
        val p = KitPalette(context)
        name.typeface = MediumTypeface
        name.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        name.setTextColor(p.colors.onSurface)
        status.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        status.setTextColor(p.look.onSurfaceVariant)
        status.fontFeatureSettings = "tnum"
        listOf(name, status).forEach {
            it.maxLines = 1
            it.ellipsize = TextUtils.TruncateAt.END
            addView(it)
        }
    }

    fun bind(state: CabinCallState) {
        val caller = context.signalText(state.caller) { it }
        name.text = caller.text
        name.contentDescription = caller.description
        status.text = context.callStatus(state)
        status.visibility = if (status.text.isEmpty()) GONE else VISIBLE
    }
}

private fun Context.callStatus(state: CabinCallState): String {
    val elapsed = state.elapsedSeconds
    val detail = state.detail
    return when {
        state.status == CabinCallStatus.Active && elapsed is Signal.Value -> cabinFormatCallTime(elapsed.value)
        state.status == CabinCallStatus.Active && detail is Signal.Value -> detail.value
        state.status == CabinCallStatus.Ringing && detail is Signal.Value -> detail.value
        state.status == CabinCallStatus.Ringing -> getString(R.string.cabin_views_kit_call_incoming)
        state.status == CabinCallStatus.Dialing -> getString(R.string.cabin_views_kit_call_dialing)
        state.status == CabinCallStatus.OnHold -> getString(R.string.cabin_views_kit_call_on_hold)
        else -> ""
    }
}

/** Round icon well leading a call or message row; decorative. */
private class CallBadge(context: Context, @DrawableRes icon: Int) : FrameLayout(context) {
    init {
        val p = KitPalette(context)
        val edge = px(CabinKitDimens.control)
        background = roundRect(p.look.primaryContainer, edge / 2f)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        val image = ImageView(context).apply { setImageDrawable(context.kitIcon(icon, p.look.onPrimaryContainer)) }
        val iconEdge = px(CabinKitDimens.iconMd)
        addView(image, LayoutParams(iconEdge, iconEdge, Gravity.CENTER))
        layoutParams = ViewGroup.LayoutParams(edge, edge)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val edge = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.control), MeasureSpec.EXACTLY)
        super.onMeasure(edge, edge)
    }
}

/** Answer, decline and end: a wide pill in semantic colors, `NavigateSimple`. */
private class CallButton(context: Context) : FrameLayout(context) {
    val gate = KitGate(this) { refresh() }
    private val image = ImageView(context)
    private var icon = 0
    private var container = Color.TRANSPARENT
    private var content = Color.TRANSPARENT

    init {
        isClickable = true
        isFocusable = true
        val iconEdge = px(CabinKitDimens.ICON_LG)
        addView(image, LayoutParams(iconEdge, iconEdge, Gravity.CENTER))
        CabinFocus.installRing(this)
    }

    fun paint(@DrawableRes icon: Int, @ColorInt container: Int, @ColorInt content: Int) {
        this.icon = icon
        this.container = container
        this.content = content
        refresh()
    }

    val isActive: Boolean get() = gate.allows(CabinInteraction.NavigateSimple)

    override fun performClick(): Boolean = isActive && super.performClick()

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val min = gate.touchMinPx()
        val w = maxOf(px(CabinKitDimens.controlLarge), min)
        val h = maxOf(px(CabinKitDimens.control), min)
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY),
        )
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
        if (gate == null || icon == 0) return
        val active = isActive
        val tint = if (active) content else withAlpha(content, CabinKitDimens.DISABLED_ALPHA)
        val radius = px(CabinKitDimens.control) / 2f
        background = pressable(roundRect(container, radius), content, radius)
        image.setImageDrawable(context.kitIcon(icon, tint))
        isEnabled = active
    }
}

/** The tappable caller area of the minimized call; opens the call when allowed. */
private class OpenArea(context: Context) : LinearLayout(context) {
    val gate = KitGate(this) { refresh() }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isClickable = true
        isFocusable = true
        CabinFocus.installRing(this)
        refresh()
    }

    val isActive: Boolean get() = gate.allows(CabinInteraction.NavigateSimple)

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
        background = pressable(roundRect(Color.TRANSPARENT, p.shape.cornerMediumPx), p.colors.onSurface, p.shape.cornerMediumPx)
        isEnabled = isActive
    }
}

private fun View.weighted(start: Int) = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
    marginStart = start
}

private fun callButtonParams(start: Int) = LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.WRAP_CONTENT,
    LinearLayout.LayoutParams.WRAP_CONTENT,
).apply { marginStart = start }
