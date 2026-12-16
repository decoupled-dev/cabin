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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import dev.decoupled.cabin.tokens.CabinTokens

/**
 * Dimensions for the layout, list and navigation kits, built on
 * [CabinKitMetrics] and the tokens.
 */
internal object CabinLayoutMetrics {
    /** Divider thickness. */
    val divider: Dp = CabinKitMetrics.hairline

    /** Header rows (expandable section): the touch minimum. */
    val headerRow: Dp = CabinKitMetrics.touchMin

    /** App bar height (96 dp). */
    val appBar: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.gapMd + CabinKitMetrics.gapXs

    /** Progress line along the bottom of the app bar. */
    val appBarProgress: Dp = CabinKitMetrics.gapXs

    /** Navigation rail width (112 dp). */
    val railWidth: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.gapXl + CabinKitMetrics.gapXs

    /** Navigation rail item height (96 dp). */
    val railItem: Dp = appBar

    /** Side sheet width on a 1920 dp display. */
    val sheetWidth: Dp = 560.dp

    /** Bottom sheet height on a 720 dp display, clear of both bars. */
    val sheetHeight: Dp = 400.dp

    /** Focus ring width (token). */
    val focusRing: Dp = CabinTokens.Focus.Ring.width.dp.dp

    /** Paged list control column width: one standard control. */
    val pageControls: Dp = CabinKitMetrics.control

    /** Paged list position track width. */
    val positionTrack: Dp = CabinKitMetrics.trackInset

    /** Page indicator dot, and the width of the current page's dot. */
    val pageDot: Dp = CabinKitMetrics.levelDot
    val pageDotCurrent: Dp = CabinKitMetrics.gapLg + CabinKitMetrics.gapXs

    /** Checkbox and radio marks drawn inside list rows. */
    val selectionMark: Dp = CabinKitMetrics.gapXl
    val selectionMarkDot: Dp = CabinKitMetrics.gapMd
    val selectionMarkStroke: Dp = 2.dp
    val selectionMarkCorner: Dp = CabinKitMetrics.gapSm

    /** Minimum height of a grid cell: icon over label. */
    val gridCell: Dp = CabinKitMetrics.touchMin + CabinKitMetrics.gapXl + CabinKitMetrics.gapSm

    /** Alpha of the dots for pages other than the current one. */
    const val InactiveDotAlpha: Float = 0.3f
}

// ---------------------------------------------------------------- motion

/**
 * Medium motion from the tokens, or the reduced token (no animation) when the
 * system animator scale is zero.
 */
@Composable
internal fun <T> cabinMotion(): FiniteAnimationSpec<T> {
    val resolver = LocalContext.current.contentResolver
    val reduced = remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val millis = if (reduced) CabinTokens.Motion.Reduced.durationMs else CabinTokens.Motion.Medium.durationMs
    return remember(millis) { tween(durationMillis = millis, easing = LinearOutSlowInEasing) }
}

// ---------------------------------------------------------------- card

/**
 * A [CabinPanel] that can be tapped and selected. With [onClick] set,
 * [interaction] is required and the Restriction Engine decides whether the
 * card responds; when it can't, the card stays in place, dims, and ignores
 * taps. [selected] draws the look's active style.
 *
 * @param interaction what tapping the card does, for the Restriction Engine
 */
@Composable
fun CabinCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    interaction: CabinInteraction? = null,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(CabinKitMetrics.gapLg),
    content: @Composable ColumnScope.() -> Unit,
) {
    require(onClick == null || interaction != null) { "CabinCard with onClick needs an interaction" }
    val look = CabinTheme.look
    val colors = cabinActiveColors(selected, look.colors.surface, look.colors.onSurface)
    val enabled = interaction == null || cabinGate(interaction) == GateDisposition.Allow
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .activeIndicator(colors.indicator)
                .alpha(if (enabled) 1f else DisabledAlpha)
                .padding(contentPadding),
            content = content,
        )
    }
    if (onClick == null) {
        CabinSurface(
            modifier = modifier.semantics { if (selected) this.selected = true },
            shape = look.shapes.large,
            color = colors.container,
            contentColor = colors.content,
            content = body,
        )
    } else {
        Surface(
            selected = selected,
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .cabinFocusIndication(look.shapes.large)
                .semantics { role = Role.Button },
            shape = look.shapes.large,
            color = colors.container,
            contentColor = colors.content,
            border = look.edgeBorder(),
            content = body,
        )
    }
}

