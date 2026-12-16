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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.Signal
import dev.decoupled.cabin.compose.CabinStatusBar
import dev.decoupled.cabin.compose.kit.CabinBarItems
import dev.decoupled.cabin.compose.kit.CabinBlockingScreen
import dev.decoupled.cabin.compose.kit.CabinBrightnessControl
import dev.decoupled.cabin.compose.kit.CabinButton
import dev.decoupled.cabin.compose.kit.CabinDisplayInputLock
import dev.decoupled.cabin.compose.kit.CabinHardKeyFeedback
import dev.decoupled.cabin.compose.kit.CabinHeadsUpNotification
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinNotificationCard
import dev.decoupled.cabin.compose.kit.CabinNotificationCenter
import dev.decoupled.cabin.compose.kit.CabinPrivacyChip
import dev.decoupled.cabin.compose.kit.CabinQuickControls
import dev.decoupled.cabin.compose.kit.CabinStatusIcons
import dev.decoupled.cabin.compose.kit.CabinSystemBarHost
import dev.decoupled.cabin.compose.kit.CabinUpdateProgress
import dev.decoupled.cabin.compose.kit.CabinVolumeDialog
import dev.decoupled.cabin.foundation.bar.CabinBarKeys
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyFeedbackState
import dev.decoupled.cabin.foundation.controls.CabinHardKeyKind
import dev.decoupled.cabin.foundation.controls.CabinPowerOption
import dev.decoupled.cabin.foundation.controls.CabinQuickControl
import dev.decoupled.cabin.foundation.controls.CabinQuickControlAction
import dev.decoupled.cabin.foundation.controls.CabinQuickControlKind
import dev.decoupled.cabin.foundation.controls.CabinUpdatePhase
import dev.decoupled.cabin.foundation.controls.CabinUpdateState
import dev.decoupled.cabin.foundation.controls.CabinVolumeAction
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroup
import dev.decoupled.cabin.foundation.controls.CabinVolumeGroupKind
import dev.decoupled.cabin.foundation.notification.CabinNotification
import dev.decoupled.cabin.foundation.notification.CabinNotificationAction
import dev.decoupled.cabin.foundation.notification.CabinNotificationButton
import dev.decoupled.cabin.foundation.notification.CabinNotificationButtonKind
import dev.decoupled.cabin.foundation.status.CabinBluetoothStatus
import dev.decoupled.cabin.foundation.status.CabinConnectivity
import dev.decoupled.cabin.foundation.status.CabinSignalLevel
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.foundation.user.CabinProfileAction
import dev.decoupled.cabin.foundation.user.CabinProfileSwitcherState
import dev.decoupled.cabin.views.CabinStatusBarView
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.bar.CabinBarElements
import dev.decoupled.cabin.views.bar.CabinSystemBarHostView
import dev.decoupled.cabin.views.kit.CabinBlockingScreenView
import dev.decoupled.cabin.views.kit.CabinBrightnessControlView
import dev.decoupled.cabin.views.kit.CabinButtonView
import dev.decoupled.cabin.views.kit.CabinDialogView
import dev.decoupled.cabin.views.kit.CabinDisplayInputLockView
import dev.decoupled.cabin.views.kit.CabinHardKeyFeedbackView
import dev.decoupled.cabin.views.kit.CabinHeadsUpNotificationView
import dev.decoupled.cabin.views.kit.CabinNotificationCardView
import dev.decoupled.cabin.views.kit.CabinNotificationCenterView
import dev.decoupled.cabin.views.kit.CabinPowerMenuView
import dev.decoupled.cabin.views.kit.CabinPrivacyChipView
import dev.decoupled.cabin.views.kit.CabinQuickControlsView
import dev.decoupled.cabin.views.kit.CabinSystemDialogView
import dev.decoupled.cabin.views.kit.CabinSystemToastView
import dev.decoupled.cabin.views.kit.CabinUpdateProgressView
import dev.decoupled.cabin.views.kit.CabinUserSwitcherView
import dev.decoupled.cabin.views.kit.CabinVolumeDialogView
import dev.decoupled.cabin.views.kit.CabinStatusIcons as ViewsStatusIcons

