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

import android.view.ViewConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.rotary.RotaryInputModifierNode
import androidx.compose.ui.input.rotary.RotaryScrollEvent
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import dev.decoupled.cabin.compose.R
import dev.decoupled.cabin.compose.theme.LocalCabinColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import android.view.KeyEvent as AndroidKeyEvent

// ---------------------------------------------------------------- focus indication

/**
 * Draws the theme's focus ring ([CabinLayoutMetrics.focusRing] wide, in
 * `focusRing` color) over the element while the focus target that follows
 * this modifier is focused. Draws nothing otherwise, so the resting look is
 * unchanged.
 *
 * Place it before the clickable (for a Material `Surface`, in the `modifier`
 * argument) so the ring is not clipped by the surface shape. Kit controls
 * apply it already; use it on custom focusable controls so rotary and D-pad
 * users see the same ring.
 *
 * @param shape outline of the ring; match the control's shape
 */
fun Modifier.cabinFocusIndication(shape: Shape): Modifier =
    this then CabinFocusIndicationElement(shape, whenChildFocused = false)

/** Ring drawn while focus is anywhere inside the element (for [CabinFocusArea]). */
internal fun Modifier.cabinFocusGroupIndication(shape: Shape): Modifier =
    this then CabinFocusIndicationElement(shape, whenChildFocused = true)

private data class CabinFocusIndicationElement(
    val shape: Shape,
    val whenChildFocused: Boolean,
) : ModifierNodeElement<CabinFocusIndicationNode>() {
    override fun create() = CabinFocusIndicationNode(shape, whenChildFocused)

    override fun update(node: CabinFocusIndicationNode) {
        node.shape = shape
        node.whenChildFocused = whenChildFocused
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "cabinFocusIndication"
        properties["shape"] = shape
    }
}

private class CabinFocusIndicationNode(
    var shape: Shape,
    var whenChildFocused: Boolean,
) : Modifier.Node(), FocusEventModifierNode, DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var showRing = false

    override fun onFocusEvent(focusState: FocusState) {
        val show = if (whenChildFocused) focusState.hasFocus else focusState.isFocused
        if (show != showRing) {
            showRing = show
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (showRing) drawCabinFocusRing(shape, currentValueOf(LocalCabinColors).focusRing)
    }
}

/** Strokes [shape] inside the bounds, so a parent's clip can't cut the ring. */
private fun DrawScope.drawCabinFocusRing(shape: Shape, color: Color) {
    val stroke = CabinLayoutMetrics.focusRing.toPx()
    val inset = stroke / 2f
    val outline = shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)
    translate(inset, inset) { drawOutline(outline, color, style = Stroke(stroke)) }
}

// ---------------------------------------------------------------- rotary direct manipulation

/**
 * Turns rotary scroll events that reach the focused control (or bubble up
 * from a focused child) into whole steps. Clockwise is positive: AAOS
 * RotaryService injects a clockwise turn as a positive `AXIS_SCROLL`, which
 * Compose reports as negative `verticalScrollPixels`.
 *
 * When [enabled] is false (the Restriction Engine did not allow the
 * control's interaction) the event is consumed and nothing changes, so a
 * blocked control never moves and the turn doesn't scroll the list behind it.
 */
internal fun Modifier.cabinRotaryAdjust(enabled: Boolean, onSteps: (Int) -> Unit): Modifier =
    this then CabinRotaryAdjustElement(enabled, onSteps)

private data class CabinRotaryAdjustElement(
    val enabled: Boolean,
    val onSteps: (Int) -> Unit,
) : ModifierNodeElement<CabinRotaryAdjustNode>() {
    override fun create() = CabinRotaryAdjustNode(enabled, onSteps)

    override fun update(node: CabinRotaryAdjustNode) {
        node.enabled = enabled
        node.onSteps = onSteps
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "cabinRotaryAdjust"
        properties["enabled"] = enabled
    }
}

private class CabinRotaryAdjustNode(
    var enabled: Boolean,
    var onSteps: (Int) -> Unit,
) : Modifier.Node(), RotaryInputModifierNode, CompositionLocalConsumerModifierNode {

    override fun onRotaryScrollEvent(event: RotaryScrollEvent): Boolean {
        if (!enabled) return true
        val factor = ViewConfiguration.get(currentValueOf(LocalContext)).scaledVerticalScrollFactor
        val steps = rotarySteps(event.verticalScrollPixels, factor)
        if (steps != 0) onSteps(steps)
        return true
    }

    override fun onPreRotaryScrollEvent(event: RotaryScrollEvent): Boolean = false
}

/**
 * Detents in one rotary event: clockwise positive, at least one per event
 * (RotaryService batches fast turns into one event with a larger value).
 */
internal fun rotarySteps(verticalScrollPixels: Float, scrollFactor: Float): Int {
    if (verticalScrollPixels == 0f) return 0
    val detents = if (scrollFactor > 0f) max(1, (abs(verticalScrollPixels) / scrollFactor).roundToInt()) else 1
    return if (verticalScrollPixels < 0f) detents else -detents
}

// ---------------------------------------------------------------- focus areas and nudge

/**
 * One [CabinFocusArea] as the nudge logic sees it: where it is, whether
 * focus is inside it, and how to move focus into it.
 */
internal class CabinFocusAreaHandle(
    val parent: CabinFocusAreaHandle?,
) {
    val requester = FocusRequester()
    var bounds: Rect = Rect.Zero
    var hasFocus: Boolean = false

    fun isSelfOrAncestorOf(other: CabinFocusAreaHandle): Boolean {
        var node: CabinFocusAreaHandle? = other
        while (node != null) {
            if (node === this) return true
            node = node.parent
        }
        return false
    }
}