// ---------------------------------------------------------------- divider, rows

/**
 * Hairline between rows or groups, in the look's outline color.
 *
 * @param inset space left clear at the start edge, to align with row text
 */
@Composable
fun CabinDivider(
    modifier: Modifier = Modifier,
    inset: Dp = 0.dp,
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = inset)
            .height(CabinLayoutMetrics.divider)
            .background(CabinTheme.look.colors.outline),
    )
}

/**
 * Read-only label and value on one line (range, tire pressure, version).
 * Announced as one item.
 *
 * @param valueColor value text color; defaults to the look's `onSurface`
 */
@Composable
fun CabinKeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.Unspecified,
) {
    val look = CabinTheme.look
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CabinKitMetrics.touchMin)
            .padding(horizontal = CabinKitMetrics.gapLg)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = look.type.body,
            color = look.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = look.type.titleSmall,
            color = if (valueColor.isSpecified) valueColor else look.colors.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- scrim, sheet

/**
 * Full-size dim layer behind a sheet, in the theme's scrim color. Blocks
 * touches to what is behind it. With [onDismiss] set, a tap dismisses; the
 * tap is gated as [CabinInteraction.NavigateSimple].
 */
@Composable
fun CabinScrim(
    visible: Boolean,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val enabled = cabinGate(CabinInteraction.NavigateSimple) == GateDisposition.Allow
    val dismiss = stringResource(R.string.cabin_kit_scrim_dismiss)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(cabinMotion()),
        exit = fadeOut(cabinMotion()),
    ) {
        CabinSurface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            color = LocalCabinColors.current.scrim,
            border = null,
        ) {
            if (onDismiss != null) {
                Surface(
                    onClick = onDismiss,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = dismiss },
                    shape = RectangleShape,
                    color = Color.Transparent,
                ) {}
            }
        }
    }
}

/** Edge a [CabinSheet] slides in from. */
enum class CabinSheetSide {
    /** Full-height panel at the end edge (right in left-to-right layouts). */
    End,

    /** Full-width panel at the bottom edge. */
    Bottom,
}

/**
 * Panel that slides in over a [CabinScrim] from the end or bottom edge. Fills
 * its parent; place it last in the screen's root `Box`. Not a dialog window,
 * so the host keeps control of the bars.
 *
 * @param onDismissRequest called when the scrim is tapped
 * @param width panel width for [CabinSheetSide.End]
 * @param height panel height for [CabinSheetSide.Bottom]
 * @param contentPadding space kept clear around the panel, e.g. the system bar height
 */
