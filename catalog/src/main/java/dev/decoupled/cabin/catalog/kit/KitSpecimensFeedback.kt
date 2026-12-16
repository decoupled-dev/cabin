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

package dev.decoupled.cabin.catalog.kit

import android.content.Context
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.kit.CabinBadge
import dev.decoupled.cabin.compose.kit.CabinBanner
import dev.decoupled.cabin.compose.kit.CabinBannerAction
import dev.decoupled.cabin.compose.kit.CabinButton
import dev.decoupled.cabin.compose.kit.CabinDialog
import dev.decoupled.cabin.compose.kit.CabinDialogAction
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinKeyValueRow
import dev.decoupled.cabin.compose.kit.CabinLabel
import dev.decoupled.cabin.compose.kit.CabinLevelDots
import dev.decoupled.cabin.compose.kit.CabinProgressBar
import dev.decoupled.cabin.compose.kit.CabinProgressRing
import dev.decoupled.cabin.compose.kit.CabinRestrictedHint
import dev.decoupled.cabin.compose.kit.CabinSkeleton
import dev.decoupled.cabin.compose.kit.CabinSkeletonLines
import dev.decoupled.cabin.compose.kit.CabinStateAction
import dev.decoupled.cabin.compose.kit.CabinStateMessage
import dev.decoupled.cabin.compose.kit.CabinStatusPill
import dev.decoupled.cabin.compose.kit.CabinStepProgress
import dev.decoupled.cabin.compose.kit.CabinToast
import dev.decoupled.cabin.compose.kit.CabinToastAction
import dev.decoupled.cabin.compose.kit.cabinSignalText
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.kit.CabinSeverity
import dev.decoupled.cabin.foundation.kit.CabinStateKind
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.kit.CabinBadgeView
import dev.decoupled.cabin.views.kit.CabinBannerView
import dev.decoupled.cabin.views.kit.CabinDialogView
import dev.decoupled.cabin.views.kit.CabinFeedbackAction
import dev.decoupled.cabin.views.kit.CabinProgressBarView
import dev.decoupled.cabin.views.kit.CabinRestrictedHintView
import dev.decoupled.cabin.views.kit.CabinStateMessageView
import dev.decoupled.cabin.views.kit.CabinStatusPillView
import dev.decoupled.cabin.views.kit.CabinToastView
import dev.decoupled.cabin.views.theme.CabinThemeResolver

private val Fractions = listOf(0.25f, 0.6f, 1f)
private val SetupSteps = listOf("Profile", "Phone", "Seat", "Done")
private const val SignalAt = 0L

private val IconSet = listOf(
    CabinIcons.Home to ViewsR.drawable.cabin_ic_home,
    CabinIcons.Navigation to ViewsR.drawable.cabin_ic_navigation,
    CabinIcons.Music to ViewsR.drawable.cabin_ic_music,
    CabinIcons.Phone to ViewsR.drawable.cabin_ic_phone,
    CabinIcons.Fan to ViewsR.drawable.cabin_ic_fan,
    CabinIcons.SeatHeat to ViewsR.drawable.cabin_ic_seat_heat,
    CabinIcons.Defrost to ViewsR.drawable.cabin_ic_defrost,
    CabinIcons.Lock to ViewsR.drawable.cabin_ic_lock,
    CabinIcons.Bluetooth to ViewsR.drawable.cabin_ic_bluetooth,
    CabinIcons.Bolt to ViewsR.drawable.cabin_ic_bolt,
    CabinIcons.Warning to ViewsR.drawable.cabin_ic_warning,
    CabinIcons.Settings to ViewsR.drawable.cabin_ic_settings,
)

