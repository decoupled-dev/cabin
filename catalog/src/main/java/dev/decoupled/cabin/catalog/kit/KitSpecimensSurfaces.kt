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
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compose.kit.CabinAlphaJump
import dev.decoupled.cabin.compose.kit.CabinAppBar
import dev.decoupled.cabin.compose.kit.CabinAppBarAction
import dev.decoupled.cabin.compose.kit.CabinAppBarNav
import dev.decoupled.cabin.compose.kit.CabinBackButton
import dev.decoupled.cabin.compose.kit.CabinBackdrop
import dev.decoupled.cabin.compose.kit.CabinButton
import dev.decoupled.cabin.compose.kit.CabinButtonStyle
import dev.decoupled.cabin.compose.kit.CabinCard
import dev.decoupled.cabin.compose.kit.CabinDivider
import dev.decoupled.cabin.compose.kit.CabinExpandableSection
import dev.decoupled.cabin.compose.kit.CabinFocusArea
import dev.decoupled.cabin.compose.kit.CabinGrid
import dev.decoupled.cabin.compose.kit.CabinGridCell
import dev.decoupled.cabin.compose.kit.CabinIconButton
import dev.decoupled.cabin.compose.kit.CabinIcons
import dev.decoupled.cabin.compose.kit.CabinKeyValueRow
import dev.decoupled.cabin.compose.kit.CabinListHeader
import dev.decoupled.cabin.compose.kit.CabinListItem
import dev.decoupled.cabin.compose.kit.CabinListItemTrailing
import dev.decoupled.cabin.compose.kit.CabinNavigationRail
import dev.decoupled.cabin.compose.kit.CabinPageIndicator
import dev.decoupled.cabin.compose.kit.CabinPagedList
import dev.decoupled.cabin.compose.kit.CabinPager
import dev.decoupled.cabin.compose.kit.CabinPanel
import dev.decoupled.cabin.compose.kit.CabinRailItem
import dev.decoupled.cabin.compose.kit.CabinScrim
import dev.decoupled.cabin.compose.kit.CabinSectionHeader
import dev.decoupled.cabin.compose.kit.CabinSheet
import dev.decoupled.cabin.compose.kit.CabinSurface
import dev.decoupled.cabin.compose.kit.CabinTabs
import dev.decoupled.cabin.compose.layout.CabinAdaptiveScaffold
import dev.decoupled.cabin.compose.layout.CabinSizeClassSwitcher
import dev.decoupled.cabin.compose.layout.cabinScaffoldKindFor
import dev.decoupled.cabin.foundation.CabinWindowSizeClass
import dev.decoupled.cabin.foundation.kit.cabinAlphaBuckets
import dev.decoupled.cabin.views.R as ViewsR
import dev.decoupled.cabin.views.kit.CabinAlphaJumpView
import dev.decoupled.cabin.views.kit.CabinAppBarView
import dev.decoupled.cabin.views.kit.CabinBackButtonView
import dev.decoupled.cabin.views.kit.CabinCardView
import dev.decoupled.cabin.views.kit.CabinDividerView
import dev.decoupled.cabin.views.kit.CabinFocusAreaView
import dev.decoupled.cabin.views.kit.CabinGridCellView
import dev.decoupled.cabin.views.kit.CabinGridView
import dev.decoupled.cabin.views.kit.CabinIconButtonView
import dev.decoupled.cabin.views.kit.CabinKeyValueRowView
import dev.decoupled.cabin.views.kit.CabinListItemView
import dev.decoupled.cabin.views.kit.CabinPagedListView
import dev.decoupled.cabin.views.kit.CabinPanelView
import dev.decoupled.cabin.views.kit.CabinScrimView
import dev.decoupled.cabin.views.kit.CabinSectionHeaderView
import dev.decoupled.cabin.views.kit.CabinSheetView
import dev.decoupled.cabin.views.kit.CabinTabsView

