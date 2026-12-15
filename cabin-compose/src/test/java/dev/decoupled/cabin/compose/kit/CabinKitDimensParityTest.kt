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

import androidx.compose.ui.unit.Dp
import dev.decoupled.cabin.foundation.kit.CabinKitDimens
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The Views kit sizes components from [CabinKitDimens]; the Compose kit from
 * [CabinKitMetrics]. They must agree so both stacks render the same component
 * at the same size.
 */
class CabinKitDimensParityTest {

    private fun same(expected: Float, actual: Dp, name: String) = assertEquals(name, expected, actual.value, 0.001f)

    @Test
    fun composeMetricsMatchSharedDimens() {
        same(CabinKitDimens.touchMin, CabinKitMetrics.touchMin, "touchMin")
        same(CabinKitDimens.control, CabinKitMetrics.control, "control")
        same(CabinKitDimens.controlInset, CabinKitMetrics.controlInset, "controlInset")
        same(CabinKitDimens.controlLarge, CabinKitMetrics.controlLarge, "controlLarge")
        same(CabinKitDimens.activeIndicator, CabinKitMetrics.activeIndicator, "activeIndicator")
        same(CabinKitDimens.gapXs, CabinKitMetrics.gapXs, "gapXs")
        same(CabinKitDimens.gapSm, CabinKitMetrics.gapSm, "gapSm")
        same(CabinKitDimens.gapMd, CabinKitMetrics.gapMd, "gapMd")
        same(CabinKitDimens.gapLg, CabinKitMetrics.gapLg, "gapLg")
        same(CabinKitDimens.gapXl, CabinKitMetrics.gapXl, "gapXl")
        same(CabinKitDimens.TRACK_INSET, CabinKitMetrics.trackInset, "trackInset")
        same(CabinKitDimens.HAIRLINE, CabinKitMetrics.hairline, "hairline")
        same(CabinKitDimens.OUTLINE_STROKE, CabinKitMetrics.outlineStroke, "outlineStroke")
        same(CabinKitDimens.iconSm, CabinKitMetrics.iconSm, "iconSm")
        same(CabinKitDimens.iconMd, CabinKitMetrics.iconMd, "iconMd")
        same(CabinKitDimens.ICON_LG, CabinKitMetrics.iconLg, "iconLg")
        same(CabinKitDimens.PROGRESS_THIN, CabinKitMetrics.progressThin, "progressThin")
        same(CabinKitDimens.listItemMin, CabinKitMetrics.listItemMin, "listItemMin")
        same(CabinKitDimens.iconWell, CabinKitMetrics.iconWell, "iconWell")
        same(CabinKitDimens.AVATAR_BAR, CabinKitMetrics.avatar, "avatarBar")
        same(CabinKitDimens.appBar, CabinLayoutMetrics.appBar, "appBar")
        same(CabinKitDimens.appBarProgress, CabinLayoutMetrics.appBarProgress, "appBarProgress")
        same(CabinKitDimens.selectionMark, CabinLayoutMetrics.selectionMark, "selectionMark")
        same(CabinKitDimens.selectionMarkDot, CabinLayoutMetrics.selectionMarkDot, "selectionMarkDot")
        same(CabinKitDimens.SELECTION_MARK_STROKE, CabinLayoutMetrics.selectionMarkStroke, "selectionMarkStroke")
        same(CabinKitDimens.selectionMarkCorner, CabinLayoutMetrics.selectionMarkCorner, "selectionMarkCorner")
        same(CabinKitDimens.DIALOG_MAX_WIDTH, CabinFeedbackMetrics.dialogMaxWidth, "dialogMaxWidth")
        same(CabinKitDimens.DIALOG_ACTION_MIN_WIDTH, CabinFeedbackMetrics.dialogActionMinWidth, "dialogActionMinWidth")
        same(CabinKitDimens.TOAST_MAX_WIDTH, CabinFeedbackMetrics.toastMaxWidth, "toastMaxWidth")
        assertEquals(CabinKitDimens.TOAST_DURATION_MILLIS, CabinFeedbackMetrics.toastDurationMillis)
        same(CabinKitDimens.BADGE, CabinKitMetrics.badge, "badge")
        same(CabinKitDimens.BADGE_DOT, CabinKitMetrics.levelDot, "badgeDot")
        same(CabinKitDimens.STATUS_PILL, CabinFeedbackMetrics.statusPill, "statusPill")
        same(CabinKitDimens.STATE_ICON, CabinFeedbackMetrics.stateIcon, "stateIcon")
        same(CabinKitDimens.STATE_MAX_WIDTH, CabinFeedbackMetrics.stateMaxWidth, "stateMaxWidth")
        assertEquals(CabinKitDimens.APP_BAR_MAX_ACTIONS, CabinAppBarMaxActions)
        assertEquals(CabinKitDimens.MENU_MAX_ITEMS, CabinInputMetrics.MenuMaxItems)
        assertEquals(CabinKitDimens.TABS_MAX, CabinTabsMax)
        same(CabinKitDimens.MENU_MIN_WIDTH, CabinInputMetrics.menuMinWidth, "menuMinWidth")
        assertEquals(CabinKitDimens.HOLD_TO_CONFIRM_MILLIS, CabinInputMetrics.HoldToConfirmMillis)
        assertEquals(CabinKitDimens.HOLD_FILL_ALPHA, CabinInputMetrics.HoldFillAlpha, 0f)
        same(CabinKitDimens.EDIT_BADGE, CabinInputMetrics.editBadge, "editBadge")
        same(CabinKitDimens.EDIT_BADGE_ICON, CabinInputMetrics.editBadgeIcon, "editBadgeIcon")
        same(CabinKitDimens.DASH_STROKE, CabinInputMetrics.dashStroke, "dashStroke")
        same(CabinKitDimens.barControl, CabinKitMetrics.barControl, "barControl")
        same(CabinKitDimens.LEVEL_DOT, CabinKitMetrics.levelDot, "levelDot")
        same(CabinKitDimens.SHEET_WIDTH, CabinLayoutMetrics.sheetWidth, "sheetWidth")
        same(CabinKitDimens.SHEET_HEIGHT, CabinLayoutMetrics.sheetHeight, "sheetHeight")
        same(CabinKitDimens.PIN_CELL_WIDTH, CabinInputMetrics.pinCellWidth, "pinCellWidth")
        same(CabinKitDimens.PIN_CELL_HEIGHT, CabinInputMetrics.pinCellHeight, "pinCellHeight")
        same(CabinKitDimens.PIN_DOT, CabinInputMetrics.pinDot, "pinDot")
        same(CabinKitDimens.keyWidth, CabinInputMetrics.keyWidth, "keyWidth")
        same(CabinKitDimens.keyHeight, CabinInputMetrics.keyHeight, "keyHeight")
        same(CabinKitDimens.DASH_LENGTH, CabinInputMetrics.dashLength, "dashLength")
        same(CabinKitDimens.selectorTrack, CabinInputMetrics.selectorTrack, "selectorTrack")
        same(CabinKitDimens.actionSlot, CabinInputMetrics.actionSlot, "actionSlot")
        assertEquals(CabinKitDimens.DISABLED_ALPHA, DisabledAlpha, 0f)
    }
}
