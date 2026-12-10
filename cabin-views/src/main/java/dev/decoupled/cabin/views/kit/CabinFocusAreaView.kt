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
import android.graphics.Rect
import android.os.Bundle
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.annotation.IdRes
import androidx.annotation.VisibleForTesting
import dev.decoupled.cabin.views.CabinFocus
import java.lang.ref.WeakReference

/**
 * A region that rotary nudges move between; the Views twin of the Compose
 * `CabinFocusArea`, after car-ui-lib's `FocusArea`.
 *
 * - **RotaryService:** the view reports the accessibility class name
 *   `com.android.car.ui.FocusArea`, which is how RotaryService recognizes a
 *   focus area, and handles `ACTION_FOCUS` by moving focus inside. Cabin
 *   takes no car-ui-lib dependency for this. car-ui-lib's nudge shortcuts and
 *   boundary offsets are not implemented.
 * - **Focus memory:** focus coming back into the area returns to the child
 *   that last had it, else to [defaultFocusId], else the first focusable child.
 * - **In-app nudge:** when `KEYCODE_SYSTEM_NAVIGATION_*` keys (or Shift with
 *   an arrow key, the keyboard and emulator stand-in) reach the app, focus
 *   moves to the nearest other focus area in that direction in the window.
 * - **Ring:** the focus ring is drawn around the whole area while a child has
 *   focus.
 */
class CabinFocusAreaView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** Child to focus when nothing is remembered; `View.NO_ID` for the first focusable one. */
    @IdRes
    var defaultFocusId: Int = NO_ID

    private var lastFocused: WeakReference<View>? = null
    private val focusListener = ViewTreeObserver.OnGlobalFocusChangeListener { _, _ -> refreshRing() }

    init {
        descendantFocusability = FOCUS_AFTER_DESCENDANTS
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        setWillNotDraw(false)
    }

    /**
     * Moves focus into this area: the last focused child, the default child,
     * or the first focusable child. Returns true when a child took focus.
     */
    fun focusIntoArea(): Boolean {
        val remembered = lastFocused?.get()?.takeIf { it.isFocusTarget() }
        if (remembered != null && remembered.requestFocus()) return true
        val preferred = if (defaultFocusId != NO_ID) findViewById<View>(defaultFocusId) else null
        if (preferred != null && preferred.isFocusTarget() && preferred.requestFocus()) return true
        return requestFocus(FOCUS_DOWN)
    }

    override fun requestChildFocus(child: View?, focused: View?) {
        super.requestChildFocus(child, focused)
        if (focused != null) lastFocused = WeakReference(focused)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val direction = nudgeDirection(event)
        if (direction != null && innermostAreaOf(findFocus()) === this) {
            if (event.action == KeyEvent.ACTION_DOWN) nearestArea(direction)?.focusIntoArea()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun getAccessibilityClassName(): CharSequence = FocusAreaClassName

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_FOCUS)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean =
        if (action == AccessibilityNodeInfo.ACTION_FOCUS) {
            focusIntoArea()
        } else {
            super.performAccessibilityAction(
                action,
                arguments,
            )
        }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnGlobalFocusChangeListener(focusListener)
        refreshRing()
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnGlobalFocusChangeListener(focusListener)
        super.onDetachedFromWindow()
    }

    /** True while the ring is drawn. */
    @get:VisibleForTesting
    internal val showsRing: Boolean get() = foreground != null

    private fun refreshRing() {
        // The area itself never takes focus, so draw the ring directly rather than by state.
        foreground = if (hasFocus()) {
            android.graphics.drawable.GradientDrawable().apply {
                setStroke(CabinFocus.ringWidthPx(context), CabinFocus.ringColor(context))
                cornerRadius = KitPalette(context).shape.cornerLargePx
            }
        } else {
            null
        }
    }

    private fun View.isFocusTarget(): Boolean =
        isAttachedToWindow && isShown && isEnabled && isFocusable && isDescendantOf(this@CabinFocusAreaView)

    private fun View.isDescendantOf(ancestor: ViewGroup): Boolean {
        var node: Any? = parent
        while (node is View) {
            if (node === ancestor) return true
            node = node.parent
        }
        return false
    }

    private fun innermostAreaOf(view: View?): CabinFocusAreaView? {
        var node: Any? = view?.parent
        while (node is View) {
            if (node is CabinFocusAreaView) return node
            node = node.parent
        }
        return null
    }

    private fun nearestArea(direction: Int): CabinFocusAreaView? {
        val from = windowRect(this)
        return areasIn(rootView).filter { it !== this && it.isShown && !it.contains(this) && !contains(it) }
            .mapNotNull { area -> score(from, windowRect(area), direction)?.let { area to it } }
            .minByOrNull { it.second }?.first
    }

    private fun ViewGroup.contains(view: View): Boolean = view.isDescendantOf(this)

    private fun areasIn(view: View): List<CabinFocusAreaView> {
        val own = if (view is CabinFocusAreaView) listOf(view) else emptyList()
        val group = view as? ViewGroup ?: return own
        return own + (0 until group.childCount).flatMap { areasIn(group.getChildAt(it)) }
    }

    private fun windowRect(view: View): Rect {
        val at = IntArray(2)
        view.getLocationInWindow(at)
        return Rect(at[0], at[1], at[0] + view.width, at[1] + view.height)
    }

    private companion object {
        const val FocusAreaClassName = "com.android.car.ui.FocusArea"

        /** FocusFinder's weighting: a step along the nudge counts more than drift across it. */
        const val MajorWeight = 13L

        fun nudgeDirection(event: KeyEvent): Int? = when (event.keyCode) {
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_UP -> FOCUS_UP
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_DOWN -> FOCUS_DOWN
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_LEFT -> FOCUS_LEFT
            KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT -> FOCUS_RIGHT
            KeyEvent.KEYCODE_DPAD_UP -> if (event.isShiftPressed) FOCUS_UP else null
            KeyEvent.KEYCODE_DPAD_DOWN -> if (event.isShiftPressed) FOCUS_DOWN else null
            KeyEvent.KEYCODE_DPAD_LEFT -> if (event.isShiftPressed) FOCUS_LEFT else null
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (event.isShiftPressed) FOCUS_RIGHT else null
            else -> null
        }

        /** Distance score of [to] from [from] in [direction], or null when it isn't that way. */
        fun score(from: Rect, to: Rect, direction: Int): Long? {
            val major = when (direction) {
                FOCUS_LEFT -> from.left - to.right
                FOCUS_RIGHT -> to.left - from.right
                FOCUS_UP -> from.top - to.bottom
                else -> to.top - from.bottom
            }
            val beyond = when (direction) {
                FOCUS_LEFT -> to.centerX() < from.centerX()
                FOCUS_RIGHT -> to.centerX() > from.centerX()
                FOCUS_UP -> to.centerY() < from.centerY()
                else -> to.centerY() > from.centerY()
            }
            if (!beyond) return null
            val minor = if (direction == FOCUS_LEFT || direction == FOCUS_RIGHT) {
                (to.centerY() - from.centerY()).toLong()
            } else {
                (to.centerX() - from.centerX()).toLong()
            }
            val gap = maxOf(0, major).toLong()
            return MajorWeight * gap * gap + minor * minor
        }
    }
}
