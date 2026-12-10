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
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.tokens.CabinTokens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.tokens.R as TokensR

// Feedback pieces for the Views kit, the twins of the Compose CabinToast,
// CabinToastHost, CabinBanner, CabinStateMessage, CabinBadge and
// CabinStatusPill. Severity and state kinds come from cabin-foundation, so
// both stacks share them.

/** One optional action on a toast, banner or state message; gated by [interaction]. */
data class CabinFeedbackAction(val label: CharSequence, val onClick: () -> Unit, val interaction: CabinInteraction)

/** Container, content, accent and default icon for a severity in the current look. */
internal data class SeverityColors(
    @ColorInt val container: Int,
    @ColorInt val content: Int,
    @ColorInt val accent: Int,
    @DrawableRes val icon: Int,
)

internal fun KitPalette.severity(severity: CabinSeverity): SeverityColors = when (severity) {
    CabinSeverity.Info -> SeverityColors(look.surfaceContainerHigh, colors.onSurface, colors.onSurface, CabinIcons.Info)
    CabinSeverity.Success -> SeverityColors(
        look.chargingContainer,
        colors.onSurface,
        colors.charging,
        CabinIcons.Success,
    )
    CabinSeverity.Warning -> SeverityColors(look.warningContainer, colors.onSurface, colors.warning, CabinIcons.Warning)
    CabinSeverity.Error -> SeverityColors(look.errorContainer, colors.onSurface, colors.error, CabinIcons.Fault)
}

/** [text] prefixed with the severity name for speech; Info is spoken as is. */
internal fun Context.spoken(severity: CabinSeverity, text: CharSequence): String {
    val name = when (severity) {
        CabinSeverity.Info -> return text.toString()
        CabinSeverity.Success -> R.string.cabin_views_kit_severity_success
        CabinSeverity.Warning -> R.string.cabin_views_kit_severity_warning
        CabinSeverity.Error -> R.string.cabin_views_kit_severity_error
    }
    return getString(R.string.cabin_views_kit_severity_message, getString(name), text)
}

internal val CabinSeverity.liveRegion: Int
    get() = if (this == CabinSeverity.Error) View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE else View.ACCESSIBILITY_LIVE_REGION_POLITE

/** Caps [spec]'s size at [maxPx]. */
internal fun capWidth(spec: Int, maxPx: Int): Int {
    val mode = View.MeasureSpec.getMode(spec)
    val size = View.MeasureSpec.getSize(spec)
    return when (mode) {
        View.MeasureSpec.UNSPECIFIED -> View.MeasureSpec.makeMeasureSpec(maxPx, View.MeasureSpec.AT_MOST)
        else -> View.MeasureSpec.makeMeasureSpec(minOf(size, maxPx), mode)
    }
}

/** A single-line spoken group: icon and text read as one item, announced when it changes. */
private fun LinearLayout.speakAsOne(description: String, liveRegion: Int) {
    contentDescription = description
    accessibilityLiveRegion = liveRegion
    isScreenReaderFocusable = true
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
}

private fun View.hideFromSpeech() {
    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
}

// ---------------------------------------------------------------- toast

/**
 * Short message pill by severity, with at most one action; the Views twin
 * of the Compose `CabinToast`. A live region: polite, or assertive for
 * Error. Show and time it with [CabinToastHostView].
 */
