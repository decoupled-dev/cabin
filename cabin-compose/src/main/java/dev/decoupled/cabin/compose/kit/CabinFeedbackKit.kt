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

package dev.decoupled.cabin.compose.kit

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinLookTheme
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.CabinThemeAccessors
import dev.decoupled.cabin.tokens.CabinTokens
import kotlinx.coroutines.delay

/** Dimensions and timings for the feedback kit, built on [CabinKitMetrics] and the motion tokens. */
internal object CabinFeedbackMetrics {
    /** Widest a dialog panel grows. */
    val dialogMaxWidth: Dp = 720.dp

    /** Minimum width of a dialog action button. */
    val dialogActionMinWidth: Dp = 160.dp

    /** Widest a toast pill grows. */
    val toastMaxWidth: Dp = 880.dp

    /** How long a toast stays up before the host calls back. */
    const val toastDurationMillis: Long = 5_000L

    /** Progress ring diameter and state message icon. */
    val ring: Dp = CabinKitMetrics.statusBar

    /** Progress ring stroke. */
    val ringStroke: Dp = CabinKitMetrics.trackInset

    /** Sweep of the indeterminate ring arc, in degrees. */
    const val ringIndeterminateSweep: Float = 90f

    /** One turn of the indeterminate ring, and one skeleton fade. */
    const val loopMillis: Int = CabinTokens.Motion.Slow.durationMs * 4

    /** Lowest opacity of the skeleton pulse. */
    const val skeletonMinAlpha: Float = 0.4f

    /** Height of one skeleton text line. */
    val skeletonLine: Dp = CabinKitMetrics.badge

    /** Width of the last skeleton line, as a fraction of the block. */
    const val skeletonLastLine: Float = 0.6f

    /** Icon in a state message. */
    val stateIcon: Dp = ring

    /** Widest a state message grows. */
    val stateMaxWidth: Dp = 560.dp

    /** Status pill height. */
    val statusPill: Dp = 40.dp

    /** Step circle diameter. */
    val stepCircle: Dp = CabinKitMetrics.badge * 2

    /** Step connector thickness. */
    val stepLine: Dp = CabinKitMetrics.gapXs

    /** Outline of the current step. */
    val stepOutline: Dp = 2.dp
}

/**
 * True when motion may run: the caller allows it and the system animator
 * scale is not zero ("Remove animations"). When false, components draw one
 * static frame and transitions use the reduced motion token.
 */
@Composable
internal fun cabinMotionEnabled(animated: Boolean): Boolean {
    val resolver = LocalContext.current.contentResolver
    val systemAllows = remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    return animated && systemAllows
}

// ---------------------------------------------------------------- severity

/** Meaning of a feedback message; shared with the Views kit through cabin-foundation. */
typealias CabinSeverity = dev.decoupled.cabin.foundation.kit.CabinSeverity

/** Container, content, accent and icon for [severity] in this look. */
internal fun CabinLookTheme.severityColors(severity: CabinSeverity): CabinNoticeColors = when (severity) {
    CabinSeverity.Info -> noticeColors(CabinNoticeTone.Info).copy(accent = colors.onSurface)
    CabinSeverity.Success -> noticeColors(CabinNoticeTone.Charging).copy(icon = CabinIcons.Success)
    CabinSeverity.Warning -> noticeColors(CabinNoticeTone.Warning)
    CabinSeverity.Error -> noticeColors(CabinNoticeTone.Error)
}

/** [text] prefixed with the severity name for speech; Info is spoken as is. */
@Composable
private fun CabinSeverity.spoken(text: String): String {
    val name = when (this) {
        CabinSeverity.Info -> return text
        CabinSeverity.Success -> R.string.cabin_kit_severity_success
        CabinSeverity.Warning -> R.string.cabin_kit_tone_warning
        CabinSeverity.Error -> R.string.cabin_kit_tone_error
    }
    return stringResource(R.string.cabin_kit_tone_message, stringResource(name), text)
}