/** Specimens for the "Feedback and status" catalog section. */
internal fun feedbackSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinDialog", views = ::dialogViews) {
        // A dialog is its own window: the frame shows its anchor, the browser opens it.
        var open by remember { mutableStateOf(false) }
        Box {
            CabinButton(onClick = { open = true }, interaction = CabinInteraction.NavigateSimple) { Text("Forget device") }
            if (open) {
                CabinDialog(
                    onDismissRequest = { open = false },
                    title = "Forget Pixel 9?",
                    text = "You'll need to pair it again to make calls.",
                    confirm = CabinDialogAction("Forget", { open = false }, CabinInteraction.NavigateSimple),
                    dismiss = CabinDialogAction("Cancel", { open = false }, CabinInteraction.NavigateSimple),
                )
            }
        }
    },
    KitSpecimen("CabinToast", views = ::toastViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinToast("Route saved")
            CabinToast("Seat position saved", severity = CabinSeverity.Success, action = CabinToastAction("Undo", {}, CabinInteraction.Glance))
        }
    },
    KitSpecimen("CabinBanner", width = KitSpecimenSize.Wide, views = ::bannerViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinBanner("Software update ready to install tonight.")
            CabinBanner(
                "Front left tire is at 1.8 bar.",
                severity = CabinSeverity.Warning,
                title = "Low tire pressure",
                action = CabinBannerAction("Details", {}, CabinInteraction.Glance),
                onDismiss = {},
            )
        }
    },
    KitSpecimen("CabinProgressBar", views = ::progressBarViews) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Fractions.forEach { CabinProgressBar(it, Modifier.fillMaxWidth()) }
        }
    },
    KitSpecimen("CabinProgressRing") {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Fractions.forEach { CabinProgressRing(fraction = it, animated = false) }
            CabinProgressRing(animated = false)
        }
    },
    KitSpecimen("CabinSkeleton") {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSkeleton(Modifier.size(96.dp), animated = false)
            CabinSkeletonLines(3, Modifier.fillMaxWidth(), animated = false)
        }
    },
    KitSpecimen("CabinStateMessage", views = ::stateMessageViews) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinStateMessage(CabinStateKind.Empty, "No recent calls", message = "Calls you make or get show up here.")
            CabinStateMessage(
                CabinStateKind.Offline,
                "No connection",
                message = "Maps need a data connection.",
                action = CabinStateAction("Try again", {}, CabinInteraction.Glance),
            )
        }
    },
    KitSpecimen("CabinRestrictedHint", views = ::restrictedHintViews) {
        CabinRestrictedHint("Available when parked")
    },
    KitSpecimen("CabinBadge", width = KitSpecimenSize.Narrow, views = ::badgeViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinBadge()
            CabinBadge(count = 3, max = 99)
            CabinBadge(count = 120, max = 99)
        }
    },
    KitSpecimen("CabinStatusPill", width = KitSpecimenSize.Wide, views = ::statusPillViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinStatusPill("Connected", icon = CabinIcons.Bluetooth)
            CabinStatusPill("Charging", severity = CabinSeverity.Success, icon = CabinIcons.Bolt)
            CabinStatusPill("Low tire", severity = CabinSeverity.Warning)
            CabinStatusPill("Brake fault", severity = CabinSeverity.Error)
        }
    },
    KitSpecimen("CabinStepProgress") {
        // Steps count from 1.
        CabinStepProgress(SetupSteps.size, currentStep = 2, stepLabel = { SetupSteps[it - 1] })
    },
    KitSpecimen("CabinLabel", width = KitSpecimenSize.Narrow) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CabinLabel("Driver")
            CabinLabel("Passenger", color = CabinTheme.look.colors.onSurfaceVariant)
        }
    },
    KitSpecimen("CabinSignalText") {
        // Live, stale (shown, announced as not updated) and unavailable (a dash, never a guess).
        val outside = cabinSignalText(Signal.Value(4, SignalAt)) { "$it°" }
        val tire = cabinSignalText(Signal.Stale(2.4, SignalAt)) { "$it bar" }
        val range = cabinSignalText(Signal.Unavailable) { v: Int -> "$v km" }
        Column {
            CabinKeyValueRow("Outside", outside.text)
            CabinKeyValueRow("Tire pressure", tire.text, valueColor = CabinTheme.look.colors.onSurfaceVariant)
            CabinKeyValueRow("Range", range.text)
        }
    },
    KitSpecimen("CabinLevelDots", width = KitSpecimenSize.Narrow) {
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
            CabinLevelDots(0, 3)
            CabinLevelDots(2, 3)
            CabinLevelDots(3, 3)
        }
    },
    KitSpecimen("CabinIcons", views = ::iconViews) {
        val tint = CabinTheme.look.colors.onSurface
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            IconSet.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { (icon, _) -> Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp)) }
                }
            }
        }
    },
)

