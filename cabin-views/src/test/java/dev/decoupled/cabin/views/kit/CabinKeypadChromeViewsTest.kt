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
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingAction
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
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

/** Views twins of Phase 2 kit pieces: PIN field, keypads, zone temperature, dock and sheet. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinKeypadChromeViewsTest {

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

    private fun idle(ms: Long = 0) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    @Test
    fun pinField_showsDotsNeverDigitsAndAnnouncesProgress() {
        val pin = show(CabinPinFieldView(themed))
        pin.bind(length = 4, filled = 2)
        assertEquals(listOf(true, true, false, false), pin.dots)
        assertEquals("2 of 4 entered", pin.contentDescription.toString())
        pin.bind(length = 4, filled = 4, error = true)
        assertTrue(pin.contentDescription.toString().endsWith(themed.getString(R.string.cabin_views_kit_pin_error)))
    }

    @Test
    fun numericKeypad_reportsDigitsDeleteAndDoneInTelephoneOrder() {
        val pad = show(CabinNumericKeypadView(themed).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL })
        val digits = mutableListOf<Int>()
        var deletes = 0
        var done = 0
        pad.bind({ digits += it }, { deletes++ }, CabinInteraction.ParkedOnly, onDone = { done++ })
        assertEquals(View.LAYOUT_DIRECTION_LTR, pad.layoutDirection)
        assertEquals(12, pad.keys.size)
        pad.keys[0].performClick() // 1
        pad.keys[10].performClick() // 0
        pad.keys[11].performClick() // delete
        pad.keys[9].performClick() // done
        assertEquals(listOf(1, 0), digits)
        assertEquals(1, deletes)
        assertEquals(1, done)
    }

    @Test
    fun numericKeypad_blockedWhileMoving() {
        val pad = show(CabinNumericKeypadView(themed), host(VehicleUiState.moving()))
        val digits = mutableListOf<Int>()
        pad.bind({ digits += it }, {}, CabinInteraction.ParkedOnly)
        assertEquals(11, pad.keys.size) // no done key
        assertFalse(pad.keys[0].isEnabled)
        pad.keys[0].performClick()
        assertTrue(digits.isEmpty())
    }

    @Test
    fun dialPad_reportsStarAndPoundWithSpokenNames() {
        val pad = show(CabinDialPadView(themed))
        val keys = mutableListOf<Char>()
        pad.bind({ keys += it }, CabinInteraction.OpenKeyboard)
        assertEquals(12, pad.keys.size)
        assertEquals("Star", pad.keys[9].contentDescription.toString())
        pad.keys[9].performClick()
        pad.keys[11].performClick()
        assertEquals(listOf('*', '#'), keys)
    }

    @Test
    fun zoneTemperature_stepsAndNeverInventsAValue() {
        val view = show(CabinZoneTemperatureView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinClimateAction>()
        val zone = CabinClimateZone("driver", "Driver", Signal.Value(21.5f, 0L), Signal.Value(0, 0L))
        view.bind(zone, { actions += it })
        view.stepper.increment.performClick() // HvacQuick: allowed while moving
        assertEquals(listOf<CabinClimateAction>(CabinClimateAction.TemperatureStep("driver", 1)), actions)
        view.bind(zone.copy(temperatureC = Signal.Unavailable), { actions += it })
        assertTrue(
            view.stepper.findViewsWithText("—").isNotEmpty() ||
                view.stepper.contentDescriptionTree().any { it.contains("Unavailable") },
        )
    }

    private fun View.findViewsWithText(text: String): List<View> {
        val out = ArrayList<View>()
        findViewsWithText(out, text, View.FIND_VIEWS_WITH_TEXT)
        return out
    }

    private fun View.contentDescriptionTree(): List<String> {
        val self = listOfNotNull(contentDescription?.toString())
        if (this !is ViewGroup) return self
        return self + (0 until childCount).flatMap { getChildAt(it).contentDescriptionTree() }
    }

    private fun climate(
        zones: List<CabinClimateZone>,
        max: Signal<Boolean>? = null,
        front: Signal<Boolean> = Signal.Value(true, 0L),
    ) = CabinClimateState(
        zones = zones,
        fanLevel = Signal.Value(2, 0L),
        fanAuto = Signal.Value(false, 0L),
        acOn = Signal.Value(true, 0L),
        recirculationOn = Signal.Value(false, 0L),
        frontDefrostOn = front,
        rearDefrostOn = Signal.Value(false, 0L),
        zonesSynced = Signal.Value(false, 0L),
        maxDefrostOn = max,
    )

    private val driver = CabinClimateZone("driver", "Driver", Signal.Value(21f, 0L), Signal.Value(2, 0L))
    private val passenger = CabinClimateZone("passenger", "Passenger", Signal.Value(22f, 0L), Signal.Value(0, 0L))

    @Test
    fun defrost_showsOptionalControlsOnlyWhenTheVehicleHasThem() {
        val view = show(CabinDefrostControlsView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinClimateAction>()
        view.bind(climate(listOf(driver)), { actions += it })
        assertEquals(2, view.toggles.size)
        assertTrue(view.toggles[0].checked)
        view.bind(climate(listOf(driver), max = Signal.Value(false, 0L)), { actions += it })
        assertEquals(3, view.toggles.size)
        view.toggles[2].performClick() // HvacQuick: allowed while moving
        assertEquals(listOf<CabinClimateAction>(CabinClimateAction.ToggleMaxDefrost), actions)
    }

    @Test
    fun defrost_unknownSwitchIsUnavailableNotOff() {
        val view = show(CabinDefrostControlsView(themed), host(VehicleUiState.parked()))
        val actions = mutableListOf<CabinClimateAction>()
        view.bind(climate(listOf(driver), front = Signal.Stale(true, 0L)), { actions += it })
        val front = view.toggles[0]
        assertTrue("shows the last known value", front.checked)
        assertFalse(front.isActive)
        assertFalse(front.isEnabled)
        front.performClick()
        assertTrue("a stale switch does not act", actions.isEmpty())
        val info = android.view.accessibility.AccessibilityNodeInfo.obtain()
        front.onInitializeAccessibilityNodeInfo(info)
        assertEquals("Unavailable", info.stateDescription.toString())
    }

    @Test
    fun climateBar_keepsZonesAtTheirPhysicalSidesInRtl() {
        val bar = show(CabinClimateBarView(themed).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL })
        bar.bind(climate(listOf(driver, passenger)), {})
        val root = bar.rootView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
        val left = IntArray(2).also { bar.leftZone.first.getLocationInWindow(it) }[0]
        val right = IntArray(2).also { bar.rightZone.first.getLocationInWindow(it) }[0]
        assertTrue("driver temperature stays on the left", left < right)
        assertEquals("Driver seat heat, level 2 of 3", bar.leftZone.second.contentDescription.toString())
        assertTrue(bar.leftZone.second.isSelected)
        assertFalse(bar.rightZone.second.isSelected)
    }

    @Test
    fun climateBar_missingZoneKeepsItsSpace() {
        val bar = show(CabinClimateBarView(themed))
        bar.bind(climate(listOf(driver)), {})
        assertEquals(View.INVISIBLE, (bar.rightZone.first.parent as View).visibility)
    }

    private fun nowPlaying(hasSource: Boolean = true) = CabinMediaNowPlayingState(
        title = Signal.Value("Blue in Green", 0L),
        artist = Signal.Value("Miles Davis", 0L),
        sourceLabel = Signal.Value("Radio", 0L),
        isPlaying = true,
        artworkAvailable = false,
        positionMs = Signal.Value(60_000L, 0L),
        durationMs = Signal.Value(240_000L, 0L),
        hasSource = hasSource,
    )

    @Test
    fun miniPlayer_transportWorksWhileMovingButOpeningNeedsTheGate() {
        val host = host(VehicleUiState.moving())
        val player = show(CabinMiniPlayerView(themed), host)
        val actions = mutableListOf<CabinMediaNowPlayingAction>()
        player.bind(nowPlaying(), { actions += it })
        assertEquals(themed.px(dev.decoupled.cabin.foundation.kit.CabinKitDimens.MINI_PLAYER), player.measuredHeight)
        assertEquals("Pause", player.transport[1].contentDescription.toString())
        player.transport[1].performClick()
        player.transport[2].performClick()
        player.trackArea.performClick() // NavigateSimple: allowed while moving
        assertEquals(
            listOf(
                CabinMediaNowPlayingAction.PlayPause,
                CabinMediaNowPlayingAction.Next,
                CabinMediaNowPlayingAction.OpenSource,
            ),
            actions,
        )
    }

    @Test
    fun miniPlayer_withoutSourceSaysSoAndDisablesTransport() {
        val player = show(CabinMiniPlayerView(themed))
        val actions = mutableListOf<CabinMediaNowPlayingAction>()
        player.bind(nowPlaying(hasSource = false), { actions += it })
        assertEquals("Nothing playing", player.titleText.toString())
        assertFalse(player.transport[1].isEnabled)
        player.trackArea.performClick()
        assertTrue(actions.isEmpty())
    }

    @Test
    fun dock_selectedShowsLabelAndItemsAreGated() {
        val dock = show(CabinDockView(themed), host(VehicleUiState.moving()))
        val chosen = mutableListOf<String>()
        dock.bind(
            listOf(
                CabinDockView.Item("home", "Home", R.drawable.cabin_ic_home),
                CabinDockView.Item("apps", "Apps", R.drawable.cabin_ic_apps, CabinInteraction.ParkedOnly),
            ),
            selectedKey = "home",
            onSelect = { chosen += it.key },
        )
        assertEquals(View.VISIBLE, dock.itemViews[0].labelView.visibility)
        assertEquals(View.GONE, dock.itemViews[1].labelView.visibility)
        assertTrue(dock.itemViews[0].isSelected)
        dock.itemViews[0].performClick()
        dock.itemViews[1].performClick() // blocked while moving
        assertEquals(listOf("home"), chosen)
        assertEquals(themed.px(dev.decoupled.cabin.foundation.kit.CabinKitDimens.barControl), dock.measuredHeight)
    }

    @Test
    fun sheet_opensClosesAndDismissesFromTheScrim() {
        val sheet = show(CabinSheetView(themed))
        var dismissed = 0
        sheet.setOnDismissListener { dismissed++ }
        assertEquals(View.GONE, sheet.panel.visibility)
        sheet.setShown(true)
        idle(1000)
        assertTrue(sheet.isOpen)
        assertEquals(View.VISIBLE, sheet.panel.visibility)
        assertEquals(0f, sheet.panel.translationX)
        sheet.scrimView.performClick()
        assertEquals(1, dismissed)
        sheet.setShown(false)
        idle(1000)
        assertEquals(View.GONE, sheet.panel.visibility)
    }
}