private fun <T> live(value: T): Signal<T> = Signal.Value(value, 0L)

private val Driver = CabinProfile("alex", "Alex Morgan")
private val Message = CabinNotification(
    key = "msg",
    appName = "Messages",
    title = "Sam Lee",
    text = "Running ten minutes late, see you at the cafe",
    isMessage = true,
    buttons = listOf(
        CabinNotificationButton("play", "Play", CabinNotificationButtonKind.Play),
        CabinNotificationButton("mute", "Mute", CabinNotificationButtonKind.Mute),
        CabinNotificationButton("reply", "Reply"),
    ),
)
private val Charging = CabinNotification(
    key = "charge",
    appName = "Energy",
    title = "Charging paused",
    text = "Charger reported a fault. Check the cable.",
    buttons = listOf(CabinNotificationButton("details", "Details")),
)
private val Update = CabinNotification("update", "System", "Update ready", "Installs next time you park", dismissible = false)
private val Notifications = listOf(Message, Charging, Update)
private val VolumeGroups = listOf(
    CabinVolumeGroup("media", "Media", level = 12, max = 20),
    CabinVolumeGroup("nav", "Navigation", level = 8, max = 20, kind = CabinVolumeGroupKind.Navigation),
    CabinVolumeGroup("call", "Calls", level = 14, max = 20, kind = CabinVolumeGroupKind.Call, muted = true),
)
private val Brightness = CabinBrightnessState(level = 6, max = 10, auto = false)
private val Switcher = CabinProfileSwitcherState(
    listOf(Driver, CabinProfile("sam", "Sam Lee"), CabinProfile("guest", "Guest", isGuest = true)),
    currentId = "alex",
    canAddProfile = true,
)
private val PowerOptions = CabinPowerOption.entries.toList()
private const val BlockedApp = "Video player"
private const val ToastText = "Route saved to favorites"

private fun quickControls() = listOf(
    CabinQuickControl("wifi", "Wi-Fi", CabinQuickControlKind.Toggle(true), CabinInteraction.VehicleQuick, subtitle = "Home network"),
    CabinQuickControl("mirrors", "Fold mirrors", CabinQuickControlKind.Action, CabinInteraction.VehicleQuick),
    CabinQuickControl("fan", "Fan", CabinQuickControlKind.Level(2, 4), CabinInteraction.HvacQuick),
    CabinQuickControl("valet", "Valet mode", CabinQuickControlKind.Toggle(false), CabinInteraction.ParkedOnly, subtitle = "Parked only"),
)

private fun List<CabinQuickControl>.reduce(action: CabinQuickControlAction) = map { control ->
    when {
        action is CabinQuickControlAction.Toggle && control.id == action.id ->
            control.copy(kind = CabinQuickControlKind.Toggle(action.checked))
        action is CabinQuickControlAction.SetLevel && control.id == action.id && control.kind is CabinQuickControlKind.Level ->
            control.copy(kind = (control.kind as CabinQuickControlKind.Level).copy(level = action.level))
        else -> control
    }
}

private fun controlIcon(id: String) = when (id) {
    "wifi" -> CabinIcons.Wifi
    "mirrors" -> CabinIcons.Car
    "fan" -> CabinIcons.Fan
    else -> CabinIcons.Lock
}

private fun controlIconRes(id: String) = when (id) {
    "wifi" -> ViewsR.drawable.cabin_ic_wifi
    "mirrors" -> ViewsR.drawable.cabin_ic_car
    "fan" -> ViewsR.drawable.cabin_ic_fan
    else -> ViewsR.drawable.cabin_ic_lock
}

private fun List<CabinVolumeGroup>.reduce(action: CabinVolumeAction) = map { group ->
    when {
        action is CabinVolumeAction.SetLevel && group.id == action.groupId -> group.copy(level = action.level)
        action is CabinVolumeAction.ToggleMute && group.id == action.groupId -> group.copy(muted = !group.muted)
        else -> group
    }
}

