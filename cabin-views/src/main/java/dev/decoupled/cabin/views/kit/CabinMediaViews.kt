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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.views.CabinFocus
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

/**
 * Minimized media bar, hostable between the system bars as a Scalable UI
 * panel: artwork, title and artist, then previous, play-pause and next, with
 * a thin progress line along the bottom. Transport is `MediaTransport`,
 * allowed in every drive state; tapping the track opens the source
 * (`NavigateSimple`). Put the source's art in [artworkSlot]; it shows an
 * abstract placeholder until then. The Views twin of the Compose
 * `CabinMiniPlayer`.
 */
class CabinMiniPlayerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val info = TrackArea(context)

    /** Holds the artwork; replace its child with the source's art. */
    val artworkSlot = FrameLayout(context)
    private val titleView = TextView(context)
    private val artistView = TextView(context)
    private val previous = CabinIconButtonView(context)
    private val playPause = CabinIconButtonView(context)
    private val next = CabinIconButtonView(context)
    private val progress = CabinProgressBarView(context)

    init {
        val p = KitPalette(context)
        background = roundRect(p.colors.surface, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        val gapMd = px(CabinKitDimens.gapMd)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(gapMd, 0, gapMd, 0)
        }
        artworkSlot.addView(ArtworkPlaceholderView(context))
        artworkSlot.clipToOutline = true
        artworkSlot.background = roundRect(p.look.surfaceContainerHigh, p.shape.cornerMediumPx)
        val texts = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        artistView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        listOf(titleView, artistView).forEach {
            it.maxLines = 1
            it.ellipsize = TextUtils.TruncateAt.END
        }
        titleView.setTextColor(p.colors.onSurface)
        artistView.setTextColor(p.look.onSurfaceVariant)
        texts.addView(titleView)
        texts.addView(artistView)
        val artwork = px(CabinKitDimens.MINI_PLAYER_ARTWORK)
        info.addView(artworkSlot, LinearLayout.LayoutParams(artwork, artwork))
        info.addView(
            texts,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = gapMd },
        )
        row.addView(info, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        previous.setIcon(R.drawable.cabin_ic_previous, context.getString(R.string.cabin_views_kit_media_previous))
        next.setIcon(R.drawable.cabin_ic_next, context.getString(R.string.cabin_views_kit_media_next))
        playPause.style = CabinButtonStyle.Filled
        listOf(previous, playPause, next).forEach {
            it.interaction = CabinInteraction.MediaTransport
            it.sizeDp = CabinKitDimens.control
            row.addView(
                it,
                wrapWithStart(gapMd),
            )
        }
        playPause.layoutParams = (playPause.layoutParams as LinearLayout.LayoutParams).apply {
            width = px(CabinKitDimens.controlLarge)
        }
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        progress.thicknessDp = CabinKitDimens.HAIRLINE * ProgressHairlines
        val gapLg = px(CabinKitDimens.gapLg)
        addView(
            progress,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
                marginStart = gapLg
                marginEnd = gapLg
            },
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.MINI_PLAYER), MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, height)
    }

    fun bind(state: CabinMediaNowPlayingState, onAction: (CabinMediaNowPlayingAction) -> Unit) {
        val title = context.signalText(state.title) { it }
        val artist = context.signalText(state.artist) { it }
        titleView.text = if (state.hasSource) title.text else context.getString(R.string.cabin_views_kit_media_no_source)
        titleView.contentDescription = if (state.hasSource) title.description else null
        artistView.text = artist.text
        artistView.visibility = if (state.hasSource) VISIBLE else GONE
        info.hasSource = state.hasSource
        info.setOnClickListener { if (info.isActive) onAction(CabinMediaNowPlayingAction.OpenSource) }
        playPause.setIcon(
            if (state.isPlaying) R.drawable.cabin_ic_pause else R.drawable.cabin_ic_play,
            context.getString(if (state.isPlaying) PauseLabel else PlayLabel),
        )
        // Product availability: with no source there is nothing to control.
        listOf(previous, playPause, next).forEach { it.isEnabled = state.hasSource }
        previous.setOnClickListener { onAction(CabinMediaNowPlayingAction.Previous) }
        playPause.setOnClickListener { onAction(CabinMediaNowPlayingAction.PlayPause) }
        next.setOnClickListener { onAction(CabinMediaNowPlayingAction.Next) }
        val position = state.positionMs.valueOrNullForViews()
        val duration = state.durationMs.valueOrNullForViews()
        progress.visibility = if (state.hasSource) VISIBLE else GONE
        progress.fraction = if (position != null && duration != null && duration > 0) position.toFloat() / duration else 0f
        info.refresh()
    }

    /** Uses [host] for every control instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        info.gate.setExplicit(host)
        listOf(previous, playPause, next).forEach { it.setCompliance(host) }
    }

    @get:VisibleForTesting
    internal val transport: List<CabinIconButtonView> get() = listOf(previous, playPause, next)

    @get:VisibleForTesting
    internal val trackArea: View get() = info

    @get:VisibleForTesting
    internal val titleText: CharSequence get() = titleView.text

    /** Artwork and texts; tapping opens the source when allowed. */
    private class TrackArea(context: Context) : LinearLayout(context) {
        val gate = KitGate(this) { refresh() }
        var hasSource = false

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            CabinFocus.installRing(this)
        }

        val isActive: Boolean get() = hasSource && gate.allows(CabinInteraction.NavigateSimple)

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

        fun refresh() {
            @Suppress("SENSELESS_COMPARISON")
            if (gate == null) return
            val p = KitPalette(context)
            background = pressable(roundRect(Color.TRANSPARENT, p.shape.cornerMediumPx), p.colors.onSurface, p.shape.cornerMediumPx)
            isEnabled = isActive
        }
    }

    /** Abstract stand-in drawn from the look's colors; decorative only. */
    private class ArtworkPlaceholderView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        override fun onDraw(canvas: Canvas) {
            val p = KitPalette(context)
            val d = minOf(width, height).toFloat()
            canvas.drawColor(blend(p.look.surfaceContainerHigh, p.colors.primary, ArtTint))
            paint.color = p.colors.primary
            canvas.drawCircle(d * ArtLow, height - d * ArtLowY, d * ArtLowR, paint)
            paint.color = withAlpha(p.colors.onSurface, ArtHighAlpha)
            canvas.drawCircle(width - d * ArtHigh, d * ArtHigh, d * ArtHighR, paint)
        }
    }
}

