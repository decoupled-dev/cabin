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
import android.app.Dialog
import android.content.Context
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.Switch
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/** Views CabinPreference family and CabinSwitchView: gating, dialogs, hoisted state. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinPreferenceViewsTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context
    private val sizes: List<CharSequence> = listOf("Small", "Medium", "Large")

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun parked() = CabinComplianceHost(initialState = VehicleUiState.parked())

    private fun moving() = CabinComplianceHost(initialState = VehicleUiState.moving())

    private fun <V : View> show(view: V, host: CabinComplianceHost): V {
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

    private fun idle() = Shadows.shadowOf(Looper.getMainLooper()).idle()

    private inline fun <reified T : View> View.all(): List<T> = tree().filterIsInstance<T>()

    private fun View.tree(): List<View> {
        val group = this as? ViewGroup ?: return listOf(this)
        return listOf(this) + (0 until group.childCount).flatMap { group.getChildAt(it).tree() }
    }

    private fun Dialog.rows(): List<CabinListItemView> = window!!.decorView.all()

    private fun Dialog.panel(): CabinDialogView = window!!.decorView.all<CabinDialogView>().single()

    // ------------------------------------------------------------ switch view

    @Test
    fun switchView_isHoistedAndGated() {
        val host = parked()
        var requested: Boolean? = null
        val switch = show(CabinSwitchView(themed), host).apply {
            interaction = CabinInteraction.OpenKeyboard
            setOnCheckedChangeListener { requested = it }
        }
        assertTrue(switch.performClick())
        assertEquals(true, requested)
        assertFalse(switch.checked)
        host.updateState(VehicleUiState.moving())
        requested = null
        assertFalse(switch.performClick())
        assertNull(requested)
        assertEquals(Switch::class.java.name, switch.accessibilityClassName)
    }

    @Test
    fun switchView_withoutListenerOnlyDraws() {
        val switch = show(CabinSwitchView(themed).apply { interaction = CabinInteraction.Glance }, parked())
        assertFalse(switch.isClickable)
        assertFalse(switch.isFocusable)
    }

    // ------------------------------------------------------------ rows

    @Test
    fun preference_valueAndBlockedLock() {
        val pref = show(CabinPreferenceView(themed), moving())
        var opened = 0
        pref.bind("Language", value = "English", onClick = { opened++ }, interaction = CabinInteraction.OpenComplexApp)
        assertEquals(CabinListItemView.Trailing.Text("English"), pref.row.trailing)
        assertFalse(pref.isRowEnabled)
        assertTrue(pref.row.showsLock)
        pref.row.performClick()
        assertEquals(0, opened)
    }

    @Test
    fun preference_readOnlyRowIsNotClickable() {
        val pref = show(CabinPreferenceView(themed), parked())
        pref.bind("Build", summary = "1.0")
        assertFalse(pref.row.isClickable)
    }

    @Test
    fun switchPreference_rowToggles() {
        val pref = show(CabinSwitchPreferenceView(themed), parked())
        var checked = false
        pref.bind("Wi-Fi", checked, { checked = it }, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        assertTrue(checked)
    }

    @Test
    fun radioPreference_selects() {
        val pref = show(CabinRadioPreferenceView(themed), parked())
        var selected = 0
        pref.bind("Auto", false, { selected++ }, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        assertEquals(1, selected)
        val info = AccessibilityNodeInfo.obtain()
        pref.row.onInitializeAccessibilityNodeInfo(info)
        assertTrue(info.isCheckable)
    }

    @Test
    fun primarySwitch_togglesAndBlocks() {
        val host = parked()
        val bar = show(CabinPrimarySwitchPreferenceView(themed), host)
        var checked = false
        bar.bind("Bluetooth", checked, { checked = it }, CabinInteraction.OpenComplexApp)
        assertTrue(bar.performClick())
        assertTrue(checked)
        host.updateState(VehicleUiState.moving())
        assertFalse(bar.isActive)
        assertFalse(bar.performClick())
        assertEquals(Switch::class.java.name, bar.accessibilityClassName)
    }

    @Test
    fun category_isHeading() {
        val header = CabinPreferenceCategoryView(themed).apply { title = "Display" }
        assertTrue(header.titleView.isAccessibilityHeading)
        assertEquals(View.GONE, header.actionButton.visibility)
    }

    // ------------------------------------------------------------ dialogs

    @Test
    fun listPreference_appliesChoiceOnOk() {
        val pref = show(CabinListPreferenceView(themed), parked())
        var picked: Int? = null
        pref.bind("Text size", sizes, 0, { picked = it }, CabinInteraction.OpenComplexApp)
        assertEquals("Small", pref.row.all<android.widget.TextView>().first { it.text == "Small" }.text)
        pref.row.performClick()
        val dialog = requireNotNull(pref.dialog)
        assertTrue(dialog.isShowing)
        val rows = dialog.rows()
        assertEquals(3, rows.size)
        assertTrue(rows.all { it.isRowEnabled })
        rows[2].performClick()
        assertEquals(CabinListItemView.Trailing.Radio(true), rows[2].trailing)
        assertNull(picked)
        dialog.panel().confirm.performClick()
        idle()
        assertEquals(2, picked)
        assertFalse(dialog.isShowing)
    }

    @Test
    fun listPreference_cancelKeepsValue() {
        val pref = show(CabinListPreferenceView(themed), parked())
        var picked: Int? = null
        pref.bind("Text size", sizes, 0, { picked = it }, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        val dialog = requireNotNull(pref.dialog)
        dialog.rows()[1].performClick()
        dialog.panel().dismiss.performClick()
        idle()
        assertFalse(dialog.isShowing)
        assertNull(picked)
    }

    @Test
    fun listPreference_dialogUsesRowHost() {
        val host = parked()
        val pref = show(CabinListPreferenceView(themed), host)
        pref.bind("Text size", sizes, 0, {}, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        idle() // the dialog window attaches its views on the next frame
        val dialog = requireNotNull(pref.dialog)
        host.updateState(VehicleUiState.moving())
        assertFalse(dialog.rows().first().isRowEnabled)
        assertFalse(dialog.panel().confirm.isEnabled)
        assertTrue(dialog.panel().dismiss.isEnabled)
    }

    @Test
    fun multiSelect_appliesSetOnOk() {
        val pref = show(CabinMultiSelectListPreferenceView(themed), parked())
        var chosen: Set<Int>? = null
        pref.bind("Shortcuts", sizes, setOf(0), { chosen = it }, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        val dialog = requireNotNull(pref.dialog)
        val rows = dialog.rows()
        rows[0].performClick()
        rows[2].performClick()
        dialog.panel().confirm.performClick()
        idle()
        assertEquals(setOf(2), chosen)
    }

    @Test
    fun multiSelect_summaryListsChoices() {
        val pref = show(CabinMultiSelectListPreferenceView(themed), parked())
        pref.bind("Shortcuts", sizes, setOf(2, 0), {}, CabinInteraction.OpenComplexApp)
        assertTrue(pref.row.all<android.widget.TextView>().any { it.text.toString() == "Small, Large" })
    }

    @Test
    fun dropDown_choosingAppliesAtOnce() {
        val pref = show(CabinDropDownPreferenceView(themed), parked())
        var picked: Int? = null
        pref.bind("Units", listOf("Kilometers", "Miles"), 0, { picked = it }, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        val menu = requireNotNull(pref.menu)
        assertTrue(menu.isShowing)
        val rows = (menu.contentView as CabinMenuView).rows
        assertNotNull(rows[0].compoundDrawablesRelative[0])
        assertNull(rows[1].compoundDrawablesRelative[0])
        rows[1].performClick()
        assertEquals(1, picked)
        assertFalse(menu.isShowing)
    }

    @Test
    fun dropDown_capsEntries() {
        val pref = show(CabinDropDownPreferenceView(themed), parked())
        pref.bind("Pick", (1..8).map { "Option $it" }, 0, {}, CabinInteraction.OpenComplexApp)
        pref.row.performClick()
        assertEquals(5, (requireNotNull(pref.menu).contentView as CabinMenuView).rows.size)
    }

    @Test
    fun editText_appliesValueAndLocksTypingWhileMoving() {
        val host = parked()
        val pref = show(CabinEditTextPreferenceView(themed), host)
        var name = "Car"
        pref.bind("Device name", name, { name = it }, CabinInteraction.OpenComplexApp, maxLength = 12)
        pref.row.performClick()
        idle()
        val field = requireNotNull(pref.field)
        assertTrue(field.isEnabled)
        field.setText("Family car that is long")
        assertEquals("Family car t", field.text.toString())
        field.setText("Family car")
        host.updateState(VehicleUiState.moving())
        assertFalse(field.isEnabled)
        assertEquals(themed.getString(R.string.cabin_views_kit_input_when_parked), field.hint)
        host.updateState(VehicleUiState.parked())
        requireNotNull(pref.dialog).panel().confirm.performClick()
        idle()
        assertEquals("Family car", name)
    }

    // ------------------------------------------------------------ seek bar, footer, two-action

    @Test
    fun seekBar_mapsStepsAndMovesByKey() {
        val pref = show(CabinSeekBarPreferenceView(themed), parked())
        var value = 4f
        pref.bind("Volume", value, { value = it }, CabinInteraction.VehicleAdjust, valueRange = 0f..10f, steps = 4)
        assertEquals(5, pref.seekBar.max)
        assertEquals(2, pref.seekBar.progress)
        pref.seekBar.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(6f, value, 0.001f)
    }

    @Test
    fun seekBar_movingHoldsValue() {
        val pref = show(CabinSeekBarPreferenceView(themed), moving())
        pref.bind("Brightness", 0.5f, {}, CabinInteraction.VehicleAdjust, valueText = "50%")
        assertFalse(pref.isActive)
        assertFalse(pref.seekBar.isEnabled)
        assertEquals(500, pref.seekBar.progress)
    }

    @Test
    fun footer_iconIsOptional() {
        val footer = CabinFooterPreferenceView(themed)
        footer.bind("Changes apply after restart.")
        val icon = footer.getChildAt(0)
        assertEquals(View.VISIBLE, icon.visibility)
        footer.bind("No icon", icon = 0)
        assertEquals(View.GONE, icon.visibility)
    }

    @Test
    fun twoAction_plainHidesSecondary() {
        val pref = show(CabinTwoActionPreferenceView(themed), parked())
        pref.bind("Phone", null, CabinInteraction.OpenComplexApp, onClick = {})
        listOf(pref.iconButton, pref.switchView, pref.textButton).forEach { assertEquals(View.GONE, it.visibility) }
    }

    @Test
    fun twoAction_secondaryIsGatedOnItsOwn() {
        val pref = show(CabinTwoActionPreferenceView(themed), moving())
        var checked = false
        pref.bind(
            "Phone",
            CabinTwoActionPreferenceView.Secondary.Switch(false, { checked = it }, "Phone connection"),
            CabinInteraction.OpenComplexApp,
            onClick = {},
            secondaryInteraction = CabinInteraction.VehicleQuick,
        )
        assertFalse(pref.row.isRowEnabled)
        assertEquals(View.VISIBLE, pref.switchView.visibility)
        assertTrue(pref.switchView.performClick())
        assertTrue(checked)
    }

    @Test
    fun twoAction_textAndIconVariants() {
        val pref = show(CabinTwoActionPreferenceView(themed), parked())
        var taps = 0
        val signOut = CabinTwoActionPreferenceView.Secondary.Text("Sign out") { taps++ }
        pref.bind("Account", signOut, CabinInteraction.OpenComplexApp)
        assertEquals("Sign out", pref.textButton.text)
        pref.textButton.performClick()
        pref.bind(
            "Account",
            CabinTwoActionPreferenceView.Secondary.Icon(R.drawable.cabin_ic_close, "Remove", { taps++ }),
            CabinInteraction.OpenComplexApp,
        )
        assertEquals(View.GONE, pref.textButton.visibility)
        pref.iconButton.performClick()
        assertEquals(2, taps)
    }
}
