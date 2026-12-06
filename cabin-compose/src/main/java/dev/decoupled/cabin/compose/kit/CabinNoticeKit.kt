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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinLookTheme
import dev.decoupled.cabin.compose.theme.CabinTheme

// ---------------------------------------------------------------- banner

/**
 * Meaning of a [CabinBanner]. Warning, Error and Charging use the locked
 * safety colors, which are identical in every look and never brand-remapped.
 */
enum class CabinNoticeTone {
    /** Neutral information ("Software update ready"). */
    Info,

    /** Needs attention soon ("Tire pressure low"). Announced politely. */
    Warning,

    /** A fault the driver should act on ("Camera unavailable"). Announced assertively. */
    Error,

    /** Charging status ("Charging to 80%"). */
    Charging,
}

/** Colors and icon for one [CabinNoticeTone] in the current look. */
@Immutable
data class CabinNoticeColors(val container: Color, val content: Color, val accent: Color, val icon: ImageVector)

/** Resolve [tone] against this look. */
fun CabinLookTheme.noticeColors(tone: CabinNoticeTone): CabinNoticeColors = when (tone) {
    CabinNoticeTone.Info -> CabinNoticeColors(colors.surfaceHigh, colors.onSurface, colors.primary, CabinIcons.Info)
    CabinNoticeTone.Warning -> CabinNoticeColors(
        colors.warningContainer,
        colors.onSurface,
        colors.warning,
        CabinIcons.Warning,
    )
    CabinNoticeTone.Error -> CabinNoticeColors(colors.errorContainer, colors.onSurface, colors.error, CabinIcons.Fault)
    CabinNoticeTone.Charging -> CabinNoticeColors(
        colors.chargingContainer,
        colors.onSurface,
        colors.charging,
        CabinIcons.Bolt,
    )
}

@Composable
private fun CabinNoticeTone.spokenName(): String = stringResource(
    when (this) {
        CabinNoticeTone.Info -> R.string.cabin_kit_tone_info
        CabinNoticeTone.Warning -> R.string.cabin_kit_tone_warning
        CabinNoticeTone.Error -> R.string.cabin_kit_tone_error
        CabinNoticeTone.Charging -> R.string.cabin_kit_tone_charging
    },
)

/**
 * Inline notice at the top of a screen or panel: tone icon, one-line title,
 * optional detail, and at most one action. Never a modal and never blocks
 * content. Warning and Error are live regions so TalkBack announces them.
 *
 * The action is a [CabinButton], gated by [actionInteraction]; it is shown
 * only when [actionLabel], [onAction] and [actionInteraction] are all set.
 */
@Composable
fun CabinBanner(
    title: String,
    tone: CabinNoticeTone,
    modifier: Modifier = Modifier,
    detail: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionInteraction: CabinInteraction? = null,
) {
    val look = CabinTheme.look
    val n = look.noticeColors(tone)
    val spoken = stringResource(R.string.cabin_kit_tone_message, tone.spokenName(), title)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = look.shapes.large,
        color = n.container,
        contentColor = n.content,
        border = look.edgeBorder(),
    ) {
        Row(
            Modifier
                .heightIn(min = CabinKitMetrics.listItemMin)
                .padding(horizontal = CabinKitMetrics.gapLg, vertical = CabinKitMetrics.gapMd),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {
                        contentDescription = listOfNotNull(spoken, detail).joinToString(". ")
                        when (tone) {
                            CabinNoticeTone.Error -> liveRegion = LiveRegionMode.Assertive
                            CabinNoticeTone.Warning -> liveRegion = LiveRegionMode.Polite
                            else -> Unit
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    n.icon,
                    contentDescription = null,
                    tint = n.accent,
                    modifier = Modifier.size(CabinKitMetrics.iconMd),
                )
                Column(Modifier.weight(1f)) {
                    Text(title, style = look.type.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (detail != null) {
                        Text(
                            detail,
                            style = look.type.body,
                            color = look.colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (actionLabel != null && onAction != null && actionInteraction != null) {
                CabinButton(
                    onClick = onAction,
                    interaction = actionInteraction,
                    style = CabinButtonStyle.Tonal,
                    contentPadding = PaddingValues(horizontal = CabinKitMetrics.gapLg),
                ) {
                    CabinLabel(actionLabel)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- badge

/**
 * Unread / attention badge. With a [count] it shows the number (capped at
 * 99+); without one it is a dot. Place it over an icon with [Box] alignment.
 * Read-only: it describes itself so the parent can merge it.
 */
@Composable
fun CabinBadge(
    modifier: Modifier = Modifier,
    count: Int? = null,
    color: Color = CabinTheme.look.colors.primary,
    contentColor: Color = CabinTheme.look.colors.onPrimary,
) {
    val look = CabinTheme.look
    val description = if (count != null) {
        stringResource(R.string.cabin_kit_badge_count, count)
    } else {
        stringResource(R.string.cabin_kit_badge_dot)
    }
    if (count == null) {
        Box(
            modifier
                .size(CabinKitMetrics.levelDot)
                .clip(CircleShape)
                .background(color)
                .semantics { contentDescription = description },
        )
        return
    }
    val text = if (count > MaxBadgeCount) stringResource(R.string.cabin_kit_badge_overflow) else count.toString()
    Box(
        modifier
            .heightIn(min = CabinKitMetrics.badge)
            .widthIn(min = CabinKitMetrics.badge)
            .clip(CircleShape)
            .background(color)
            .padding(horizontal = CabinKitMetrics.gapSm)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = look.type.label, color = contentColor, maxLines = 1)
    }
}

private const val MaxBadgeCount = 99