private val Trip = listOf("Range" to "312 km", "Trip" to "48.6 km", "Average" to "16.2 kWh/100 km")
private val Contacts = listOf(
    "Alex Chen", "Amira Haddad", "Ben Ortiz", "Carla Diaz", "Chen Wei", "Dana Kim",
    "Elena Rossi", "Farid Nasser", "Grace Lee", "Hana Sato", "Ivan Petrov", "Jonas Berg",
)
private val MediaTabs = listOf("Playing", "Library", "Radio")
private val Shortcuts = listOf(
    Triple("Navigation", CabinIcons.Navigation, ViewsR.drawable.cabin_ic_navigation),
    Triple("Music", CabinIcons.Music, ViewsR.drawable.cabin_ic_music),
    Triple("Phone", CabinIcons.Phone, ViewsR.drawable.cabin_ic_phone),
    Triple("Climate", CabinIcons.Fan, ViewsR.drawable.cabin_ic_fan),
    Triple("Camera", CabinIcons.Camera, ViewsR.drawable.cabin_ic_camera),
    Triple("Settings", CabinIcons.Settings, ViewsR.drawable.cabin_ic_settings),
)

@androidx.compose.runtime.Composable
private fun TripRows() {
    Trip.forEach { (k, v) -> CabinKeyValueRow(k, v) }
}

