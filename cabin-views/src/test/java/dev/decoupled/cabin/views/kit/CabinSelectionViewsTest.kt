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

import android.app.Activity
import android.content.Context
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.RadioButton
import android.widget.ToggleButton
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.tokens.CabinLook
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Views selection kit: checkbox, radio, toggle, segmented control, slider, stepper. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinSelectionViewsTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun parked() = CabinComplianceHost(initialState = VehicleUiState.parked())

    private fun <V : View> show(view: V, host: CabinComplianceHost): V {
        val root = FrameLayout(themed)
        CabinComplianceHost.install(root, host)
        root.addView(
            view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        activity.setContentView(root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
        return view
    }

    private fun info(view: View) = AccessibilityNodeInfo.obtain().also { view.onInitializeAccessibilityNodeInfo(it) }

    @Test
    fun checkbox_isHoistedGatedAndAnnounced() {
        val host = parked()
        var requested: Boolean? = null
        val box = show(CabinCheckboxView(themed), host).apply {
            label = "Remember"
            interaction = CabinInteraction.OpenKeyboard
            setOnCheckedChangeListener { requested = it }
        }
        assertTrue(box.performClick())
        assertEquals(true, requested)
        assertFalse(box.checked)
        assertEquals(CheckBox::class.java.name, box.accessibilityClassName)
        assertTrue(box.measuredHeight >= themed.px(CabinKitDimens.touchMin))
        host.updateState(VehicleUiState.moving())
        requested = null
        assertFalse(box.performClick())
        assertNull(requested)
    }

    @Test
    fun checkbox_withoutHostFailsClosed() {
        val box = CabinCheckboxView(themed).apply { interaction = CabinInteraction.Glance }
        assertFalse(box.isActive)
    }

    @Test
    fun radioGroup_selectsOnce() {
        val group = show(CabinRadioGroupView(themed), parked())
        var picked: Int? = null
        group.bind(listOf("Auto", "Day", "Night"), 0, { picked = it }, CabinInteraction.OpenComplexApp)
        assertEquals(3, group.options.size)
        assertTrue(group.options[0].checked)
        assertEquals(RadioButton::class.java.name, group.options[1].accessibilityClassName)
        group.options[0].performClick()
        assertNull(picked)
        group.options[2].performClick()
        assertEquals(2, picked)
        group.bind(listOf("Auto", "Day"), 1, {}, CabinInteraction.OpenComplexApp)
        assertEquals(2, group.options.size)
        assertTrue(info(group.options[1]).isChecked)
    }

    @Test
    fun toggleButton_reportsAndBlocks() {
        val host = parked()
        var requested: Boolean? = null
        val toggle = show(CabinToggleButtonView(themed), host).apply {
            text = "A/C"
            interaction = CabinInteraction.OpenComplexApp
            setOnCheckedChangeListener { requested = it }
        }
        toggle.performClick()
        assertEquals(true, requested)
        assertEquals(ToggleButton::class.java.name, toggle.accessibilityClassName)
        host.updateState(VehicleUiState.moving())
        assertFalse(toggle.isEnabled)
    }

    @Test
    fun segmented_selectsAndAnnounces() {
        val host = parked()
        val control = show(CabinSegmentedControlView(themed), host)
        var picked: Int? = null
        control.bind(listOf("Eco", "Normal", "Sport"), 1, { picked = it }, CabinInteraction.OpenComplexApp)
        assertEquals(3, control.segments.size)
        assertTrue(info(control.segments[1]).isChecked)
        control.segments[2].performClick()
        assertEquals(2, picked)
        host.updateState(VehicleUiState.moving())
        picked = null
        assertFalse(control.segments[0].performClick())
        assertNull(picked)
    }

    @Test
    fun slider_stepsByKeyAndHoldsWhenBlocked() {
        val host = parked()
        val slider = show(CabinSliderView(themed), host)
        var value = 4f
        slider.bind(value, { value = it }, CabinInteraction.VehicleAdjust, "Volume", 0f..10f, steps = 4)
        assertEquals(2, slider.seekBar.progress)
        slider.seekBar.onKeyDown(
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT),
        )
        assertEquals(6f, value, 0.001f)
        host.updateState(VehicleUiState.moving())
        assertFalse(slider.seekBar.isEnabled)
    }

    @Test
    fun stepper_gatesBothButtons() {
        val host = parked()
        val stepper = show(CabinStepperView(themed), host)
        var temp = 21
        stepper.bind("21°", { temp-- }, { temp++ }, CabinInteraction.HvacQuick, "Colder", "Warmer")
        stepper.increment.performClick()
        stepper.decrement.performClick()
        stepper.decrement.performClick()
        assertEquals(20, temp)
        assertEquals("Warmer", stepper.increment.contentDescription)
        val blocking = CabinComplianceHost(policy = BlockAll, initialState = VehicleUiState.parked())
        stepper.setCompliance(blocking)
        assertFalse(stepper.increment.isActive)
        assertFalse(stepper.decrement.isActive)
    }

    private object BlockAll : dev.decoupled.cabin.compliance.CabinCompliance {
        override fun uiMode(
            state: VehicleUiState,
        ) = dev.decoupled.cabin.compliance.CabinRestrictionEngine.Default.uiMode(state)
        override fun allows(interaction: CabinInteraction, state: VehicleUiState) = false
        override fun disposition(interaction: CabinInteraction, state: VehicleUiState) =
            dev.decoupled.cabin.compliance.GateDisposition.Block
        override fun touchTargetMinDp(state: VehicleUiState) =
            dev.decoupled.cabin.compliance.CabinRestrictionEngine.Default.touchTargetMinDp(state)
    }

    @Test
    fun activeStyle_followsTheLook() {
        val tonal = KitPalette(CabinThemeResolver.wrap(activity, CabinLook.Quiet))
        val on = tonal.active(true, 0, 0)
        assertEquals(tonal.look.primaryContainer, on.container)
        assertNull(on.indicator)
        val underlineContext = CabinThemeResolver.wrap(activity, CabinLook.Precision)
        val underline = KitPalette(underlineContext)
        assertEquals(underline.colors.primary, underline.active(true, 0, 0).indicator)
        assertEquals(underline.look.surfaceContainerHigh, underline.active(true, 0, 0).container)
        val segmented = CabinSegmentedControlView(underlineContext)
        segmented.bind(listOf("Off", "Low", "High"), 1, {}, CabinInteraction.HvacQuick)
        assertTrue(segmented.segments[1].clipToOutline)
        assertFalse(segmented.segments[0].clipToOutline)
    }

    @Test
    fun labels_followTheLooksCasingAndTracking() {
        val caps = CabinThemeResolver.wrap(activity, CabinLook.Precision)
        val plain = CabinThemeResolver.wrap(activity, CabinLook.Quiet)
        val capsButton = CabinButtonView(caps).apply { text = "Defrost" }
        assertTrue(capsButton.isAllCaps)
        assertTrue(capsButton.letterSpacing > 0f)
        assertEquals("Defrost", capsButton.text.toString()) // casing is display only
        assertFalse(CabinButtonView(plain).isAllCaps)
        val segmented = CabinSegmentedControlView(caps)
        segmented.bind(listOf("Off", "Auto"), 0, {}, CabinInteraction.HvacQuick)
        assertTrue(segmented.segments.all { it.isAllCaps })
    }
}
