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
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.comms.CabinCallAction
import dev.decoupled.cabin.foundation.comms.CabinCallState
import dev.decoupled.cabin.foundation.comms.CabinCallStatus
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertAction
import dev.decoupled.cabin.foundation.comms.CabinMessageAlertState
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Call and message alerts on Views. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinCommsViewsTest {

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

    private val ringing = CabinCallState(Signal.Value("Alex Chen", 0L), CabinCallStatus.Ringing)

    @Test
    fun incomingCall_answerAndDeclineWorkWhileMoving() {
        val alert = show(CabinIncomingCallAlertView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinCallAction>()
        alert.bind(ringing, { actions += it })
        assertEquals("Incoming call", alert.statusText.toString())
        assertEquals(listOf("Decline", "Answer"), alert.buttons.map { it.contentDescription.toString() })
        alert.buttons.forEach { it.performClick() }
        assertEquals(listOf(CabinCallAction.Decline, CabinCallAction.Answer), actions)
    }

    @Test
    fun minimizedCall_showsCallTimeAndMuteState() {
        val bar = show(CabinMinimizedCallView(themed), host(VehicleUiState.moving()))
        val actions = mutableListOf<CabinCallAction>()
        val active = ringing.copy(status = CabinCallStatus.Active, elapsedSeconds = Signal.Value(75L, 0L), muted = true)
        bar.bind(active, { actions += it })
        assertEquals("1:15", bar.statusText.toString())
        assertEquals("Unmute", bar.controls[1].contentDescription.toString())
        bar.controls.forEach { it.performClick() }
        assertEquals(listOf(CabinCallAction.Open, CabinCallAction.ToggleMute, CabinCallAction.End), actions)
    }

    private val message = CabinMessageAlertState(
        sender = Signal.Value("Sam", 0L),
        preview = Signal.Value("Running ten minutes late", 0L),
    )

    @Test
    fun messageAlert_textOnlyWhenParkedAndNotUnderNoTextMessage() {
        val host = host(VehicleUiState.parked())
        val alert = show(CabinMessageAlertView(themed), host)
        val actions = mutableListOf<CabinMessageAlertAction>()
        alert.bind(message, { actions += it })
        assertEquals("Running ten minutes late", alert.bodyText.toString())
        host.updateState(VehicleUiState.moving())
        idle()
        assertEquals("New message", alert.bodyText.toString())
        host.updateState(VehicleUiState.parked().copy(uxRestrictions = setOf(UxRestriction.NoTextMessage)))
        idle()
        assertEquals("New message", alert.bodyText.toString())
        alert.actionButtons.forEach { it.performClick() }
        assertEquals(
            listOf(
                CabinMessageAlertAction.ReadAloud,
                CabinMessageAlertAction.ReplyByVoice,
                CabinMessageAlertAction.Dismiss,
            ),
            actions,
        )
    }

    @Test
    fun messageAlert_noHostFailsClosed() {
        val alert = CabinMessageAlertView(themed)
        alert.bind(message, {})
        assertEquals("New message", alert.bodyText.toString())
    }
}
