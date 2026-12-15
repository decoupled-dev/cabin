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

package dev.decoupled.cabin.foundation.kit

import dev.decoupled.cabin.tokens.CabinTokens

/**
 * Kit dimensions in dp, shared by the Compose kit (`CabinKitMetrics`) and the
 * Views kit (`dev.decoupled.cabin.views.kit`), so both stacks size the same
 * component the same way. Derived from tokens where a token exists; the rest
 * are kit constants. Plain floats: no UI framework dependency.
 */
object CabinKitDimens {
    /** Minimum touch target (token). */
    val touchMin: Float = CabinTokens.Size.Touch.minimum.dp

    val gapXs: Float = CabinTokens.Space.xs.dp
    val gapSm: Float = CabinTokens.Space.sm.dp
    val gapMd: Float = CabinTokens.Space.md.dp
    val gapLg: Float = CabinTokens.Space.lg.dp
    val gapXl: Float = CabinTokens.Space.xl.dp

    /** Standard control height: touch minimum plus a small margin. */
    val control: Float = touchMin + gapSm

    /** Bar under a selected control in the Underline active style. */
    val activeIndicator: Float = gapXs

    /** Recessed track of a multi-position selector. */
    val selectorTrack: Float = touchMin + TRACK_INSET * 2

    /** Side of a square action slot. */
    val actionSlot: Float = touchMin + gapMd + gapXs

    /** Primary transport controls; also the narrowest tab. */
    val controlLarge: Float = control + gapMd - gapXs

    /** Control inside a segmented track or a pill group. */
    val controlInset: Float = control - gapSm * 2 + gapXs

    /** Track inset inside segmented controls; also the paged-list position track. */
    const val TRACK_INSET: Float = 6f

    /** Panel edge for Line and Glass looks; list dividers. */
    const val HAIRLINE: Float = 1f

    /** Edge of an outline button: heavier than a hairline so it reads at a glance. */
    const val OUTLINE_STROKE: Float = 2f

    val iconSm: Float = CabinTokens.Size.Icon.status.dp
    val iconMd: Float = CabinTokens.Size.Icon.systemBar.dp
    const val ICON_LG: Float = 34f

    /** Progress bar thickness. */
    const val PROGRESS_THIN: Float = 10f

    /** Minimum height of a list row: touch minimum plus breathing room. */
    val listItemMin: Float = touchMin + gapMd

    /** Leading icon well in a list row. */
    val iconWell: Float = touchMin - gapLg

    /** App bar height. */
    val appBar: Float = touchMin + gapMd + gapXs

    /** Progress line along the bottom of the app bar. */
    val appBarProgress: Float = gapXs

    /** Checkbox and radio marks in list rows. */
    val selectionMark: Float = gapXl
    val selectionMarkDot: Float = gapMd
    const val SELECTION_MARK_STROKE: Float = 2f
    val selectionMarkCorner: Float = gapSm

    /** Dialog panel maximum width and action minimum width. */
    const val DIALOG_MAX_WIDTH: Float = 720f
    const val DIALOG_ACTION_MIN_WIDTH: Float = 160f

    /** Narrowest a menu grows. */
    const val MENU_MIN_WIDTH: Float = 280f

    /** How long a hold-to-confirm press must last. */
    const val HOLD_TO_CONFIRM_MILLIS: Int = 1200

    /** Opacity of the hold-to-confirm progress fill. */
    const val HOLD_FILL_ALPHA: Float = 0.35f

    /** Edit badge on an action slot, and its icon. */
    const val EDIT_BADGE: Float = 28f
    const val EDIT_BADGE_ICON: Float = 16f

    /** Dashed outline of an empty action slot: stroke and dash length. */
    const val DASH_STROKE: Float = 2f
    const val DASH_LENGTH: Float = 6f

    /** Widest a toast pill grows. */
    const val TOAST_MAX_WIDTH: Float = 880f

