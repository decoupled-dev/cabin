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

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinAlphaBucket
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.cabinLimitText
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- list item

/** What a [CabinListItem] shows at its end edge, and how the row behaves. */
@Immutable
sealed interface CabinListItemTrailing {
    /** Nothing. */
    data object None : CabinListItemTrailing

    /** Forward chevron for rows that open something. */
    data object Chevron : CabinListItemTrailing

    /** Current value of the setting the row opens ("English", "12 km"). */
    data class Text(val value: String) : CabinListItemTrailing

    /** Switch; the whole row toggles. */
    data class Switch(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : CabinListItemTrailing

    /** Checkbox; the whole row toggles. */
    data class Checkbox(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : CabinListItemTrailing

    /** Radio mark; the row's `onClick` selects it. */
    data class Radio(val selected: Boolean) : CabinListItemTrailing

    /** A second, separate action on the row (remove, info). */
    data class Action(
        val icon: ImageVector,
        val description: String,
        val onClick: () -> Unit,
    ) : CabinListItemTrailing
}

/**
 * List row with a typed trailing element. At least
 * [CabinKitMetrics.listItemMin] tall.
 *
 * [interaction] is required when the row can be activated: when [onClick] is
 * set, or [trailing] is a switch, checkbox or action. When the Restriction
 * Engine blocks it the row stays in place, dims, and ignores taps; rows that
 * open something show a lock in place of the chevron.
 *
 * For switch and checkbox rows the whole row toggles and [onClick] is unused.
 *
 * @param interaction what activating the row does, for the Restriction Engine
 * @param selected draws the look's active style (current station, current page)
 * @param maxLines line limit for the headline and for the supporting text
 */
@Composable
fun CabinListItem(
    headline: String,
    trailing: CabinListItemTrailing,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    interaction: CabinInteraction? = null,
    selected: Boolean = false,
    maxLines: Int = 1,
) {
    val activating = onClick != null ||
        trailing is CabinListItemTrailing.Switch ||
        trailing is CabinListItemTrailing.Checkbox ||
        trailing is CabinListItemTrailing.Action
    require(!activating || interaction != null) { "An activating CabinListItem needs an interaction" }
    val look = CabinTheme.look
    val enabled = interaction == null || cabinGate(interaction) == GateDisposition.Allow
    val colors = cabinActiveColors(selected, Color.Transparent, look.colors.onSurface)
    val shape = look.shapes.medium
    val locked = stringResource(R.string.cabin_kit_when_parked)
    val body: @Composable () -> Unit = {
        TrailingRowContent(
            headline = headline,
            supporting = supporting,
            leadingIcon = leadingIcon,
            enabled = enabled,
            selected = selected,
            maxLines = maxLines,
            indicator = colors.indicator,
        ) {
            TrailingElement(trailing, enabled, interaction, locked = onClick != null && !enabled)
        }
    }
    when {
        trailing is CabinListItemTrailing.Switch -> {
            val state = stringResource(
                if (trailing.checked) R.string.cabin_kit_state_on else R.string.cabin_kit_state_off,
            )
            Surface(
                checked = trailing.checked,
                onCheckedChange = trailing.onCheckedChange,
                enabled = enabled,
                modifier = modifier
                    .cabinFocusIndication(shape)
                    .semantics {
                        role = Role.Switch
                        stateDescription = state
                    },
                shape = shape,
                color = colors.container,
                contentColor = colors.content,
                content = body,
            )
        }
        trailing is CabinListItemTrailing.Checkbox -> Surface(
            checked = trailing.checked,
            onCheckedChange = trailing.onCheckedChange,
            enabled = enabled,
            modifier = modifier
                .cabinFocusIndication(shape)
                .semantics { role = Role.Checkbox },
            shape = shape,
            color = colors.container,
            contentColor = colors.content,
            content = body,
        )
        onClick != null && trailing is CabinListItemTrailing.Radio -> Surface(
            selected = trailing.selected,
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .cabinFocusIndication(shape)
                .semantics { role = Role.RadioButton },
            shape = shape,
            color = colors.container,
            contentColor = colors.content,
            content = body,
        )
        onClick != null -> Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.cabinFocusIndication(shape).semantics {
                role = Role.Button
                if (selected) this.selected = true
                if (!enabled) stateDescription = locked
            },
            shape = shape,
            color = colors.container,
            contentColor = colors.content,
            content = body,
        )
        else -> CabinSurface(
            modifier = modifier.semantics(mergeDescendants = true) {
                if (selected || (trailing as? CabinListItemTrailing.Radio)?.selected == true) this.selected = true
            },
            shape = shape,
            color = colors.container,
            contentColor = colors.content,
            content = body,
            border = null,
        )
    }
}

/** Header row inside a list, in the look's label style; announced as a heading. */
@Composable
fun CabinListHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    CabinSectionHeader(title = title, modifier = modifier)
}

