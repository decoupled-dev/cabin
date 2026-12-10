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
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyFeedbackState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyKind
import dev.decoupled.cabin.foundation.controls.CabinQuickControl
import dev.decoupled.cabin.foundation.controls.CabinQuickControlAction
import dev.decoupled.cabin.foundation.controls.CabinQuickControlKind
import dev.decoupled.cabin.foundation.controls.CabinVolumeAction
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.foundation.voice.CabinVoicePhase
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

/** Volume dialog and brightness control on Views. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinSystemControlViewsTest {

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

    private fun right() = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT)

    @Test
    fun volume_rowsWorkWhileMoving() {
        val dialog = show(CabinVolumeDialogView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinVolumeAction>()
        val groups = listOf(
            CabinVolumeGroup("media", "Media", level = 4, max = 10),
            CabinVolumeGroup(
                "nav",
                "Navigation",
                level = 2,
                max = 10,
                kind = CabinVolumeGroupKind.Navigation,
                muted = true,
            ),
        )
        dialog.bind(groups, { actions += it })
        assertEquals(2, dialog.rowViews.size)
        assertEquals("Unmute Navigation", dialog.rowViews[1].first.contentDescription.toString())
        dialog.rowViews[0].second.seekBar.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT, right())
        dialog.rowViews[1].first.performClick()
        assertEquals(listOf(CabinVolumeAction.SetLevel("media", 5), CabinVolumeAction.ToggleMute("nav")), actions)
    }

    @Test
    fun brightness_autoToggleOnlyWhenTheDisplayHasIt() {
        val control = show(CabinBrightnessControlView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinBrightnessAction>()
        control.bind(CabinBrightnessState(level = 3, max = 10), { actions += it })
        assertEquals(View.GONE, control.autoView.visibility)
        control.bind(CabinBrightnessState(level = 3, max = 10, auto = false), { actions += it })
        assertEquals(View.VISIBLE, control.autoView.visibility)
        control.sliderView.seekBar.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT, right())
        control.autoView.performClick()
        assertEquals(listOf(CabinBrightnessAction.SetLevel(4), CabinBrightnessAction.ToggleAuto), actions)
        assertFalse(control.autoView.checked)
    }

    @Test
    fun hardKey_announcesLabelAndValue() {
        val feedback = show(CabinHardKeyFeedbackView(themed))
        feedback.bind(CabinHardKeyFeedbackState(CabinHardKeyKind.Volume, "Media volume", "12", fraction = 0.4f))
        assertEquals("Media volume, 12", feedback.contentDescription.toString())
        assertEquals(View.ACCESSIBILITY_LIVE_REGION_POLITE, feedback.accessibilityLiveRegion)
    }

    @Test
    fun inputLock_swallowsWipesAndUnlocksOnHold() {
        val lock = show(CabinDisplayInputLockView(themed), host(VehicleUiState.moving()))
        var unlocked = 0
        lock.bind { unlocked++ }
        val now = SystemClock.uptimeMillis()
        // A wipe anywhere else is swallowed and does nothing.
        assertTrue(lock.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 5f, 5f, 0)))
        lock.dispatchTouchEvent(MotionEvent.obtain(now, now + 50, MotionEvent.ACTION_UP, 5f, 5f, 0))
        assertEquals(0, unlocked)
        val button = lock.unlockButton
        button.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 10f, 10f, 0))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(3_000))
        assertEquals(1, unlocked)
    }

    @Test
    fun voiceMic_filledWhileListeningAndInertWhenUnavailable() {
        val mic = show(CabinVoiceMicButtonView(themed), host(VehicleUiState.moving()))
        var taps = 0
        mic.bind(CabinVoicePhase.Listening) { taps++ }
        assertEquals(CabinButtonStyle.Filled, mic.buttonView.style)
        mic.buttonView.performClick()
        mic.bind(CabinVoicePhase.Unavailable) { taps++ }
        assertEquals("Voice unavailable", mic.buttonView.contentDescription.toString())
        mic.buttonView.performClick()
        assertEquals(1, taps)
    }

    @Test
    fun listening_followsTheLevelOnlyWhileListening() {
        val indicator = show(CabinListeningIndicatorView(themed))
        indicator.bind(CabinVoicePhase.Listening, level = 1f)
        assertEquals(1f, indicator.heights[2], 0.0001f)
        assertEquals("Listening", indicator.contentDescription.toString())
        indicator.bind(CabinVoicePhase.Thinking, level = 1f)
        assertTrue(indicator.heights.all { it < 0.5f })
    }

    @Test
    fun privacyChip_onlyWhileInUseAndOpensThePanelWhenParked() {
        val host = host(VehicleUiState.moving())
        val chip = show(CabinPrivacyChipView(themed), host)
        var opened = 0
        assertEquals(View.GONE, chip.visibility)
        chip.bind(microphone = true, camera = false) { opened++ }
        assertEquals(View.VISIBLE, chip.visibility)
        assertTrue(chip.showsMic)
        assertFalse(chip.showsCamera)
        assertEquals("Microphone in use", chip.contentDescription.toString())
        // The chip stays visible while moving; the panel waits for parked.
        assertFalse(chip.performClick())
        host.updateState(VehicleUiState.parked())
        chip.performClick()
        assertEquals(1, opened)
        chip.bind(microphone = true, camera = true) { opened++ }
        assertEquals("Microphone and camera in use", chip.contentDescription.toString())
    }

    private val quick = listOf(
        CabinQuickControl("wifi", "Wi-Fi", CabinQuickControlKind.Toggle(true), CabinInteraction.NavigateSimple),
        CabinQuickControl("setup", "Set up a phone", CabinQuickControlKind.Action, CabinInteraction.ParkedOnly),
        CabinQuickControl("light", "Ambient light", CabinQuickControlKind.Level(2, 5), CabinInteraction.VehicleQuick),
    )

    @Test
    fun quickControls_eachRowFollowsItsOwnGate() {
        val controls = show(CabinQuickControlsView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinQuickControlAction>()
        controls.bind(quick, { actions += it })
        assertEquals(3, controls.rows.size)
        controls.rows[0].performClick()
        controls.rows[1].performClick() // ParkedOnly: held while moving
        assertEquals(listOf<CabinQuickControlAction>(CabinQuickControlAction.Toggle("wifi", false)), actions)
    }

    private val people = CabinProfileSwitcherState(
        profiles = listOf(CabinProfile("10", "Alex Chen"), CabinProfile("11", "Sam Lee")),
        currentId = "10",
        canAddProfile = true,
    )

    @Test
    fun profileSwitcher_guestAlwaysPresentAndAddWaitsForParked() {
        val switcher = show(CabinProfileSwitcherView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinProfileAction>()
        switcher.bind(people, { actions += it })
        assertEquals(4, switcher.tiles.size)
        assertEquals("Alex Chen, current profile", switcher.tiles[0].contentDescription.toString())
        switcher.tiles[1].performClick()
        switcher.tiles[2].performClick()
        switcher.tiles[3].performClick() // ParkedOnly: held while moving
        assertEquals(listOf(CabinProfileAction.Switch("11"), CabinProfileAction.StartGuest), actions)
    }

    @Test
    fun profileCard_initialsAndGuest() {
        val avatar = show(CabinProfileAvatarView(themed))
        avatar.bind(CabinProfile("10", "Alex Chen"))
        assertEquals("AC", avatar.initialsText.toString())
        avatar.bind(CabinProfile("12", "Guest", isGuest = true))
        assertEquals("", avatar.initialsText.toString())
        val card = show(CabinProfileCardView(themed))
        card.bind(CabinProfile("10", "Alex Chen"), "Driver")
        assertEquals("Alex Chen, Driver", card.contentDescription.toString())
    }

    @Test
    fun controlCenter_editWaitsForParkedAndRowsKeepTheirGates() {
        val host = host(VehicleUiState.moving())
        val center = show(CabinControlCenterView(themed), host)
        val actions = mutableListOf<CabinQuickControlAction>()
        var edits = 0
        center.bind(
            quick,
            { actions += it },
            profile = CabinProfile("10", "Alex Chen"),
            brightness = CabinBrightnessState(3, 10),
            onEdit = { edits++ },
        )
        center.editButton.performClick()
        center.quickControls.rows[0].performClick()
        assertEquals(0, edits)
        assertEquals(listOf<CabinQuickControlAction>(CabinQuickControlAction.Toggle("wifi", false)), actions)
        host.updateState(VehicleUiState.parked())
        center.editButton.performClick()
        assertEquals(1, edits)
    }

    @Test
    fun blockingScreen_namesTheAppAndKeepsControlsReachable() {
        val screen = show(CabinBlockingScreenView(themed), host(VehicleUiState.moving()))
        var exits = 0
        screen.bind("Video") { exits++ }
        assertEquals("For your safety, Video is available when parked.", screen.bodyText.toString())
        screen.controlsSlot.addView(CabinMiniPlayerView(themed))
        screen.exitButton.performClick()
        assertEquals(1, exits)
        screen.bind()
        assertEquals(View.GONE, screen.exitButton.visibility)
    }
}
