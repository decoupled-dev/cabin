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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Views layout kit: panel, card, divider, header, key-value, scrim, grid, tabs, focus area. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinLayoutViewsTest {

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
        layout(root)
        return view
    }

    private fun layout(root: View) {
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
    }

    @Test
    fun card_clickNeedsInteractionAndIsGated() {
        val host = parked()
        val card = show(CabinCardView(themed).apply { addView(TextView(themed).apply { text = "Range" }) }, host)
        assertThrows(IllegalArgumentException::class.java) { card.bind(onClick = {}) }
        var taps = 0
        card.bind({ taps++ }, CabinInteraction.OpenComplexApp, selected = true)
        assertTrue(card.performClick())
        assertEquals(1, taps)
        host.updateState(VehicleUiState.moving())
        assertFalse(card.performClick())
        assertEquals(CabinKitDimens.DISABLED_ALPHA, card.getChildAt(0).alpha, 0f)
        val info = AccessibilityNodeInfo.obtain().also(card::onInitializeAccessibilityNodeInfo)
        assertTrue(info.isSelected)
    }

    @Test
    fun card_readOnlyIsNotClickable() {
        val card = show(CabinCardView(themed))
        card.bind(onClick = null)
        assertFalse(card.isClickable)
    }

    @Test
    fun divider_isHairline() {
        val divider = show(CabinDividerView(themed))
        assertEquals(themed.px(CabinKitDimens.HAIRLINE.toFloat()), divider.measuredHeight)
    }

    @Test
    fun sectionHeader_actionIsGated() {
        val header = show(CabinSectionHeaderView(themed))
        header.title = "Recent"
        var taps = 0
        header.setAction("See all", { taps++ }, CabinInteraction.OpenComplexApp)
        assertEquals(View.VISIBLE, header.actionButton.visibility)
        header.actionButton.performClick()
        assertEquals(1, taps)
        header.setAction(null)
        assertEquals(View.GONE, header.actionButton.visibility)
        assertTrue(header.titleView.isAccessibilityHeading)
    }

    @Test
    fun keyValue_isOneScreenReaderItem() {
        val row = show(CabinKeyValueRowView(themed))
        row.bind("Range", "312 km")
        assertTrue(row.isScreenReaderFocusable)
        assertTrue(row.measuredHeight >= themed.px(CabinKitDimens.touchMin))
    }

    @Test
    fun scrim_dismissesOnlyWithListener() {
        val scrim = show(CabinScrimView(themed))
        assertFalse(scrim.performClick())
        var dismissed = 0
        scrim.setOnDismissListener { dismissed++ }
        assertEquals(themed.getString(R.string.cabin_views_kit_scrim_dismiss), scrim.contentDescription)
        assertTrue(scrim.performClick())
        assertEquals(1, dismissed)
    }

    @Test
    fun grid_fillsRowsAndPads() {
        val grid = show(CabinGridView(themed))
        grid.bind(5, 3) { TextView(themed).apply { text = "Cell $it" } }
        assertEquals(2, grid.childCount)
        assertEquals(3, (grid.getChildAt(1) as LinearLayout).childCount)
        assertEquals("Cell 4", (grid.cells(5)[4] as TextView).text)
        assertThrows(IllegalArgumentException::class.java) { grid.bind(1, 0) { View(themed) } }
    }

    @Test
    fun gridCell_isGatedButton() {
        val host = parked()
        val cell = show(CabinGridCellView(themed), host)
        var taps = 0
        cell.bind("Radio", R.drawable.cabin_ic_info, { taps++ }, CabinInteraction.OpenComplexApp)
        cell.performClick()
        assertEquals(1, taps)
        assertEquals(Button::class.java.name, cell.accessibilityClassName)
        host.updateState(VehicleUiState.moving())
        assertFalse(cell.performClick())
    }

    @Test
    fun tabs_selectCapAndGate() {
        val host = parked()
        val tabs = show(CabinTabsView(themed), host)
        var picked: Int? = null
        tabs.bind(listOf("Audio", "Display", "Network"), 0, { picked = it }, CabinInteraction.NavigateSimple)
        assertTrue(tabs.tabViews[0].isSelected)
        tabs.tabViews[0].performClick()
        assertNull(picked)
        tabs.tabViews[2].performClick()
        assertEquals(2, picked)
        assertThrows(IllegalArgumentException::class.java) {
            tabs.bind((1..6).map { "Tab $it" }, 0, {}, CabinInteraction.NavigateSimple)
        }
    }

    // ------------------------------------------------------------ focus area

    private fun area(vararg labels: String) = CabinFocusAreaView(themed).apply {
        val column = LinearLayout(themed).apply { orientation = LinearLayout.VERTICAL }
        labels.forEach { label ->
            val button = Button(themed)
            button.text = label
            button.isFocusableInTouchMode = true
            column.addView(button)
        }
        addView(column)
    }

    private fun CabinFocusAreaView.button(index: Int) = ((getChildAt(0) as LinearLayout).getChildAt(index) as Button)

    private fun twoAreas(): Pair<CabinFocusAreaView, CabinFocusAreaView> {
        val left = area("A1", "A2")
        val right = area("B1", "B2")
        val root = LinearLayout(themed).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(left, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(right, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        activity.setContentView(root)
        layout(root)
        return left to right
    }

    @Test
    fun focusArea_reportsCarUiClassAndRestoresFocus() {
        val (left, right) = twoAreas()
        assertEquals("com.android.car.ui.FocusArea", left.accessibilityClassName)
        left.button(1).requestFocus()
        right.button(0).requestFocus()
        assertFalse(left.showsRing)
        assertTrue(left.performAccessibilityAction(AccessibilityNodeInfo.ACTION_FOCUS, null))
        assertSame(left.button(1), left.findFocus())
        assertTrue(left.showsRing)
    }

    @Test
    fun focusArea_defaultFocusWhenNothingRemembered() {
        val (_, right) = twoAreas()
        right.button(1).id = View.generateViewId()
        right.defaultFocusId = right.button(1).id
        assertTrue(right.focusIntoArea())
        assertSame(right.button(1), right.findFocus())
    }

    @Test
    fun focusArea_nudgeMovesToNeighbor() {
        val (left, right) = twoAreas()
        left.button(0).requestFocus()
        val nudge = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SYSTEM_NAVIGATION_RIGHT)
        assertTrue(activity.window.decorView.dispatchKeyEvent(nudge))
        assertTrue(right.hasFocus())
        assertFalse(left.showsRing)
        // Nothing further right: consumed, focus stays.
        assertTrue(activity.window.decorView.dispatchKeyEvent(nudge))
        assertTrue(right.hasFocus())
    }
}