class CabinToastView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val content = LinearLayout(context)
    private val iconView = ImageView(context)
    private val messageView = TextView(context)

    @get:VisibleForTesting
    internal val actionButton = CabinButtonView(context)

    @get:VisibleForTesting
    internal val spokenGroup: View get() = content

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = px(CabinKitDimens.touchMin)
        content.orientation = HORIZONTAL
        content.gravity = Gravity.CENTER_VERTICAL
        val iconSize = px(CabinKitDimens.iconMd)
        content.addView(iconView, LayoutParams(iconSize, iconSize).apply { marginEnd = px(CabinKitDimens.gapMd) })
        content.addView(messageView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        iconView.hideFromSpeech()
        messageView.hideFromSpeech()
        messageView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        messageView.maxLines = 1
        messageView.ellipsize = TextUtils.TruncateAt.END
        addView(content, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        actionButton.style = CabinButtonStyle.Plain
        addView(
            actionButton,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = px(CabinKitDimens.gapMd)
            },
        )
        bind("")
    }

    @JvmOverloads
    fun bind(message: CharSequence, severity: CabinSeverity = CabinSeverity.Info, action: CabinFeedbackAction? = null) {
        val p = KitPalette(context)
        val s = p.severity(severity)
        background = roundRect(s.container, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        messageView.text = message
        messageView.setTextColor(s.content)
        iconView.visibility = if (severity == CabinSeverity.Info) GONE else VISIBLE
        iconView.setImageDrawable(context.kitIcon(s.icon, s.accent))
        content.speakAsOne(context.spoken(severity, message), severity.liveRegion)
        actionButton.bindAction(action)
        val gapLg = px(CabinKitDimens.gapLg)
        setPaddingRelative(gapLg, 0, if (action != null) 0 else gapLg, 0)
    }

    /** Uses [host] for the action instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = actionButton.setCompliance(host)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(capWidth(widthMeasureSpec, px(CabinKitDimens.TOAST_MAX_WIDTH)), heightMeasureSpec)
    }
}

private fun CabinButtonView.bindAction(action: CabinFeedbackAction?) {
    visibility = if (action == null) View.GONE else View.VISIBLE
    text = action?.label
    interaction = action?.interaction
    setOnClickListener { action?.onClick?.invoke() }
}

/**
 * Shows its [toast] at the bottom center, a large gap above the bottom
 * edge, and calls back after a timeout; the Views twin of the Compose
 * `CabinToastHost`. Make it fill the region the toast floats over.
 */
class CabinToastHostView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** The toast to bind before [show]. */
    val toast = CabinToastView(context)

    private val timeout = Runnable { onTimeout?.invoke() }
    private var onTimeout: (() -> Unit)? = null

    init {
        val gapLg = px(CabinKitDimens.gapLg)
        setPadding(gapLg, 0, gapLg, gapLg)
        clipToPadding = false
        toast.visibility = GONE
        addView(
            toast,
            LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            ),
        )
    }

    /** True between [show] and [hide]. */
    var showing: Boolean = false
        private set

    /**
     * Fades the toast in. After [durationMillis] it calls [onTimeout]; the
     * caller then calls [hide].
     */
    @JvmOverloads
    fun show(onTimeout: () -> Unit, durationMillis: Long = CabinKitDimens.TOAST_DURATION_MILLIS) {
        this.onTimeout = onTimeout
        removeCallbacks(timeout)
        showing = true
        toast.animate().cancel()
        if (toast.visibility != VISIBLE) toast.alpha = 0f
        toast.visibility = VISIBLE
        toast.animate().alpha(1f).setDuration(FadeMillis).start()
        postDelayed(timeout, durationMillis)
    }

    /** Fades the toast out and cancels a pending timeout. */
    fun hide() {
        showing = false
        removeCallbacks(timeout)
        toast.animate().cancel()
        toast.animate().alpha(0f).setDuration(FadeMillis).withEndAction { toast.visibility = GONE }.start()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(timeout)
        super.onDetachedFromWindow()
    }

    private companion object {
        val FadeMillis: Long = CabinTokens.Motion.Medium.durationMs.toLong()
    }
}

// ---------------------------------------------------------------- banner

/**
 * Full-width inline notice by severity: leading icon, optional title above
 * the message, at most one action and an optional dismiss button; the Views
 * twin of the Compose `CabinBanner`. A live region: polite, or assertive for
 * Error. Dismiss is gated as `NavigateSimple`.
 */
class CabinBannerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val content = LinearLayout(context)
    private val iconView = ImageView(context)
    private val titleView = TextView(context)
    private val messageView = TextView(context)

    @get:VisibleForTesting
    internal val actionButton = CabinButtonView(context)

    @get:VisibleForTesting
    internal val dismissButton = CabinIconButtonView(context)

    @get:VisibleForTesting
    internal val spokenGroup: View get() = content

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = px(CabinKitDimens.listItemMin)
        content.orientation = HORIZONTAL
        content.gravity = Gravity.CENTER_VERTICAL
        val iconSize = px(CabinKitDimens.iconMd)
        content.addView(iconView, LayoutParams(iconSize, iconSize).apply { marginEnd = px(CabinKitDimens.gapLg) })
        val text = LinearLayout(context).apply { orientation = VERTICAL }
        text.addView(titleView)
        text.addView(messageView)
        content.addView(text, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        listOf<View>(iconView, titleView, messageView, text).forEach { it.hideFromSpeech() }
        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        titleView.maxLines = 1
        titleView.ellipsize = TextUtils.TruncateAt.END
        messageView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        messageView.maxLines = 2
        messageView.ellipsize = TextUtils.TruncateAt.END
        addView(content, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        actionButton.style = CabinButtonStyle.Tonal
        addView(actionButton, gapStart())
        dismissButton.style = CabinButtonStyle.Plain
        dismissButton.sizeDp = CabinKitDimens.touchMin
        dismissButton.iconSizeDp = CabinKitDimens.iconMd
        dismissButton.interaction = CabinInteraction.NavigateSimple
        dismissButton.setIcon(CabinIcons.Close, context.getString(R.string.cabin_views_kit_dismiss))
        addView(dismissButton, gapStart())
        bind("")
    }

    private fun gapStart() = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
        marginStart = px(CabinKitDimens.gapMd)
    }

    /**
     * @param onDismiss shows a close button when set
     * @param icon replaces the severity's default leading icon; for a
     *   charging status use Success with `CabinIcons.Bolt`
     */
    @JvmOverloads
    fun bind(
        message: CharSequence,
        severity: CabinSeverity = CabinSeverity.Info,
        title: CharSequence? = null,
        action: CabinFeedbackAction? = null,
        onDismiss: (() -> Unit)? = null,
        @DrawableRes icon: Int = 0,
    ) {
        val p = KitPalette(context)
        val s = p.severity(severity)
        background = roundRect(s.container, p.shape.cornerLargePx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        iconView.setImageDrawable(context.kitIcon(if (icon != 0) icon else s.icon, s.accent))
        titleView.visibility = if (title == null) GONE else VISIBLE
        titleView.text = title
        titleView.setTextColor(s.content)
        messageView.text = message
        messageView.setTextColor(if (title != null) p.look.onSurfaceVariant else s.content)
        val spoken = listOfNotNull(title, message).joinToString(". ")
        content.speakAsOne(context.spoken(severity, spoken), severity.liveRegion)
        actionButton.bindAction(action)
        dismissButton.visibility = if (onDismiss == null) GONE else VISIBLE
        dismissButton.setOnClickListener { onDismiss?.invoke() }
        val gapLg = px(CabinKitDimens.gapLg)
        val gapSm = px(CabinKitDimens.gapSm)
        setPaddingRelative(gapLg, gapSm, if (onDismiss != null) gapSm else gapLg, gapSm)
    }

    /** Uses [host] for the action and dismiss buttons instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) {
        actionButton.setCompliance(host)
        dismissButton.setCompliance(host)
    }
}

// ---------------------------------------------------------------- state message

/** Default icon for a [CabinStateKind] on Views. */
@DrawableRes
fun CabinStateKind.iconRes(): Int = when (this) {
    CabinStateKind.Empty -> CabinIcons.Empty
    CabinStateKind.Error -> CabinIcons.Fault
    CabinStateKind.Offline -> CabinIcons.Offline
    CabinStateKind.SignedOut -> CabinIcons.SignedOut
    CabinStateKind.PlanExpired -> CabinIcons.PlanExpired
    CabinStateKind.NoPermission -> CabinIcons.NoPermission
    CabinStateKind.Restricted -> CabinIcons.Lock
}

/**
 * Full-region message for an empty, failed or unavailable screen: icon,
 * title, optional supporting message and at most one action, centered; the
 * Views twin of the Compose `CabinStateMessage`.
 */
class CabinStateMessageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val iconView = ImageView(context)

    @get:VisibleForTesting
    internal val titleView = TextView(context)

    @get:VisibleForTesting
    internal val messageView = TextView(context)

    @get:VisibleForTesting
    internal val actionButton = CabinButtonView(context)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val gapMd = px(CabinKitDimens.gapMd)
        val icon = px(CabinKitDimens.STATE_ICON)
        iconView.hideFromSpeech()
        addView(iconView, LayoutParams(icon, icon).apply { bottomMargin = gapMd })
        titleView.typeface = MediumTypeface
        titleView.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)
        titleView.gravity = Gravity.CENTER
        titleView.maxLines = 2
        titleView.ellipsize = TextUtils.TruncateAt.END
        titleView.isAccessibilityHeading = true
        addView(titleView)
        messageView.textSizeFrom(TokensR.dimen.cabin_type_role_body_size)
        messageView.gravity = Gravity.CENTER
        addView(
            messageView,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = gapMd },
        )
        actionButton.style = CabinButtonStyle.Tonal
        addView(
            actionButton,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = gapMd + px(CabinKitDimens.gapSm)
            },
        )
        bind(CabinStateKind.Empty, "")
    }

    /** @param icon replaces the kind's default icon */
    @JvmOverloads
    fun bind(
        kind: CabinStateKind,
        title: CharSequence,
        message: CharSequence? = null,
        action: CabinFeedbackAction? = null,
        @DrawableRes icon: Int = kind.iconRes(),
    ) {
        val p = KitPalette(context)
        val tint = if (kind == CabinStateKind.Error) p.colors.error else p.look.onSurfaceVariant
        iconView.setImageDrawable(context.kitIcon(icon, tint))
        titleView.text = title
        titleView.setTextColor(p.colors.onSurface)
        messageView.visibility = if (message == null) GONE else VISIBLE
        messageView.text = message
        messageView.setTextColor(p.look.onSurfaceVariant)
        actionButton.bindAction(action)
    }

    /** Uses [host] for the action instead of the nearest installed one. */
    fun setCompliance(host: CabinComplianceHost?) = actionButton.setCompliance(host)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(capWidth(widthMeasureSpec, px(CabinKitDimens.STATE_MAX_WIDTH)), heightMeasureSpec)
    }
}

