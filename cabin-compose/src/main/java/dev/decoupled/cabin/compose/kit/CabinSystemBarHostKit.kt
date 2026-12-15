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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import dev.decoupled.cabin.foundation.bar.CabinBarKeys
import dev.decoupled.cabin.foundation.bar.CabinBarLayout
import dev.decoupled.cabin.foundation.bar.CabinBarSlot
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.tokens.CabinTokens

/**
 * One system bar element: its stable [key] (`CabinBarKeys`), the
 * [interaction] it performs, and its [content]. The Compose twin of the
 * Views `CabinBarElement`.
 */
@Immutable
class CabinBarItem(
    val key: String,
    val interaction: CabinInteraction,
    val content: @Composable () -> Unit,
)

/**
 * The system bar as a host for [items] in start, center and end slots,
 * picked and ordered by [layout] (the same `CabinBarLayout` the Views
 * host reads from its resource arrays). Every item is gated by its
 * interaction: while the Restriction Engine does not allow it, the item
 * stays in place, dimmed, and its touches and activation keys are
 * swallowed, whatever it draws. Not for SystemUI, which uses the Views
 * `CabinSystemBarHostView`.
 *
 * @param selectedKey the item for the current destination, drawn active
 */
@Composable
fun CabinSystemBarHost(
    items: List<CabinBarItem>,
    modifier: Modifier = Modifier,
    layout: CabinBarLayout = CabinBarLayout.Default,
    selectedKey: String? = null,
) {
    require(items.size == items.map { it.key }.toSet().size) { "item keys must be unique" }
    val byKey = items.associateBy { it.key }
    val colors = LocalCabinColors.current
    Row(
        modifier
            .fillMaxWidth()
            .height(CabinTokens.Component.SystemBar.height.dp.dp)
            .background(colors.container)
            .testTag("cabin_system_bar_host"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CabinBarSlot.entries.forEach { slot ->
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = when (slot) {
                    CabinBarSlot.Start -> Arrangement.Start
                    CabinBarSlot.Center -> Arrangement.Center
                    CabinBarSlot.End -> Arrangement.End
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                layout.keys(slot).mapNotNull(byKey::get).forEach { item ->
                    GatedItem(item, selected = item.key == selectedKey)
                }
            }
        }
    }
}

/** The interaction of the bar item being composed (null outside a host), and whether it is selected. */
private class BarItemState(val interaction: CabinInteraction?, val selected: Boolean)

private val LocalBarItem = compositionLocalOf { BarItemState(interaction = null, selected = false) }

@Composable
private fun GatedItem(item: CabinBarItem, selected: Boolean) {
    val disposition = cabinGate(item.interaction)
    val open = disposition == GateDisposition.Allow
    val itemMin = maxOf(
        CabinTokens.Component.SystemBar.itemMinSize.dp.dp,
        CabinTheme.compliance.touchTargetMinDp().dp,
    )
    Box(
        Modifier
            .testTag(item.key)
            .widthIn(min = itemMin)
            .heightIn(min = itemMin)
            .alpha(barGateAlpha(disposition))
            .then(if (open) Modifier else InertModifier),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalBarItem provides BarItemState(item.interaction, selected)) {
            item.content()
        }
    }
}

/** Swallows touches before the item sees them, and activation keys. */
private val InertModifier: Modifier = Modifier
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }
    .onPreviewKeyEvent { it.key in ActivationKeys }

private val ActivationKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Spacebar)

internal fun barGateAlpha(disposition: GateDisposition): Float = when (disposition) {
    GateDisposition.Allow -> 1f
    GateDisposition.Substitute -> BarSubstituteAlpha
    GateDisposition.Block -> BarBlockAlpha
}

private const val BarSubstituteAlpha = 0.55f
private const val BarBlockAlpha = 0.4f

/** The standard system bar items, each under its `CabinBarKeys` key. */
object CabinBarItems {

    fun home(onClick: () -> Unit): CabinBarItem =
        button(CabinBarKeys.HOME, { CabinIcons.Home }, R.string.cabin_kit_bar_home, onClick)

    fun passengerHome(onClick: () -> Unit): CabinBarItem =
        button(CabinBarKeys.PASSENGER_HOME, { CabinIcons.Home }, R.string.cabin_kit_bar_passenger_home, onClick)

    fun appGrid(onClick: () -> Unit): CabinBarItem =
        button(CabinBarKeys.APP_GRID, { CabinIcons.Apps }, R.string.cabin_kit_bar_app_grid, onClick)

    fun assistant(onClick: () -> Unit): CabinBarItem =
        button(CabinBarKeys.ASSISTANT, { CabinIcons.Mic }, R.string.cabin_kit_bar_assistant, onClick)