private val CabinSeverity.liveRegionMode: LiveRegionMode
    get() = if (this == CabinSeverity.Error) LiveRegionMode.Assertive else LiveRegionMode.Polite

// ---------------------------------------------------------------- dialog

/** One [CabinDialog] action; the Restriction Engine gates it by [interaction]. */
@Immutable
data class CabinDialogAction(val label: String, val onClick: () -> Unit, val interaction: CabinInteraction)

/**
 * Modal dialog: a centered panel over the scrim with a title, optional
 * supporting [text], an optional [content] body (a short select list) and at
 * most two actions. [confirm] is Filled and sits at the end; [dismiss] is
 * Tonal. Back calls [onDismissRequest]; tapping the scrim does nothing.
 */
@Composable
fun CabinDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirm: CabinDialogAction,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismiss: CabinDialogAction? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false)) {
        val look = CabinTheme.look
        // The look's scrim replaces the platform window dim.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        Box(
            Modifier
                .fillMaxSize()
                .background(CabinThemeAccessors.colors.scrim)
                .padding(CabinKitMetrics.gapXl),
            contentAlignment = Alignment.Center,
        ) {
            CabinPanel(
                modifier = modifier.widthIn(max = CabinFeedbackMetrics.dialogMaxWidth),
                contentPadding = PaddingValues(CabinKitMetrics.gapXl),
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            ) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    style = look.type.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (text != null) {
                    Text(text, style = look.type.body, color = look.colors.onSurfaceVariant)
                }
                if (content != null) {
                    Column(Modifier.weight(1f, fill = false), content = content)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = CabinKitMetrics.gapSm),
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd, Alignment.End),
                ) {
                    if (dismiss != null) DialogButton(dismiss, CabinButtonStyle.Tonal)
                    DialogButton(confirm, CabinButtonStyle.Filled)
                }
            }
        }
    }
}

@Composable
private fun DialogButton(action: CabinDialogAction, style: CabinButtonStyle) {
    CabinButton(
        onClick = action.onClick,
        interaction = action.interaction,
        modifier = Modifier.sizeIn(
            minWidth = CabinFeedbackMetrics.dialogActionMinWidth,
            minHeight = CabinKitMetrics.control,
        ),
        style = style,
    ) {
        CabinLabel(action.label)
    }
}

// ---------------------------------------------------------------- toast

/** The one optional [CabinToast] action; the Restriction Engine gates it by [interaction]. */
@Immutable
data class CabinToastAction(val label: String, val onClick: () -> Unit, val interaction: CabinInteraction)

/**
 * Brief, single-line message in a pill. Info has no icon; other severities
 * lead with theirs. A live region: polite, or assertive for Error. Place and
 * time it with [CabinToastHost].
 */
@Composable
fun CabinToast(
    message: String,
    modifier: Modifier = Modifier,
    severity: CabinSeverity = CabinSeverity.Info,
    action: CabinToastAction? = null,
) {
    val look = CabinTheme.look
    val s = look.severityColors(severity)
    val spoken = severity.spoken(message)
    CabinSurface(
        modifier = modifier.widthIn(max = CabinFeedbackMetrics.toastMaxWidth),
        shape = look.shapes.control,
        color = s.container,
        contentColor = s.content,
    ) {
        Row(
            Modifier
                .heightIn(min = CabinKitMetrics.touchMin)
                .padding(start = CabinKitMetrics.gapLg, end = if (action != null) 0.dp else CabinKitMetrics.gapLg),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f, fill = false)
                    .semantics(mergeDescendants = true) {
                        contentDescription = spoken
                        liveRegion = severity.liveRegionMode
                    },
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (severity != CabinSeverity.Info) {
                    Icon(
                        s.icon,
                        contentDescription = null,
                        tint = s.accent,
                        modifier = Modifier.size(CabinKitMetrics.iconMd),
                    )
                }
                Text(message, style = look.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (action != null) {
                CabinButton(
                    onClick = action.onClick,
                    interaction = action.interaction,
                    style = CabinButtonStyle.Plain,
                    contentPadding = PaddingValues(horizontal = CabinKitMetrics.gapLg),
                ) {
                    CabinLabel(action.label)
                }
            }
        }
    }
}