/** Specimens for the "Surfaces and layout" catalog section. */
internal fun surfaceSpecimens(): List<KitSpecimen> = listOf(
    KitSpecimen("CabinBackdrop", width = KitSpecimenSize.Wide, height = 280.dp) {
        CabinBackdrop(Modifier.fillMaxSize()) {
            CabinPanel(Modifier.padding(24.dp).width(440.dp)) { TripRows() }
        }
    },
    KitSpecimen("CabinPanel", views = ::panelViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinPanel { TripRows() }
            // CabinSurface is the panel's bare base: shape, color and edge, no padding.
            CabinSurface(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(16.dp)) { CabinKeyValueRow("Outside", "4°") }
            }
        }
    },
    KitSpecimen("CabinCard", width = KitSpecimenSize.Full, views = ::cardViews) {
        var selected by remember { mutableIntStateOf(2) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinCard(Modifier.width(320.dp)) { CabinKeyValueRow("Range", "312 km") }
            CabinCard(Modifier.width(320.dp), onClick = { selected = 1 }, interaction = CabinInteraction.NavigateSimple, selected = selected == 1) {
                CabinKeyValueRow("Charge", "78%")
            }
            CabinCard(Modifier.width(320.dp), onClick = { selected = 2 }, interaction = CabinInteraction.NavigateSimple, selected = selected == 2) {
                CabinKeyValueRow("Tires", "2.4 bar")
            }
        }
    },
    KitSpecimen("CabinDivider", views = ::dividerViews) {
        Column {
            CabinKeyValueRow("Range", "312 km")
            CabinDivider()
            CabinKeyValueRow("Trip", "48.6 km")
            CabinDivider(inset = 24.dp)
            CabinKeyValueRow("Average", "16.2 kWh/100 km")
        }
    },
    KitSpecimen("CabinSectionHeader", views = ::sectionHeaderViews) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSectionHeader("Favorites")
            CabinSectionHeader("Recent") {
                CabinButton(onClick = {}, interaction = CabinInteraction.NavigateSimple, style = CabinButtonStyle.Plain) { Text("Clear") }
            }
        }
    },
    KitSpecimen("CabinScrim", height = 240.dp, views = ::scrimViews) {
        Box(Modifier.fillMaxSize()) {
            CabinPanel(Modifier.fillMaxSize()) { TripRows() }
            CabinScrim(visible = true, onDismiss = {})
        }
    },
    KitSpecimen("CabinSheet", width = KitSpecimenSize.Wide, height = 420.dp, views = ::sheetViews) {
        // Shown open; the scrim dims what is under the sheet.
        Box(Modifier.fillMaxSize()) {
            CabinPanel(Modifier.fillMaxSize()) { TripRows() }
            CabinSheet(visible = true, onDismissRequest = {}, width = 360.dp) {
                CabinListItem("Sort by distance", CabinListItemTrailing.Radio(true), onClick = {}, interaction = CabinInteraction.NavigateSimple)
                CabinListItem("Sort by name", CabinListItemTrailing.Radio(false), onClick = {}, interaction = CabinInteraction.NavigateSimple)
            }
        }
    },
    KitSpecimen("CabinExpandableSection") {
        var trip by remember { mutableStateOf(true) }
        var service by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CabinExpandableSection("Trip", trip, { trip = it }, CabinInteraction.NavigateSimple) { TripRows() }
            CabinExpandableSection("Service", service, { service = it }, CabinInteraction.NavigateSimple) {
                CabinKeyValueRow("Next service", "8,400 km")
            }
        }
    },
    KitSpecimen("CabinAdaptiveScaffold", width = KitSpecimenSize.Full, height = 520.dp) {
        var sizeClass by remember { mutableStateOf(CabinWindowSizeClass.StandardLandscape) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinSizeClassSwitcher(sizeClass, { sizeClass = it })
            CabinAdaptiveScaffold(
                kind = cabinScaffoldKindFor(sizeClass),
                modifier = Modifier.weight(1f),
                primary = { CabinPanel(Modifier.fillMaxSize()) { CabinListHeader("Contacts"); CabinListItem(Contacts[0], CabinListItemTrailing.Chevron) } },
                secondary = { CabinPanel(Modifier.fillMaxSize()) { TripRows() } },
                tertiary = { CabinPanel(Modifier.fillMaxSize()) { CabinKeyValueRow("Outside", "4°") } },
            )
        }
    },
    KitSpecimen("CabinPagedList", width = KitSpecimenSize.Wide, height = 400.dp, views = ::pagedListViews) {
        val buckets = remember { cabinAlphaBuckets(Contacts) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinPagedList(Contacts.size, Modifier.weight(1f).fillMaxHeight()) { i ->
                CabinListItem(Contacts[i], CabinListItemTrailing.None, leadingIcon = CabinIcons.Person, onClick = {}, interaction = CabinInteraction.NavigateSimple)
            }
            CabinAlphaJump(buckets, onJump = {}, modifier = Modifier.width(AlphaJumpWidth.dp), columns = AlphaJumpColumns)
        }
    },
    KitSpecimen("CabinListItem", views = ::listItemViews) {
        var wifi by remember { mutableStateOf(true) }
        Column {
            CabinListHeader("Connections")
            CabinListItem("Bluetooth", CabinListItemTrailing.Chevron, supporting = "Pixel 9 connected", leadingIcon = CabinIcons.Bluetooth, onClick = {}, interaction = CabinInteraction.NavigateSimple)
            CabinListItem("Wi-Fi", CabinListItemTrailing.Switch(wifi) { wifi = it }, leadingIcon = CabinIcons.Wifi, onClick = { wifi = !wifi }, interaction = CabinInteraction.NavigateSimple)
            CabinListItem("Software", CabinListItemTrailing.Text("2.4.1"), leadingIcon = CabinIcons.Info)
            CabinListItem("Driver profile", CabinListItemTrailing.Chevron, leadingIcon = CabinIcons.Person, onClick = {}, interaction = CabinInteraction.NavigateSimple, selected = true)
        }
    },
    KitSpecimen("CabinGrid", width = KitSpecimenSize.Wide, views = ::gridViews) {
        CabinGrid(Shortcuts.size, columns = 3) { i ->
            val (label, icon, _) = Shortcuts[i]
            CabinGridCell(label, icon, onClick = {}, interaction = CabinInteraction.NavigateSimple)
        }
    },
    KitSpecimen("CabinKeyValueRow", views = ::keyValueViews) {
        Column { TripRows() }
    },
    KitSpecimen("CabinAppBar", width = KitSpecimenSize.Wide, views = ::appBarViews) {
        var tab by remember { mutableIntStateOf(0) }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinAppBar(
                "Bluetooth",
                navigation = CabinAppBarNav.Back {},
                actions = listOf(CabinAppBarAction(CabinIcons.Settings, "Settings", {}, CabinInteraction.NavigateSimple)),
                progress = 0.4f,
            )
            CabinAppBar("Media", tabs = { CabinTabs(MediaTabs, tab, { tab = it }, CabinInteraction.NavigateSimple) })
        }
    },
    KitSpecimen("CabinTabs", views = ::tabsViews) {
        var tab by remember { mutableIntStateOf(0) }
        CabinTabs(MediaTabs, tab, { tab = it }, CabinInteraction.NavigateSimple)
    },
    KitSpecimen("CabinBackButton", width = KitSpecimenSize.Narrow, views = ::backButtonViews) {
        CabinBackButton(onBack = {})
    },
    KitSpecimen("CabinPager and CabinPageIndicator", height = 280.dp) {
        val pager = rememberPagerState { Trip.size }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CabinPager(pager, Modifier.weight(1f)) { page ->
                CabinPanel(Modifier.fillMaxSize()) { CabinKeyValueRow(Trip[page].first, Trip[page].second) }
            }
            CabinPageIndicator(Trip.size, pager.currentPage, Modifier.fillMaxWidth())
        }
    },
    KitSpecimen("CabinNavigationRail", width = KitSpecimenSize.Narrow, height = 480.dp) {
        var selected by remember { mutableIntStateOf(0) }
        CabinNavigationRail(
            Shortcuts.take(4).map { (label, icon, _) -> CabinRailItem(icon, label) },
            selected,
            { selected = it },
            CabinInteraction.NavigateSimple,
        )
    },
    KitSpecimen("CabinFocusArea", views = ::focusAreaViews) {
        CabinFocusArea {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CabinIconButton(CabinIcons.Previous, "Previous", onClick = {}, interaction = CabinInteraction.MediaTransport)
                CabinIconButton(CabinIcons.Pause, "Pause", onClick = {}, interaction = CabinInteraction.MediaTransport, style = CabinButtonStyle.Filled)
                CabinIconButton(CabinIcons.Next, "Next", onClick = {}, interaction = CabinInteraction.MediaTransport)
            }
        }
    },
)