private fun CabinBrightnessState.reduce(action: CabinBrightnessAction) = when (action) {
    is CabinBrightnessAction.SetLevel -> copy(level = action.level)
    CabinBrightnessAction.ToggleAuto -> copy(auto = auto?.not())
}

private fun List<CabinNotification>.reduce(action: CabinNotificationAction) = when (action) {
    is CabinNotificationAction.Dismiss -> filterNot { it.key == action.key }
    CabinNotificationAction.ClearAll -> filterNot { it.dismissible }
    else -> this
}

private val UpdateStates = listOf(
    CabinUpdateState(CabinUpdatePhase.Downloading, "Cabin OS 2.5", percent = 42),
    CabinUpdateState(
        CabinUpdatePhase.ReadyToInstall,
        "Cabin OS 2.5",
        changes = listOf("Faster route planning", "New quiet look"),
        carriedOver = listOf("Profiles", "Saved places"),
    ),
    CabinUpdateState(CabinUpdatePhase.Failed, "Cabin OS 2.5"),
)

/** Specimens for the "System chrome" catalog section. */
internal fun systemChromeSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("System bar elements", width = KitSpecimenSize.Full, views = ::systemBarViews) {
        var selected by remember { mutableStateOf<String?>(CabinBarKeys.HOME) }
        CabinSystemBarHost(
            listOf(
                CabinBarItems.home { selected = CabinBarKeys.HOME },
                CabinBarItems.passengerHome { selected = CabinBarKeys.PASSENGER_HOME },
                CabinBarItems.appGrid { selected = CabinBarKeys.APP_GRID },
                CabinBarItems.split {},
                CabinBarItems.assistant {},
                CabinBarItems.notifications(3) {},
                CabinBarItems.controlCenter {},
                CabinBarItems.volume {},
                CabinBarItems.user(Driver) {},
            ),
            selectedKey = selected,
        )
    },
    KitSpecimen("CabinStatusIcons", width = KitSpecimenSize.Wide, views = ::statusIconViews) {
        CabinStatusBar(
            listOfNotNull(
                CabinStatusIcons.bluetooth(live(CabinBluetoothStatus.Connected)),
                CabinStatusIcons.wifi(live(CabinSignalLevel(3))),
                CabinStatusIcons.mobileSignal(Signal.Stale(CabinSignalLevel(2), 0L)),
                CabinStatusIcons.connectivity(live(CabinConnectivity.NoInternet)),
                CabinStatusIcons.location(live(true)),
                CabinStatusIcons.mediaMuted(live(true)),
                CabinStatusIcons.phoneCall(live(true)),
            ),
        )
    },
    KitSpecimen("CabinPrivacyChip", views = ::privacyViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinPrivacyChip(microphone = true, camera = false, onClick = {})
            CabinPrivacyChip(microphone = false, camera = true, onClick = {})
            CabinPrivacyChip(microphone = true, camera = true, onClick = {})
        }
    },
    KitSpecimen("CabinHeadsUpNotification", views = ::headsUpViews) {
        // A heads-up is a SystemUI window; the frame draws its content inline.
        CabinHeadsUpNotification(Message, onAction = {})
    },
    KitSpecimen("CabinNotificationCenter", height = 560.dp, views = ::centerViews) {
        var items by remember { mutableStateOf(Notifications) }
        CabinNotificationCenter(items, onAction = { items = items.reduce(it) })
    },
    KitSpecimen("CabinNotificationCard", views = ::cardViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinNotificationCard(Charging, onAction = {})
            CabinNotificationCard(Update, onAction = {})
        }
    },
    KitSpecimen("CabinQuickControls", views = ::quickControlViews) {
        var controls by remember { mutableStateOf(quickControls()) }
        CabinQuickControls(controls, onAction = { controls = controls.reduce(it) }, icon = { controlIcon(it.id) })
    },
    KitSpecimen("CabinVolumeDialog", views = ::volumeViews) {
        // The volume dialog is a SystemUI window; the frame draws its content inline.
        var groups by remember { mutableStateOf(VolumeGroups) }
        CabinVolumeDialog(groups, onAction = { groups = groups.reduce(it) })
    },
    KitSpecimen("CabinBrightnessControl", views = ::brightnessViews) {
        var state by remember { mutableStateOf(Brightness) }
        CabinBrightnessControl(state, onAction = { state = state.reduce(it) })
    },
    KitSpecimen("CabinUserSwitcher", width = KitSpecimenSize.Wide, height = 480.dp, views = ::userSwitcherViews, compose = null),
    KitSpecimen("CabinSystemDialog", width = KitSpecimenSize.Wide, height = 400.dp, views = ::systemDialogViews, compose = null),
    KitSpecimen("CabinSystemToast", width = KitSpecimenSize.Narrow, views = ::toastViews, compose = null),
    KitSpecimen("CabinBlockingScreen", width = KitSpecimenSize.Full, height = 560.dp, views = ::blockingViews) {
        CabinBlockingScreen(
            appName = BlockedApp,
            onExit = {},
            controls = { CabinButton(onClick = {}, interaction = CabinInteraction.MediaTransport) { Text("Pause audio") } },
        )
    },
    KitSpecimen("CabinHardKeyFeedback", width = KitSpecimenSize.Wide, views = ::hardKeyViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinHardKeyFeedback(CabinHardKeyFeedbackState(CabinHardKeyKind.Volume, "Media volume", "12", fraction = 0.6f))
            CabinHardKeyFeedback(CabinHardKeyFeedbackState(CabinHardKeyKind.DriveMode, "Drive mode", "Comfort"))
        }
    },
    KitSpecimen("CabinDisplayInputLock", height = 360.dp, views = ::inputLockViews) {
        CabinDisplayInputLock(onUnlock = {})
    },
    KitSpecimen("CabinPowerMenu", width = KitSpecimenSize.Narrow, views = ::powerMenuViews, compose = null),
    KitSpecimen("CabinUpdateProgress", views = ::updateViews) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            UpdateStates.forEach { CabinUpdateProgress(it, onInstall = {}, onRetry = {}) }
        }
    },
)