private fun dialogViews(c: Context): View = CabinDialogView(c).apply {
    // The Views dialog is a plain view a host window shows; drawn inline here.
    bind(
        title = "Forget Pixel 9?",
        text = "You'll need to pair it again to make calls.",
        confirm = CabinDialogView.Action("Forget", {}, CabinInteraction.NavigateSimple),
        dismiss = CabinDialogView.Action("Cancel", {}, CabinInteraction.NavigateSimple),
    )
}

private fun toastViews(c: Context): View = c.kitColumn(
    CabinToastView(c).apply { bind("Route saved") },
    CabinToastView(c).apply { bind("Seat position saved", CabinSeverity.Success, CabinFeedbackAction("Undo", {}, CabinInteraction.Glance)) },
)

private fun bannerViews(c: Context): View = c.kitColumn(
    CabinBannerView(c).apply { bind("Software update ready to install tonight.") },
    CabinBannerView(c).apply {
        bind(
            "Front left tire is at 1.8 bar.",
            severity = CabinSeverity.Warning,
            title = "Low tire pressure",
            action = CabinFeedbackAction("Details", {}, CabinInteraction.Glance),
            onDismiss = {},
        )
    },
)

private fun progressBarViews(c: Context): View = c.kitColumn(*Fractions.map { f -> CabinProgressBarView(c).apply { fraction = f } }.toTypedArray(), gapDp = 24)

private fun stateMessageViews(c: Context): View = c.kitColumn(
    CabinStateMessageView(c).apply { bind(CabinStateKind.Empty, "No recent calls", message = "Calls you make or get show up here.") },
    CabinStateMessageView(c).apply {
        bind(
            CabinStateKind.Offline,
            "No connection",
            message = "Maps need a data connection.",
            action = CabinFeedbackAction("Try again", {}, CabinInteraction.Glance),
        )
    },
    gapDp = 24,
)

private fun restrictedHintViews(c: Context): View = c.kitRow(CabinRestrictedHintView(c).apply { text = "Available when parked" })

private fun badgeViews(c: Context): View = c.kitRow(
    CabinBadgeView(c).apply { bind(null) },
    CabinBadgeView(c).apply { bind(3, 99) },
    CabinBadgeView(c).apply { bind(120, 99) },
    gapDp = 24,
)

private fun statusPillViews(c: Context): View = c.kitRow(
    CabinStatusPillView(c).apply { bind("Connected", icon = ViewsR.drawable.cabin_ic_bluetooth) },
    CabinStatusPillView(c).apply { bind("Charging", CabinSeverity.Success, ViewsR.drawable.cabin_ic_bolt) },
    CabinStatusPillView(c).apply { bind("Low tire", CabinSeverity.Warning) },
    CabinStatusPillView(c).apply { bind("Brake fault", CabinSeverity.Error) },
)

private fun iconViews(c: Context): View {
    val tint = CabinThemeResolver.resolveColors(c).onSurface
    val rows = IconSet.chunked(6).map { row ->
        c.kitRow(
            *row.map { (_, res) -> c.sized(ImageView(c).apply { setImageResource(res); setColorFilter(tint) }, 32, 32) }.toTypedArray(),
            gapDp = 24,
        )
    }
    return c.kitColumn(*rows.toTypedArray())
}