private fun Context.tripRows(): Array<View> = Trip.map { (k, v) -> CabinKeyValueRowView(this).apply { bind(k, v) } }.toTypedArray()

private fun panelViews(c: Context): View = CabinPanelView(c).apply { c.tripRows().forEach { addView(it) } }

private fun cardViews(c: Context): View {
    val cards = mutableListOf<CabinCardView>()
    fun select(index: Int) {
        cards.forEachIndexed { i, card -> if (i > 0) card.bind(onClick = { select(i) }, interaction = CabinInteraction.NavigateSimple, selected = i == index) }
    }
    listOf("Range" to "312 km", "Charge" to "78%", "Tires" to "2.4 bar").forEach { (k, v) ->
        cards += c.sized(CabinCardView(c).apply { addView(CabinKeyValueRowView(c).apply { bind(k, v) }) }, widthDp = 320)
    }
    cards[0].bind(onClick = null)
    select(2)
    return c.kitRow(*cards.toTypedArray())
}

private fun dividerViews(c: Context): View {
    val rows = c.tripRows()
    return c.kitColumn(rows[0], CabinDividerView(c), rows[1], CabinDividerView(c).apply { insetDp = 24f }, rows[2], gapDp = 0)
}

private fun sectionHeaderViews(c: Context): View = c.kitColumn(
    CabinSectionHeaderView(c).apply { title = "Favorites" },
    CabinSectionHeaderView(c).apply {
        title = "Recent"
        setAction("Clear", onClick = {}, interaction = CabinInteraction.NavigateSimple)
    },
)

private fun scrimViews(c: Context): View = FrameLayout(c).apply {
    addView(CabinPanelView(c).apply { c.tripRows().forEach { addView(it) } }, FrameLayout.LayoutParams(MATCH, MATCH))
    addView(CabinScrimView(c).apply { setOnDismissListener {}; setShown(true) }, FrameLayout.LayoutParams(MATCH, MATCH))
}

private fun sheetViews(c: Context): View = FrameLayout(c).apply {
    addView(CabinPanelView(c).apply { c.tripRows().forEach { addView(it) } }, FrameLayout.LayoutParams(MATCH, MATCH))
    val sheet = CabinSheetView(c).apply {
        sheetWidthDp = 360f
        val byDistance = CabinListItemView(c)
        val byName = CabinListItemView(c)
        fun bindAt(distance: Boolean) {
            byDistance.bind("Sort by distance", CabinListItemView.Trailing.Radio(distance), onClick = { bindAt(true) }, interaction = CabinInteraction.NavigateSimple)
            byName.bind("Sort by name", CabinListItemView.Trailing.Radio(!distance), onClick = { bindAt(false) }, interaction = CabinInteraction.NavigateSimple)
        }
        bindAt(true)
        panel.addView(byDistance)
        panel.addView(byName)
        setOnDismissListener {}
        setShown(true)
    }
    addView(sheet, FrameLayout.LayoutParams(MATCH, MATCH))
}