/**
 * Every [CabinFocusArea] under one Compose host view. Kept as a tag on the
 * host view, so areas find their siblings without a provider composable.
 */
internal class CabinFocusAreaRegistry {
    private val areas = mutableListOf<CabinFocusAreaHandle>()

    fun add(handle: CabinFocusAreaHandle) {
        areas += handle
    }

    fun remove(handle: CabinFocusAreaHandle) {
        areas -= handle
    }

    /** True when focus is in an area nested inside [handle]; that inner area handles the nudge. */
    fun innerAreaHasFocus(handle: CabinFocusAreaHandle): Boolean =
        areas.any { it !== handle && it.hasFocus && handle.isSelfOrAncestorOf(it) }

    /**
     * Area to move to from [from] in [direction]: the nearest area whose
     * bounds lie that way, preferring areas that overlap [from] across the
     * direction of travel (the same beam rule as Android's FocusFinder).
     * Areas nested in or around [from] are skipped.
     */
    fun nudgeTarget(from: CabinFocusAreaHandle, direction: FocusDirection): CabinFocusAreaHandle? {
        val source = from.bounds
        if (source.isEmpty) return null
        return areas
            .asSequence()
            .filter { it !== from && !it.isSelfOrAncestorOf(from) && !from.isSelfOrAncestorOf(it) }
            .filter { !it.bounds.isEmpty && isNudgeCandidate(source, it.bounds, direction) }
            .minWithOrNull(
                compareBy<CabinFocusAreaHandle> { !inBeam(source, it.bounds, direction) }
                    .thenBy { nudgeDistance(source, it.bounds, direction) },
            )
    }
}

@Composable
internal fun rememberCabinFocusAreaRegistry(): CabinFocusAreaRegistry {
    val view = LocalView.current
    return remember(view) {
        view.getTag(R.id.cabin_focus_area_registry) as? CabinFocusAreaRegistry
            ?: CabinFocusAreaRegistry().also { view.setTag(R.id.cabin_focus_area_registry, it) }
    }
}

/**
 * Nudge direction for [event], or null when it is not a nudge.
 *
 * - `KEYCODE_SYSTEM_NAVIGATION_UP/DOWN/LEFT/RIGHT`: the keys an AAOS rotary
 *   controller's nudge produces. RotaryService normally consumes them; they
 *   reach the app only when no RotaryService handles them.
 * - Shift + D-pad / arrow keys: Cabin's keyboard and emulator stand-in. Plain
 *   D-pad keys keep Compose's default one-step focus moves.
 */
internal fun cabinNudgeDirection(event: KeyEvent): FocusDirection? {
    val native = event.nativeKeyEvent
    return when (native.keyCode) {
        AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP -> FocusDirection.Up
        AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN -> FocusDirection.Down
        AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT -> FocusDirection.Left
        AndroidKeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT -> FocusDirection.Right
        AndroidKeyEvent.KEYCODE_DPAD_UP -> FocusDirection.Up.takeIf { native.isShiftPressed }
        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> FocusDirection.Down.takeIf { native.isShiftPressed }
        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> FocusDirection.Left.takeIf { native.isShiftPressed }
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> FocusDirection.Right.takeIf { native.isShiftPressed }
        else -> null
    }
}

/**
 * Handles a nudge key inside [handle]. Moves focus on key down; consumes
 * the matching key up. Returns false (not handled) when there is no area in
 * that direction, so the key falls through to the default handling.
 */
internal fun CabinFocusAreaRegistry.onNudgeKey(handle: CabinFocusAreaHandle, event: KeyEvent): Boolean {
    val direction = cabinNudgeDirection(event)
    if (direction == null || innerAreaHasFocus(handle)) return false
    if (event.type != KeyEventType.KeyDown) return event.type == KeyEventType.KeyUp
    val target = nudgeTarget(handle, direction)
    target?.requester?.requestFocus()
    return target != null
}

private fun isNudgeCandidate(source: Rect, candidate: Rect, direction: FocusDirection): Boolean = when (direction) {
    FocusDirection.Left -> (source.right > candidate.right || source.left >= candidate.right) && source.left > candidate.left
    FocusDirection.Right -> (source.left < candidate.left || source.right <= candidate.left) && source.right < candidate.right
    FocusDirection.Up -> (source.bottom > candidate.bottom || source.top >= candidate.bottom) && source.top > candidate.top
    FocusDirection.Down -> (source.top < candidate.top || source.bottom <= candidate.top) && source.bottom < candidate.bottom
    else -> false
}

private fun inBeam(source: Rect, candidate: Rect, direction: FocusDirection): Boolean = when (direction) {
    FocusDirection.Left, FocusDirection.Right -> candidate.bottom > source.top && candidate.top < source.bottom
    else -> candidate.right > source.left && candidate.left < source.right
}

/** FocusFinder's weighted distance: travel along the direction counts 13 times the offset across it. */
private fun nudgeDistance(source: Rect, candidate: Rect, direction: FocusDirection): Float {
    val major = when (direction) {
        FocusDirection.Left -> source.left - candidate.right
        FocusDirection.Right -> candidate.left - source.right
        FocusDirection.Up -> source.top - candidate.bottom
        else -> candidate.top - source.bottom
    }.coerceAtLeast(0f)
    val minor = when (direction) {
        FocusDirection.Left, FocusDirection.Right -> source.center.y - candidate.center.y
        else -> source.center.x - candidate.center.x
    }
    return MajorAxisWeight * major * major + minor * minor
}

private const val MajorAxisWeight = 13f