private fun <T> dev.decoupled.cabin.compliance.Signal<T>.valueOrNullForViews(): T? = when (this) {
    is dev.decoupled.cabin.compliance.Signal.Value -> value
    is dev.decoupled.cabin.compliance.Signal.Stale -> last
    else -> null
}

/** Linear blend of two colors, as Compose `lerp`. */
private fun blend(from: Int, to: Int, t: Float): Int {
    fun channel(shift: Int): Int {
        val a = (from shr shift) and ChannelMask
        val b = (to shr shift) and ChannelMask
        return (a + (b - a) * t).toInt() and ChannelMask
    }
    return (channel(AlphaShift) shl AlphaShift) or (channel(RedShift) shl RedShift) or
        (channel(GreenShift) shl GreenShift) or channel(0)
}

private const val ChannelMask = 0xFF
private const val AlphaShift = 24
private const val RedShift = 16
private const val GreenShift = 8

/** Placeholder art proportions, as in the Compose kit. */
private const val ArtTint = 0.28f
private const val ArtLow = 0.12f
private const val ArtLowY = 0.08f
private const val ArtLowR = 0.33f
private const val ArtHigh = 0.33f
private const val ArtHighR = 0.21f
private const val ArtHighAlpha = 0.85f

/** Progress line thickness, in hairlines (matches the Compose mini player). */
private const val ProgressHairlines = 3f

private val PauseLabel = R.string.cabin_views_kit_media_pause
private val PlayLabel = R.string.cabin_views_kit_media_play

private fun wrapWithStart(margin: Int) = LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.WRAP_CONTENT,
    LinearLayout.LayoutParams.WRAP_CONTENT,
).apply { marginStart = margin }
