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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.RenderVectorGroup
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinAdasStatusChip
import dev.decoupled.cabin.compose.kit.CabinAppGrid
import dev.decoupled.cabin.compose.kit.CabinAppIcon
import dev.decoupled.cabin.compose.kit.CabinCalmMode
import dev.decoupled.cabin.compose.kit.CabinControlCenter
import dev.decoupled.cabin.compose.kit.CabinDock
import dev.decoupled.cabin.compose.kit.CabinDockItem
import dev.decoupled.cabin.compose.kit.CabinDrivingZone
import dev.decoupled.cabin.compose.kit.CabinHomeScaffold
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinRecentsSwitcher
import dev.decoupled.cabin.compose.kit.CabinSuggestionCard
import dev.decoupled.cabin.compose.kit.CabinWallpaperPicker
import dev.decoupled.cabin.compose.kit.CabinWidgetEditMode
import dev.decoupled.cabin.compose.kit.CabinWidgetHost
import dev.decoupled.cabin.compose.theme.CabinTheme
import dev.decoupled.cabin.foundation.adas.CabinAdasFeature
import dev.decoupled.cabin.foundation.adas.CabinAdasState
import dev.decoupled.cabin.foundation.controls.CabinBrightnessAction
import dev.decoupled.cabin.foundation.controls.CabinBrightnessState
import dev.decoupled.cabin.foundation.controls.CabinQuickControl
import dev.decoupled.cabin.foundation.controls.CabinQuickControlAction
import dev.decoupled.cabin.foundation.controls.CabinQuickControlKind
import dev.decoupled.cabin.foundation.kit.CabinLauncherApp
import dev.decoupled.cabin.foundation.kit.CabinRecentTask
import dev.decoupled.cabin.foundation.kit.CabinRecentTaskAction
import dev.decoupled.cabin.foundation.kit.CabinWallpaper
import dev.decoupled.cabin.foundation.kit.CabinWidget
import dev.decoupled.cabin.foundation.kit.CabinWidgetEditAction
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.screens.CabinHomeSplitScreen
import dev.decoupled.cabin.screens.CabinScreenSamples
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.kit.CabinAdasStatusChipView
import dev.decoupled.cabin.views.kit.CabinAppGridView
import dev.decoupled.cabin.views.kit.CabinAppIconView
import dev.decoupled.cabin.views.kit.CabinControlCenterView
import dev.decoupled.cabin.views.kit.CabinDockView
import dev.decoupled.cabin.views.kit.CabinDrivingZoneView
import dev.decoupled.cabin.views.theme.CabinThemeResolver

private val Apps = listOf(
    CabinLauncherApp("nav", "Maps"),
    CabinLauncherApp("music", "Music"),
    CabinLauncherApp("phone", "Phone"),
    CabinLauncherApp("climate", "Climate"),
    CabinLauncherApp("settings", "Settings", distractionOptimized = false),
    CabinLauncherApp("camera", "Camera", available = false),
)
private val DockKeys = listOf("home", "nav", "music", "phone", "apps")
private val DockLabels = listOf("Home", "Maps", "Music", "Phone", "Apps")
private val AssistChip = CabinAdasFeature("acc", "Adaptive cruise", CabinAdasState.Active)
private val Profile = CabinProfile("alex", "Alex Morgan")
private const val ZoneHeight = 360
private const val GridHeight = 360

private fun appIconRes(id: String) = when (id) {
    "nav" -> ViewsR.drawable.cabin_ic_navigation
    "music" -> ViewsR.drawable.cabin_ic_music
    "phone" -> ViewsR.drawable.cabin_ic_phone
    "climate" -> ViewsR.drawable.cabin_ic_fan
    "settings" -> ViewsR.drawable.cabin_ic_settings
    "camera" -> ViewsR.drawable.cabin_ic_camera
    "home" -> ViewsR.drawable.cabin_ic_home
    else -> ViewsR.drawable.cabin_ic_apps
}

private fun dockIcon(key: String) = when (key) {
    "home" -> CabinIcons.Home
    "nav" -> CabinIcons.Navigation
    "music" -> CabinIcons.Music
    "phone" -> CabinIcons.Phone
    "climate" -> CabinIcons.Fan
    "settings" -> CabinIcons.Settings
    "camera" -> CabinIcons.Camera
    else -> CabinIcons.Apps
}

private fun controlIcon(id: String) = when (id) {
    "lock" -> CabinIcons.Lock
    "wifi" -> CabinIcons.Wifi
    "bluetooth" -> CabinIcons.Bluetooth
    else -> CabinIcons.Lights
}

private fun controlIconRes(id: String) = when (id) {
    "lock" -> ViewsR.drawable.cabin_ic_lock
    "wifi" -> ViewsR.drawable.cabin_ic_wifi
    "bluetooth" -> ViewsR.drawable.cabin_ic_bluetooth
    else -> ViewsR.drawable.cabin_ic_lights
}