@Composable
private fun TrailingRowContent(
    headline: String,
    supporting: String?,
    leadingIcon: ImageVector?,
    enabled: Boolean,
    selected: Boolean,
    maxLines: Int,
    indicator: Color,
    trailing: @Composable () -> Unit,
) {
    val look = CabinTheme.look
    val alpha = if (enabled) 1f else DisabledAlpha
    Row(
        modifier = Modifier
            .activeIndicator(indicator)
            .fillMaxWidth()
            .heightIn(min = CabinKitMetrics.listItemMin)
            .padding(horizontal = CabinKitMetrics.gapLg, vertical = CabinKitMetrics.gapSm),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            CabinSurface(
                modifier = Modifier
                    .size(CabinKitMetrics.iconWell)
                    .alpha(alpha),
                shape = look.shapes.control,
                color = look.colors.surfaceHigh,
                contentColor = look.colors.onSurface,
                border = null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .alpha(alpha),
        ) {
            // LIMIT_STRING_LENGTH: the Restriction Engine's cut, like car-ui-lib's complyString.
            val limit = CabinTheme.compliance.maxStringLength()
            Text(
                cabinLimitText(headline, limit).toString(),
                style = look.type.titleSmall,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                Text(
                    cabinLimitText(supporting, limit).toString(),
                    style = look.type.body,
                    color = if (selected) Color.Unspecified else look.colors.onSurfaceVariant,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            trailing()
        }
    }
}

@Composable
private fun TrailingElement(
    trailing: CabinListItemTrailing,
    enabled: Boolean,
    interaction: CabinInteraction?,
    locked: Boolean,
) {
    val look = CabinTheme.look
    val alpha = if (enabled) 1f else DisabledAlpha
    when (trailing) {
        CabinListItemTrailing.None -> if (locked) TrailingIcon(CabinIcons.Lock)
        CabinListItemTrailing.Chevron -> TrailingIcon(if (locked) CabinIcons.Lock else CabinIcons.ChevronForward)
        is CabinListItemTrailing.Text -> {
            Text(
                trailing.value,
                modifier = Modifier.alpha(alpha),
                style = look.type.body,
                color = look.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (locked) TrailingIcon(CabinIcons.Lock)
        }
        is CabinListItemTrailing.Switch -> if (interaction != null) {
            CabinSwitch(checked = trailing.checked, onCheckedChange = null, interaction = interaction)
        }
        is CabinListItemTrailing.Checkbox -> CheckboxMark(trailing.checked, Modifier.alpha(alpha))
        is CabinListItemTrailing.Radio -> RadioMark(trailing.selected, Modifier.alpha(alpha))
        is CabinListItemTrailing.Action -> if (interaction != null) {
            CabinIconButton(
                icon = trailing.icon,
                contentDescription = trailing.description,
                onClick = trailing.onClick,
                interaction = interaction,
                style = CabinButtonStyle.Plain,
                size = CabinKitMetrics.touchMin,
                iconSize = CabinKitMetrics.iconMd,
            )
        }
    }
}

@Composable
private fun TrailingIcon(icon: ImageVector) {
    Icon(
        icon,
        contentDescription = null,
        tint = CabinTheme.look.colors.onSurfaceMuted,
        modifier = Modifier.size(CabinKitMetrics.iconMd),
    )
}

/** Checkbox mark for list rows; the row carries the semantics. */
@Composable
private fun CheckboxMark(checked: Boolean, modifier: Modifier = Modifier) {
    val c = CabinTheme.look.colors
    val shape = RoundedCornerShape(CabinLayoutMetrics.selectionMarkCorner)
    Box(
        modifier = modifier
            .size(CabinLayoutMetrics.selectionMark)
            .clip(shape)
            .background(if (checked) c.primary else Color.Transparent)
            .border(CabinLayoutMetrics.selectionMarkStroke, if (checked) c.primary else c.onSurfaceVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                CabinIcons.Check,
                contentDescription = null,
                tint = c.onPrimary,
                modifier = Modifier.size(CabinKitMetrics.iconSm),
            )
        }
    }
}

/** Radio mark for list rows; the row carries the semantics. */
@Composable
private fun RadioMark(selected: Boolean, modifier: Modifier = Modifier) {
    val c = CabinTheme.look.colors
    val ring = if (selected) c.primary else c.onSurfaceVariant
    Box(
        modifier = modifier
            .size(CabinLayoutMetrics.selectionMark)
            .border(CabinLayoutMetrics.selectionMarkStroke, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(CabinLayoutMetrics.selectionMarkDot)
                    .clip(CircleShape)
                    .background(c.primary),
            )
        }
    }
}

// ---------------------------------------------------------------- paged list

/**
 * Vertical list with page-up and page-down buttons in a column at the start
 * edge, and a slim position indicator between them. Each button scrolls by
 * one viewport and is disabled at its end of the list. The buttons are gated
 * as [CabinInteraction.NavigateSimple].
 *
 * When [itemCount] exceeds the limit, only that many items are shown,
 * followed by a [CabinRestrictedHint]. The limit is the smaller of
 * [contentLimit] and the Restriction Engine's item limit under
 * `LIMIT_CONTENT`.
 *
 * @param contentLimit the caller's own maximum, or null; the engine's limit still applies
 * @param limitHint text of the hint row shown when the list is cut short
 */
@Composable
fun CabinPagedList(
    itemCount: Int,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentLimit: Int? = null,
    pageUpDescription: String = stringResource(R.string.cabin_kit_list_page_up),
    pageDownDescription: String = stringResource(R.string.cabin_kit_list_page_down),
    limitHint: String = stringResource(R.string.cabin_kit_list_more_when_parked),
    itemContent: @Composable (index: Int) -> Unit,
) {
    require(contentLimit == null || contentLimit >= 0) { "contentLimit must not be negative" }
    val limit = listOfNotNull(contentLimit, CabinTheme.compliance.maxContentItems()).minOrNull()
    val limited = limit != null && itemCount > limit
    val shown = if (limit != null && limited) limit else itemCount
    val scope = rememberCoroutineScope()
    val motion = cabinMotion<Float>()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        Column(
            modifier = Modifier
                .width(CabinLayoutMetrics.pageControls)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageButton(CabinIcons.ChevronUp, pageUpDescription, state.canScrollBackward) {
                scope.launch { state.scrollByViewport(-1, motion) }
            }
            PositionIndicator(state, Modifier.weight(1f))
            PageButton(CabinIcons.ChevronDown, pageDownDescription, state.canScrollForward) {
                scope.launch { state.scrollByViewport(1, motion) }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), state = state) {
            items(shown) { index -> itemContent(index) }
            if (limited) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CabinKitMetrics.listItemMin),
                        contentAlignment = Alignment.Center,
                    ) {
                        CabinRestrictedHint(limitHint)
                    }
                }
            }
        }
    }
}