private fun systemBarViews(c: Context): View = CabinSystemBarHostView(c).apply {
    val notifications = CabinBarElements.notifications {}.apply { count = 3 }
    setElements(
        listOf(
            CabinBarElements.home { setSelectedKey(CabinBarKeys.HOME) },
            CabinBarElements.passengerHome { setSelectedKey(CabinBarKeys.PASSENGER_HOME) },
            CabinBarElements.appGrid { setSelectedKey(CabinBarKeys.APP_GRID) },
            CabinBarElements.split {},
            CabinBarElements.assistant {},
            notifications,
            CabinBarElements.controlCenter {},
            CabinBarElements.volume {},
            CabinBarElements.user(Driver) {},
        ),
    )
    setLayout(dev.decoupled.cabin.foundation.bar.CabinBarLayout.Default)
    setSelectedKey(CabinBarKeys.HOME)
}

private fun statusIconViews(c: Context): View = CabinStatusBarView(c).apply {
    setItems(
        listOfNotNull(
            ViewsStatusIcons.bluetooth(c, live(CabinBluetoothStatus.Connected)),
            ViewsStatusIcons.wifi(c, live(CabinSignalLevel(3))),
            ViewsStatusIcons.mobileSignal(c, Signal.Stale(CabinSignalLevel(2), 0L)),
            ViewsStatusIcons.connectivity(c, live(CabinConnectivity.NoInternet)),
            ViewsStatusIcons.location(c, live(true)),
            ViewsStatusIcons.mediaMuted(c, live(true)),
            ViewsStatusIcons.phoneCall(c, live(true)),
        ),
    )
}