/**
 * Shows [content] (a [CabinToast]) at the bottom center of the host's bounds,
 * [bottomPadding] above the bottom edge, while [visible]. After
 * [durationMillis] it calls [onTimeout]; the caller then clears [visible].
 * Fades with the medium motion token, or cuts when motion is reduced.
 */
@Composable
fun CabinToastHost(
    visible: Boolean,
    onTimeout: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Long = CabinFeedbackMetrics.toastDurationMillis,
    bottomPadding: Dp = CabinKitMetrics.gapLg,
    content: @Composable () -> Unit,
) {
    val currentOnTimeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(visible, durationMillis) {
        if (visible) {
            delay(durationMillis)
            currentOnTimeout()
        }
    }
    val fadeMillis = if (cabinMotionEnabled(animated = true)) {
        CabinTokens.Motion.Medium.durationMs
    } else {
        CabinTokens.Motion.Reduced.durationMs
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(fadeMillis), label = "CabinToastHost")
    Box(
        modifier
            .fillMaxSize()
            .padding(start = CabinKitMetrics.gapLg, end = CabinKitMetrics.gapLg, bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (visible || alpha > 0f) {
            Box(Modifier.graphicsLayer { this.alpha = alpha }) { content() }
        }
    }
}

// ---------------------------------------------------------------- banner

/** The one optional [CabinBanner] action; the Restriction Engine gates it by [interaction]. */
@Immutable
data class CabinBannerAction(val label: String, val onClick: () -> Unit, val interaction: CabinInteraction)

/**
 * Full-width inline notice by [severity]: leading icon, optional [title]
 * above the [message], at most one [action] and an optional dismiss button.
 * A live region: polite, or assertive for Error. Dismiss is gated as
 * [CabinInteraction.NavigateSimple].
 *
 * For a charging status use [CabinSeverity.Success] with
 * `icon = CabinIcons.Bolt`; the colors are the locked charging role.
 *
 * @param icon replaces the severity's default leading icon
 */
@Composable
fun CabinBanner(
    message: String,
    modifier: Modifier = Modifier,
    severity: CabinSeverity = CabinSeverity.Info,
    title: String? = null,
    action: CabinBannerAction? = null,
    onDismiss: (() -> Unit)? = null,
    icon: ImageVector? = null,
) {
    val look = CabinTheme.look
    val s = look.severityColors(severity)
    val spoken = severity.spoken(listOfNotNull(title, message).joinToString(". "))
    CabinSurface(
        modifier = modifier.fillMaxWidth(),
        shape = look.shapes.large,
        color = s.container,
        contentColor = s.content,
    ) {
        Row(
            Modifier
                .heightIn(min = CabinKitMetrics.listItemMin)
                .padding(
                    start = CabinKitMetrics.gapLg,
                    top = CabinKitMetrics.gapSm,
                    end = if (onDismiss != null) CabinKitMetrics.gapSm else CabinKitMetrics.gapLg,
                    bottom = CabinKitMetrics.gapSm,
                ),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {
                        contentDescription = spoken
                        liveRegion = severity.liveRegionMode
                    },
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    icon ?: s.icon,
                    contentDescription = null,
                    tint = s.accent,
                    modifier = Modifier.size(CabinKitMetrics.iconMd),
                )
                Column(Modifier.weight(1f)) {
                    if (title != null) {
                        Text(title, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        message,
                        style = look.type.body,
                        color = if (title != null) look.colors.onSurfaceVariant else s.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (action != null) {
                CabinButton(
                    onClick = action.onClick,
                    interaction = action.interaction,
                    style = CabinButtonStyle.Tonal,
                    contentPadding = PaddingValues(horizontal = CabinKitMetrics.gapLg),
                ) {
                    CabinLabel(action.label)
                }
            }
            if (onDismiss != null) {
                CabinIconButton(
                    icon = CabinIcons.Close,
                    contentDescription = stringResource(R.string.cabin_kit_dismiss),
                    onClick = onDismiss,
                    interaction = CabinInteraction.NavigateSimple,
                    style = CabinButtonStyle.Plain,
                    size = CabinKitMetrics.touchMin,
                    iconSize = CabinKitMetrics.iconMd,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- progress ring

/**
 * Circular progress. With a [fraction] (clamped to 0..1) the arc fills
 * clockwise from the top; with null it is indeterminate and a quarter arc
 * turns. The arc holds still when [animated] is false or motion is reduced.
 */
@Composable
fun CabinProgressRing(
    modifier: Modifier = Modifier,
    fraction: Float? = null,
    size: Dp = CabinFeedbackMetrics.ring,
    strokeWidth: Dp = CabinFeedbackMetrics.ringStroke,
    color: Color = CabinTheme.look.colors.primary,
    trackColor: Color = CabinTheme.look.colors.surfaceHigh,
    animated: Boolean = true,
) {
    val progress = fraction?.coerceIn(0f, 1f)
    val loading = stringResource(R.string.cabin_kit_progress_loading)
    val turn: State<Float>? = if (progress == null && cabinMotionEnabled(animated)) {
        rememberInfiniteTransition(label = "CabinProgressRing").animateFloat(
            initialValue = 0f,
            targetValue = FullTurn,
            animationSpec = infiniteRepeatable(tween(CabinFeedbackMetrics.loopMillis, easing = LinearEasing)),
            label = "CabinProgressRing",
        )
    } else {
        null
    }
    Canvas(
        modifier
            .size(size)
            .semantics {
                if (progress != null) {
                    progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                } else {
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                    contentDescription = loading
                }
            },
    ) {
        val stroke = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round)
        val topLeft = Offset(stroke.width / 2, stroke.width / 2)
        val arcSize = Size(this.size.width - stroke.width, this.size.height - stroke.width)
        drawArc(trackColor, 0f, FullTurn, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        val start = ArcTop + (turn?.value ?: 0f)
        val sweep = if (progress != null) FullTurn * progress else CabinFeedbackMetrics.ringIndeterminateSweep
        drawArc(color, start, sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
    }
}

private const val FullTurn = 360f
private const val ArcTop = -90f

// ---------------------------------------------------------------- skeleton

/**
 * Placeholder block for content that is loading: raised surface with a slow
 * opacity pulse. Size it with [modifier]. Solid when [animated] is false or
 * motion is reduced. Decorative; describe loading on the parent.
 */
@Composable
fun CabinSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = CabinTheme.look.shapes.medium,
    animated: Boolean = true,
) {
    val pulse: State<Float>? = if (cabinMotionEnabled(animated)) {
        rememberInfiniteTransition(label = "CabinSkeleton").animateFloat(
            initialValue = 1f,
            targetValue = CabinFeedbackMetrics.skeletonMinAlpha,
            animationSpec = infiniteRepeatable(tween(CabinFeedbackMetrics.loopMillis), RepeatMode.Reverse),
            label = "CabinSkeleton",
        )
    } else {
        null
    }
    Box(
        modifier
            .defaultMinSize(minHeight = CabinFeedbackMetrics.skeletonLine)
            .graphicsLayer { alpha = pulse?.value ?: 1f }
            .clip(shape)
            .background(CabinTheme.look.colors.surfaceHigh),
    )
}

/**
 * [lines] skeleton text lines; the last is shorter when there are several.
 * Announced once as "Loading".
 */
@Composable
fun CabinSkeletonLines(
    lines: Int,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    val loading = stringResource(R.string.cabin_kit_progress_loading)
    Column(
        modifier.clearAndSetSemantics { contentDescription = loading },
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
    ) {
        repeat(lines) { i ->
            val last = lines > 1 && i == lines - 1
            CabinSkeleton(
                Modifier
                    .fillMaxWidth(if (last) CabinFeedbackMetrics.skeletonLastLine else 1f)
                    .height(CabinFeedbackMetrics.skeletonLine),
                shape = CabinTheme.look.shapes.control,
                animated = animated,
            )
        }
    }
}

// ---------------------------------------------------------------- state message

/** What a [CabinStateMessage] explains; shared with the Views kit through cabin-foundation. */
typealias CabinStateKind = dev.decoupled.cabin.foundation.kit.CabinStateKind

/** Default icon for a [CabinStateKind]. */
fun CabinStateKind.icon(): ImageVector = when (this) {
    CabinStateKind.Empty -> CabinIcons.Empty
    CabinStateKind.Error -> CabinIcons.Fault
    CabinStateKind.Offline -> CabinIcons.Offline
    CabinStateKind.SignedOut -> CabinIcons.SignedOut
    CabinStateKind.PlanExpired -> CabinIcons.PlanExpired
    CabinStateKind.NoPermission -> CabinIcons.NoPermission
    CabinStateKind.Restricted -> CabinIcons.Lock
}

/** The one optional [CabinStateMessage] action; the Restriction Engine gates it by [interaction]. */
@Immutable
data class CabinStateAction(val label: String, val onClick: () -> Unit, val interaction: CabinInteraction)

/**
 * Full-region message for an empty, failed or unavailable screen: icon,
 * title, optional supporting [message] and at most one [action], centered.
 */
@Composable
fun CabinStateMessage(
    kind: CabinStateKind,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: CabinStateAction? = null,
    icon: ImageVector = kind.icon(),
) {
    val look = CabinTheme.look
    Column(
        modifier.widthIn(max = CabinFeedbackMetrics.stateMaxWidth),
        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (kind == CabinStateKind.Error) look.colors.error else look.colors.onSurfaceVariant,
            modifier = Modifier.size(CabinFeedbackMetrics.stateIcon),
        )
        Text(
            title,
            style = look.type.title,
            color = look.colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (message != null) {
            Text(message, style = look.type.body, color = look.colors.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (action != null) {
            CabinButton(
                onClick = action.onClick,
                interaction = action.interaction,
                modifier = Modifier.padding(top = CabinKitMetrics.gapSm),
                style = CabinButtonStyle.Tonal,
            ) {
                CabinLabel(action.label)
            }
        }
    }
}

// ---------------------------------------------------------------- badge

/**
 * Count badge with a custom cap: shows [count], or "[max]+" above it, and
 * announces the full count. For the default cap of 99 and the dot variant use
 * the `CabinBadge(modifier, count)` overload.
 */
@Composable
fun CabinBadge(
    count: Int,
    max: Int,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val description = stringResource(R.string.cabin_kit_badge_count, count)
    val text = if (count > max) stringResource(R.string.cabin_kit_badge_overflow_count, max) else count.toString()
    Box(
        modifier
            .heightIn(min = CabinKitMetrics.badge)
            .widthIn(min = CabinKitMetrics.badge)
            .clip(CircleShape)
            .background(look.colors.primary)
            .padding(horizontal = CabinKitMetrics.gapSm)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = look.type.label, color = look.colors.onPrimary, maxLines = 1)
    }
}

// ---------------------------------------------------------------- status pill

/**
 * Compact, read-only status label in the [severity] container color, with an
 * optional leading [icon]. Not a touch target.
 */
@Composable
fun CabinStatusPill(
    label: String,
    modifier: Modifier = Modifier,
    severity: CabinSeverity = CabinSeverity.Info,
    icon: ImageVector? = null,
) {
    val look = CabinTheme.look
    val s = look.severityColors(severity)
    val spoken = severity.spoken(label)
    CabinPillSurface(
        container = s.container,
        content = s.content,
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = s.accent, modifier = Modifier.size(CabinKitMetrics.iconSm))
        }
        CabinLabel(label)
    }
}

/** Height of a read-only pill: [Compact] inline with other content, [Glance] standing alone on a driving surface. */
internal enum class CabinPillSize { Compact, Glance }

/**
 * The one read-only pill surface: control shape, the look's edge, a
 * container and content color pair, and a row of content. [CabinStatusPill],
 * [CabinAdasStatusChip] and [CabinEtaChip] are built on it, so a change to
 * pill shape, edge or padding reaches all of them. Not a touch target: an
 * interactive chip is [CabinChip].
 */
@Composable
internal fun CabinPillSurface(
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: CabinPillSize = CabinPillSize.Compact,
    body: @Composable RowScope.() -> Unit,
) {
    val look = CabinTheme.look
    val height = when (size) {
        CabinPillSize.Compact -> Modifier.height(CabinFeedbackMetrics.statusPill)
        CabinPillSize.Glance -> Modifier.heightIn(min = CabinKitMetrics.touchMin)
    }
    CabinSurface(
        modifier = modifier.then(height),
        shape = look.shapes.control,
        color = container,
        contentColor = content,
    ) {
        Row(
            Modifier.padding(horizontal = CabinKitMetrics.gapMd),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
            verticalAlignment = Alignment.CenterVertically,
            content = body,
        )
    }
}

// ---------------------------------------------------------------- step progress

/**
 * Progress through a short linear flow: numbered circles joined by lines.
 * Steps before [currentStep] are complete, [currentStep] is outlined, later
 * steps are muted. Announced as "Step n of m". Read-only.
 *
 * @param currentStep 1-based; `stepCount + 1` marks every step complete
 * @param stepLabel optional caption under step n (1-based)
 */
@Composable
fun CabinStepProgress(
    stepCount: Int,
    currentStep: Int,
    modifier: Modifier = Modifier,
    stepLabel: ((Int) -> String)? = null,
) {
    val look = CabinTheme.look
    val current = currentStep.coerceIn(1, stepCount + 1)
    val spokenStep = current.coerceAtMost(stepCount)
    val description = if (stepLabel != null) {
        stringResource(R.string.cabin_kit_step_progress_labeled, spokenStep, stepCount, stepLabel(spokenStep))
    } else {
        stringResource(R.string.cabin_kit_step_progress, spokenStep, stepCount)
    }
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = description
            progressBarRangeInfo = ProgressBarRangeInfo(
                current = spokenStep.toFloat(),
                range = 0f..stepCount.toFloat(),
                steps = (stepCount - 1).coerceAtLeast(0),
            )
        },
        verticalAlignment = Alignment.Top,
    ) {
        for (step in 1..stepCount) {
            if (step > 1) {
                Box(
                    Modifier
                        .weight(1f)
                        .padding(
                            horizontal = CabinKitMetrics.gapSm,
                            vertical = (CabinFeedbackMetrics.stepCircle - CabinFeedbackMetrics.stepLine) / 2,
                        )
                        .height(CabinFeedbackMetrics.stepLine)
                        .clip(CircleShape)
                        .background(if (step <= current) look.colors.primary else look.colors.surfaceHigh),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                StepCircle(step, complete = step < current, active = step == current)
                if (stepLabel != null) {
                    CabinLabel(
                        stepLabel(step),
                        color = if (step <= current) look.colors.onSurface else look.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepCircle(step: Int, complete: Boolean, active: Boolean) {
    val c = CabinTheme.look.colors
    CabinSurface(
        modifier = Modifier.size(CabinFeedbackMetrics.stepCircle),
        shape = CircleShape,
        color = when {
            complete -> c.primary
            active -> Color.Transparent
            else -> c.surfaceHigh
        },
        contentColor = when {
            complete -> c.onPrimary
            active -> c.onSurface
            else -> c.onSurfaceVariant
        },
        border = if (active) BorderStroke(CabinFeedbackMetrics.stepOutline, c.primary) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (complete) {
                Icon(CabinIcons.Check, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconSm))
            } else {
                CabinLabel(step.toString())
            }
        }
    }
}