private suspend fun LazyListState.scrollByViewport(direction: Int, motion: AnimationSpec<Float>) {
    animateScrollBy(direction * layoutInfo.viewportSize.height.toFloat(), motion)
}

/** Tonal page button; disabled when the gate blocks or the list can't scroll that way. */
@Composable
private fun PageButton(
    icon: ImageVector,
    description: String,
    canScroll: Boolean,
    onClick: () -> Unit,
) {
    val look = CabinTheme.look
    val enabled = canScroll && cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow
    val content = look.colors.onSurface
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(CabinKitMetrics.control)
            .cabinFocusIndication(look.shapes.control)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        shape = look.shapes.control,
        color = look.colors.surfaceHigh,
        contentColor = if (enabled) content else content.copy(alpha = DisabledAlpha),
        border = look.edgeBorder(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
        }
    }
}

/** Slim track with a thumb covering the visible share of the list. */
@Composable
private fun PositionIndicator(state: LazyListState, modifier: Modifier = Modifier) {
    val look = CabinTheme.look
    val thumb = look.colors.primary
    val window by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val total = info.totalItemsCount
            if (total == 0) {
                0f to 1f
            } else {
                val start = state.firstVisibleItemIndex.toFloat() / total
                start to (info.visibleItemsInfo.size.toFloat() / total).coerceAtMost(1f - start)
            }
        }
    }
    Box(
        modifier
            .width(CabinLayoutMetrics.positionTrack)
            .clip(look.shapes.control)
            .background(look.colors.surfaceHigh)
            .drawBehind {
                val (start, extent) = window
                drawRect(
                    thumb,
                    topLeft = Offset(0f, size.height * start),
                    size = Size(size.width, size.height * extent),
                )
            },
    )
}