/** The quick controls a launcher's control center shows; same list on both stacks. */
private fun centerControls() = listOf(
    CabinQuickControl("wifi", "Wi-Fi", CabinQuickControlKind.Toggle(true), CabinInteraction.VehicleQuick, subtitle = "Home network"),
    CabinQuickControl("bluetooth", "Bluetooth", CabinQuickControlKind.Toggle(false), CabinInteraction.VehicleQuick),
    CabinQuickControl("lock", "Lock doors", CabinQuickControlKind.Action, CabinInteraction.VehicleQuick),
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

private fun CabinBrightnessState.reduce(action: CabinBrightnessAction) = when (action) {
    is CabinBrightnessAction.SetLevel -> copy(level = action.level)
    CabinBrightnessAction.ToggleAuto -> copy(auto = auto?.not())
}

/** Specimens for the "Launcher" catalog section. */
internal fun launcherSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinHomeScaffold", width = KitSpecimenSize.Full, height = 1040.dp, views = null) {
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            CabinHomeScaffold(
                primary = { Placeholder("Map") },
                card = { index -> Placeholder(listOf("Media", "Energy", "Climate")[index % 3]) },
                modifier = Modifier.weight(1f),
                drivingZone = { CabinDrivingZone("88", "km/h") },
            )
            CabinHomeSplitScreen(
                media = CabinScreenSamples.media,
                onMediaAction = {},
                energy = CabinScreenSamples.energy,
                quickControls = CabinScreenSamples.quickControls,
                onQuickControlChange = { _, _ -> },
                modifier = Modifier.weight(1f),
                nextTurn = CabinScreenSamples.nextTurn,
            )
        }
    },
    KitSpecimen("CabinDrivingZone", height = ZoneHeight.dp, views = ::drivingZoneViews) {
        CabinDrivingZone("88", "km/h", assistance = { CabinAdasStatusChip(AssistChip) })
    },
    KitSpecimen("CabinDock", width = KitSpecimenSize.Wide, views = ::dockViews) {
        var selected by remember { mutableStateOf("home") }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val items = DockKeys.mapIndexed { i, key -> CabinDockItem(key, DockLabels[i], dockIcon(key)) }
            CabinDock(items, selected, { selected = it.key })
            CabinDock(items, selected, { selected = it.key }, compact = true)
        }
    },
    KitSpecimen("CabinAppGrid and CabinAppIcon", width = KitSpecimenSize.Wide, views = ::appGridViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val painters = Apps.associate { it.id to tintedPainter(dockIcon(it.id)) }
            CabinAppIcon(Apps.first(), onOpen = {}, icon = painters[Apps.first().id])
            CabinAppGrid(Apps, onOpen = {}, modifier = Modifier.height(GridHeight.dp), icon = { painters[it.id] })
        }
    },
    KitSpecimen("CabinWidgetHost", width = KitSpecimenSize.Wide, views = null) {
        CabinWidgetHost(
            listOf(CabinWidget("media", "Now playing", span = 2), CabinWidget("weather", "Weather"), CabinWidget("calendar", "Next event", available = false)),
            onOpen = {},
            columns = 3,
        ) { widget -> Placeholder(widget.label, Modifier.height(120.dp)) }
    },
    KitSpecimen("CabinWidgetEditMode", height = 520.dp, views = null) {
        var placed by remember { mutableStateOf(listOf(CabinWidget("media", "Now playing", span = 2), CabinWidget("weather", "Weather"))) }
        var available by remember { mutableStateOf(listOf(CabinWidget("calendar", "Next event"), CabinWidget("energy", "Energy"))) }
        CabinWidgetEditMode(placed, available, onAction = { action ->
            when (action) {
                is CabinWidgetEditAction.Add -> available.firstOrNull { it.id == action.id }?.let {
                    placed = placed + it
                    available = available - it
                }
                is CabinWidgetEditAction.Remove -> placed.firstOrNull { it.id == action.id }?.let {
                    placed = placed - it
                    available = available + it
                }
                is CabinWidgetEditAction.MoveEarlier -> {
                    val i = placed.indexOfFirst { it.id == action.id }
                    if (i > 0) placed = placed.toMutableList().apply { add(i - 1, removeAt(i)) }
                }
                CabinWidgetEditAction.Done -> Unit
            }
        })
    },
    KitSpecimen("CabinRecentsSwitcher", width = KitSpecimenSize.Wide, views = null) {
        var tasks by remember { mutableStateOf(listOf(CabinRecentTask("nav", "Maps"), CabinRecentTask("music", "Music"), CabinRecentTask("phone", "Phone"))) }
        CabinRecentsSwitcher(
            tasks,
            onAction = { action -> if (action is CabinRecentTaskAction.Dismiss) tasks = tasks.filterNot { it.id == action.id } },
            preview = { task -> Placeholder(task.label, Modifier.height(120.dp)) },
        )
    },
    KitSpecimen("CabinControlCenter", width = KitSpecimenSize.Wide, views = ::controlCenterViews) {
        var controls by remember { mutableStateOf(centerControls()) }
        var brightness by remember { mutableStateOf(CabinBrightnessState(level = 6, max = 10, auto = false)) }
        CabinControlCenter(
            controls,
            onAction = { controls = controls.reduce(it) },
            profile = Profile,
            brightness = brightness,
            onBrightness = { brightness = brightness.reduce(it) },
            onEdit = {},
            icon = { controlIcon(it.id) },
        )
    },
    KitSpecimen("CabinCalmMode", width = KitSpecimenSize.Wide, height = 360.dp, views = null) {
        CabinCalmMode("10:42", mediaLine = "Northern Lights · The Quiet Hours", nextTurn = CabinScreenSamples.nextTurn)
    },
    KitSpecimen("CabinSuggestionCard", views = null) {
        var shown by remember { mutableStateOf(true) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (shown) {
                CabinSuggestionCard("Navigate to work", onOpen = {}, reason = "You usually leave around now", icon = CabinIcons.Navigation, onDismiss = { shown = false })
            }
            CabinSuggestionCard("Resume Northern Lights", onOpen = {}, icon = CabinIcons.Music)
        }
    },
    KitSpecimen("CabinWallpaperPicker", width = KitSpecimenSize.Wide, views = null) {
        var selected by remember { mutableStateOf("dusk") }
        CabinWallpaperPicker(
            listOf(CabinWallpaper("dusk", "Dusk"), CabinWallpaper("coast", "Coast"), CabinWallpaper("forest", "Forest")),
            selected,
            onSelect = { selected = it },
        ) { id ->
            val colors = CabinTheme.look.colors
            val fill = when (id) {
                "dusk" -> colors.warningContainer
                "coast" -> colors.surfaceHigh
                else -> colors.chargingContainer
            }
            Box(Modifier.fillMaxSize().background(fill))
        }
    },
)

