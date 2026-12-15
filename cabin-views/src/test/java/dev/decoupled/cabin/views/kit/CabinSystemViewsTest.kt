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
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.adas.CabinAdasFeature
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.adas.CabinAttentionStage
import dev.decoupled.cabin.foundation.adas.CabinAutomationState
import dev.decoupled.cabin.foundation.adas.CabinCamera
import dev.decoupled.cabin.foundation.adas.CabinCameraState
import dev.decoupled.cabin.foundation.comms.CabinProjectionAction
import dev.decoupled.cabin.foundation.comms.CabinProjectionState
import dev.decoupled.cabin.foundation.comms.CabinProjectionStatus
import dev.decoupled.cabin.foundation.controls.CabinPowerOption
import dev.decoupled.cabin.foundation.controls.CabinUpdatePhase
import dev.decoupled.cabin.foundation.controls.CabinUpdateState
import dev.decoupled.cabin.foundation.ev.CabinEnergyState
import dev.decoupled.cabin.foundation.ev.CabinFuelState
import dev.decoupled.cabin.foundation.hvac.CabinAirflow
import dev.decoupled.cabin.foundation.hvac.CabinClimateAction
import dev.decoupled.cabin.foundation.hvac.CabinClimateState
import dev.decoupled.cabin.foundation.hvac.CabinClimateZone
import dev.decoupled.cabin.foundation.kit.CabinDriverSide
import dev.decoupled.cabin.foundation.kit.CabinLauncherApp
import dev.decoupled.cabin.foundation.kit.CabinSettingsPage
import dev.decoupled.cabin.foundation.media.CabinMediaSource
import dev.decoupled.cabin.foundation.user.CabinKeyguardAction
import dev.decoupled.cabin.foundation.user.CabinKeyguardMethod
import dev.decoupled.cabin.foundation.user.CabinKeyguardState
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.foundation.user.CabinSetupAction
import dev.decoupled.cabin.foundation.user.CabinSetupStep
import dev.decoupled.cabin.foundation.vehicle.CabinDriveMode
import dev.decoupled.cabin.foundation.vehicle.CabinDriveModeState
import dev.decoupled.cabin.foundation.voice.CabinAssistantState
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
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

    @Test
    fun keyguard_pinIsHeldWhileMovingAndReportsDigitsWhenParked() {
        val host = host(VehicleUiState.moving())
        val keyguard = show(CabinKeyguardView(themed), host)
        val actions = mutableListOf<CabinKeyguardAction>()
        keyguard.bind(CabinKeyguardState(pinLength = 4, profile = CabinProfile("10", "Alex Chen")), { actions += it })
        assertEquals("Available when parked", keyguard.messageText.toString())
        keyguard.keypadView.keys[0].performClick()
        assertTrue(actions.isEmpty())
        host.updateState(VehicleUiState.parked())
        assertEquals("", keyguard.messageText.toString())
        keyguard.keypadView.keys[0].performClick()
        keyguard.keypadView.keys.last().performClick()
        assertEquals(listOf(CabinKeyguardAction.Digit(1), CabinKeyguardAction.Delete), actions)
        // Known length: no done key; 9 digits, 0 and delete.
        assertEquals(11, keyguard.keypadView.keys.size)
        keyguard.bind(CabinKeyguardState(entered = 2), { actions += it })
        assertEquals(12, keyguard.keypadView.keys.size)
    }

    @Test
    fun keyguard_lockoutRefusesKeysAndCountsDown() {
        val keyguard = show(CabinKeyguardView(themed))
        val actions = mutableListOf<CabinKeyguardAction>()
        keyguard.bind(CabinKeyguardState(pinLength = 4, error = true, lockoutSeconds = 30), { actions += it })
        assertEquals("Too many attempts. Try again in 30 seconds.", keyguard.messageText.toString())
        keyguard.keypadView.keys[4].performClick()
        assertTrue(actions.isEmpty())
        keyguard.bind(CabinKeyguardState(pinLength = 4, error = true), { actions += it })
        assertEquals("Wrong PIN. Try again.", keyguard.messageText.toString())
        keyguard.keypadView.keys[4].performClick()
        assertEquals(listOf<CabinKeyguardAction>(CabinKeyguardAction.Digit(5)), actions)
    }

    @Test
    fun pattern_strokeAddsSkippedDotAndReportsLift() {
        val keyguard = show(CabinKeyguardView(themed))
        val actions = mutableListOf<CabinKeyguardAction>()
        keyguard.bind(CabinKeyguardState(method = CabinKeyguardMethod.Pattern), { actions += it })
        val grid = keyguard.patternView
        val root = grid.rootView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
        val step = minOf(grid.width, grid.height) / 3f
        val left = (grid.width - step * 3) / 2f
        val top = (grid.height - step * 3) / 2f
        fun touch(action: Int, col: Int, row: Int) {
            val now = SystemClock.uptimeMillis()
            val event = MotionEvent.obtain(now, now, action, left + step * (col + 0.5f), top + step * (row + 0.5f), 0)
            grid.onTouchEvent(event)
            event.recycle()
        }
        touch(MotionEvent.ACTION_DOWN, 0, 0)
        touch(MotionEvent.ACTION_MOVE, 2, 0)
        touch(MotionEvent.ACTION_MOVE, 2, 2)
        touch(MotionEvent.ACTION_UP, 2, 2)
        assertEquals(listOf(0, 1, 2, 5, 8), grid.cells)
        assertEquals(CabinKeyguardAction.PatternStart, actions.first())
        assertEquals(CabinKeyguardAction.PatternDone, actions.last())
        assertEquals("Draw your pattern", keyguard.contentDescriptionOrPrompt())
    }

    private fun CabinKeyguardView.contentDescriptionOrPrompt(): String =
        (0 until childCount).asSequence()
            .map { getChildAt(it) }
            .filterIsInstance<android.widget.LinearLayout>()
            .flatMap { col -> (0 until col.childCount).map(col::getChildAt).asSequence() }
            .filterIsInstance<android.widget.TextView>()
            .first { it.isAccessibilityHeading }
            .text.toString()

    @Test
    fun sourceSwitcher_greysUnavailableAndSelects() {
        val switcher = show(CabinSourceSwitcherView(themed), host(VehicleUiState.moving()))
        val picked = mutableListOf<String>()
        switcher.bind(
            listOf(
                CabinMediaSource("radio", "Radio", CabinMediaSource.Kind.Radio),
                CabinMediaSource("phone", "Phone", CabinMediaSource.Kind.Bluetooth, available = false),
            ),
            "radio",
        ) { picked += it }
        assertEquals("Phone, not connected", switcher.pills[1].contentDescription.toString())
        switcher.pills[1].performClick()
        switcher.pills[0].performClick()
        assertEquals(listOf("radio"), picked)
    }

    @Test
    fun dialPad_turnsKeysOffUnderNoDialpad() {
        val host = host(VehicleUiState.parked().copy(uxRestrictions = setOf(UxRestriction.NoDialpad)))
        val pad = show(CabinDialPadView(themed), host)
        val keys = mutableListOf<Char>()
        pad.bind({ keys += it }, CabinInteraction.NavigateSimple)
        pad.keys[0].performClick()
        assertTrue(keys.isEmpty())
        host.updateState(VehicleUiState.parked())
        pad.keys[0].performClick()
        assertEquals(listOf('1'), keys)
    }

    @Test
    fun appGrid_greysHeldAppsAndSaysWhy() {
        val host = host(VehicleUiState.moving())
        val grid = show(CabinAppGridView(themed), host)
        val opened = mutableListOf<String>()
        grid.bind(
            listOf(CabinLauncherApp("maps", "Maps"), CabinLauncherApp("video", "Video", distractionOptimized = false)),
            { opened += it },
        )
        val video = grid.appIcons[1] as CabinAppIconView
        assertEquals("Available when parked", video.why().toString())
        video.performClick()
        grid.appIcons[0].performClick()
        host.updateState(VehicleUiState.parked())
        video.performClick()
        assertEquals(listOf("maps", "video"), opened)
    }

    @Test
    fun drivingZone_staysOnTheDriverSideInRtl() {
        val zone = show(CabinDrivingZoneView(themed))
        zone.layoutDirection = View.LAYOUT_DIRECTION_RTL
        zone.bind("52", "km/h", CabinDriverSide.Left)
        assertEquals("Speed 52 km/h", zone.speedDescription.toString())
        assertEquals(android.view.Gravity.LEFT, zone.gravity and android.view.Gravity.HORIZONTAL_GRAVITY_MASK)
        val header = show(CabinEntityHeaderView(themed))
        header.bind("Pixel", "Connected")
        assertEquals(View.GONE, header.leadingSlot.visibility)
        header.leadingSlot.addView(View(themed))
        assertEquals(View.VISIBLE, header.leadingSlot.visibility)
    }

    @Test
    fun seatClimate_hidesMissingControlsAndCyclesVent() {
        val control = show(CabinSeatClimateControlView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinClimateAction>()
        val zone = CabinClimateZone("driver", "Driver", Signal.Value(21f, 0L), Signal.Value(1, 0L))
        control.bind(zone, { actions += it })
        assertEquals(View.GONE, control.vent.visibility)
        assertEquals(View.GONE, control.steeringHeat.visibility)
        control.bind(
            zone.copy(seatVentLevel = Signal.Value(0, 0L)),
            { actions += it },
            steeringHeatOn = Signal.Value(true, 0L),
        )
        assertEquals("Driver seat ventilation, off", control.vent.contentDescription.toString())
        control.vent.performClick()
        control.steeringHeat.performClick()
        assertEquals(
            listOf(CabinClimateAction.SeatVentCycle("driver"), CabinClimateAction.ToggleSteeringHeat),
            actions,
        )
    }

    @Test
    fun settingsScaffold_collapsesToOnePaneWhenNarrow() {
        val scaffold = show(CabinSettingsScaffoldView(themed), host(VehicleUiState.moving()))
        val opened = mutableListOf<String>()
        scaffold.bind(listOf(CabinSettingsPage("display", "Display"), CabinSettingsPage("sound", "Sound")), "sound") {
            opened += it
        }
        scaffold.pageRows[0].performClick()
        assertEquals(listOf("display"), opened)
        val density = themed.resources.displayMetrics.density
        scaffold.measure(
            View.MeasureSpec.makeMeasureSpec((600 * density).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((400 * density).toInt(), View.MeasureSpec.EXACTLY),
        )
        assertFalse(scaffold.isTwoPane)
        assertEquals(View.VISIBLE, scaffold.detailSlot.visibility)
        scaffold.measure(
            View.MeasureSpec.makeMeasureSpec((1200 * density).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((400 * density).toInt(), View.MeasureSpec.EXACTLY),
        )
        assertTrue(scaffold.isTwoPane)
    }

    @Test
    fun projectionCard_showsSurfaceOrStatus() {
        val card = show(CabinProjectionCardView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinProjectionAction>()
        card.bind(CabinProjectionState("Phone link", "Pixel", CabinProjectionStatus.Connected)) { actions += it }
        assertEquals(View.VISIBLE, card.surfaceSlot.visibility)
        assertEquals(View.GONE, card.reconnect.visibility)
        card.cardView.performClick()
        card.bind(CabinProjectionState("Phone link", "Pixel", CabinProjectionStatus.Disconnected)) { actions += it }
        assertEquals(View.GONE, card.surfaceSlot.visibility)
        card.reconnect.performClick()
        assertEquals(listOf(CabinProjectionAction.Open, CabinProjectionAction.Reconnect), actions)
    }

    @Test
    fun climatePanel_quickControlsWorkWhileMovingAndAirflowIsHeld() {
        val panel = show(CabinClimatePanelView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinClimateAction>()
        val state = CabinClimateState(
            zones = listOf(CabinClimateZone("driver", "Driver", Signal.Value(21f, 0L), Signal.Value(0, 0L))),
            fanLevel = Signal.Value(2, 0L),
            fanAuto = Signal.Value(false, 0L),
            acOn = Signal.Value(false, 0L),
            recirculationOn = Signal.Value(false, 0L),
            frontDefrostOn = Signal.Value(false, 0L),
            rearDefrostOn = Signal.Value(false, 0L),
            zonesSynced = Signal.Value(false, 0L),
            steeringHeatOn = Signal.Value(false, 0L),
            airflow = CabinAirflow.Face,
            airflowOptions = listOf(CabinAirflow.Face, CabinAirflow.Floor),
        )
        panel.bind(state, { actions += it })
        panel.ac.performClick()
        panel.fan.getChildAt(0).performClick()
        panel.airflow.getChildAt(1).performClick()
        assertEquals(View.VISIBLE, panel.airflow.visibility)
        assertEquals(listOf(CabinClimateAction.ToggleAc, CabinClimateAction.SetFanAuto), actions)
        panel.bind(state.copy(airflowOptions = emptyList()), { actions += it })
        assertEquals(View.GONE, panel.airflow.visibility)
    }

    @Test
    fun lockAndDriveMode_workWhileMoving() {
        val host = host(VehicleUiState.moving())
        val lock = show(CabinDoorLockControlView(themed), host)
        val events = mutableListOf<Any>()
        lock.bind(Signal.Value(false, 0L)) { events += it }
        assertEquals("Unlocked", lock.toggle.text.toString())
        lock.toggle.performClick()
        lock.bind(Signal.Unavailable) { events += it }
        lock.toggle.performClick()
        val modes = show(CabinDriveModeSelectorView(themed), host)
        modes.bind(CabinDriveModeState(listOf(CabinDriveMode("eco", "Eco"), CabinDriveMode("sport", "Sport")), "eco")) {
            events += it
        }
        modes.segments.getChildAt(1).performClick()
        assertEquals(listOf<Any>(true, "sport"), events)
    }

    @Test
    fun rangeAndFuel_showBothFiguresAndWarnWhenLow() {
        val range = show(CabinRangeDisplayView(themed))
        range.bind(CabinEnergyState(Signal.Value(82, 0L), Signal.Value("340 km", 0L)))
        assertEquals("82% · 340 km", range.text.toString())
        assertEquals("Battery 82%, range 340 km", range.contentDescription.toString())
        val fuel = show(CabinFuelLevelView(themed))
        fuel.bind(CabinFuelState(Signal.Value(10, 0L), Signal.Value("80 km", 0L)))
        assertEquals("Fuel low 10%", fuel.titleText.toString())
        assertEquals(0.1f, fuel.barFraction, 0.001f)
        assertEquals("Fuel low, Fuel 10%, range 80 km", fuel.contentDescription.toString())
    }

    @Test
    fun automationBarAndAttention_followTheState() {
        val bar = show(CabinAutomationStateBarView(themed))
        bar.bind(
            CabinAutomationState(
                listOf(
                    CabinAdasFeature("lka", "Lane keeping", CabinAdasState.Active),
                    CabinAdasFeature("bsm", "Blind spot", CabinAdasState.Off),
                ),
            ),
        )
        assertEquals(listOf("Lane keeping: Active"), bar.chips.map { it.text.toString() })
        val alert = show(CabinDriverAttentionAlertView(themed))
        assertEquals(View.GONE, alert.visibility)
        alert.bind(CabinAttentionStage.Haptic, "Eyes on the road")
        assertEquals(View.VISIBLE, alert.visibility)
        alert.bind(CabinAttentionStage.None, "")
        assertEquals(View.GONE, alert.visibility)
    }

    @Test
    fun cameraChrome_hidesTheSelectorForOneCamera() {
        val chrome = show(CabinCameraChromeView(themed))
        chrome.bind(CabinCameraState(listOf(CabinCamera("rear", "Rear")), "rear")) {}
        assertEquals(false, chrome.selectorShown)
        chrome.bind(CabinCameraState(listOf(CabinCamera("rear", "Rear"), CabinCamera("top", "Top")), "rear")) {}
        assertEquals(true, chrome.selectorShown)
    }

    @Test
    fun assistantSurface_showsTheResponseAndCloses() {
        var closed = false
        val surface = show(CabinAssistantSurfaceView(themed))
        surface.bind(CabinAssistantState(CabinVoicePhase.Speaking, response = "Which number?")) { closed = true }
        assertEquals("Which number?", surface.responseText.toString())
        surface.closeButton.performClick()
        assertEquals(true, closed)
    }

    @Test
    fun passengerScaffold_usesTheZoneHostAndLocks() {
        val scaffold = show(CabinPassengerScaffoldView(themed))
        val button = CabinButtonView(themed).apply { interaction = CabinInteraction.ParkedOnly }
        scaffold.contentSlot.addView(button)
        scaffold.bind("Rear left", CabinComplianceHost(initialState = VehicleUiState.parked()), locked = false)
        assertEquals(true, button.isEnabled)
        assertEquals(false, scaffold.lockShown)
        scaffold.bind("Rear left", CabinComplianceHost(initialState = VehicleUiState.parked()), locked = true)
        assertEquals(true, scaffold.lockShown)
    }

    @Test
    fun powerMenuAndUpdate_bindAndGate() {
        val picked = mutableListOf<CabinPowerOption>()
        val menu = show(CabinPowerMenuView(themed), host(VehicleUiState.parked()))
        menu.bind(listOf(CabinPowerOption.ScreenOff, CabinPowerOption.Restart)) { picked += it }
        assertEquals(2, menu.rows.size)
        menu.rows[1].performClick()
        assertEquals(listOf(CabinPowerOption.Restart), picked)
        val update = show(CabinUpdateProgressView(themed), host(VehicleUiState.moving()))
        update.bind(CabinUpdateState(CabinUpdatePhase.ReadyToInstall, "2.4"))
        assertEquals("Update 2.4 is ready", update.titleText.toString())
        assertEquals(false, update.actionButton.isEnabled)
    }

    @Test
    fun setupScaffold_labelsTheStepAndHoldsWhileMoving() {
        val events = mutableListOf<CabinSetupAction>()
        val steps = listOf(CabinSetupStep("welcome", "Welcome"), CabinSetupStep("terms", "Terms", nextLabel = "Agree"))
        val parked = show(CabinSetupScaffoldView(themed), host(VehicleUiState.parked()))
        parked.bind(steps, 1) { events += it }
        assertEquals("Step 2 of 2", parked.countText.toString())
        assertEquals("Agree", parked.nextButton.text.toString())
        parked.nextButton.performClick()
        assertEquals(listOf(CabinSetupAction.Next), events)
        val moving = show(CabinSetupScaffoldView(themed), host(VehicleUiState.moving()))
        moving.bind(steps, 0) {}
        assertEquals(false, moving.nextButton.isEnabled)
    }
}
