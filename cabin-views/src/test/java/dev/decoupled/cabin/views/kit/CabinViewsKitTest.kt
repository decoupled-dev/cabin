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
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.FrameLayout
import dev.decoupled.cabin.compliance.CabinInteraction
import dev.decoupled.cabin.compliance.UxRestriction
import dev.decoupled.cabin.compliance.VehicleUiState
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import dev.decoupled.cabin.foundation.kit.cabinAlphaBuckets
import dev.decoupled.cabin.views.R
import dev.decoupled.cabin.views.compliance.CabinComplianceHost
import dev.decoupled.cabin.views.theme.CabinThemeResolver
import dev.decoupled.cabin.views.theme.CabinThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Views kit: gating, host lookup, list rows, paging, app bar, dialog. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CabinViewsKitTest {

    private lateinit var activity: Activity
    private lateinit var themed: Context
    private val parked = CabinComplianceHost(initialState = VehicleUiState.parked())

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        themed = CabinThemeResolver.wrap(activity, CabinThemes.ThemeCabin)
    }

    private fun <V : View> show(
        view: V,
        host: CabinComplianceHost? = null,
        width: Int = ViewGroup.LayoutParams.MATCH_PARENT,
    ): V {
        val root = FrameLayout(themed)
        if (host != null) CabinComplianceHost.install(root, host)
        root.addView(view, FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT))
        activity.setContentView(root)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
        return view
    }

    private fun dp(value: Float): Int = themed.px(value)

    // ------------------------------------------------------------ button

    @Test
    fun button_withoutHost_failsClosed() {
        var clicks = 0
        val button = show(CabinButtonView(themed)).apply {
            text = "Go"
            interaction = CabinInteraction.NavigateSimple
            setOnClickListener { clicks++ }
        }
        assertFalse(button.isEnabled)
        button.performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun button_outlineStyleIsTransparentAndGated() {
        val button = show(
            CabinButtonView(themed).apply {
                interaction = CabinInteraction.NavigateSimple
                style = CabinButtonStyle.Outline
                text = "Later"
            },
            parked,
        )
        assertTrue(button.isEnabled)
        assertEquals(KitPalette(themed).colors.onSurface, button.currentTextColor)
        assertTrue(button.height >= button.px(CabinKitDimens.touchMin))
    }

    @Test
    fun button_usesHostInstalledOnAncestor() {
        val button = show(CabinButtonView(themed).apply { interaction = CabinInteraction.NavigateSimple }, parked)
        assertTrue(button.isEnabled)
    }

    @Test
    fun button_followsHostStateChanges() {
        val host = CabinComplianceHost(initialState = VehicleUiState.parked())
        val button = show(CabinButtonView(themed).apply { interaction = CabinInteraction.OpenKeyboard }, host)
        assertTrue(button.isEnabled)
        host.updateState(VehicleUiState.moving())
        assertFalse(button.isEnabled)
        host.updateState(VehicleUiState.parked())
        assertTrue(button.isEnabled)
    }

    @Test
    fun button_explicitHostWinsOverInstalled() {
        val moving = CabinComplianceHost(initialState = VehicleUiState.moving())
        val button = CabinButtonView(themed).apply {
            interaction = CabinInteraction.OpenKeyboard
            setCompliance(moving)
        }
        show(button, parked)
        assertFalse(button.isEnabled)
    }

    @Test
    fun button_productDisabledStaysDisabledWhenAllowed() {
        val button = show(CabinButtonView(themed).apply { interaction = CabinInteraction.NavigateSimple }, parked)
        button.isEnabled = false
        assertFalse(button.isEnabled)
        button.isEnabled = true
        assertTrue(button.isEnabled)
    }

    @Test
    fun button_meetsTouchMinimum() {
        val button = show(CabinButtonView(themed).apply { interaction = CabinInteraction.NavigateSimple }, parked)
        assertTrue(button.measuredHeight >= dp(CabinKitDimens.touchMin))
        assertTrue(button.measuredWidth >= dp(CabinKitDimens.touchMin))
    }

    @Test
    fun iconButton_isSquareControlWithDescription() {
        val button = CabinIconButtonView(themed).apply {
            interaction = CabinInteraction.NavigateSimple
            setIcon(R.drawable.cabin_ic_close, "Close")
        }
        show(button, parked, width = ViewGroup.LayoutParams.WRAP_CONTENT)
        assertEquals(dp(CabinKitDimens.control), button.measuredWidth)
        assertEquals(button.measuredWidth, button.measuredHeight)
        assertEquals("Close", button.contentDescription)
        assertNotNull(button.drawable)
    }

    // ------------------------------------------------------------ back

    @Test
    fun back_systemBackRunsOnlyWhenAllowed() {
        val host = CabinComplianceHost(initialState = VehicleUiState.parked())
        var backs = 0
        val back = show(CabinBackButtonView(themed).apply { setOnBackListener { backs++ } }, host)
        assertTrue(back.dispatchSystemBack())
        host.attach(BlockAll)
        assertFalse(back.dispatchSystemBack())
        assertEquals(1, backs)
    }

    @Test
    fun back_registersSystemCallbackOnlyWhenAsked() {
        val back = show(CabinBackButtonView(themed).apply { setOnBackListener {} }, parked)
        assertFalse(back.isHandlingSystemBack)
        back.handleSystemBack = true
        assertTrue(back.isHandlingSystemBack)
        (back.parent as ViewGroup).removeView(back)
        assertFalse(back.isHandlingSystemBack)
    }

    // ------------------------------------------------------------ list item

    @Test
    fun listItem_activatingRowNeedsInteraction() {
        val row = CabinListItemView(themed)
        assertThrows(IllegalArgumentException::class.java) { row.bind("Wi-Fi", onClick = {}) }
    }

    @Test
    fun listItem_switchRowTogglesOnRowClick() {
        var value: Boolean? = null
        val row = show(CabinListItemView(themed), parked).apply {
            bind(
                "Bluetooth",
                CabinListItemView.Trailing.Switch(checked = false) { value = it },
                interaction = CabinInteraction.NavigateSimple,
            )
        }
        row.performClick()
        assertEquals(true, value)
        val info = AccessibilityNodeInfo.obtain()
        row.onInitializeAccessibilityNodeInfo(info)
        assertEquals(android.widget.Switch::class.java.name, info.className)
        assertTrue(info.isCheckable)
        assertFalse(info.isChecked)
    }

    @Test
    fun listItem_blockedRowShowsLockAndIgnoresTaps() {
        val moving = CabinComplianceHost(initialState = VehicleUiState.moving())
        var opened = 0
        val row = show(CabinListItemView(themed), moving).apply {
            bind(
                "Add network",
                CabinListItemView.Trailing.Chevron,
                onClick = { opened++ },
                interaction = CabinInteraction.OpenKeyboard,
            )
        }
        assertFalse(row.isRowEnabled)
        assertTrue(row.showsLock)
        row.performClick()
        assertEquals(0, opened)
        val info = AccessibilityNodeInfo.obtain()
        row.onInitializeAccessibilityNodeInfo(info)
        assertEquals(themed.getString(R.string.cabin_views_kit_when_parked), info.stateDescription)
    }

    @Test
    fun listItem_glanceRowIsNotClickable() {
        val row = show(CabinListItemView(themed), parked).apply {
            bind("Version", CabinListItemView.Trailing.Text("1.0"), supporting = "Build 42")
        }
        assertFalse(row.isClickable)
        assertTrue(row.measuredHeight >= dp(CabinKitDimens.listItemMin))
    }

    @Test
    fun listItem_actionUsesRowInteraction() {
        val moving = CabinComplianceHost(initialState = VehicleUiState.moving())
        var removed = 0
        val row = show(CabinListItemView(themed), moving).apply {
            bind(
                "Home",
                CabinListItemView.Trailing.Action(R.drawable.cabin_ic_close, "Remove") { removed++ },
                interaction = CabinInteraction.OpenKeyboard,
            )
        }
        val action = row.findAction()
        action.performClick()
        assertEquals(0, removed)
        assertFalse(action.isEnabled)
    }

    private fun View.findAction(): CabinIconButtonView {
        if (this is CabinIconButtonView) return this
        if (this is ViewGroup) for (i in 0 until childCount) runCatching { return getChildAt(i).findAction() }
        error("no action button")
    }

    // ------------------------------------------------------------ paged list

    private fun rows(count: Int) = object : BaseAdapter() {
        override fun getCount() = count
        override fun getItem(position: Int) = position
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            (convertView as? CabinListItemView ?: CabinListItemView(parent.context)).apply { bind("Row $position") }
    }

    @Test
    fun pagedList_contentLimitAddsHintRow() {
        val list = show(CabinPagedListView(themed), parked).apply {
            adapter = rows(30)
            contentLimit = 6
        }
        assertTrue(list.isLimited)
        assertEquals(7, list.listView.adapter.count)
        assertFalse(list.listView.adapter.isEnabled(6))
        list.contentLimit = null
        assertFalse(list.isLimited)
        assertEquals(30, list.listView.adapter.count)
    }

    @Test
    fun pagedList_engineLimitsContentUnderLimitContent() {
        val host = CabinComplianceHost(initialState = VehicleUiState.parked())
        val list = show(CabinPagedListView(themed), host).apply { adapter = rows(30) }
        assertFalse(list.isLimited)
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitContent),
            maxContentItems = 9,
        )
        host.updateState(limiting)
        assertTrue(list.isLimited)
        assertEquals(10, list.listView.adapter.count)
        // The smaller of the caller's limit and the engine's wins.
        list.contentLimit = 4
        assertEquals(5, list.listView.adapter.count)
    }

    @Test
    fun listItem_cutsTextUnderLimitStringLength() {
        val host = CabinComplianceHost(initialState = VehicleUiState.parked())
        val item = show(CabinListItemView(themed), host)
        item.bind("Bluetooth audio settings", supporting = "Connected to phone")
        assertEquals("Bluetooth audio settings", item.headlineView.text.toString())
        val limiting = VehicleUiState.restricted().copy(
            uxRestrictions = setOf(UxRestriction.LimitStringLength),
            maxStringLength = 10,
        )
        host.updateState(limiting)
        assertEquals("Bluetooth\u2026", item.headlineView.text.toString())
        host.updateState(VehicleUiState.parked())
        assertEquals("Bluetooth audio settings", item.headlineView.text.toString())
    }

    @Test
    fun alphaJump_jumpsTheListToTheLettersFirstRow() {
        val names = listOf("Adele", "Air", "Beck", "Blur", "Cher", "Coldplay", "Daft Punk") + List(30) { "Zaz $it" }
        val list = show(CabinPagedListView(themed), parked).apply {
            adapter = ArrayAdapter(themed, android.R.layout.simple_list_item_1, names)
        }
        val jump = CabinAlphaJumpView(themed).apply { setCompliance(parked) }
        jump.bind(cabinAlphaBuckets(names), list::jumpTo)
        assertEquals(listOf("A", "B", "C", "D", "Z"), jump.letters.map { it.text.toString() })
        jump.letters[3].performClick()
        relayout(list)
        assertEquals(6, list.listView.firstVisiblePosition)
    }

    private fun relayout(view: View) {
        val root = view.rootView
        root.measure(
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 1920, 720)
    }

    @Test
    fun alphaJump_lettersAreGated() {
        val jump = show(CabinAlphaJumpView(themed), CabinComplianceHost(initialState = VehicleUiState.moving()))
        var jumped = -1
        jump.bind(cabinAlphaBuckets(listOf("Alpha", "Beta")), { jumped = it }, CabinInteraction.ParkedOnly)
        assertFalse(jump.letters[1].isEnabled)
        jump.letters[1].performClick()
        assertEquals(-1, jumped)
    }

    @Test
    fun pagedList_rejectsNegativeLimit() {
        val list = CabinPagedListView(themed)
        assertThrows(IllegalArgumentException::class.java) { list.contentLimit = -1 }
    }

    @Test
    fun pagedList_pageUpDisabledAtTop() {
        val list = show(CabinPagedListView(themed), parked).apply { adapter = rows(30) }
        list.refreshPaging()
        assertFalse(list.pageUpButton.isActive)
    }

    @Test
    fun pagedList_keepsSourceAdapterAndObservesChanges() {
        val source = ArrayAdapter(themed, android.R.layout.simple_list_item_1, mutableListOf("a", "b"))
        val list = show(CabinPagedListView(themed), parked).apply { adapter = source }
        assertEquals(source, list.adapter)
        source.add("c")
        assertEquals(3, list.listView.adapter.count)
    }

    // ------------------------------------------------------------ app bar

    @Test
    fun appBar_showsAtMostThreeActions() {
        val bar = show(CabinAppBarView(themed), parked)
        val action = CabinAppBarView.Action(R.drawable.cabin_ic_close, "A", {}, CabinInteraction.NavigateSimple)
        bar.setActions(List(5) { action })
        assertEquals(CabinKitDimens.APP_BAR_MAX_ACTIONS, bar.actionButtons.size)
        assertEquals(dp(CabinKitDimens.appBar), bar.measuredHeight)
    }

    @Test
    fun appBar_navigationModes() {
        var backs = 0
        var closes = 0
        val bar = show(CabinAppBarView(themed), parked)
        bar.title = "Settings"
        assertEquals(View.GONE, bar.backButton.visibility)
        bar.setNavigation(CabinAppBarView.Nav.Back { backs++ })
        assertEquals(View.VISIBLE, bar.backButton.visibility)
        bar.backButton.performClick()
        bar.setNavigation(CabinAppBarView.Nav.Close { closes++ })
        assertEquals(View.GONE, bar.backButton.visibility)
        bar.closeButton.performClick()
        assertEquals(1, backs)
        assertEquals(1, closes)
    }

    @Test
    fun appBar_searchModeReplacesTitleAndTabs() {
        val bar = show(CabinAppBarView(themed), parked)
        bar.title = "Contacts"
        bar.setNavigation(CabinAppBarView.Nav.Back {})
        bar.setTabs(View(themed))
        val search = CabinSearchFieldView(themed)
        bar.setSearch(search)
        assertTrue(bar.isSearching)
        assertEquals(View.VISIBLE, search.visibility)
        assertTrue(search.isShown)
        assertEquals(View.VISIBLE, bar.backButton.visibility)
        bar.setSearch(null)
        assertFalse(bar.isSearching)
        assertFalse(search.isAttachedToWindow)
    }

    // ------------------------------------------------------------ dialog

    @Test
    fun dialog_confirmOnlyHidesDismiss() {
        var confirmed = 0
        val panel = show(CabinDialogView(themed), parked).apply {
            bind("Reset settings?", CabinDialogView.Action("Reset", { confirmed++ }, CabinInteraction.NavigateSimple))
        }
        assertEquals(View.GONE, panel.dismiss.visibility)
        panel.confirm.performClick()
        assertEquals(1, confirmed)
        assertTrue(panel.measuredWidth <= dp(CabinKitDimens.DIALOG_MAX_WIDTH))
    }

    @Test
    fun dialog_showGatesActionsWithHost() {
        val moving = CabinComplianceHost(initialState = VehicleUiState.moving())
        var dismissed = 0
        val dialog = CabinDialog.show(
            themed,
            title = "Pair phone",
            confirm = CabinDialogView.Action("Pair", {}, CabinInteraction.OpenKeyboard),
            onDismissRequest = { dismissed++ },
            dismiss = CabinDialogView.Action("Cancel", {}, CabinInteraction.NavigateSimple),
            host = moving,
        )
        assertTrue(dialog.isShowing)
        val panel = dialog.findViewById<ViewGroup>(android.R.id.content).findPanel()
        assertFalse(panel.confirm.isEnabled)
        assertTrue(panel.dismiss.isEnabled)
        dialog.cancel()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(1, dismissed)
    }

    private fun View.findPanel(): CabinDialogView {
        if (this is CabinDialogView) return this
        if (this is ViewGroup) for (i in 0 until childCount) runCatching { return getChildAt(i).findPanel() }
        error("no dialog panel")
    }

    // ------------------------------------------------------------ hint, progress

    @Test
    fun restrictedHint_defaultsToWhenParked() {
        assertEquals(
            themed.getString(R.string.cabin_views_kit_when_parked),
            CabinRestrictedHintView(themed).text.toString(),
        )
    }

    @Test
    fun progressBar_clampsFraction() {
        val bar = CabinProgressBarView(themed)
        bar.fraction = 1.4f
        assertEquals(1f, bar.fraction)
        bar.fraction = -1f
        assertEquals(0f, bar.fraction)
    }

    @Test
    fun kitWithoutCabinTheme_fails() {
        assertThrows(IllegalArgumentException::class.java) { CabinButtonView(activity) }
        assertNull(CabinComplianceHost.nearest(View(activity)))
    }

    private object BlockAll : dev.decoupled.cabin.compliance.CabinCompliance {
        override fun uiMode(state: VehicleUiState) =
            dev.decoupled.cabin.compliance.CabinRestrictionEngine.Default.uiMode(state)

        override fun allows(interaction: CabinInteraction, state: VehicleUiState) = false

        override fun disposition(interaction: CabinInteraction, state: VehicleUiState) =
            dev.decoupled.cabin.compliance.GateDisposition.Block

        override fun touchTargetMinDp(state: VehicleUiState) =
            dev.decoupled.cabin.compliance.CabinRestrictionEngine.Default.touchTargetMinDp(state)
    }
}
