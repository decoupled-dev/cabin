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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinActionSlot
import dev.decoupled.cabin.compose.kit.CabinButton
import dev.decoupled.cabin.compose.kit.CabinButtonStyle
import dev.decoupled.cabin.compose.kit.CabinCheckbox
import dev.decoupled.cabin.compose.kit.CabinChip
import dev.decoupled.cabin.compose.kit.CabinChipGroup
import dev.decoupled.cabin.compose.kit.CabinHoldToConfirmButton
import dev.decoupled.cabin.compose.kit.CabinIconButton
import dev.decoupled.cabin.compose.kit.CabinLabel
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinMenu
import dev.decoupled.cabin.compose.kit.CabinMenuItem
import dev.decoupled.cabin.compose.kit.CabinMultiPositionSelector
import dev.decoupled.cabin.compose.kit.CabinRadio
import dev.decoupled.cabin.compose.kit.CabinRadioGroup
import dev.decoupled.cabin.compose.kit.CabinSegmentedControl
import dev.decoupled.cabin.compose.kit.CabinSlotAction
import dev.decoupled.cabin.compose.kit.CabinSwitch
import dev.decoupled.cabin.compose.kit.CabinSwitchRow
import dev.decoupled.cabin.compose.kit.CabinToggleButton
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.kit.CabinActionSlotView
import dev.decoupled.cabin.views.kit.CabinButtonView
import dev.decoupled.cabin.views.kit.CabinCheckboxView
import dev.decoupled.cabin.views.kit.CabinHoldToConfirmButtonView
import dev.decoupled.cabin.views.kit.CabinIconButtonView
import dev.decoupled.cabin.views.kit.CabinMenuView
import dev.decoupled.cabin.views.kit.CabinMultiPositionSelectorView
import dev.decoupled.cabin.views.kit.CabinRadioGroupView
import dev.decoupled.cabin.views.kit.CabinRadioView
import dev.decoupled.cabin.views.kit.CabinSegmentedControlView
import dev.decoupled.cabin.views.kit.CabinSwitchView
import dev.decoupled.cabin.views.kit.CabinToggleButtonView
import dev.decoupled.cabin.compose.kit.CabinButtonStyle as ComposeButtonStyle
import dev.decoupled.cabin.views.kit.CabinButtonStyle as ViewsButtonStyle

private val ButtonStyles = listOf("Filled", "Tonal", "Plain", "Outline")
private val Modes = listOf("Eco", "Comfort", "Sport")
private val FanLevels = listOf("Off", "Low", "Medium", "High")

