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
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinDropDownPreference
import dev.decoupled.cabin.compose.kit.CabinEditTextPreference
import dev.decoupled.cabin.compose.kit.CabinEntityHeader
import dev.decoupled.cabin.compose.kit.CabinFooterPreference
import dev.decoupled.cabin.compose.kit.CabinIconButton
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinListPreference
import dev.decoupled.cabin.compose.kit.CabinMultiSelectListPreference
import dev.decoupled.cabin.compose.kit.CabinPreference
import dev.decoupled.cabin.compose.kit.CabinPreferenceCategory
import dev.decoupled.cabin.compose.kit.CabinPreferenceSecondary
import dev.decoupled.cabin.compose.kit.CabinPrimarySwitchPreference
import dev.decoupled.cabin.compose.kit.CabinProfileAvatar
import dev.decoupled.cabin.compose.kit.CabinRadioPreference
import dev.decoupled.cabin.compose.kit.CabinSeekBarPreference
import dev.decoupled.cabin.compose.kit.CabinSettingsScaffold
import dev.decoupled.cabin.compose.kit.CabinSettingsSearch
import dev.decoupled.cabin.compose.kit.CabinSwitchPreference
import dev.decoupled.cabin.compose.kit.CabinTwoActionPreference
import dev.decoupled.cabin.compose.kit.CabinUnitsSettings
import dev.decoupled.cabin.foundation.kit.CabinSettingsPage
import dev.decoupled.cabin.foundation.kit.CabinSettingsSearchResult
import dev.decoupled.cabin.foundation.kit.CabinUnitOption
import dev.decoupled.cabin.foundation.kit.CabinUnitProperty
import dev.decoupled.cabin.foundation.kit.CabinUnitSetting
import dev.decoupled.cabin.foundation.user.CabinProfile
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.kit.CabinDropDownPreferenceView
import dev.decoupled.cabin.views.kit.CabinEditTextPreferenceView
import dev.decoupled.cabin.views.kit.CabinEntityHeaderView
import dev.decoupled.cabin.views.kit.CabinFooterPreferenceView
import dev.decoupled.cabin.views.kit.CabinIconButtonView
import dev.decoupled.cabin.views.kit.CabinListPreferenceView
import dev.decoupled.cabin.views.kit.CabinMultiSelectListPreferenceView
import dev.decoupled.cabin.views.kit.CabinPreferenceCategoryView
import dev.decoupled.cabin.views.kit.CabinPreferenceView
import dev.decoupled.cabin.views.kit.CabinPrimarySwitchPreferenceView
import dev.decoupled.cabin.views.kit.CabinProfileAvatarView
import dev.decoupled.cabin.views.kit.CabinRadioPreferenceView
import dev.decoupled.cabin.views.kit.CabinSeekBarPreferenceView
import dev.decoupled.cabin.views.kit.CabinSettingsScaffoldView
import dev.decoupled.cabin.views.kit.CabinSwitchPreferenceView
import dev.decoupled.cabin.views.kit.CabinTwoActionPreferenceView

private val Settings = CabinInteraction.StatusDeepLinkSettings
private val Languages = listOf("English", "Deutsch", "Français")
private val Alerts = listOf("Speed camera", "Traffic", "Weather")
private val Themes = listOf("Automatic", "Day", "Night")
private val Pages = listOf(
    CabinSettingsPage("display", "Display", "Brightness, theme"),
    CabinSettingsPage("sound", "Sound", "Volume, tones"),
    CabinSettingsPage("connectivity", "Connectivity", "Wi-Fi, Bluetooth"),
    CabinSettingsPage("system", "System", "Language, units, updates"),
)
private val Device = CabinProfile("pixel", "Alex's Pixel")
private const val ScaffoldHeight = 480