private fun privacyViews(c: Context): View = c.kitRow(
    CabinPrivacyChipView(c).apply { bind(microphone = true, camera = false, onClick = {}) },
    CabinPrivacyChipView(c).apply { bind(microphone = false, camera = true, onClick = {}) },
    CabinPrivacyChipView(c).apply { bind(microphone = true, camera = true, onClick = {}) },
)

private fun headsUpViews(c: Context): View = CabinHeadsUpNotificationView(c).apply { bind(Message, onAction = {}) }

private fun centerViews(c: Context): View = CabinNotificationCenterView(c).apply {
    fun bindTo(items: List<CabinNotification>) {
        bind(items, onAction = { bindTo(items.reduce(it)) })
    }
    bindTo(Notifications)
}

private fun cardViews(c: Context): View = c.kitColumn(
    CabinNotificationCardView(c).apply { bind(Charging, onAction = {}) },
    CabinNotificationCardView(c).apply { bind(Update, onAction = {}) },
)

private fun quickControlViews(c: Context): View = CabinQuickControlsView(c).apply {
    fun bindTo(controls: List<CabinQuickControl>) {
        bind(controls, onAction = { bindTo(controls.reduce(it)) }, iconRes = { controlIconRes(it.id) })
    }
    bindTo(quickControls())
}

private fun volumeViews(c: Context): View = CabinVolumeDialogView(c).apply {
    fun bindTo(groups: List<CabinVolumeGroup>) {
        bind(groups, onAction = { bindTo(groups.reduce(it)) })
    }
    bindTo(VolumeGroups)
}

private fun brightnessViews(c: Context): View = CabinBrightnessControlView(c).apply {
    fun bindTo(state: CabinBrightnessState) {
        bind(state, onAction = { bindTo(state.reduce(it)) })
    }
    bindTo(Brightness)
}

private fun userSwitcherViews(c: Context): View = CabinUserSwitcherView(c).apply {
    fun bindTo(state: CabinProfileSwitcherState) {
        bind(state, onAction = { action ->
            bindTo(if (action is CabinProfileAction.Switch) state.copy(currentId = action.id) else state)
        })
    }
    bindTo(Switcher)
}

private fun systemDialogViews(c: Context): View = CabinSystemDialogView(c).apply {
    bind(
        title = "Disconnect Alex's Pixel?",
        confirm = CabinDialogView.Action("Disconnect", {}, CabinInteraction.NavigateSimple),
        onDismissRequest = {},
        text = "Calls and music will stop on this car.",
        dismiss = CabinDialogView.Action("Cancel", {}, CabinInteraction.NavigateSimple),
    )
}

private fun toastViews(c: Context): View = CabinSystemToastView(c).apply {
    bind(ToastText, c.getDrawable(ViewsR.drawable.cabin_ic_navigation))
}

private fun blockingViews(c: Context): View = CabinBlockingScreenView(c).apply {
    bind(BlockedApp, onExit = {})
    controlsSlot.addView(
        CabinButtonView(c).apply {
            text = "Pause audio"
            interaction = CabinInteraction.MediaTransport
        },
        android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
        ),
    )
}

private fun hardKeyViews(c: Context): View = c.kitRow(
    CabinHardKeyFeedbackView(c).apply { bind(CabinHardKeyFeedbackState(CabinHardKeyKind.Volume, "Media volume", "12", fraction = 0.6f)) },
    CabinHardKeyFeedbackView(c).apply { bind(CabinHardKeyFeedbackState(CabinHardKeyKind.DriveMode, "Drive mode", "Comfort")) },
)

private fun inputLockViews(c: Context): View = CabinDisplayInputLockView(c).apply { bind(onUnlock = {}) }

private fun powerMenuViews(c: Context): View = CabinPowerMenuView(c).apply { bind(PowerOptions, onSelect = {}) }

private fun updateViews(c: Context): View = c.kitColumn(
    *UpdateStates.map { state -> CabinUpdateProgressView(c).apply { bind(state, onInstall = {}, onRetry = {}) } }.toTypedArray(),
    gapDp = 24,
)
