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
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.notification.CabinNotification
import dev.decoupled.cabin.foundation.notification.CabinNotificationAction
import dev.decoupled.cabin.foundation.notification.CabinNotificationButton
import dev.decoupled.cabin.foundation.notification.CabinNotificationButtonKind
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

/** Notification card, heads-up and center on Views. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinNotificationViewsTest {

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

    private val buttons = listOf(
        CabinNotificationButton("play", "Play", CabinNotificationButtonKind.Play),
        CabinNotificationButton("mute", "Mute", CabinNotificationButtonKind.Mute),
        CabinNotificationButton("later", "Later"),
    )
    private val chat = CabinNotification("k1", "Messages", "Sam", "Running late", isMessage = true, buttons = buttons)

    @Test
    fun card_messageTextParkedOnlyAndActionsCarryTheKey() {
        val host = host(VehicleUiState.parked())
        val card = show(CabinNotificationCardView(themed), host)
        val actions = mutableListOf<CabinNotificationAction>()
        card.bind(chat, { actions += it })
        assertEquals("Running late", card.bodyText.toString())
        assertEquals(3, card.buttons.size)
        host.updateState(VehicleUiState.moving())
        idle()
        assertEquals("New message", card.bodyText.toString())
        card.buttons[0].performClick()
        card.cardView.performClick()
        card.dismissView.performClick()
        assertEquals(
            listOf(
                CabinNotificationAction.Button("k1", "play"),
                CabinNotificationAction.Open("k1"),
                CabinNotificationAction.Dismiss("k1"),
            ),
            actions,
        )
    }

    @Test
    fun headsUp_showsTwoButtonsAtMost() {
        val card = show(CabinHeadsUpNotificationView(themed))
        card.bind(chat, {})
        assertEquals(listOf("Play", "Mute"), card.buttons.map { it.text.toString() })
    }

    @Test
    fun center_limitsToContentItemsAndShowsEmptyState() {
        val many = (1..5).map { CabinNotification("k$it", "App", "Title $it") }
        val limited = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitContent),
            maxContentItems = 3,
        )
        val center = show(CabinNotificationCenterView(themed), host(limited))
        center.bind(many, {})
        assertEquals(3, center.cards.size)
        assertTrue(center.showsMoreHint)
        center.bind(emptyList(), {})
        assertTrue(center.showsEmpty)
        assertFalse(center.showsMoreHint)
    }
}