private fun pagedListViews(c: Context): View {
    val list = CabinPagedListView(c).apply {
        adapter = object : BaseAdapter() {
            override fun getCount() = Contacts.size
            override fun getItem(position: Int) = Contacts[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View =
                ((convertView as? CabinListItemView) ?: CabinListItemView(c)).apply {
                    bind(Contacts[position], leadingIcon = ViewsR.drawable.cabin_ic_person, onClick = {}, interaction = CabinInteraction.NavigateSimple)
                }
        }
        layoutParams = LinearLayout.LayoutParams(0, MATCH, 1f)
    }
    val jump = CabinAlphaJumpView(c).apply { bind(cabinAlphaBuckets(Contacts), onJump = { list.jumpTo(it) }, columns = AlphaJumpColumns) }
    return c.kitRow(list, c.sized(jump, widthDp = AlphaJumpWidth))
}

private fun listItemViews(c: Context): View {
    val wifi = CabinListItemView(c)
    fun bindWifi(on: Boolean) {
        wifi.bind("Wi-Fi", CabinListItemView.Trailing.Switch(on) { bindWifi(it) }, leadingIcon = ViewsR.drawable.cabin_ic_wifi, onClick = { bindWifi(!on) }, interaction = CabinInteraction.NavigateSimple)
    }
    bindWifi(true)
    // Views has no list header twin; the section header stands in.
    return c.kitColumn(
        CabinSectionHeaderView(c).apply { title = "Connections" },
        CabinListItemView(c).apply {
            bind("Bluetooth", CabinListItemView.Trailing.Chevron, supporting = "Pixel 9 connected", leadingIcon = ViewsR.drawable.cabin_ic_bluetooth, onClick = {}, interaction = CabinInteraction.NavigateSimple)
        },
        wifi,
        CabinListItemView(c).apply { bind("Software", CabinListItemView.Trailing.Text("2.4.1"), leadingIcon = ViewsR.drawable.cabin_ic_info) },
        CabinListItemView(c).apply {
            bind("Driver profile", CabinListItemView.Trailing.Chevron, leadingIcon = ViewsR.drawable.cabin_ic_person, onClick = {}, interaction = CabinInteraction.NavigateSimple, selected = true)
        },
        gapDp = 0,
    )
}

private fun gridViews(c: Context): View = CabinGridView(c).apply {
    bind(Shortcuts.size, columns = 3) { i ->
        val (label, _, icon) = Shortcuts[i]
        CabinGridCellView(c).apply { bind(label, icon, onClick = {}, interaction = CabinInteraction.NavigateSimple) }
    }
}

private fun keyValueViews(c: Context): View = c.kitColumn(*c.tripRows(), gapDp = 0)

private fun appBarViews(c: Context): View {
    val detail = CabinAppBarView(c).apply {
        title = "Bluetooth"
        setNavigation(CabinAppBarView.Nav.Back {})
        setActions(listOf(CabinAppBarView.Action(ViewsR.drawable.cabin_ic_settings, "Settings", {}, CabinInteraction.NavigateSimple)))
        setProgress(0.4f)
    }
    val media = CabinAppBarView(c).apply {
        title = "Media"
        setTabs(tabsViews(c))
    }
    return c.kitColumn(detail, media)
}

private fun tabsViews(c: Context): View = CabinTabsView(c).apply {
    fun bindAt(index: Int) {
        bind(MediaTabs, index, onSelect = { bindAt(it) }, interaction = CabinInteraction.NavigateSimple)
    }
    bindAt(0)
}

private fun backButtonViews(c: Context): View = c.kitRow(CabinBackButtonView(c).apply { setOnBackListener {} })

private fun focusAreaViews(c: Context): View = CabinFocusAreaView(c).apply {
    fun icon(res: Int, label: String, style: dev.decoupled.cabin.views.kit.CabinButtonStyle = dev.decoupled.cabin.views.kit.CabinButtonStyle.Tonal) =
        CabinIconButtonView(c).apply {
            setIcon(res, label)
            interaction = CabinInteraction.MediaTransport
            this.style = style
        }
    val row = c.kitRow(
        icon(ViewsR.drawable.cabin_ic_previous, "Previous"),
        icon(ViewsR.drawable.cabin_ic_pause, "Pause", dev.decoupled.cabin.views.kit.CabinButtonStyle.Filled),
        icon(ViewsR.drawable.cabin_ic_next, "Next"),
    ).apply { setPadding(c.px(16), c.px(16), c.px(16), c.px(16)) }
    addView(row)
}

private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
private const val AlphaJumpWidth = 280
private const val AlphaJumpColumns = 4