/** Specimens for the "Settings" catalog section. */
internal fun settingsSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinPreference family", width = KitSpecimenSize.Wide, views = ::preferenceViews) {
        var wifi by remember { mutableStateOf(true) }
        var bluetooth by remember { mutableStateOf(true) }
        var night by remember { mutableStateOf(false) }
        var language by remember { mutableIntStateOf(0) }
        var alerts by remember { mutableStateOf(setOf(0, 1)) }
        var theme by remember { mutableIntStateOf(0) }
        var name by remember { mutableStateOf("Cabin") }
        var brightness by remember { mutableFloatStateOf(0.6f) }
        var shared by remember { mutableStateOf(false) }
        Column {
            CabinPrimarySwitchPreference("Wi-Fi", wifi, { wifi = it }, Settings)
            CabinPreferenceCategory("Display")
            CabinPreference("About this car", summary = "Software 2.4.1", icon = CabinIcons.Info, onClick = {}, interaction = Settings)
            CabinPreference("Storage", value = "41 GB free")
            CabinSwitchPreference("Bluetooth", bluetooth, { bluetooth = it }, Settings, summary = "Visible to nearby devices", icon = CabinIcons.Bluetooth)
            CabinRadioPreference("Night display", night, { night = !night }, Settings, summary = "Warmer colors after sunset")
            CabinListPreference("Language", Languages, language, { language = it }, Settings)
            CabinMultiSelectListPreference("Alerts", Alerts, alerts, { alerts = it }, Settings)
            CabinDropDownPreference("Theme", Themes, theme, { theme = it }, Settings)
            CabinEditTextPreference("Car name", name, { name = it }, Settings, maxLength = 24)
            CabinSeekBarPreference("Brightness", brightness, { brightness = it }, Settings, icon = CabinIcons.Sun, valueText = "${(brightness * 100).toInt()}%")
            CabinTwoActionPreference(
                "Alex's Pixel",
                CabinPreferenceSecondary.Switch(shared, { shared = it }, "Share contacts"),
                Settings,
                summary = "Connected",
                icon = CabinIcons.Phone,
                onClick = {},
            )
            CabinFooterPreference("Changes apply to this profile only.")
        }
    },
    KitSpecimen("CabinSettingsScaffold", width = KitSpecimenSize.Full, height = ScaffoldHeight.dp, views = ::settingsScaffoldViews) {
        var selected by remember { mutableStateOf("display") }
        var brightness by remember { mutableFloatStateOf(0.6f) }
        CabinSettingsScaffold(
            title = "Settings",
            pages = Pages,
            selectedId = selected,
            onSelect = { selected = it },
            onBack = {},
        ) {
            Column {
                CabinSeekBarPreference("Brightness", brightness, { brightness = it }, Settings, icon = CabinIcons.Sun)
                CabinPreference("Theme", value = "Automatic", onClick = {}, interaction = Settings)
            }
        }
    },
    KitSpecimen("CabinSettingsSearch", height = 420.dp, views = null) {
        var query by remember { mutableStateOf("blue") }
        val all = listOf(
            CabinSettingsSearchResult("bt", "Bluetooth", listOf("Connectivity")),
            CabinSettingsSearchResult("bt-name", "Bluetooth name", listOf("Connectivity", "Bluetooth")),
            CabinSettingsSearchResult("blue-light", "Blue light filter", listOf("Display")),
        )
        CabinSettingsSearch(
            query,
            { query = it },
            all.filter { query.isNotBlank() && it.title.contains(query, ignoreCase = true) },
            onOpen = {},
            onVoiceRequest = {},
        )
    },
    KitSpecimen("CabinEntityHeader", views = ::entityHeaderViews) {
        CabinEntityHeader(
            "Alex's Pixel",
            subtitle = "Connected · 82% battery",
            leading = { CabinProfileAvatar(Device) },
            actions = { CabinIconButton(CabinIcons.Settings, "Device settings", onClick = {}, interaction = CabinInteraction.NavigateSimple) },
        )
    },
    KitSpecimen("CabinUnitsSettings", views = null) {
        var units by remember {
            mutableStateOf(
                listOf(
                    CabinUnitSetting(CabinUnitProperty.Distance, listOf(CabinUnitOption("km", "Kilometers"), CabinUnitOption("mi", "Miles")), "km"),
                    CabinUnitSetting(CabinUnitProperty.Temperature, listOf(CabinUnitOption("c", "°C"), CabinUnitOption("f", "°F")), "c"),
                    CabinUnitSetting(CabinUnitProperty.TirePressure, listOf(CabinUnitOption("bar", "bar"), CabinUnitOption("psi", "psi"), CabinUnitOption("kpa", "kPa")), "bar"),
                ),
            )
        }
        CabinUnitsSettings(units, onSelect = { property, id ->
            units = units.map { if (it.property == property) it.copy(selectedId = id) else it }
        })
    },
)

