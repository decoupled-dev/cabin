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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme

// ---------------------------------------------------------------- app bar

/** Navigation control at the start of a [CabinAppBar]. */
@Immutable
sealed interface CabinAppBarNav {
    /** No control: a top-level screen. */
    data object None : CabinAppBarNav

    /** Back arrow, drawn as a [CabinBackButton]. */
    data class Back(val onBack: () -> Unit) : CabinAppBarNav

    /** Close cross, for screens opened as a task. */
    data class Close(val onClose: () -> Unit) : CabinAppBarNav
}

/** Icon action at the end of a [CabinAppBar]. */
@Immutable
data class CabinAppBarAction(
    val icon: ImageVector,
    val description: String,
    val onClick: () -> Unit,
    val interaction: CabinInteraction,
)

/**
 * Screen header: navigation control, title, optional tabs and up to
 * [CabinAppBarMaxActions] icon actions. Draws no container; it sits on the
 * screen's backdrop or panel.
 *
 * @param actions icon actions at the end edge; only the first three are shown
 * @param tabs slot between the title and the actions, usually [CabinTabs]
 * @param progress 0..1 to show a thin progress line along the bottom, or null
 * @param search search mode: this slot, usually a [CabinSearchField], takes
 *   the place of the title and tabs while the navigation and actions stay
 *   (car-ui-lib `Toolbar.State.SEARCH` parity); null for the normal header
 */
@Composable
fun CabinAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: CabinAppBarNav = CabinAppBarNav.None,
    actions: List<CabinAppBarAction> = emptyList(),
    tabs: (@Composable () -> Unit)? = null,
    progress: Float? = null,
    search: (@Composable () -> Unit)? = null,
) {
    val look = CabinTheme.look
    Box(
        modifier
            .fillMaxWidth()
            .height(CabinLayoutMetrics.appBar),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CabinKitMetrics.gapLg),
            horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (navigation) {
                CabinAppBarNav.None -> Unit
                is CabinAppBarNav.Back -> CabinBackButton(onBack = navigation.onBack)
                is CabinAppBarNav.Close -> CabinIconButton(
                    icon = CabinIcons.Close,
                    contentDescription = stringResource(R.string.cabin_kit_bar_close),
                    onClick = navigation.onClose,
                    interaction = CabinInteraction.NavigateSimple,
                )
            }
            if (search != null) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { search() }
            } else {
                Text(
                    title,
                    modifier = Modifier
                        .then(if (tabs == null) Modifier.weight(1f) else Modifier.weight(1f, fill = false))
                        .semantics { heading() },
                    style = look.type.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tabs != null) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { tabs() }
                }
            }
            actions.take(CabinAppBarMaxActions).forEach { action ->
                CabinIconButton(
                    icon = action.icon,
                    contentDescription = action.description,
                    onClick = action.onClick,
                    interaction = action.interaction,
                    style = CabinButtonStyle.Plain,
                )
            }
        }
        if (progress != null) {
            val fraction = progress.coerceIn(0f, 1f)
            CabinProgressBar(
                fraction = fraction,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
                height = CabinLayoutMetrics.appBarProgress,
            )
        }
    }
}

/** Most icon actions a [CabinAppBar] shows. */
const val CabinAppBarMaxActions: Int = 3

/**
 * Back arrow that mirrors in right-to-left layouts.
 *
 * With [handleSystemBack] on, the button also takes the system back action
 * (hardware key, gesture) while it is in the composition and the Restriction
 * Engine allows [interaction]. When the engine blocks it, system back falls
 * through to the next handler. The Views twin is
 * `CabinBackButtonView.handleSystemBack`.
 */
@Composable
fun CabinBackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    interaction: CabinInteraction = CabinInteraction.NavigateSimple,
    handleSystemBack: Boolean = false,
) {
    BackHandler(enabled = handleSystemBack && cabinGate(interaction) == GateDisposition.Allow, onBack = onBack)
    CabinIconButton(
        icon = CabinIcons.ArrowBack,
        contentDescription = stringResource(R.string.cabin_kit_bar_back),
        onClick = onBack,
        interaction = interaction,
        modifier = modifier,
    )
}

// ---------------------------------------------------------------- tabs

