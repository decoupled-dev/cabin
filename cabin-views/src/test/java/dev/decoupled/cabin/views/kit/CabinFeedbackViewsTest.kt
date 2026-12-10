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
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.kit.CabinStateKind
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

/** Views feedback kit: toast, toast host, banner, state message, badge, status pill. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinFeedbackViewsTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun <V : View> show(
        view: V,
        host: CabinComplianceHost = CabinComplianceHost(
            initialState = VehicleUiState.parked(),
        ),
    ): V {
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

    @Test
    fun toast_speaksSeverityAndCapsWidth() {
        val toast = show(CabinToastView(themed))
        toast.bind("Battery low ".repeat(40), CabinSeverity.Error)
        toast.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.AT_MOST),
        )
        assertTrue(toast.measuredWidth <= themed.px(CabinKitDimens.TOAST_MAX_WIDTH))
        assertTrue(toast.spokenGroup.contentDescription.startsWith("Fault: Battery low"))
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE, toast.spokenGroup.accessibilityLiveRegion)
        assertEquals(View.GONE, toast.actionButton.visibility)
    }

    @Test
    fun toast_actionIsGated() {
        val host = CabinComplianceHost(initialState = VehicleUiState.parked())
        val toast = show(CabinToastView(themed), host)
        var taps = 0
        toast.bind(
            "Saved",
            CabinSeverity.Info,
            CabinFeedbackAction("Undo", { taps++ }, CabinInteraction.OpenComplexApp),
        )
        assertEquals("Saved", toast.spokenGroup.contentDescription)
        toast.actionButton.performClick()
        assertEquals(1, taps)
        host.updateState(VehicleUiState.moving())
        assertFalse(toast.actionButton.performClick())
        assertEquals(1, taps)
    }

    @Test
    fun toastHost_timesOut() {
        val hostView = show(CabinToastHostView(themed))
        hostView.toast.bind("Connected")
        var timedOut = 0
        hostView.show({ timedOut++ }, durationMillis = 1_000)
        assertTrue(hostView.showing)
        assertEquals(View.VISIBLE, hostView.toast.visibility)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(999))
        assertEquals(0, timedOut)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2))
        assertEquals(1, timedOut)
        hostView.hide()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertFalse(hostView.showing)
        assertEquals(View.GONE, hostView.toast.visibility)
    }

    @Test
    fun banner_dismissAndSpeech() {
        val host = CabinComplianceHost(initialState = VehicleUiState.parked())
        val banner = show(CabinBannerView(themed), host)
        banner.bind("Check tire pressure", CabinSeverity.Warning, title = "Tires")
        assertEquals("Warning: Tires. Check tire pressure", banner.spokenGroup.contentDescription)
        assertEquals(View.GONE, banner.dismissButton.visibility)
        var dismissed = 0
        banner.bind("Charging", CabinSeverity.Success, onDismiss = { dismissed++ }, icon = CabinIcons.Bolt)
        assertEquals(View.VISIBLE, banner.dismissButton.visibility)
        banner.dismissButton.performClick()
        assertEquals(1, dismissed)
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, banner.spokenGroup.accessibilityLiveRegion)
        // Dismiss is NavigateSimple: still allowed while moving.
        host.updateState(VehicleUiState.moving())
        assertTrue(banner.dismissButton.performClick())
    }

    @Test
    fun stateMessage_bindsKind() {
        val state = show(CabinStateMessageView(themed))
        state.bind(CabinStateKind.Offline, "No connection", "Check the network")
        assertTrue(state.titleView.isAccessibilityHeading)
        assertEquals(View.VISIBLE, state.messageView.visibility)
        assertEquals(View.GONE, state.actionButton.visibility)
        state.bind(
            CabinStateKind.Error,
            "Couldn't load",
            action = CabinFeedbackAction("Retry", {}, CabinInteraction.NavigateSimple),
        )
        assertEquals(View.GONE, state.messageView.visibility)
        assertEquals(View.VISIBLE, state.actionButton.visibility)
        assertEquals(CabinIcons.Lock, CabinStateKind.Restricted.iconRes())
    }

    @Test
    fun badge_countOverflowAndDot() {
        val badge = show(CabinBadgeView(themed))
        badge.bind(120)
        assertEquals("99+", badge.text.toString())
        assertEquals("120 new", badge.contentDescription)
        badge.bind(12, max = 9)
        assertEquals("9+", badge.text.toString())
        badge.bind(null)
        badge.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        assertEquals(themed.px(CabinKitDimens.BADGE_DOT), badge.measuredWidth)
        assertEquals("New", badge.contentDescription)
    }

    @Test
    fun statusPill_isReadOnlyAndSpoken() {
        val pill = show(CabinStatusPillView(themed))
        pill.bind("Charging", CabinSeverity.Success, CabinIcons.Bolt)
        assertEquals("Success: Charging", pill.contentDescription)
        assertFalse(pill.isClickable)
        assertEquals(themed.px(CabinKitDimens.STATUS_PILL), pill.measuredHeight)
    }
}