/** Specimens for the "Actions and selection" catalog section. */
internal fun actionSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinButton", width = KitSpecimenSize.Wide, views = ::buttonViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ComposeButtonStyle.entries.forEach { style ->
                CabinButton(onClick = {}, interaction = CabinInteraction.NavigateSimple, style = style) { CabinLabel(style.name) }
            }
        }
    },
    KitSpecimen("CabinIconButton", views = ::iconButtonViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinIconButton(CabinIcons.Home, "Home", onClick = {}, interaction = CabinInteraction.NavigateSimple, style = CabinButtonStyle.Filled)
            CabinIconButton(CabinIcons.Phone, "Phone", onClick = {}, interaction = CabinInteraction.NavigateSimple)
            CabinIconButton(CabinIcons.Settings, "Settings", onClick = {}, interaction = CabinInteraction.OpenComplexApp)
        }
    },
    KitSpecimen("CabinToggleButton", views = ::toggleViews) {
        var on by remember { mutableStateOf(true) }
        var off by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinToggleButton(checked = on, onCheckedChange = { on = it }, interaction = CabinInteraction.VehicleQuick) { CabinLabel("Locked") }
            CabinToggleButton(checked = off, onCheckedChange = { off = it }, interaction = CabinInteraction.VehicleQuick) { CabinLabel("Defrost") }
        }
    },
    KitSpecimen("CabinSegmentedControl", views = ::segmentedViews) {
        var mode by remember { mutableStateOf(Modes[1]) }
        CabinSegmentedControl(Modes, mode, { mode = it }, CabinInteraction.VehicleQuick, label = { it })
    },
    KitSpecimen("CabinHoldToConfirmButton", width = KitSpecimenSize.Narrow, views = ::holdViews) {
        CabinHoldToConfirmButton("Hold to open trunk", onConfirm = {}, interaction = CabinInteraction.VehicleAdjust)
    },
    KitSpecimen("CabinChip and CabinChipGroup") {
        var nearby by remember { mutableStateOf(true) }
        var sort by remember { mutableStateOf("Nearest") }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinChip("Open now", selected = nearby, onSelectedChange = { nearby = it }, interaction = CabinInteraction.FilterOrSort)
            CabinChipGroup(listOf("Nearest", "Fastest", "Cheapest"), sort, { sort = it }, CabinInteraction.FilterOrSort, label = { it })
        }
    },
    KitSpecimen("CabinSwitch", views = ::switchViews) {
        var wifi by remember { mutableStateOf(true) }
        var hotspot by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSwitch(checked = wifi, onCheckedChange = { wifi = it }, interaction = CabinInteraction.VehicleQuick, contentDescription = "Wi-Fi")
            CabinSwitchRow("Hotspot", hotspot, { hotspot = it }, CabinInteraction.VehicleQuick, supporting = "Share this car's connection", leadingIcon = CabinIcons.Wifi)
        }
    },
    KitSpecimen("CabinCheckbox", views = ::checkboxViews) {
        var a by remember { mutableStateOf(true) }
        var b by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CabinCheckbox(a, { a = it }, CabinInteraction.VehicleQuick, label = "Avoid tolls")
            CabinCheckbox(b, { b = it }, CabinInteraction.VehicleQuick, label = "Avoid ferries")
        }
    },
    KitSpecimen("CabinRadio and CabinRadioGroup", views = ::radioViews) {
        var unit by remember { mutableStateOf("Kilometers") }
        var single by remember { mutableStateOf(true) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinRadio(selected = single, onClick = { single = !single }, interaction = CabinInteraction.VehicleQuick, label = "Single radio")
            CabinRadioGroup(listOf("Kilometers", "Miles"), unit, { unit = it }, CabinInteraction.VehicleQuick, label = { it })
        }
    },
    KitSpecimen("CabinMultiPositionSelector", views = ::multiPositionViews) {
        var level by remember { mutableIntStateOf(2) }
        CabinMultiPositionSelector(level, FanLevels.lastIndex, { level = it }, CabinInteraction.HvacQuick, levelLabel = { FanLevels[it] })
    },
    KitSpecimen("CabinActionSlot", views = ::actionSlotViews) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(160.dp)) {
                CabinActionSlot(CabinSlotAction(CabinIcons.Lights, "Lights"), onClick = {}, onEdit = {}, interaction = CabinInteraction.VehicleQuick)
            }
            Box(Modifier.size(160.dp)) {
                CabinActionSlot(null, onClick = {}, onEdit = {}, interaction = CabinInteraction.VehicleQuick)
            }
            Box(Modifier.size(160.dp)) {
                CabinActionSlot(CabinSlotAction(CabinIcons.Camera, "Camera"), onClick = {}, onEdit = {}, interaction = CabinInteraction.VehicleQuick, editing = true)
            }
        }
    },
    KitSpecimen("CabinMenu", width = KitSpecimenSize.Narrow, views = ::menuViews) {
        // A menu is a popup: the frame shows its anchor, the browser opens it.
        var open by remember { mutableStateOf(false) }
        Box {
            CabinButton(onClick = { open = true }, interaction = CabinInteraction.NavigateSimple) { CabinLabel("Sort by") }
            CabinMenu(
                expanded = open,
                onDismissRequest = { open = false },
                items = listOf("Nearest", "Fastest", "Cheapest").map { CabinMenuItem(it, onClick = { open = false }) },
                interaction = CabinInteraction.FilterOrSort,
            )
        }
    },
)

private fun buttonViews(c: Context): View = c.kitRow(
    *ViewsButtonStyle.entries.map { style ->
        CabinButtonView(c).apply {
            text = style.name
            this.style = style
            interaction = CabinInteraction.NavigateSimple
        }
    }.toTypedArray(),
)