/**
 * Row of text tabs; the selected one is drawn in the look's active style.
 * At most [CabinTabsMax] tabs, so each stays glanceable.
 *
 * @param interaction what switching tabs does, for the Restriction Engine
 */
@Composable
fun CabinTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
) {
    require(tabs.size <= CabinTabsMax) { "CabinTabs shows at most $CabinTabsMax tabs" }
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val isSelected = index == selectedIndex
            val colors = cabinActiveColors(isSelected, Color.Transparent, look.colors.onSurfaceVariant)
            Surface(
                selected = isSelected,
                onClick = { onSelect(index) },
                enabled = enabled,
                modifier = Modifier
                    .heightIn(min = CabinKitMetrics.touchMin)
                    .widthIn(min = CabinKitMetrics.controlLarge)
                    .cabinFocusIndication(look.shapes.control)
                    .semantics { role = Role.Tab },
                shape = look.shapes.control,
                color = colors.container,
                contentColor = if (enabled) colors.content else colors.content.copy(alpha = DisabledAlpha),
            ) {
                Box(
                    modifier = Modifier
                        .activeIndicator(colors.indicator)
                        .padding(horizontal = CabinKitMetrics.gapLg),
                    contentAlignment = Alignment.Center,
                ) {
                    CabinLabel(tab)
                }
            }
        }
    }
}

/** Most tabs a [CabinTabs] row accepts. */
const val CabinTabsMax: Int = 5

// ---------------------------------------------------------------- pager

/**
 * Horizontal pager. Swiping between pages is gated as
 * [CabinInteraction.NavigateSimple]; when blocked the current page stays put.
 * The page count comes from [state]. Pair with [CabinPageIndicator].
 */
@Composable
fun CabinPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    pageContent: @Composable (page: Int) -> Unit,
) {
    HorizontalPager(
        state = state,
        modifier = modifier,
        userScrollEnabled = cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow,
    ) { page ->
        pageContent(page)
    }
}

/**
 * Row of dots for a [CabinPager]; the current page's dot is elongated and in
 * the primary color. Announced as "Page n of m".
 *
 * @param currentPage zero-based index of the current page
 */
@Composable
fun CabinPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val description = stringResource(R.string.cabin_kit_page_of, currentPage + 1, pageCount)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { page ->
            val current = page == currentPage
            Box(
                Modifier
                    .height(CabinLayoutMetrics.pageDot)
                    .width(if (current) CabinLayoutMetrics.pageDotCurrent else CabinLayoutMetrics.pageDot)
                    .clip(CircleShape)
                    .background(
                        if (current) {
                            look.colors.primary
                        } else {
                            look.colors.onSurface.copy(alpha = CabinLayoutMetrics.InactiveDotAlpha)
                        },
                    ),
            )
        }
    }
}

// ---------------------------------------------------------------- rail

/** One destination in a [CabinNavigationRail]. */
@Immutable
data class CabinRailItem(val icon: ImageVector, val label: String)

/**
 * Vertical navigation rail for the start edge of a screen: icon over label,
 * the selected destination in the look's active style.
 *
 * @param interaction what switching destinations does, for the Restriction Engine
 */
@Composable
fun CabinNavigationRail(
    items: List<CabinRailItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    Surface(
        modifier = modifier.width(CabinLayoutMetrics.railWidth),
        shape = look.shapes.large,
        color = look.colors.surface,
        border = look.edgeBorder(),
    ) {
        Column(
            modifier = Modifier
                .padding(CabinKitMetrics.trackInset)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs),
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == selectedIndex
                val colors = cabinActiveColors(isSelected, Color.Transparent, look.colors.onSurfaceVariant)
                Surface(
                    selected = isSelected,
                    onClick = { onSelect(index) },
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CabinLayoutMetrics.railItem)
                        .cabinFocusIndication(look.shapes.medium)
                        .semantics { role = Role.Tab },
                    shape = look.shapes.medium,
                    color = colors.container,
                    contentColor = if (enabled) colors.content else colors.content.copy(alpha = DisabledAlpha),
                ) {
                    Column(
                        modifier = Modifier.activeIndicator(colors.indicator),
                        verticalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapXs, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(item.icon, contentDescription = null, modifier = Modifier.size(CabinKitMetrics.iconMd))
                        CabinLabel(item.label)
                    }
                }
            }
        }
    }
}