// ---------------------------------------------------------------- badge, pill

/**
 * Unread or attention badge: a count, capped at [CabinBadgeView.bind]'s
 * `max` ("99+"), or a dot; the Views twin of the Compose `CabinBadge`.
 * Read-only; it describes itself so the parent can merge it.
 */
class CabinBadgeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : TextView(context, attrs, defStyleAttr) {

    private var dot = true

    init {
        gravity = Gravity.CENTER
        typeface = MediumTypeface
        textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        maxLines = 1
        includeFontPadding = false
        bind(null)
    }

    /**
     * @param count the number to show, or null for a dot
     * @param max highest number shown in full; above it the badge reads "[max]+"
     */
    @JvmOverloads
    fun bind(count: Int?, max: Int = DefaultMax) {
        val p = KitPalette(context)
        dot = count == null
        background = roundRect(p.colors.primary, px(CabinKitDimens.BADGE) / 2f)
        setTextColor(p.colors.onPrimary)
        text = when {
            count == null -> null
            count > max -> context.getString(R.string.cabin_views_kit_badge_overflow, max)
            else -> count.toString()
        }
        contentDescription = if (count == null) {
            context.getString(R.string.cabin_views_kit_badge_dot)
        } else {
            context.getString(R.string.cabin_views_kit_badge_count, count)
        }
        val pad = if (dot) 0 else px(CabinKitDimens.gapSm)
        setPadding(pad, 0, pad, 0)
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (dot) {
            val size = px(CabinKitDimens.BADGE_DOT)
            setMeasuredDimension(size, size)
            return
        }
        val min = px(CabinKitDimens.BADGE)
        minWidth = min
        minHeight = min
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private companion object {
        const val DefaultMax = 99
    }
}

/**
 * Compact, read-only status label in the severity's container color, with
 * an optional leading icon; the Views twin of the Compose `CabinStatusPill`.
 * Not a touch target.
 */
class CabinStatusPillView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val iconView = ImageView(context)
    private val labelView = TextView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val gapMd = px(CabinKitDimens.gapMd)
        setPadding(gapMd, 0, gapMd, 0)
        val icon = px(CabinKitDimens.iconSm)
        addView(iconView, LayoutParams(icon, icon).apply { marginEnd = px(CabinKitDimens.gapSm) })
        addView(labelView)
        iconView.hideFromSpeech()
        labelView.hideFromSpeech()
        labelView.typeface = MediumTypeface
        labelView.textSizeFrom(TokensR.dimen.cabin_type_role_label_size)
        labelView.maxLines = 1
        labelView.ellipsize = TextUtils.TruncateAt.END
        isScreenReaderFocusable = true
        bind("")
    }

    @JvmOverloads
    fun bind(label: CharSequence, severity: CabinSeverity = CabinSeverity.Info, @DrawableRes icon: Int = 0) {
        val p = KitPalette(context)
        val s = p.severity(severity)
        background = roundRect(s.container, p.shape.cornerControlPx, p.colors.outline, px(CabinKitDimens.HAIRLINE))
        labelView.text = label
        labelView.setTextColor(s.content)
        iconView.visibility = if (icon == 0) GONE else VISIBLE
        if (icon != 0) iconView.setImageDrawable(context.kitIcon(icon, s.accent))
        contentDescription = context.spoken(severity, label)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.makeMeasureSpec(px(CabinKitDimens.STATUS_PILL), MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, height)
    }
}
