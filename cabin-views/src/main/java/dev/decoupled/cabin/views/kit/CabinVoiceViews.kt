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
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.voice.CabinAssistantState
import dev.decoupled.cabin.foundation.voice.CabinListeningBars
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
import dev.decoupled.cabin.foundation.voice.cabinListeningBarHeights
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Push-to-talk mic button. Filled while the assistant listens; shows the
 * mic-off icon and does nothing while unavailable. `NavigateSimple`,
 * allowed in every drive state. The Views twin of the Compose
 * `CabinVoiceMicButton`.
 */
class CabinVoiceMicButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val button = CabinIconButtonView(context)

    init {
        button.interaction = CabinInteraction.NavigateSimple
        addView(button)
        bind(CabinVoicePhase.Idle) {}
    }

    fun bind(phase: CabinVoicePhase, onClick: () -> Unit) {
        val unavailable = phase == CabinVoicePhase.Unavailable
        button.setIcon(
            if (unavailable) R.drawable.cabin_ic_mic_off else R.drawable.cabin_ic_mic,
            context.getString(if (unavailable) UnavailableLabel else AssistantLabel),
        )
        button.style = if (phase == CabinVoicePhase.Listening) CabinButtonStyle.Filled else CabinButtonStyle.Tonal
        button.setOnClickListener { if (!unavailable) onClick() }
    }

    /** Uses [host] instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = button.setCompliance(host)

    @get:VisibleForTesting
    internal val buttonView: CabinIconButtonView get() = button
}

/**
 * Listening indicator: a row of bars sized from the host's input level
 * while listening, flat otherwise. It does not animate on its own. Read-only
 * (`Glance`); the phase is announced politely. The Views twin of the
 * Compose `CabinListeningIndicator`.
 */
class CabinListeningIndicatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var phase = CabinVoicePhase.Idle

    @get:VisibleForTesting
    internal var heights: List<Float> = cabinListeningBarHeights(0f)
        private set

    init {
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    @JvmOverloads
    fun bind(phase: CabinVoicePhase, level: Float = 0f) {
        this.phase = phase
        heights = cabinListeningBarHeights(if (phase == CabinVoicePhase.Listening) level else 0f)
        contentDescription = when (phase) {
            CabinVoicePhase.Listening -> context.getString(R.string.cabin_views_kit_voice_listening)
            CabinVoicePhase.Thinking -> context.getString(R.string.cabin_views_kit_voice_thinking)
            CabinVoicePhase.Speaking -> context.getString(R.string.cabin_views_kit_voice_speaking)
            CabinVoicePhase.Unavailable -> context.getString(R.string.cabin_views_kit_voice_unavailable)
            CabinVoicePhase.Idle -> null
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(px(CabinKitDimens.LISTENING_WIDTH), px(CabinKitDimens.LISTENING_HEIGHT))
    }

    override fun onDraw(canvas: Canvas) {
        val p = KitPalette(context)
        paint.color = if (phase == CabinVoicePhase.Unavailable) p.look.onSurfaceMuted else p.colors.primary
        val bar = px(CabinKitDimens.LISTENING_BAR).toFloat()
        val gap = (width - bar * CabinListeningBars) / (CabinListeningBars - 1)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        heights.forEachIndexed { i, h ->
            val barHeight = height * h
            val index = if (rtl) CabinListeningBars - 1 - i else i
            val left = index * (bar + gap)
            rect.set(left, (height - barHeight) / 2f, left + bar, (height + barHeight) / 2f)
            canvas.drawRoundRect(rect, bar / 2f, bar / 2f, paint)
        }
    }
}

private val UnavailableLabel = R.string.cabin_views_kit_voice_unavailable
private val AssistantLabel = R.string.cabin_views_kit_voice_assistant

/**
 * The assistant's panel: listening indicator, close, what it heard and
 * what it says, and [contentSlot] for results or a confirmation. The host
 * owns the window and keeps it clear of the dock, climate bar and driving
 * zone. Text changes are announced politely. The Views twin of the
 * Compose `CabinAssistantSurface`.
 */
class CabinAssistantSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val indicator = CabinListeningIndicatorView(context)
    private val close = CabinIconButtonView(context)
    private val transcript = TextView(context)
    private val response = TextView(context)

    /** Put results, suggestions or a confirmation here. */
    val contentSlot = FrameLayout(context)

    init {
        orientation = VERTICAL
        val pad = px(CabinKitDimens.gapLg)
        setPadding(pad, pad, pad, pad)
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(indicator)
            addView(View(context), LayoutParams(0, 0, 1f))
            addView(close)
        }
        close.interaction = CabinInteraction.NavigateSimple
        close.setIcon(CabinIcons.Close, context.getString(R.string.cabin_views_kit_assistant_close))
        transcript.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        response.typeface = MediumTypeface
        response.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        transcript.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        response.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        listOf(header, transcript, response, contentSlot).forEach {
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    fun bind(state: CabinAssistantState, onClose: () -> Unit) {
        val p = KitPalette(context)
        val edge = px(CabinKitDimens.HAIRLINE)
        background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerLargePx, p.colors.outline, edge)
        indicator.bind(state.phase, state.level)
        close.setOnClickListener { onClose() }
        transcript.text = state.transcript.orEmpty()
        transcript.visibility = if (state.transcript == null) GONE else VISIBLE
        transcript.setTextColor(p.look.onSurfaceVariant)
        response.text = state.response.orEmpty()
        response.visibility = if (state.response == null) GONE else VISIBLE
        response.setTextColor(p.colors.onSurface)
    }

    @get:VisibleForTesting
    internal val responseText: CharSequence get() = response.text

    @get:VisibleForTesting
    internal val closeButton: CabinIconButtonView get() = close
}
