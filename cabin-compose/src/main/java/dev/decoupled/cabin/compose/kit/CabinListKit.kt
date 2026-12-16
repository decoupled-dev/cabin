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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme

// ---------------------------------------------------------------- switch

/**
 * On/off switch in the look's colors. The Restriction Engine decides whether
 * [interaction] can run; when it can't, the switch keeps its state, dims,
 * and ignores taps. The touch target is at least [CabinKitMetrics.touchMin].
 *
 * Pass `onCheckedChange = null` when a parent row owns the toggle
 * ([CabinSwitchRow]); the switch is then drawn but not focusable.
 */
@Composable
fun CabinSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val c = CabinTheme.look.colors
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    Box(
        modifier = modifier
            .cabinFocusIndication(CabinTheme.look.shapes.control)
            .sizeIn(minWidth = CabinKitMetrics.touchMin, minHeight = CabinKitMetrics.touchMin)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onPrimary,
                checkedTrackColor = c.primary,
                checkedBorderColor = c.primary,
                uncheckedThumbColor = c.onSurfaceVariant,
                uncheckedTrackColor = c.surfaceHigh,
                uncheckedBorderColor = c.outline,
                disabledCheckedThumbColor = c.onPrimary.copy(alpha = DisabledAlpha),
                disabledCheckedTrackColor = c.primary.copy(alpha = DisabledAlpha),
                disabledCheckedBorderColor = Color.Transparent,
                disabledUncheckedThumbColor = c.onSurfaceVariant.copy(alpha = DisabledAlpha),
                disabledUncheckedTrackColor = c.surfaceHigh.copy(alpha = DisabledAlpha),
                disabledUncheckedBorderColor = c.outline.copy(alpha = DisabledAlpha),
            ),
        )
    }
}

// ---------------------------------------------------------------- rows

/**
 * Read-only list row: optional leading icon, headline, supporting line and a
 * trailing slot. At least [CabinKitMetrics.listItemMin] tall. Use the
 * overload with `onClick` for rows that open something.
 */
@Composable
fun CabinListItem(
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val look = CabinTheme.look
    CabinSurface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = look.shapes.medium,
        color = Color.Transparent,
        contentColor = look.colors.onSurface,
        border = null,
    ) {
        ListRowContent(headline, supporting, leadingIcon, enabled = true, trailing = trailing)
    }
}

/**
 * Tappable list row (a contact, a station, a settings page). Gated by
 * [interaction]; when the Restriction Engine blocks it the row dims, ignores
 * taps, and the trailing chevron becomes a lock so the driver can see why.
 */
@Composable
fun CabinListItem(
    headline: String,
    onClick: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    showChevron: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val locked = stringResource(R.string.cabin_kit_when_parked)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .cabinFocusIndication(look.shapes.medium)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (!enabled) stateDescription = locked
            },
        shape = look.shapes.medium,
        color = Color.Transparent,
        contentColor = look.colors.onSurface,
    ) {
        ListRowContent(headline, supporting, leadingIcon, enabled) {
            trailing?.invoke(this)
            when {
                !enabled -> RowIcon(CabinIcons.Lock, look.colors.onSurfaceMuted)
                showChevron -> RowIcon(CabinIcons.ChevronRight, look.colors.onSurfaceMuted)
            }
        }
    }
}

/**
 * Settings row with a [CabinSwitch]. The whole row toggles, so the target is
 * the full width, and the row announces itself as a switch with its state.
 */
@Composable
fun CabinSwitchRow(
    headline: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val state = stringResource(if (checked) R.string.cabin_kit_state_on else R.string.cabin_kit_state_off)
    Surface(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier
            .cabinFocusIndication(look.shapes.medium)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = state
            },
        shape = look.shapes.medium,
        color = Color.Transparent,
        contentColor = look.colors.onSurface,
    ) {
        ListRowContent(headline, supporting, leadingIcon, enabled) {
            CabinSwitch(checked = checked, onCheckedChange = null, interaction = interaction)
        }
    }
}

/**
 * Section heading above a group of rows, in the look's label style, with an
 * optional trailing action ("Edit", "See all").
 */
@Composable
fun CabinSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable RowScope.() -> Unit)? = null,
) {
    val look = CabinTheme.look
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CabinKitMetrics.touchMin)
            .padding(horizontal = CabinKitMetrics.gapLg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinLabel(
            title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            color = look.colors.onSurfaceMuted,
        )
        if (action != null) Row(verticalAlignment = Alignment.CenterVertically, content = action)
    }
}

@Composable
private fun ListRowContent(
    headline: String,
    supporting: String?,
    leadingIcon: ImageVector?,
    enabled: Boolean,
    trailing: (@Composable RowScope.() -> Unit)?,
) {
    val look = CabinTheme.look
    val alpha = if (enabled) 1f else DisabledAlpha
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CabinKitMetrics.listItemMin)
            .padding(horizontal = CabinKitMetrics.gapLg, vertical = CabinKitMetrics.gapSm),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CabinSurface(
                modifier = Modifier.size(CabinKitMetrics.iconWell),
                shape = look.shapes.control,
                color = look.colors.surfaceHigh,
                contentColor = LocalContentColor.current.copy(alpha = alpha),
                border = null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                headline,
                style = look.type.titleSmall,
                color = look.colors.onSurface.copy(alpha = alpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                Text(
                    supporting,
                    style = look.type.body,
                    color = look.colors.onSurfaceVariant.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                verticalAlignment = Alignment.CenterVertically,
                content = trailing,
            )
        }
    }
}

@Composable
private fun RowIcon(icon: ImageVector, tint: Color) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(CabinKitMetrics.iconMd))
}
