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

package dev.decoupled.cabin.views

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.CabinScaffold
import dev.decoupled.cabin.foundation.components.action.CabinPressHoldRepeaterState
import dev.decoupled.cabin.foundation.hvac.CabinClimateTileState
import dev.decoupled.cabin.foundation.media.CabinMediaNowPlayingState
import dev.decoupled.cabin.views.action.CabinPressHoldRepeaterView
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Focus ring and D-pad / rotary order on the hand-written Views. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinFocusViewsTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun show(view: View) {
        activity.setContentView(FrameLayout(activity).apply { addView(view) })
        view.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.AT_MOST),
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
    }

    private fun ringShown(view: View): Boolean =
        (view.foreground as StateListDrawable).current is GradientDrawable

    private fun climateTile(state: VehicleUiState): CabinClimateTileView =
        CabinClimateTileView(themed).apply {
            setCompliance(CabinComplianceHost(initialState = state))
            bind(
                CabinClimateTileState(
                    zoneLabel = "Driver",
                    temperatureC = Signal.Value(22, atMillis = 1L),
                    fanLevel = Signal.Value(3, atMillis = 1L),
                    seatHeatLevel = Signal.Value(1, atMillis = 1L),
                ),
            )
        }

    @Test
    fun ring_drawsOnlyWhileFocused() {
        val tile = climateTile(VehicleUiState.parked())
        show(tile)
        val up = tile.findControl("climate_temp_up")!!
        assertFalse(ringShown(up))
        assertTrue(up.requestFocus())
        assertTrue(ringShown(up))
        tile.findControl("climate_fan_up")!!.requestFocus()
        assertFalse(ringShown(up))
    }

    @Test
    fun ring_usesThemeFocusRingColorAndTokenWidth() {
        assertEquals(CabinThemeResolver.resolveColors(themed).focusRing, CabinFocus.ringColor(themed))
        val density = themed.resources.displayMetrics.density
        assertEquals((3f * density).toInt(), CabinFocus.ringWidthPx(themed))
    }

    @Test
    fun climate_dpadAndRotaryOrder() {
        val tile = climateTile(VehicleUiState.parked())
        show(tile)
        val tempDown = tile.findControl("climate_temp_down")!!
        val tempUp = tile.findControl("climate_temp_up")!!
        val fanDown = tile.findControl("climate_fan_down")!!
        assertSame(tempUp, tempDown.focusSearch(View.FOCUS_RIGHT))
        assertSame(fanDown, tempDown.focusSearch(View.FOCUS_DOWN))
        // Rotary follows reading order: the end of one row leads to the start of the next.
        assertSame(fanDown, tempUp.focusSearch(View.FOCUS_FORWARD))
    }

    @Test
    fun climate_moving_blockedControlsCannotTakeFocus() {
        val tile = climateTile(VehicleUiState.moving())
        show(tile)
        assertFalse(tile.findControl("climate_temp_up")!!.requestFocus())
    }

    @Test
    fun media_sourceThenTransportOrder() {
        val media = CabinMediaNowPlayingView(themed).apply {
            setCompliance(CabinComplianceHost(initialState = VehicleUiState.parked()))
            bind(
                CabinMediaNowPlayingState(
                    title = Signal.Value("Track", atMillis = 1L),
                    artist = Signal.Value("Artist", atMillis = 1L),
                    sourceLabel = Signal.Value("Bluetooth", atMillis = 1L),
                    isPlaying = true,
                    artworkAvailable = true,
                    positionMs = Signal.Value(30_000L, atMillis = 1L),
                    durationMs = Signal.Value(120_000L, atMillis = 1L),
                    hasSource = true,
                ),
            )
        }
        show(media)
        val source = media.findControl("media_source")!!
        val play = media.findControl("media_play_pause")!!
        val previous = media.findControl("media_previous")!!
        assertSame(previous, source.focusSearch(View.FOCUS_FORWARD))
        assertSame(play, source.focusSearch(View.FOCUS_DOWN))
        assertSame(media.findControl("media_next"), play.focusSearch(View.FOCUS_RIGHT))
        assertTrue(play.requestFocus())
        assertTrue(ringShown(play))
    }

    @Test
    fun systemBar_rotaryRunsLeadingCenterTrailing() {
        val bar = CabinSystemBarView(themed)
        bar.setCompliance(CabinComplianceHost(initialState = VehicleUiState.parked()))
        fun entry(id: String) = CabinSystemBarEntry(
            id = id,
            label = id,
            contentDescription = id,
            interaction = CabinInteraction.NavigateSimple,
            onActivate = {},
        )
        bar.setSlots(
            CabinSystemBarSlots(
                leading = listOf(entry("home")),
                center = listOf(entry("nav"), entry("media")),
                trailing = listOf(entry("apps")),
            ),
        )
        show(bar)
        val home = bar.findEntryView("home")!!
        val nav = bar.findEntryView("nav")!!
        val apps = bar.findEntryView("apps")!!
        assertSame(nav, home.focusSearch(View.FOCUS_FORWARD))
        assertSame(apps, bar.findEntryView("media")!!.focusSearch(View.FOCUS_FORWARD))
        assertTrue(apps.requestFocus())
        assertTrue(ringShown(apps))
    }

    @Test
    @OptIn(CabinScaffold::class)
    fun scaffold_activateShowsRingWhenFocused() {
        val view = CabinPressHoldRepeaterView(themed)
        view.setCompliance(CabinComplianceHost(initialState = VehicleUiState.parked()))
        view.bind(CabinPressHoldRepeaterState(label = "Go"))
        show(view)
        val activate = view.findViewWithTag<View>("cabin_press_hold_repeater_activate")
        assertFalse(ringShown(activate))
        assertTrue(activate.requestFocus())
        assertTrue(ringShown(activate))
    }

    @Test
    fun ring_withoutCabinTheme_fallsBackToToken() {
        val plain = activity as Context
        val view = View(plain)
        CabinFocus.installRing(view, cornerRadiusPx = 0f)
        assertNull((view.foreground as StateListDrawable).current)
        assertFalse(view.defaultFocusHighlightEnabled)
    }
}