    /** How long a toast stays up before its host calls back. */
    const val TOAST_DURATION_MILLIS: Long = 5_000L

    /** Count badge minimum size. */
    const val BADGE: Float = 24f

    /** Dot badge diameter. */
    const val BADGE_DOT: Float = 10f

    /** Status pill height. */
    const val STATUS_PILL: Float = 40f

    /** Icon in a state message. */
    const val STATE_ICON: Float = 64f

    /** Widest a state message grows. */
    const val STATE_MAX_WIDTH: Float = 560f

    /** Most icon actions an app bar shows. */
    const val APP_BAR_MAX_ACTIONS: Int = 3

    /** Most actions a dialog shows. */
    const val DIALOG_MAX_ACTIONS: Int = 2

    /** Most rows a menu shows; a longer list is a page, not a menu. */
    const val MENU_MAX_ITEMS: Int = 5

    /** Most tabs in one row, so each stays glanceable. */
    const val TABS_MAX: Int = 5

    /** Level dots under a seat heat icon, and the gap between them. */
    const val LEVEL_DOT: Float = 10f
    val levelDotGap: Float = gapXs + 1f

    /** Profile avatar edges: in a card, and in the switcher. */
    const val AVATAR: Float = 56f
    const val AVATAR_LARGE: Float = 96f

    /** Avatar in the system and status bars; matches the Compose `CabinKitMetrics.avatar`. */
    const val AVATAR_BAR: Float = 44f

    /** Speed-limit badge edge. */
    const val SPEED_LIMIT: Float = 64f

    /** Speed-limit ring width; doubled while over the limit. */
    const val SPEED_LIMIT_RING: Float = 6f

    /** Launcher app icon edge. */
    const val APP_ICON: Float = 64f

    /** Recents switcher card width. */
    const val RECENT_TASK_WIDTH: Float = 280f

    /** Driving zone width. */
    const val DRIVING_ZONE_WIDTH: Float = 240f

    /** Entity header leading icon or avatar edge. */
    const val ENTITY_ICON: Float = 72f

    /** Settings scaffold: narrowest width that shows menu and detail side by side. */
    const val SETTINGS_TWO_PANE_MIN: Float = 840f

    /** Settings scaffold menu pane width in two-pane mode. */
    const val SETTINGS_MENU_WIDTH: Float = 360f

    /** Listening indicator box and bar width. */
    const val LISTENING_WIDTH: Float = 96f
    const val LISTENING_HEIGHT: Float = 48f
    const val LISTENING_BAR: Float = 8f

    /** Hard-key feedback width. */
    const val HARD_KEY_FEEDBACK_WIDTH: Float = 360f

    /** Mini player height and its artwork edge. */
    const val MINI_PLAYER: Float = 96f
    const val MINI_PLAYER_ARTWORK: Float = 72f

    /** Controls in a bar (dock, climate bar). */
    val barControl: Float = control + gapSm

    /** Dock: icon, gap to the selected label, and the selected item's side padding. */
    const val DOCK_ICON: Float = 30f
    const val DOCK_LABEL_GAP: Float = 10f
    const val DOCK_SELECTED_PADDING: Float = 28f

    /** Sheet size for the end and bottom variants. */
    const val SHEET_WIDTH: Float = 560f
    const val SHEET_HEIGHT: Float = 400f

    /** PIN cells and the dot in an entered cell. */
    const val PIN_CELL_WIDTH: Float = 56f
    const val PIN_CELL_HEIGHT: Float = 64f
    const val PIN_DOT: Float = 16f

    /** Keypad and dial pad keys. */
    val keyWidth: Float = touchMin + gapXl
    val keyHeight: Float = control

    /** Letters per row in an alphabet-jump grid. */
    const val ALPHA_JUMP_COLUMNS: Int = 7

    /** Content alpha for controls the Restriction Engine substitutes or blocks. */
    const val DISABLED_ALPHA: Float = 0.38f
}
