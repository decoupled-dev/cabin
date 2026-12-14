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

package dev.decoupled.cabin.compose.kit

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.compose.theme.CabinTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1920dp-h720dp-mdpi")
class CabinFeedbackKitTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setThemed(vehicle: VehicleUiState, content: @Composable () -> Unit) {
        composeRule.setContent { CabinTheme(vehicleState = vehicle, content = content) }
    }

    private fun liveRegion(mode: LiveRegionMode) =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, mode)

    private fun progress(info: ProgressBarRangeInfo) =
        SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, info)

    // ------------------------------------------------------------ dialog

    @Test
    fun dialog_parked_showsHeadingBodyAndFiresBothActions() {
        val events = mutableListOf<String>()
        setThemed(VehicleUiState.parked()) {
            CabinDialog(
                onDismissRequest = { events += "request" },
                title = "Forget this phone?",
                text = "It will need to pair again.",
                confirm = CabinDialogAction("Forget", { events += "confirm" }, CabinInteraction.VehicleAdjust),
                dismiss = CabinDialogAction("Cancel", { events += "dismiss" }, CabinInteraction.NavigateSimple),
            ) {
                Text("Pixel 9")
            }
        }
        composeRule.onNodeWithText("Forget this phone?")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        composeRule.onNodeWithText("It will need to pair again.").assertIsDisplayed()
        composeRule.onNodeWithText("Pixel 9").assertIsDisplayed()
        composeRule.onNodeWithText("Forget")
            .assertHeightIsAtLeast(CabinKitMetrics.touchMin)
            .assertWidthIsAtLeast(CabinFeedbackMetrics.dialogActionMinWidth)
            .performClick()
        composeRule.onNodeWithText("Cancel")
            .assertWidthIsAtLeast(CabinFeedbackMetrics.dialogActionMinWidth)
            .performClick()
        assertEquals(listOf("confirm", "dismiss"), events)
    }

    @Test
    fun dialog_moving_blocksGatedConfirmButKeepsDismiss() {
        val events = mutableListOf<String>()
        setThemed(VehicleUiState.moving()) {
            CabinDialog(
                onDismissRequest = {},
                title = "Reset trip?",
                confirm = CabinDialogAction("Reset", { events += "confirm" }, CabinInteraction.VehicleAdjust),
                dismiss = CabinDialogAction("Cancel", { events += "dismiss" }, CabinInteraction.NavigateSimple),
            )
        }
        composeRule.onNodeWithText("Reset").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("Cancel").assertIsEnabled().performClick()
        assertEquals(listOf("dismiss"), events)
    }

    // ------------------------------------------------------------ toast

    @Test
    fun toast_infoIsPoliteAndSpokenAsIs() {
        setThemed(VehicleUiState.parked()) { CabinToast("Phone connected", Modifier.testTag("toast")) }
        composeRule.onNodeWithContentDescription("Phone connected")
            .assertIsDisplayed()
            .assert(liveRegion(LiveRegionMode.Polite))
        composeRule.onNodeWithTag("toast").assertHeightIsAtLeast(CabinKitMetrics.touchMin)
    }

    @Test
    fun toast_errorIsAssertiveAndNamesSeverity() {
        setThemed(VehicleUiState.parked()) {
            CabinToast("Camera unavailable", severity = CabinSeverity.Error)
        }
        composeRule.onNodeWithContentDescription("Fault: Camera unavailable")
            .assert(liveRegion(LiveRegionMode.Assertive))
    }

    @Test
    fun toast_actionFiresWhenAllowedAndNotWhenBlocked() {
        var undone = 0
        var vehicle by mutableStateOf(VehicleUiState.parked())
        composeRule.setContent {
            CabinTheme(vehicleState = vehicle) {
                CabinToast(
                    "Destination removed",
                    severity = CabinSeverity.Success,
                    action = CabinToastAction("Undo", { undone++ }, CabinInteraction.VehicleAdjust),
                )
            }
        }
        composeRule.onNodeWithContentDescription("Success: Destination removed").assertExists()
        composeRule.onNodeWithText("Undo").assertHeightIsAtLeast(CabinKitMetrics.touchMin).performClick()
        assertEquals(1, undone)

        vehicle = VehicleUiState.moving()
        composeRule.onNodeWithText("Undo").assertIsNotEnabled().performClick()
        assertEquals(1, undone)
    }

    @Test
    fun toastHost_callsOnTimeoutAfterDuration() {
        var timeouts = 0
        composeRule.mainClock.autoAdvance = false
        setThemed(VehicleUiState.parked()) {
            CabinToastHost(visible = true, onTimeout = { timeouts++ }, durationMillis = 3_000L) {
                CabinToast("Saved")
            }
        }
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.onNodeWithText("Saved").assertExists()
        assertEquals(0, timeouts)
        composeRule.mainClock.advanceTimeBy(2_500L)
        assertEquals(1, timeouts)
    }

    @Test
    fun toastHost_hiddenShowsNothingAndNeverTimesOut() {
        var timeouts = 0
        composeRule.mainClock.autoAdvance = false
        setThemed(VehicleUiState.parked()) {
            CabinToastHost(visible = false, onTimeout = { timeouts++ }, durationMillis = 1_000L) {
                CabinToast("Saved")
            }
        }
        composeRule.mainClock.advanceTimeBy(5_000L)
        composeRule.onNodeWithText("Saved").assertDoesNotExist()
        assertEquals(0, timeouts)
    }

    // ------------------------------------------------------------ banner

    @Test
    fun banner_announcesSeverityTitleAndMessage() {
        setThemed(VehicleUiState.parked()) {
            CabinBanner(
                message = "Check all four tires.",
                severity = CabinSeverity.Warning,
                title = "Tire pressure low",
            )
        }
        composeRule.onNodeWithContentDescription("Warning: Tire pressure low. Check all four tires.")
            .assertIsDisplayed()
            .assert(liveRegion(LiveRegionMode.Polite))
        composeRule.onNodeWithContentDescription("Dismiss").assertDoesNotExist()
    }

    @Test
    fun banner_errorIsAssertive() {
        setThemed(VehicleUiState.parked()) {
            CabinBanner("Rear camera unavailable", severity = CabinSeverity.Error)
        }
        composeRule.onNodeWithContentDescription("Fault: Rear camera unavailable")
            .assert(liveRegion(LiveRegionMode.Assertive))
    }

    @Test
    fun banner_moving_dismissStaysAvailableAndComplexActionIsBlocked() {
        val events = mutableListOf<String>()
        setThemed(VehicleUiState.moving()) {
            CabinBanner(
                message = "Software update ready",
                action = CabinBannerAction("Install", { events += "action" }, CabinInteraction.OpenComplexApp),
                onDismiss = { events += "dismiss" },
            )
        }
        composeRule.onNodeWithText("Install").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("Dismiss")
            .assertIsEnabled()
            .assertHeightIsAtLeast(CabinKitMetrics.touchMin)
            .assertWidthIsAtLeast(CabinKitMetrics.touchMin)
            .performClick()
        assertEquals(listOf("dismiss"), events)
    }

    @Test
    fun banner_parked_actionFires() {
        var installs = 0
        setThemed(VehicleUiState.parked()) {
            CabinBanner(
                message = "Software update ready",
                action = CabinBannerAction("Install", { installs++ }, CabinInteraction.OpenComplexApp),
            )
        }
        composeRule.onNodeWithText("Install").assertIsEnabled().performClick()
        assertEquals(1, installs)
    }

    @Test
    fun banner_absentCompliance_dismissFailsClosed() {
        var dismissed = 0
        composeRule.setContent {
            CabinBanner(message = "Software update ready", onDismiss = { dismissed++ })
        }
        composeRule.onNodeWithContentDescription("Dismiss").assertIsNotEnabled().performClick()
        assertEquals(0, dismissed)
    }

    // ------------------------------------------------------------ progress ring, skeleton

    @Test
    fun progressRing_determinateReportsClampedFraction() {
        setThemed(VehicleUiState.parked()) {
            CabinProgressRing(Modifier.testTag("ring"), fraction = 1.4f)
        }
        composeRule.onNodeWithTag("ring")
            .assert(progress(ProgressBarRangeInfo(1f, 0f..1f)))
            .assertWidthIsEqualTo(CabinFeedbackMetrics.ring)
            .assertHeightIsEqualTo(CabinFeedbackMetrics.ring)
    }

    @Test
    fun progressRing_indeterminateAnnouncesLoading() {
        setThemed(VehicleUiState.parked()) {
            CabinProgressRing(Modifier.testTag("ring"), animated = false)
        }
        composeRule.onNodeWithTag("ring").assert(progress(ProgressBarRangeInfo.Indeterminate))
        composeRule.onNodeWithContentDescription("Loading").assertExists()
    }

    @Test
    fun progressRing_andSkeleton_composeWithAnimation() {
        setThemed(VehicleUiState.parked()) {
            CabinProgressRing(Modifier.testTag("ring"))
            CabinSkeleton(Modifier.width(200.dp).testTag("skeleton"))
        }
        composeRule.onNodeWithTag("ring").assertExists()
        composeRule.onNodeWithTag("skeleton").assertHeightIsEqualTo(CabinFeedbackMetrics.skeletonLine)
    }

    @Test
    fun skeletonLines_announceLoadingOnce() {
        setThemed(VehicleUiState.parked()) {
            CabinSkeletonLines(lines = 3, modifier = Modifier.width(400.dp), animated = false)
        }
        composeRule.onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    // ------------------------------------------------------------ state message

    @Test
    fun stateMessage_parked_showsTextAndFiresAction() {
        var retries = 0
        setThemed(VehicleUiState.parked()) {
            CabinStateMessage(
                kind = CabinStateKind.Offline,
                title = "No connection",
                message = "Maps and music need data.",
                action = CabinStateAction("Try again", { retries++ }, CabinInteraction.NavigateSimple),
            )
        }
        composeRule.onNodeWithText("No connection").assertIsDisplayed()
        composeRule.onNodeWithText("Maps and music need data.").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertHeightIsAtLeast(CabinKitMetrics.touchMin).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun stateMessage_moving_blocksComplexAction() {
        var opened = 0
        setThemed(VehicleUiState.moving()) {
            CabinStateMessage(
                kind = CabinStateKind.SignedOut,
                title = "Sign in to see playlists",
                action = CabinStateAction("Sign in", { opened++ }, CabinInteraction.OpenKeyboard),
            )
        }
        composeRule.onNodeWithText("Sign in").assertIsNotEnabled().performClick()
        assertEquals(0, opened)
    }

    @Test
    fun stateKind_everyKindHasItsOwnIcon() {
        assertEquals(CabinStateKind.entries.size, CabinStateKind.entries.map { it.icon().name }.toSet().size)
        assertEquals(CabinIcons.Lock, CabinStateKind.Restricted.icon())
        assertEquals(CabinIcons.Fault, CabinStateKind.Error.icon())
    }

    // ------------------------------------------------------------ badge, status pill

    @Test
    fun badge_customCapFormatsOverflowAndAnnouncesFullCount() {
        setThemed(VehicleUiState.parked()) { CabinBadge(count = 12, max = 9) }
        composeRule.onNodeWithText("9+").assertExists()
        composeRule.onNodeWithContentDescription("12 new").assertExists()
    }

    @Test
    fun badge_customCapShowsCountAtOrUnderCap() {
        setThemed(VehicleUiState.parked()) { CabinBadge(count = 9, max = 9) }
        composeRule.onNodeWithText("9").assertExists()
        composeRule.onNodeWithContentDescription("9 new").assertExists()
    }

    @Test
    fun statusPill_mergesSeverityAndLabel() {
        setThemed(VehicleUiState.parked()) {
            CabinStatusPill("Low range", severity = CabinSeverity.Warning, icon = CabinIcons.Bolt)
        }
        composeRule.onNodeWithContentDescription("Warning: Low range")
            .assertIsDisplayed()
            .assertHeightIsEqualTo(CabinFeedbackMetrics.statusPill)
    }

    @Test
    fun statusPill_infoSpeaksLabelOnly() {
        setThemed(VehicleUiState.parked()) { CabinStatusPill("Connected") }
        composeRule.onNodeWithContentDescription("Connected").assertIsDisplayed()
    }

    // ------------------------------------------------------------ step progress

    @Test
    fun stepProgress_announcesStepOfCount() {
        setThemed(VehicleUiState.parked()) {
            CabinStepProgress(stepCount = 4, currentStep = 2, modifier = Modifier.width(600.dp))
        }
        composeRule.onNodeWithContentDescription("Step 2 of 4")
            .assertIsDisplayed()
            .assert(progress(ProgressBarRangeInfo(2f, 0f..4f, 3)))
    }

    @Test
    fun stepProgress_includesLabelOfCurrentStep() {
        val labels = listOf("Pair", "Verify", "Done")
        setThemed(VehicleUiState.parked()) {
            CabinStepProgress(
                stepCount = 3,
                currentStep = 2,
                modifier = Modifier.width(600.dp),
                stepLabel = { labels[it - 1] },
            )
        }
        composeRule.onNodeWithContentDescription("Step 2 of 3, Verify").assertIsDisplayed()
    }

    @Test
    fun stepProgress_clampsPastTheEnd() {
        setThemed(VehicleUiState.parked()) {
            CabinStepProgress(stepCount = 3, currentStep = 9, modifier = Modifier.width(600.dp))
        }
        composeRule.onNodeWithContentDescription("Step 3 of 3").assertExists()
    }
}
