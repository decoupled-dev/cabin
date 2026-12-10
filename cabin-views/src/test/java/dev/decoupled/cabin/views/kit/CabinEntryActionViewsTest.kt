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

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Views entry and action kit: text and search fields, menu, hold to confirm, selector, action slot. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinEntryActionViewsTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun parked() = CabinComplianceHost(initialState = VehicleUiState.parked())

    private fun <V : View> show(view: V, host: CabinComplianceHost = parked()): V {
        val root = FrameLayout(themed)
        CabinComplianceHost.install(root, host)
        root.addView(
            view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        activity.setContentView(root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
        return view
    }

    /** The system "animator duration scale"; 0 is "Remove animations". Hidden API, so by reflection. */
    private fun animatorScale(scale: Float) {
        ValueAnimator::class.java.getMethod("setDurationScale", Float::class.javaPrimitiveType).invoke(null, scale)
    }

    private fun idle(ms: Long = 0) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    // ------------------------------------------------------------ text fields

    @Test
    fun textField_reportsEditsAndCapsLength() {
        val field = show(CabinTextFieldView(themed))
        var value = ""
        field.bind(value, { value = it }, CabinInteraction.OpenKeyboard, label = "Name", maxLength = 5)
        field.field.setText("Garage door")
        assertEquals("Garag", value)
        // Rebinding the same value does not echo back.
        value = "x"
        field.bind("Garag", { value = it }, CabinInteraction.OpenKeyboard, maxLength = 5)
        assertEquals("x", value)
        assertEquals(EditorInfo.IME_ACTION_DONE, field.field.imeOptions)
    }

    @Test
    fun textField_engineCapsInputUnderLimitStringLength() {
        val host = parked()
        val field = show(CabinTextFieldView(themed), host)
        var value = ""
        field.bind(value, { value = it }, CabinInteraction.OpenKeyboard, maxLength = 20)
        val limiting = VehicleUiState.parked().copy(
            uxRestrictions = setOf(UxRestriction.LimitStringLength),
            maxStringLength = 4,
        )
        host.updateState(limiting)
        field.field.setText("Home address")
        assertEquals("Home", value)
    }

    @Test
    fun textField_locksWhileMovingAndOffersVoice() {
        val host = parked()
        val field = show(CabinTextFieldView(themed), host)
        var voice = 0
        field.bind("", {}, CabinInteraction.OpenKeyboard, placeholder = "Destination", onVoiceRequest = { voice++ })
        assertEquals("Destination", field.field.hint)
        assertEquals(View.GONE, field.voiceButton.visibility)
        field.field.requestFocus()
        host.updateState(VehicleUiState.moving())
        assertFalse(field.field.isEnabled)
        assertFalse(field.field.hasFocus())
        assertEquals(themed.getString(R.string.cabin_views_kit_input_when_parked), field.field.hint)
        assertEquals(View.VISIBLE, field.voiceButton.visibility)
        assertTrue(field.voiceButton.performClick())
        assertEquals(1, voice)
    }

    @Test
    fun searchField_clearsAndSubmits() {
        val field = show(CabinSearchFieldView(themed))
        var query = ""
        var submitted: String? = null
        field.bind(query, { query = it }, { submitted = it }, CabinInteraction.OpenKeyboard)
        assertEquals(View.GONE, field.clearButton.visibility)
        field.field.setText("coffee")
        assertEquals(View.VISIBLE, field.clearButton.visibility)
        field.field.onEditorAction(EditorInfo.IME_ACTION_SEARCH)
        assertEquals("coffee", submitted)
        field.clearButton.performClick()
        assertEquals("", query)
        assertEquals(themed.getString(R.string.cabin_views_kit_input_search), field.field.hint)
    }

    // ------------------------------------------------------------ menu

    @Test
    fun menu_capsRowsGatesAndDismisses() {
        val anchor = show(Button(themed))
        var chosen = -1
        val items = (0 until 8).map { i -> CabinMenuView.Item("Item $i", { chosen = i }) }
        val host = parked()
        val popup = CabinMenuView.show(anchor, items, CabinInteraction.NavigateSimple, host = host)
        val menu = popup.contentView as CabinMenuView
        assertTrue(popup.isShowing)
        assertEquals(CabinKitDimens.MENU_MAX_ITEMS, menu.rows.size)
        menu.rows[2].performClick()
        assertEquals(2, chosen)
        assertFalse(popup.isShowing)

        val blocked = CabinMenuView.show(anchor, items, CabinInteraction.OpenComplexApp, host = host)
        idle() // the popup's views attach when the looper idles; only then does the gate listen
        host.updateState(VehicleUiState.moving())
        val rows = (blocked.contentView as CabinMenuView).rows
        assertFalse(rows[0].isEnabled)
        rows[0].performClick()
        assertEquals(2, chosen)
    }

    @Test
    fun menu_followsLimitContentAndLimitStringLength() {
        val anchor = show(Button(themed))
        val items = (0 until 5).map { i -> CabinMenuView.Item("Destination $i", {}) }
        val host = parked()
        val popup = CabinMenuView.show(anchor, items, CabinInteraction.NavigateSimple, host = host)
        idle()
        val menu = popup.contentView as CabinMenuView
        assertEquals(5, menu.rows.count { it.visibility == View.VISIBLE })
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitContent, UxRestriction.LimitStringLength),
            maxContentItems = 2,
            maxStringLength = 5,
        )
        host.updateState(limiting)
        assertEquals(2, menu.rows.count { it.visibility == View.VISIBLE })
        assertEquals("Dest\u2026", menu.rows[0].text.toString())
    }

    // ------------------------------------------------------------ hold to confirm

    @Test
    fun holdToConfirm_firesOnlyAfterFullHold() {
        val button = show(CabinHoldToConfirmButtonView(themed))
        var confirmed = 0
        button.bind("Factory reset", { confirmed++ }, CabinInteraction.ParkedOnly, holdMillis = 1_000)
        val down = SystemClock.uptimeMillis()
        button.dispatchTouchEvent(MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, 10f, 10f, 0))
        idle(500)
        assertTrue(button.progress > 0f)
        button.dispatchTouchEvent(MotionEvent.obtain(down, down + 500, MotionEvent.ACTION_UP, 10f, 10f, 0))
        assertEquals(0, confirmed)
        assertEquals(0f, button.progress, 0f)

        button.dispatchTouchEvent(MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, 10f, 10f, 0))
        idle(1_100)
        assertEquals(1, confirmed)
    }

    @Test
    fun holdToConfirm_withAnimationsOff_stillNeedsTheFullHold() {
        animatorScale(0f)
        try {
            val button = show(CabinHoldToConfirmButtonView(themed))
            var confirmed = 0
            button.bind("Unlock", { confirmed++ }, CabinInteraction.ParkedOnly, holdMillis = 1_000)
            val down = SystemClock.uptimeMillis()
            button.dispatchTouchEvent(MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, 10f, 10f, 0))
            idle(100)
            assertEquals(0, confirmed)
            idle(1_000)
            assertEquals(1, confirmed)
        } finally {
            animatorScale(1f)
        }
    }

    @Test
    fun holdToConfirm_accessibilityConfirmsAtOnceAndIsGated() {
        val host = parked()
        val button = show(CabinHoldToConfirmButtonView(themed), host)
        var confirmed = 0
        button.bind("Open trunk", { confirmed++ }, CabinInteraction.ParkedOnly)
        assertTrue(button.performClick())
        assertEquals(1, confirmed)
        host.updateState(VehicleUiState.moving())
        assertFalse(button.performClick())
        button.onKeyDown(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        idle(2_000)
        assertEquals(1, confirmed)
    }

    // ------------------------------------------------------------ selector

    @Test
    fun selector_tapAndRotary() {
        val selector = show(CabinMultiPositionSelectorView(themed))
        var level = 1
        lateinit var onChange: (Int) -> Unit
        fun bind() = selector.bind(level, 3, onChange, CabinInteraction.HvacQuick) { if (it == 0) "Off" else "$it" }
        onChange = {
            level = it
            bind()
        }
        bind()
        assertEquals(4, selector.positions.size)
        assertTrue(selector.positions[1].isSelected)
        assertEquals(themed.px(CabinKitDimens.selectorTrack), selector.measuredHeight)
        selector.positions[3].performClick()
        assertEquals(3, level)
        selector.positions[3].requestFocus()
        val props = MotionEvent.PointerProperties().apply { id = 0 }
        val coords = MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_SCROLL, -2f) }
        val source = InputDevice.SOURCE_ROTARY_ENCODER
        val pointers = arrayOf(props)
        val axes = arrayOf(coords)
        val turn = MotionEvent.obtain(0, 0, MotionEvent.ACTION_SCROLL, 1, pointers, axes, 0, 0, 1f, 1f, 0, 0, source, 0)
        assertTrue(selector.dispatchGenericMotionEvent(turn))
        assertEquals(1, level)
    }

    // ------------------------------------------------------------ action slot

    @Test
    fun actionSlot_emptyFilledAndEditing() {
        val host = parked()
        val slot = show(CabinActionSlotView(themed), host)
        var clicks = 0
        var edits = 0
        slot.bind(null, { clicks++ }, { edits++ }, CabinInteraction.NavigateSimple)
        assertEquals(themed.getString(R.string.cabin_views_kit_slot_add_shortcut), slot.contentDescription)
        slot.bind(CabinActionSlotView.Action(CabinIcons.Home, "Home"), {
            clicks++
        }, { edits++ }, CabinInteraction.NavigateSimple)
        assertEquals("Home", slot.contentDescription)
        slot.performClick()
        assertEquals(1, clicks)
        slot.bind(CabinActionSlotView.Action(CabinIcons.Home, "Home"), {
            clicks++
        }, { edits++ }, CabinInteraction.NavigateSimple, editing = true)
        assertTrue(slot.showsEditBadge)
        assertEquals("Edit Home", slot.contentDescription)
        slot.performClick()
        assertEquals(1, edits)
        // Rearranging is ParkedOnly: blocked while moving, though the action itself is allowed.
        host.updateState(VehicleUiState.moving())
        assertFalse(slot.performClick())
        assertEquals(themed.px(CabinKitDimens.actionSlot), slot.measuredWidth)
    }
}