@Composable
fun CabinSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    side: CabinSheetSide = CabinSheetSide.End,
    width: Dp = CabinLayoutMetrics.sheetWidth,
    height: Dp = CabinLayoutMetrics.sheetHeight,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    // End is the left edge in right-to-left layouts; slide offsets are not mirrored for us.
    val towardEnd = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    Box(modifier.fillMaxSize()) {
        CabinScrim(visible = visible, onDismiss = onDismissRequest)
        when (side) {
            CabinSheetSide.End -> AnimatedVisibility(
                visible = visible,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(contentPadding),
                enter = slideInHorizontally(cabinMotion()) { it * towardEnd },
                exit = slideOutHorizontally(cabinMotion()) { it * towardEnd },
            ) {
                CabinPanel(
                    modifier = Modifier
                        .width(width)
                        .fillMaxHeight(),
                    content = content,
                )
            }
            CabinSheetSide.Bottom -> AnimatedVisibility(
                visible = visible,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(contentPadding),
                enter = slideInVertically(cabinMotion()) { it },
                exit = slideOutVertically(cabinMotion()) { it },
            ) {
                CabinPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height),
                    content = content,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- expandable

/**
 * Section with a header row that shows or hides [content]. The header is
 * gated by [interaction]; when the Restriction Engine blocks it the header
 * dims, ignores taps, and the section keeps its current state.
 *
 * @param interaction what expanding reveals, for the Restriction Engine
 */
@Composable
fun CabinExpandableSection(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    interaction: CabinInteraction,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val look = CabinTheme.look
    val enabled = cabinGate(interaction) == GateDisposition.Allow
    val state = stringResource(if (expanded) R.string.cabin_kit_state_expanded else R.string.cabin_kit_state_collapsed)
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, cabinMotion(), label = "chevron")
    val contentColor = look.colors.onSurface
    Column(modifier) {
        Surface(
            onClick = { onExpandedChange(!expanded) },
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .cabinFocusIndication(look.shapes.medium)
                .semantics {
                    role = Role.Button
                    stateDescription = state
                },
            shape = look.shapes.medium,
            color = Color.Transparent,
            contentColor = if (enabled) contentColor else contentColor.copy(alpha = DisabledAlpha),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = CabinLayoutMetrics.headerRow)
                    .padding(horizontal = CabinKitMetrics.gapLg),
                horizontalArrangement = Arrangement.spacedBy(CabinKitMetrics.gapLg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = look.type.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    CabinIcons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier
                        .size(CabinKitMetrics.iconMd)
                        .rotate(rotation),
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(cabinMotion()) + fadeIn(cabinMotion()),
            exit = shrinkVertically(cabinMotion()) + fadeOut(cabinMotion()),
        ) {
            Column(content = content)
        }
    }
}

// ---------------------------------------------------------------- focus

/** The [CabinFocusArea] the current composable sits in, or null. */
private val LocalCabinFocusArea = compositionLocalOf<CabinFocusAreaHandle?> { null }

/**
 * Groups focusable children for rotary and D-pad input, the Compose
 * counterpart of car-ui-lib's `FocusArea`, and draws the theme's focus ring
 * around the group while any child has focus.
 *
 * - **Restore:** when focus comes back into the area (a nudge, or
 *   [initialFocus]), it returns to the child that last had focus. With no
 *   remembered child it goes to [defaultFocus], or else the first focusable
 *   child.
 * - **Nudge:** `KEYCODE_SYSTEM_NAVIGATION_UP/DOWN/LEFT/RIGHT`, and Shift +
 *   D-pad as a keyboard stand-in, move focus to the nearest other
 *   [CabinFocusArea] in that direction (on the same Compose host). Plain
 *   D-pad keys keep their one-step moves. With no area that way the key is
 *   left unhandled.
 *
 * Under AAOS RotaryService the service consumes the controller's nudges and
 * sees a Compose host as one implicit focus area; see
 * `docs/platforms/rotary.md` for what reaches this composable and what
 * doesn't. Cabin has no focus parking view.
 *
 * @param shape outline of the ring; match the container it wraps
 * @param defaultFocus child to focus when the area gains focus with nothing
 *   remembered; attach it to that child with `Modifier.focusRequester`
 * @param initialFocus move focus into this area when it first appears
 *   (no effect in touch mode, where kit controls don't take focus)
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CabinFocusArea(
    modifier: Modifier = Modifier,
    shape: Shape = CabinTheme.look.shapes.large,
    defaultFocus: FocusRequester? = null,
    initialFocus: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val registry = rememberCabinFocusAreaRegistry()
    val parent = LocalCabinFocusArea.current
    val handle = remember(registry, parent) { CabinFocusAreaHandle(parent) }
    DisposableEffect(registry, handle) {
        registry.add(handle)
        onDispose { registry.remove(handle) }
    }
    if (initialFocus) {
        LaunchedEffect(handle) {
            // After the first frame, once the area and its children are laid out.
            withFrameNanos { }
            handle.requester.requestFocus()
        }
    }
    Box(
        modifier = modifier
            .onGloballyPositioned { handle.bounds = Rect(it.positionInRoot(), it.size.toSize()) }
            .onPreviewKeyEvent { registry.onNudgeKey(handle, it) }
            .onFocusChanged { handle.hasFocus = it.hasFocus }
            .cabinFocusGroupIndication(shape)
            .focusRequester(handle.requester)
            .focusRestorer { defaultFocus ?: FocusRequester.Default }
            .focusGroup(),
    ) {
        CompositionLocalProvider(LocalCabinFocusArea provides handle) { content() }
    }
}