/** A monochrome glyph tinted like the Views fallback icon, standing in for a host's app icon. */
@androidx.compose.runtime.Composable
private fun tintedPainter(image: ImageVector) = rememberVectorPainter(
    defaultWidth = image.defaultWidth,
    defaultHeight = image.defaultHeight,
    viewportWidth = image.viewportWidth,
    viewportHeight = image.viewportHeight,
    name = image.name,
    tintColor = CabinTheme.look.colors.onSurface,
) { _, _ -> RenderVectorGroup(image.root) }

/** A labeled stand-in for host content (map, widget, task preview). */
@androidx.compose.runtime.Composable
private fun Placeholder(label: String, modifier: Modifier = Modifier.fillMaxSize()) {
    val look = CabinTheme.look
    Box(modifier.fillMaxWidth().background(look.colors.surfaceHigh).padding(16.dp), contentAlignment = Alignment.Center) {
        Text(label, style = look.type.label, color = look.colors.onSurfaceVariant)
    }
}

private fun drivingZoneViews(c: Context): View = CabinDrivingZoneView(c).apply {
    bind("88", "km/h")
    assistanceSlot.addView(CabinAdasStatusChipView(c).apply { bind(AssistChip) })
}

private fun dockViews(c: Context): View {
    val items = DockKeys.mapIndexed { i, key -> CabinDockView.Item(key, DockLabels[i], appIconRes(key)) }
    val docks = listOf(CabinDockView(c), CabinDockView(c))
    fun bindTo(key: String) {
        docks[0].bind(items, key, { bindTo(it.key) })
        docks[1].bind(items, key, { bindTo(it.key) }, compact = true)
    }
    bindTo("home")
    return c.kitColumn(*docks.toTypedArray())
}

private fun Context.tintedIcon(res: Int) =
    getDrawable(res)?.mutate()?.apply { setTint(CabinThemeResolver.resolveColors(this@tintedIcon).onSurface) }

private fun appGridViews(c: Context): View = c.kitColumn(
    c.sized(CabinAppIconView(c).apply { bind(Apps.first(), onOpen = {}, appIcon = c.tintedIcon(appIconRes(Apps.first().id))) }, widthDp = null),
    c.sized(CabinAppGridView(c).apply { bind(Apps, onOpen = {}, appIcon = { c.tintedIcon(appIconRes(it.id)) }) }, widthDp = null, heightDp = GridHeight)
        .apply { (layoutParams as android.widget.LinearLayout.LayoutParams).width = android.view.ViewGroup.LayoutParams.MATCH_PARENT },
)

private fun controlCenterViews(c: Context): View = CabinControlCenterView(c).apply {
    var controls = centerControls()
    var brightness = CabinBrightnessState(level = 6, max = 10, auto = false)
    fun rebind() {
        bind(
            controls,
            onAction = { controls = controls.reduce(it); rebind() },
            profile = Profile,
            brightness = brightness,
            onBrightness = { brightness = brightness.reduce(it); rebind() },
            onEdit = {},
            iconRes = { controlIconRes(it.id) },
        )
    }
    rebind()
}