private fun preferenceViews(c: Context): View {
    val primary = CabinPrimarySwitchPreferenceView(c)
    val plain = CabinPreferenceView(c).apply {
        bind("About this car", summary = "Software 2.4.1", icon = ViewsR.drawable.cabin_ic_info, onClick = {}, interaction = Settings)
    }
    val storage = CabinPreferenceView(c).apply { bind("Storage", value = "41 GB free") }
    val switch = CabinSwitchPreferenceView(c)
    val radio = CabinRadioPreferenceView(c)
    val list = CabinListPreferenceView(c)
    val multi = CabinMultiSelectListPreferenceView(c)
    val dropDown = CabinDropDownPreferenceView(c)
    val edit = CabinEditTextPreferenceView(c)
    val seek = CabinSeekBarPreferenceView(c)
    val twoAction = CabinTwoActionPreferenceView(c)

    fun bindPrimary(on: Boolean) {
        primary.bind("Wi-Fi", on, { bindPrimary(it) }, Settings)
    }
    fun bindSwitch(on: Boolean) {
        switch.bind("Bluetooth", on, { bindSwitch(it) }, Settings, summary = "Visible to nearby devices", icon = ViewsR.drawable.cabin_ic_bluetooth)
    }
    fun bindRadio(on: Boolean) {
        radio.bind("Night display", on, { bindRadio(!on) }, Settings, summary = "Warmer colors after sunset")
    }
    fun bindList(index: Int) {
        list.bind("Language", Languages, index, { bindList(it) }, Settings)
    }
    fun bindMulti(selected: Set<Int>) {
        multi.bind("Alerts", Alerts, selected, { bindMulti(it) }, Settings)
    }
    fun bindDropDown(index: Int) {
        dropDown.bind("Theme", Themes, index, { bindDropDown(it) }, Settings)
    }
    fun bindEdit(value: String) {
        edit.bind("Car name", value, { bindEdit(it) }, Settings, maxLength = 24)
    }
    fun bindSeek(value: Float) {
        seek.bind("Brightness", value, { bindSeek(it) }, Settings, icon = ViewsR.drawable.cabin_ic_sun, valueText = "${(value * 100).toInt()}%")
    }
    fun bindTwoAction(on: Boolean) {
        twoAction.bind(
            "Alex's Pixel",
            CabinTwoActionPreferenceView.Secondary.Switch(on, { bindTwoAction(it) }, "Share contacts"),
            Settings,
            summary = "Connected",
            icon = ViewsR.drawable.cabin_ic_phone,
            onClick = {},
        )
    }
    bindPrimary(true)
    bindSwitch(true)
    bindRadio(false)
    bindList(0)
    bindMulti(setOf(0, 1))
    bindDropDown(0)
    bindEdit("Cabin")
    bindSeek(0.6f)
    bindTwoAction(false)
    val category = CabinPreferenceCategoryView(c).apply { title = "Display" }
    val footer = CabinFooterPreferenceView(c).apply { bind("Changes apply to this profile only.") }
    return c.kitColumn(primary, category, plain, storage, switch, radio, list, multi, dropDown, edit, seek, twoAction, footer, gapDp = 0)
}

private fun settingsScaffoldViews(c: Context): View = CabinSettingsScaffoldView(c).apply {
    fun bindTo(id: String) {
        bind(Pages, id, onSelect = { bindTo(it) })
        detailSlot.removeAllViews()
        val seek = CabinSeekBarPreferenceView(c)
        fun bindSeek(value: Float) {
            seek.bind("Brightness", value, { bindSeek(it) }, Settings, icon = ViewsR.drawable.cabin_ic_sun)
        }
        bindSeek(0.6f)
        detailSlot.addView(
            c.kitColumn(
                seek,
                CabinPreferenceView(c).apply { bind("Theme", value = "Automatic", onClick = {}, interaction = Settings) },
                gapDp = 0,
            ),
        )
    }
    bindTo("display")
}

private fun entityHeaderViews(c: Context): View = CabinEntityHeaderView(c).apply {
    bind("Alex's Pixel", "Connected · 82% battery")
    leadingSlot.addView(CabinProfileAvatarView(c).apply { bind(Device) })
    actionsSlot.addView(
        CabinIconButtonView(c).apply {
            setIcon(ViewsR.drawable.cabin_ic_settings, "Device settings")
            interaction = CabinInteraction.NavigateSimple
        },
    )
}