// ---------------------------------------------------------------- alphabet jump

/**
 * Alphabet jump for a long sorted list: a grid of the letters the list
 * holds, from `cabinAlphaBuckets`. Choosing one calls [onJump] with the
 * first row for that letter; scroll the list there, usually with
 * `state.scrollToItem(index)` on the [CabinPagedList]'s state. car-ui-lib
 * alpha jump parity. Gated by [interaction].
 */
@Composable
fun CabinAlphaJump(
    buckets: List<CabinAlphaBucket>,
    onJump: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    interaction: CabinInteraction = CabinInteraction.NavigateSimple,
    columns: Int = CabinKitDimens.ALPHA_JUMP_COLUMNS,
) {
    CabinGrid(itemCount = buckets.size, columns = columns, modifier = modifier) { index ->
        val bucket = buckets[index]
        CabinButton(
            onClick = { onJump(bucket.firstIndex) },
            interaction = interaction,
            modifier = Modifier.fillMaxWidth(),
            style = CabinButtonStyle.Plain,
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(bucket.label, style = CabinTheme.look.type.title)
        }
    }
}

// ---------------------------------------------------------------- grid

/**
 * Fixed grid with equal-width cells, filled row by row. Not lazy; meant for a
 * screenful of tiles (apps, sources, presets), not long collections.
 *
 * @param columns cells per row; at least 1
 */
@Composable
fun CabinGrid(
    itemCount: Int,
    columns: Int,
    modifier: Modifier = Modifier,
    itemContent: @Composable (index: Int) -> Unit,
) {
    require(columns > 0) { "columns must be at least 1" }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
        for (rowStart in 0 until itemCount step columns) {
            Row(horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd)) {
                for (index in rowStart until rowStart + columns) {
                    if (index < itemCount) {
                        Box(Modifier.weight(1f)) { itemContent(index) }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * Default [CabinGrid] tile for an app or media source: icon over label.
 * Gated by [interaction]; when blocked it dims and ignores taps.
 */
@Composable
fun CabinGridCell(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val content = look.colors.onSurface
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .cabinFocusIndication(look.shapes.medium)
            .semantics { role = Role.Button },
        shape = look.shapes.medium,
        color = look.colors.surfaceHigh,
        contentColor = if (enabled) content else content.copy(alpha = DisabledAlpha),
        border = look.edgeBorder(),
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = CabinLayoutMetrics.gridCell)
                .padding(CabinKitMetrics.gapMd),
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconLg))
            CabinLabel(label)
        }
    }
}