    fun controlCenter(onClick: () -> Unit): CabinBarItem =
        button(
            CabinBarKeys.CONTROL_CENTER,
            { CabinIcons.ControlCenter },
            R.string.cabin_kit_bar_control_center,
            onClick,
        )

    fun split(onClick: () -> Unit): CabinBarItem =
        button(CabinBarKeys.SPLIT, { CabinIcons.Split }, R.string.cabin_kit_bar_split, onClick)

    fun volume(onClick: () -> Unit): CabinBarItem =
        button(CabinBarKeys.VOLUME, { CabinIcons.Volume }, R.string.cabin_kit_bar_volume, onClick)

    /** The bell with a count badge while [count] is above 0. */
    fun notifications(count: Int, onClick: () -> Unit): CabinBarItem =
        CabinBarItem(CabinBarKeys.NOTIFICATIONS, CabinInteraction.NavigateSimple) {
            val description = if (count > 0) {
                pluralStringResource(R.plurals.cabin_kit_bar_notifications_count, count, count)
            } else {
                stringResource(R.string.cabin_kit_bar_notifications)
            }
            BarButton(
                IconSource.Vector(CabinIcons.Notifications),
                description,
                onClick,
                badge = count.takeIf { it > 0 },
            )
        }

    /** Avatar and the profile name. */
    fun user(profile: CabinProfile, onClick: () -> Unit): CabinBarItem =
        CabinBarItem(CabinBarKeys.USER, CabinInteraction.NavigateSimple) {
            val bar = LocalCabinColors.current
            val description = stringResource(R.string.cabin_kit_bar_user, profile.name)
            BarClickable(description, onClick) {
                Row(
                    Modifier.padding(horizontal = CabinKitMetrics.gapSm),
                    horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CabinProfileAvatar(profile, size = CabinKitMetrics.avatar)
                    Text(
                        profile.name,
                        style = CabinTheme.look.type.label,
                        color = bar.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

    /** A pinned app: its own [icon], untinted. Keyed `dock_slot:<id>`. */
    fun dockSlot(id: String, icon: Painter, label: String, onClick: () -> Unit): CabinBarItem =
        CabinBarItem(CabinBarKeys.dockSlot(id), CabinInteraction.NavigateSimple) {
            BarButton(IconSource.Image(icon), label, onClick)
        }

    /**
     * OEM extension slot under the OEM's own [key] (prefix it with the
     * brand). The host still gates it by [interaction].
     */
    fun extension(key: String, interaction: CabinInteraction, content: @Composable () -> Unit): CabinBarItem =
        CabinBarItem(key, interaction, content)

    private fun button(key: String, icon: () -> ImageVector, description: Int, onClick: () -> Unit) =
        CabinBarItem(key, CabinInteraction.NavigateSimple) {
            BarButton(IconSource.Vector(icon()), stringResource(description), onClick)
        }
}

private sealed interface IconSource {
    class Vector(val image: ImageVector) : IconSource
    class Image(val painter: Painter) : IconSource
}

/** Activatable only while the host's gate is open; selection and focus ring from the look. */
@Composable
private fun BarClickable(description: String, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    val state = LocalBarItem.current
    // Outside a host there is no declared interaction, so it fails closed.
    val open = state.interaction?.let { cabinGate(it) } == GateDisposition.Allow
    val bar = LocalCabinColors.current
    val active = cabinActiveColors(state.selected, Color.Transparent, bar.onContainer)
    val shape = CabinTheme.look.shapes.control
    Surface(
        onClick = onClick,
        enabled = open,
        shape = shape,
        color = active.container,
        contentColor = active.content,
        modifier = Modifier
            .cabinFocusIndication(shape)
            .activeIndicator(active.indicator)
            .semantics {
                contentDescription = description
                selected = state.selected
            },
    ) {
        Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            content(active.content)
        }
    }
}

@Composable
private fun BarButton(icon: IconSource, description: String, onClick: () -> Unit, badge: Int? = null) {
    val gap = CabinTokens.Component.SystemBar.gap.dp.dp
    val iconSize: Dp = CabinTokens.Component.SystemBar.iconSize.dp.dp
    BarClickable(description, onClick) { tint ->
        Column(
            Modifier.padding(horizontal = gap, vertical = gap / 2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                when (icon) {
                    is IconSource.Vector -> Icon(icon.image, null, Modifier.size(iconSize), tint = tint)
                    is IconSource.Image -> Icon(icon.painter, null, Modifier.size(iconSize), tint = Color.Unspecified)
                }
                if (badge != null) {
                    CabinBadge(
                        badge,
                        max = BadgeMax,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = gap, y = -gap),
                    )
                }
            }
        }
    }
}

private const val BadgeMax = 99
