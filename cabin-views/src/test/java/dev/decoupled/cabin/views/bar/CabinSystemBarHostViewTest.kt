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

package dev.decoupled.cabin.views.bar

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.GateDisposition
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.bar.CabinBarKeys
import dev.decoupled.cabin.foundation.bar.CabinBarLayout
import dev.decoupled.cabin.foundation.bar.CabinBarSlot
import dev.decoupled.cabin.foundation.user.CabinProfile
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinSystemBarHostViewTest {

    private lateinit var context: Context
    private lateinit var bar: CabinSystemBarHostView
    private lateinit var host: CabinComplianceHost
    private val clicks = mutableListOf<String>()

    @Before
    fun setUp() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        context = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
        bar = CabinSystemBarHostView(context)
        activity.setContentView(bar)
        host = CabinComplianceHost(initialState = VehicleUiState.parked())
        bar.setCompliance(host)
    }

    private fun standard() = listOf(
        CabinBarElements.home { clicks += "home" },
        CabinBarElements.appGrid { clicks += "apps" },
        CabinBarElements.assistant { clicks += "assistant" },
        CabinBarElements.volume { clicks += "volume" },
    )

    @Test
    fun resourceLayout_placesElementsBySlotAndSkipsMissingKeys() {
        bar.setElements(standard())
        assertEquals(CabinBarLayout.Default, bar.barLayout)
        assertEquals(listOf(CabinBarKeys.HOME, CabinBarKeys.APP_GRID), bar.keysIn(CabinBarSlot.Start))
        assertEquals(emptyList<String>(), bar.keysIn(CabinBarSlot.Center))
        assertEquals(listOf(CabinBarKeys.ASSISTANT, CabinBarKeys.VOLUME), bar.keysIn(CabinBarSlot.End))
    }

    @Test
    fun setLayout_reordersAndDropsElementsItLeavesOut() {
        bar.setElements(standard())
        bar.setLayout(CabinBarLayout(listOf("volume"), listOf("home", "apps_missing"), listOf("app_grid")))
        assertEquals(listOf("volume"), bar.keysIn(CabinBarSlot.Start))
        assertEquals(listOf("home"), bar.keysIn(CabinBarSlot.Center))
        assertNull(bar.elementView(CabinBarKeys.ASSISTANT))
    }

    @Test(expected = IllegalArgumentException::class)
    fun setElements_rejectsRepeatedKeys() {
        bar.setElements(listOf(CabinBarElements.home {}, CabinBarElements.home {}))
    }

    @Test
    fun standardElement_clicksWhileAllowed() {
        bar.setElements(standard())
        bar.elementView(CabinBarKeys.HOME)!!.performClick()
        host.updateState(VehicleUiState.moving())
        bar.elementView(CabinBarKeys.APP_GRID)!!.performClick()
        assertEquals(listOf("home", "apps"), clicks)
        assertEquals("Home", bar.elementView(CabinBarKeys.HOME)!!.contentDescription)
    }

    @Test
    fun noHost_failsClosed() {
        bar.setCompliance(null)
        bar.setElements(standard())
        val home = bar.elementView(CabinBarKeys.HOME)!!
        home.performClick()
        assertEquals(emptyList<String>(), clicks)
        assertFalse(home.isEnabled)
        assertEquals(GateDisposition.Block, bar.dispositionOf(CabinBarKeys.HOME))
    }

    @Test
    fun customElement_isGatedByItsInteraction() {
        var opened = 0
        val custom = CabinBarElements.extension("northwind:store", CabinInteraction.OpenComplexApp) {
            TextView(it).apply {
                text = "Store"
                setOnClickListener { opened++ }
            }
        }
        bar.setElements(listOf(custom))
        bar.setLayout(CabinBarLayout(emptyList(), listOf("northwind:store"), emptyList()))
        val frame = bar.elementView("northwind:store")!!.parent as View

        host.updateState(VehicleUiState.moving())
        assertTrue(bar.dispositionOf("northwind:store") != GateDisposition.Allow)
        tap(frame)
        assertTrue(frame.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)))
        assertFalse(bar.elementView("northwind:store")!!.isClickable)
        assertEquals(0, opened)

        host.updateState(VehicleUiState.parked())
        assertEquals(GateDisposition.Allow, bar.dispositionOf("northwind:store"))
        assertTrue(bar.elementView("northwind:store")!!.isClickable)
        assertEquals(1f, frame.alpha, 0f)
    }

    @Test
    fun notifications_showTheCountInTheBadgeAndDescription() {
        val chip = CabinBarElements.notifications { clicks += "notifications" }
        bar.setElements(listOf(chip))
        val view = bar.elementView(CabinBarKeys.NOTIFICATIONS) as CabinBarButton
        assertFalse(view.badgeShown)
        chip.count = 3
        assertTrue(view.badgeShown)
        assertEquals("Notifications, 3 new", view.contentDescription)
    }

    @Test
    fun user_showsTheProfileName() {
        val user = CabinBarElements.user(CabinProfile("1", "Robin Ito")) {}
        bar.setElements(listOf(user))
        val panel = bar.elementView(CabinBarKeys.USER) as CabinBarUserPanel
        assertEquals("Robin Ito", panel.nameText)
        user.profile = CabinProfile("2", "Sam Okafor")
        assertEquals("Profile, Sam Okafor", panel.contentDescription)
    }

    @Test
    fun selectedKey_marksOneElement() {
        bar.setElements(standard())
        bar.setSelectedKey(CabinBarKeys.HOME)
        assertTrue(bar.elementView(CabinBarKeys.HOME)!!.isSelected)
        assertFalse(bar.elementView(CabinBarKeys.APP_GRID)!!.isSelected)
    }

    @Test
    fun touchTargets_meetTheTokenMinimum() {
        bar.setElements(standard())
        val frame = bar.elementView(CabinBarKeys.HOME)!!.parent as View
        val minPx = context.resources.getDimensionPixelSize(
            dev.decoupled.cabin.tokens.R.dimen.cabin_component_system_bar_itemMinSize,
        )
        assertTrue(frame.minimumWidth >= minPx)
        assertTrue(frame.minimumHeight >= minPx)
    }

    private fun tap(view: View) {
        val now = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 1f, 1f, 0)
        val up = MotionEvent.obtain(now, now + 10, MotionEvent.ACTION_UP, 1f, 1f, 0)
        view.dispatchTouchEvent(down)
        view.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }
}
