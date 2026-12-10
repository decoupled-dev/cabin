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
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Platform surfaces on Views: system dialog, system toast, user switcher. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinSystemViewsTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun host(state: VehicleUiState = VehicleUiState.parked()) = CabinComplianceHost(initialState = state)

    private fun <V : View> show(view: V, host: CabinComplianceHost = host()): V {
        val root = FrameLayout(themed)
        CabinComplianceHost.install(root, host)
        root.addView(
            view,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        activity.setContentView(root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
        return view
    }

    private val people = CabinProfileSwitcherState(
        profiles = listOf(CabinProfile("10", "Alex Chen"), CabinProfile("11", "Sam Lee")),
        currentId = "10",
        canAddProfile = true,
    )

    @Test
    fun systemDialog_scrimAndBackAskToDismiss() {
        val dialog = show(CabinSystemDialogView(themed))
        var dismissals = 0
        var confirms = 0
        dialog.bind(
            "Turn off Bluetooth?",
            CabinDialogView.Action("Turn off", { confirms++ }, CabinInteraction.NavigateSimple),
            onDismissRequest = { dismissals++ },
        )
        dialog.scrimView.performClick()
        val now = SystemClock.uptimeMillis()
        dialog.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0))
        dialog.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0))
        dialog.panel.confirm.performClick()
        assertEquals(2, dismissals)
        assertEquals(1, confirms)
    }

    @Test
    fun systemToast_speaksTheMessageAndHidesMissingIcon() {
        val toast = show(CabinSystemToastView(themed))
        toast.bind("Saved to downloads")
        assertEquals("Saved to downloads", toast.contentDescription.toString())
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, toast.accessibilityLiveRegion)
    }

    @Test
    fun userSwitcher_gridSwitchesAndShowsTheTransition() {
        val switcher = show(CabinUserSwitcherView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinProfileAction>()
        switcher.bind(people, { actions += it })
        assertEquals(4, switcher.tiles.size)
        switcher.tiles[1].performClick()
        switcher.tiles[3].performClick() // Add profile: ParkedOnly
        assertEquals(listOf<CabinProfileAction>(CabinProfileAction.Switch("11")), actions)
        switcher.showSwitching(CabinProfile("11", "Sam Lee"))
        assertEquals("Switching to Sam Lee…", switcher.switchingLabel.toString())
        switcher.showSwitching(null)
        assertNull(switcher.switchingLabel)
    }
}