private fun iconButtonViews(c: Context): View {
    fun icon(res: Int, label: String, interaction: CabinInteraction, style: ViewsButtonStyle = ViewsButtonStyle.Tonal) =
        CabinIconButtonView(c).apply {
            setIcon(res, label)
            this.interaction = interaction
            this.style = style
        }
    return c.kitRow(
        icon(ViewsR.drawable.cabin_ic_home, "Home", CabinInteraction.NavigateSimple, ViewsButtonStyle.Filled),
        icon(ViewsR.drawable.cabin_ic_phone, "Phone", CabinInteraction.NavigateSimple),
        icon(ViewsR.drawable.cabin_ic_settings, "Settings", CabinInteraction.OpenComplexApp),
    )
}

private fun toggleViews(c: Context): View {
    fun toggle(label: String, on: Boolean) = CabinToggleButtonView(c).apply {
        text = label
        checked = on
        interaction = CabinInteraction.VehicleQuick
        setOnCheckedChangeListener { checked = it }
    }
    return c.kitRow(toggle("Locked", true), toggle("Defrost", false))
}

private fun segmentedViews(c: Context): View = CabinSegmentedControlView(c).apply {
    fun bindAt(index: Int) {
        bind(Modes, index, onSelect = { bindAt(it) }, interaction = CabinInteraction.VehicleQuick)
    }
    bindAt(1)
}

private fun holdViews(c: Context): View = CabinHoldToConfirmButtonView(c).apply {
    bind("Hold to open trunk", onConfirm = {}, interaction = CabinInteraction.VehicleAdjust)
}

private fun switchViews(c: Context): View = c.kitRow(
    CabinSwitchView(c).apply {
        checked = true
        interaction = CabinInteraction.VehicleQuick
        contentDescription = "Wi-Fi"
        setOnCheckedChangeListener { checked = it }
    },
)

private fun checkboxViews(c: Context): View {
    fun box(label: String, on: Boolean) = CabinCheckboxView(c).apply {
        this.label = label
        checked = on
        interaction = CabinInteraction.VehicleQuick
        setOnCheckedChangeListener { checked = it }
    }
    return c.kitColumn(box("Avoid tolls", true), box("Avoid ferries", false), gapDp = 8)
}

private fun radioViews(c: Context): View {
    val single = CabinRadioView(c).apply {
        label = "Single radio"
        checked = true
        interaction = CabinInteraction.VehicleQuick
        setOnSelectListener { checked = !checked }
    }
    val group = CabinRadioGroupView(c).apply {
        fun bindAt(index: Int) {
            bind(listOf("Kilometers", "Miles"), index, onSelect = { bindAt(it) }, interaction = CabinInteraction.VehicleQuick)
        }
        bindAt(0)
    }
    return c.kitColumn(single, group)
}

private fun multiPositionViews(c: Context): View = CabinMultiPositionSelectorView(c).apply {
    fun bindAt(level: Int) {
        bind(level, FanLevels.lastIndex, onLevelChange = { bindAt(it) }, interaction = CabinInteraction.HvacQuick, levelLabel = { FanLevels[it] })
    }
    bindAt(2)
}

private fun actionSlotViews(c: Context): View {
    fun slot(action: CabinActionSlotView.Action?, editing: Boolean = false) = c.sized(
        CabinActionSlotView(c).apply {
            bind(action, onClick = {}, onEdit = {}, interaction = CabinInteraction.VehicleQuick, editing = editing)
        },
        widthDp = 160,
        heightDp = 160,
    )
    return c.kitRow(
        slot(CabinActionSlotView.Action(ViewsR.drawable.cabin_ic_lights, "Lights")),
        slot(null),
        slot(CabinActionSlotView.Action(ViewsR.drawable.cabin_ic_camera, "Camera"), editing = true),
    )
}

private fun menuViews(c: Context): View = CabinMenuView(c).apply {
    bind(listOf("Nearest", "Fastest", "Cheapest").map { CabinMenuView.Item(it, onClick = {}) }, CabinInteraction.FilterOrSort)
}
