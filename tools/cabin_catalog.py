#
# Copyright (C) 2026 The Cabin Authors
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
"""Cabin component catalog: the planning source for Cabin 1.0.

One row per entry in docs/plan/components.md (ADR 0007). The table rows in
that doc are generated from this list by tools/generate_cabin_catalog.py;
the "Today" column is computed from the code, never typed here.

The scaffold inventory (tools/cabin_components_inventory.py) stays frozen
(AGENTS rule 9). This catalog only refers to it.

Columns, separated by "|":
  label    Component cell as shown in the doc (backticked Cabin names are the
           symbols that implement the row)
  section  Heading the row sits under in the doc
  stacks   "C" Compose, "V" Views, in display order ("C V" or "V C")
  gate     CabinInteraction class the component declares
  phase    Release phase from docs/plan/README.md ("done" when shipped)
  impl     Extra symbols that implement the row when its name differs
           (comma-separated; public cabin* helpers allowed, and a Views
           class such as CabinCameraChromeView for a Views twin under
           another name); they count toward the status
  parts    Sub-composables that belong to the row (comma-separated); they
           satisfy the catalog gate but do not change the status
  scaffold "y" when a frozen scaffold covers the row under another name
  partial  Short qualifier shown next to the status ("heat only")
  notes    Notes column text
"""

from __future__ import annotations

_RAW = """
`CabinButton`|Actions and selection|C V|NavigateSimple|1|||y||Filled, tonal, outline and text styles. Both kits have filled, tonal, plain and outline (a 2 dp outline-color edge, `CabinKitDimens.OUTLINE_STROKE`). Views: `CabinButtonView`.
`CabinIconButton`|Actions and selection|C V|NavigateSimple|1|||||Icon sizes 44, 36 and 24 dp per Design for Driving. Views: `CabinIconButtonView` with settable button and icon size.
`CabinToggleButton`|Actions and selection|C V|per use|1|||||State must be readable without color alone.
`CabinSegmentedControl`|Actions and selection|C V|per use|1|||||Max five segments; replaces ButtonGroup.
`CabinHoldToConfirmButton`|Actions and selection|C V|VehicleAdjust|1|||||Merges LongPressButton, SafetyActionButton and ConfirmSafetyAction. For trunk, charge port, factory reset. Progress fill, haptic on commit.
`CabinChip` and `CabinChipGroup`|Actions and selection|C|FilterOrSort or NavigateSimple|1|||||Assist, filter and suggestion variants. Matches Car App Library 1.9 chips.
`CabinSwitch`|Actions and selection|C V|per use|1||CabinSwitchRow|||Views: `CabinSwitchView`, state hoisted like Compose.
`CabinCheckbox`|Actions and selection|C V|per use|1|||||car-ui-lib checkbox list item parity.
`CabinRadio` and `CabinRadioGroup`|Actions and selection|C V|per use|1|||||
`CabinMultiPositionSelector`|Actions and selection|C V|per use|1|||||Off, low, medium, high style levels. Generalizes `CabinLevelDots` and seat heat. Absorbs TriStateToggle.
`CabinActionSlot`|Actions and selection|C V|per action|1|||||A user-pinned shortcut slot (dock, control center, steering-wheel key mapping). A small fixed number of slots, not a free canvas.
`CabinMenu`|Actions and selection|C V|NavigateSimple|1|||||Short action menu; car-ui-lib shortcuts popup parity. Max items limited while moving. Both kits cap rows with maxItems, lowered by the Restriction Engine under LIMIT_CONTENT, and cut labels under LIMIT_STRING_LENGTH.
`CabinSlider`|Input|C V|per use|1|||||Tap-to-set and stepped; substitutes to a stepper while moving, because precision drag fails in motion.
`CabinStepper`|Input|C V|per use|1|||y||Press-and-hold repeat built in (absorbs PressHoldRepeater).
`CabinTextField`|Input|C V|OpenKeyboard|1|||||Blocked while moving with a voice handoff; honors LIMIT_STRING_LENGTH through the Restriction Engine (`maxStringLength`) on both kits.
`CabinSearchField`|Input|C V|OpenKeyboard|1|||||Voice first; keyboard only when parked. Absorbs Autocomplete.
`CabinPinField`|Input|C V|ParkedOnly|2|||||Keyguard and valet.
`CabinNumericKeypad`|Input|C V|ParkedOnly|2|||||
`CabinDialPad`|Input|C V|OpenKeyboard|3|||||Honors NO_DIALPAD through `CabinCompliance.allowsDialpad`: Compose shows a restricted hint, Views turns the keys off.
`CabinPicker`|Input|C|ParkedOnly|3||CabinTimePicker|||One wheel or list picker for numbers, options and durations. Merges NumberPicker, WheelPicker, ListPicker, OptionPicker, Dropdown and DurationPicker. Compose kit is the stepped list picker plus CabinTimePicker; no wheel, no date.
`CabinDateTimePicker`|Input|C|ParkedOnly|4|||||Charging and preconditioning schedules.
`CabinBackdrop`|Surfaces and layout|C|Glance|done|||||
`CabinPanel`|Surfaces and layout|C V|Glance|1||CabinSurface|||Edge style from the look (none, line, glass). `CabinSurface` (Views: `surfaceBackground`) is the one visual surface every non-interactive kit surface is drawn with (rule CR010). Resolve scaffold name clash.
`CabinCard`|Surfaces and layout|C V|NavigateSimple|1|||||Clickable container; absorbs Tile and SelectionCard.
`CabinDivider`|Surfaces and layout|C V|Glance|1|||||
`CabinSectionHeader`|Surfaces and layout|C V|Glance|1|||||Design for Driving subheader.
`CabinScrim`|Surfaces and layout|C V|Glance|1|||||
`CabinSheet`|Surfaces and layout|C V|NavigateSimple|2|||||Side and bottom variants. Never covers the dock or the driving zone. Merges SideSheet, BottomSheet, ModalDrawer, SideDrawer.
`CabinExpandableSection`|Surfaces and layout|C|NavigateSimple|3|||||Merges Accordion and ExpandableContainer.
`CabinAdaptiveScaffold`|Surfaces and layout|C|Glance|1||CabinSizeClassSwitcher|||Single pane, list-detail, supporting pane, split. Add breakpoints at 690, 840, 1280 and 1920 dp wide to match the AOSP OEM token overlays.
`CabinPagedList`|Surfaces and layout|C V|NavigateSimple|1||CabinAlphaJump|||Paged scrolling with up and down buttons, position indicator, alphabet jump, content limiting under LIMIT_CONTENT. CarUiRecyclerView parity. Merges PagedScroll, ScrollButtons, ScrollPositionIndicator, SectionedList, GroupedList, JumpList. Both kits have page buttons, position indicator and content limit; the limit also follows LIMIT_CONTENT through the Restriction Engine (`maxContentItems`). Alphabet jump: `cabinAlphaBuckets` in foundation, `CabinAlphaJump` / `CabinAlphaJumpView` letter grids, `CabinPagedListView.jumpTo`. The Views kit pages a platform ListView, so it adds no RecyclerView dependency.
`CabinListItem`|Surfaces and layout|C V|NavigateSimple|1||CabinListHeader|||Content, header, checkbox, radio, switch and two-action variants. Views kit draws selected rows on the primary container; the look's active style (underline, outline) is Compose only so far.
`CabinGrid`|Surfaces and layout|C V|NavigateSimple|1||CabinGridCell|||Adaptive columns; app and media grids.
`CabinKeyValueRow`|Surfaces and layout|C V|Glance|1|||||Merges InfoRow and DescriptionList.
`CabinAppBar`|Surfaces and layout|C V|NavigateSimple|1|||||Nav button modes, title, tabs, menu items, search mode, progress. car-ui-lib Toolbar parity. Both kits have nav modes, title, actions, tabs, progress and search mode (a slot that replaces the title and tabs); both back buttons can take system back.
`CabinTabs`|Surfaces and layout|C V|NavigateSimple|1|||||
`CabinBackButton`|Surfaces and layout|C V|NavigateSimple|1|||||Includes the hardware back handler. Views kit handles system back through the platform OnBackInvokedDispatcher (Android 13+), gated; Compose kit lacks it (needs activity-compose).
`CabinPager` and `CabinPageIndicator`|Surfaces and layout|C|NavigateSimple|3|||||Absorbs Carousel.
`CabinNavigationRail`|Surfaces and layout|C|NavigateSimple|3|||||In-app navigation. Absorbs BottomBar.
`CabinFocusArea`|Surfaces and layout|C V|Glance|1|||||Rotary focus area, nudge and focus parking. Wraps car-ui-lib FocusArea in Views; Compose uses the rotary support added in AAOS 25Q4. Compose kit: ring, restore of the last focused child, defaultFocus, initialFocus and in-app nudge (system navigation keys, Shift + D-pad); not yet a RotaryService focus area, no parking. See docs/platforms/rotary.md.
`CabinDialog`|Feedback and status|C V|NavigateSimple|1|||||Alert, confirm and list-select. AlertDialogBuilder parity. Two actions at most while moving. Views: `CabinDialogView` panel and `CabinDialog.show`.
`CabinToast`|Feedback and status|C V|Glance|1||CabinToastHost|||Merges Snackbar. One line, one optional action.
`CabinBanner`|Feedback and status|C V|Glance|1|||||Merges InlineMessage and Callout. Severity uses the locked safety tier. Compose kit: one CabinBanner on CabinSeverity (Info, Success, Warning, Error); CabinSeverity is shared by toast, pill and state message.
`CabinProgressBar`|Feedback and status|C V|Glance|1|||||
`CabinProgressRing`|Feedback and status|C|Glance|1|||||
`CabinSkeleton`|Feedback and status|C|Glance|1||CabinSkeletonLines|||Loading placeholder; absorbs LoadingCollection.
`CabinStateMessage`|Feedback and status|C V|Glance|1|||||Empty, error, offline, signed-out, expired-plan and no-permission variants with one resolution action. Service failures are among the most reported problems on AAOS cars.
`CabinRestrictedHint`|Feedback and status|C V|Glance|1|||||The single way to say "not while driving".
`CabinBadge`|Feedback and status|C V|Glance|1|||||Merges Tag.
`CabinStatusPill`|Feedback and status|C V|Glance|1|||||
`CabinStepProgress`|Feedback and status|C|Glance|3|||||Setup and pairing flows.
`CabinLabel`|Feedback and status|C|Glance|done|||||
`CabinSignalText`|Feedback and status|C|Glance|done|cabinSignalText||||Renders Value, Stale, Unavailable and Fault.
`CabinLevelDots`|Feedback and status|C|Glance|done|||||
`CabinIcons`|Feedback and status|C V|n/a|1 to 4|||||Grow to the full set the catalog needs; original drawings only. Views drawables and `views.kit.CabinIcons` are generated from the Compose paths (`tools/generate_cabin_icons.py`).
`CabinClimateBar`|Climate|C V|HvacQuick|2|||y||Persistent strip: driver and passenger temperature at the corners, seat heat, defrost. Positions never move. Hostable as a Scalable UI decor panel.
`CabinClimateTile`|Climate|C V|HvacPeek|done|||||
`CabinZoneTemperature`|Climate|C V|HvacQuick|2|||||Plus and minus targets at least 76 dp (Polestar 3 was faulted for small ones).
`CabinFanSelector`|Climate|C|HvacAdjust|done||CabinFanButton|||
`CabinClimateModeToggle`|Climate|C|HvacQuick|3|||||Add max A/C, eco and auto recirculation.
`CabinDefrostControls`|Climate|C V|HvacQuick|2|||y||Front, rear, max and mirror heat. Always allowed.
`CabinSeatClimateControl`|Climate|C V|HvacQuick|3|CabinSeatHeatButton, CabinSeatVentButton||||Heat and ventilation levels; steering-wheel heat. Views: `CabinSeatClimateControlView`, `CabinSeatVentButtonView`.
`CabinAirflowSelector`|Climate|C|HvacAdjust|3|||||Preset directions from `HVAC_FAN_DIRECTION_AVAILABLE`. No free-drag vent aiming.
`CabinClimatePanel`|Climate|C V|HvacAdjust|3|CabinClimateScreen||||Full panel as an overlay over any app. Views: `CabinClimatePanelView` (content only; the host owns the window).
`CabinAirQualityCard`|Climate|C|Glance|4|||||
`CabinPreconditionScheduler`|Climate|C|ParkedOnly|4|||||
`CabinMediaNowPlaying`|Media|C V|MediaTransport|done|||||
`CabinNowPlayingCard`|Media|C|MediaTransport|done|||||
`CabinMiniPlayer`|Media|C V|MediaTransport|2|||y||Minimized control bar; hostable between system bars per 26Q4. Absorbs DockPlayer.
`CabinMediaTransport`|Media|C|MediaTransport|3|||||Add custom-action slots (replaces RatingLike, PodcastControls, ShuffleRepeat).
`CabinMediaProgress`|Media|C|MediaTransport|done|||||Seek is tap-to-set while moving.
`CabinTrackInfo` and `CabinArtwork`|Media|C|Glance|done|||||
`CabinMediaBrowse`|Media|C|MediaComplex|3|CabinMediaBrowseEntry||||Browse tree honoring browsable and playable content-style hints (`CabinContentStyle`). Folders are MediaComplex; playing is MediaTransport.
`CabinQueueList`|Media|C|MediaComplex|3|||||Current item marked "Now playing"; LIMIT_CONTENT caps the rows.
`CabinSourceSwitcher`|Media|C V|NavigateSimple|3|||||Unavailable sources stay listed, greyed. Views: `CabinSourceSwitcherView`.
`CabinRadioCard`|Media|C|MediaTransport|3|||||Tuner, band, metadata; seek and presets stay usable while driving.
`CabinRadioPresets`|Media|C|MediaTransport|3|||||At most six in a row (`CabinRadioMaxPresets`).
`CabinAudioSettingsPanel`|Media|C|VehicleAdjust|4|||||Fade, balance, equalizer; per-user persistence.
`CabinMediaErrorState`|Media|C|NavigateSimple|3|||||Sign-in or error with a resolution action (CDD 3.14).
`CabinVideoPlayerChrome`|Media|C|ParkedOnly|5|||||Honors NO_VIDEO through the `ParkedOnly` gate: the picture is removed unless parked. A dedicated video check in `cabin-compliance` is a contract change awaiting review.
`CabinMapContainer`|Navigation chrome|C|Glance|3|||||Slot with safe insets for bars and cards; map as backdrop with floating, dockable cards (screens track). The host passes the bar insets as `contentPadding`; four corner slots.
`CabinNextTurnCard`|Navigation chrome|C|Glance|done|||||
`CabinEtaChip`|Navigation chrome|C|Glance|done|||||
`CabinLaneGuidance`|Navigation chrome|C|Glance|3|||||
`CabinSpeedLimitBadge`|Navigation chrome|C|Glance|3|||||Visual first; no beep by default.
`CabinRouteCard`|Navigation chrome|C|NavigateSimple|3|||||Route options, at most three.
`CabinTripSummary`|Navigation chrome|C|Glance|3|||||ETA, distance, arrival charge.
`CabinPlaceCard`|Navigation chrome|C|NavigateSimple|3|||||
`CabinPoiChips`|Navigation chrome|C|FilterOrSort|3|||||
`CabinNavSearch`|Navigation chrome|C|OpenKeyboard|3|||||Voice is the default path (a leading "Say a destination" button that works while moving); destination entry is the worst touch task in the studies.
`CabinWaypointList`|Navigation chrome|C|MediaComplex|4|||||
`CabinChargingStopCard`|Navigation chrome|C|Glance|4|||||Charging stops inside a route.
`CabinNavWidget`|Navigation chrome|C|NavigateSimple|3|||||Home card.
`CabinDialer`|Communications|C|OpenComplexApp|3|||||Recents, contacts and dial pad tabs. Calling from a list is NavigateSimple; the keypad is OpenKeyboard and honors NO_DIALPAD.
`CabinIncomingCallAlert`|Communications|C V|NavigateSimple|2|||||Heads-up form; answer and decline only.
`CabinInCallCard`|Communications|C|NavigateSimple|3|||||Mute, keypad, end; call timer chip.
`CabinMinimizedCall`|Communications|C V|NavigateSimple|2|||||Minimized dialer controls per 26Q4.
`CabinContactList` and `CabinContactRow`|Communications|C|NavigateSimple|3|||||LIMIT_CONTENT caps the rows.
`CabinMessageAlert`|Communications|C V|NavigateSimple|2|||||Read aloud and reply by voice; honors NO_TEXT_MESSAGE.
`CabinConversationList`|Communications|C|ParkedOnly|3|||||Message text only when parked; read aloud and reply by voice stay available while driving, opening a thread is ParkedOnly.
`CabinCannedReplyChips`|Communications|C|NavigateSimple|3|||||
`CabinBluetoothPairingFlow`|Communications|C|ParkedOnly|3|||||Honors NO_SETUP.
`CabinDeviceList`|Communications|C|NavigateSimple|3|||||
`CabinProjectionCard`|Communications|C V|NavigateSimple|3|||||Views: `CabinProjectionCardView`. Phone projection as a card with native climate and status staying visible. Projection connectivity is the largest quality complaint in the surveys.
`CabinAssistantSurface`|Voice and assistant|C V|Glance|5|||||Listening, thinking, speaking and result states. Never covers the dock, climate bar or driving zone. Views: `CabinAssistantSurfaceView`.
`CabinVoiceMicButton`|Voice and assistant|C V|NavigateSimple|2|||||
`CabinListeningIndicator`|Voice and assistant|C V|Glance|2|||||
`CabinSuggestionChips`|Voice and assistant|C|NavigateSimple|5|||||"You can say" prompts.
`CabinVoiceResultCard`|Voice and assistant|C|NavigateSimple|5|||||
`CabinVoiceConfirm`|Voice and assistant|C|NavigateSimple|5|||||Confirm or cancel before any vehicle action.
`CabinQuickControlTile`|Vehicle controls|C|VehicleQuick|done|||||
`CabinPositionControl`|Vehicle controls|C|VehicleAdjust|4|||||Generic position plus jog control for the `_POS` and `_MOVE` property pairs.
`CabinDoorLockControl`|Vehicle controls|C V|VehicleQuick|4|||||Never guesses: an unavailable lock signal shows a dash and does nothing. Views: `CabinDoorLockControlView`.
`CabinWindowControl`|Vehicle controls|C|VehicleAdjust|4|||||Includes window lock.
`CabinMirrorControl`|Vehicle controls|C|VehicleAdjust|4|||||Fold, tilt, adjust in one place.
`CabinTrunkControl`|Vehicle controls|C|VehicleAdjust|4|||||Hold to confirm.
`CabinLightControl`|Vehicle controls|C|VehicleQuick|4|||||Shows actual state separately from the requested switch.
`CabinWiperSettings`|Vehicle controls|C|VehicleAdjust|4|||||Settings only. Wipers, indicators, hazards and horn stay physical (Euro NCAP 2026).
`CabinDriveModeSelector`|Vehicle controls|C V|VehicleQuick|4|||||One screen, one tap per mode. Views: `CabinDriveModeSelectorView`.
`CabinRegenSelector`|Vehicle controls|C|VehicleQuick|4|||||
`CabinSeatAdjust` and `CabinSeatMemory`|Vehicle controls|C|VehicleAdjust|4|||||Recall is VehicleAdjust; saving a preset is ParkedOnly.
`CabinSteeringAdjust`|Vehicle controls|C|ParkedOnly|4|||||Jog pad on `CabinPositionControl`.
`CabinAmbientLightCard`|Vehicle controls|C|VehicleAdjust|4|||||Can follow the active look. Vendor property; ships with an adapter interface.
`CabinTirePressureCard`|Vehicle controls|C|Glance|4|||||Unit from the display-units property.
`CabinVehicleStatusCard`|Vehicle controls|C|Glance|4|||||Doors, windows, trunk open map.
`CabinWarningList`|Vehicle controls|C|Glance|4|||||Includes service reminders.
`CabinTripComputerCard`|Vehicle controls|C|Glance|4|||||
`CabinValetModeFlow`|Vehicle controls|C|ParkedOnly|5|||||
`CabinVehicleModelSlot`|Vehicle controls|C|Glance|4|||||Slot for an OEM 2D or 3D vehicle view. Cabin ships no 3D engine and no real car model; a neutral silhouette only.
`CabinVehicleHotspots`|Vehicle controls|C|per action|4|||||Tap points over the vehicle view (doors, trunk, frunk, charge port, lights), each gated through the Restriction Engine (screens track).
`CabinEnergyCard`|Energy and charging|C|Glance|done|||||
`CabinRangeDisplay`|Energy and charging|C V|Glance|4|||||Percent and distance together, both as Signals. Views: `CabinRangeDisplayView`.
`CabinChargeSessionCard`|Energy and charging|C|Glance|4|||||Rate, time remaining, limit.
`CabinChargeLimitControl`|Energy and charging|C|VehicleAdjust|4|||||Stepped.
`CabinChargingSchedule`|Energy and charging|C|ParkedOnly|4|||||
`CabinChargePortControl`|Energy and charging|C|VehicleAdjust|4|||||
`CabinChargingStationCard`|Energy and charging|C|NavigateSimple|4|||||With connector chips.
`CabinEnergyFlowDiagram`|Energy and charging|C|Glance|4|||||
`CabinConsumptionChart`|Energy and charging|C|Glance|4|||||
`CabinSparkline`|Energy and charging|C|Glance|4|||||Token-only trend line for cards (energy, range, trip) (screens track).
`CabinTripChargePlanner`|Energy and charging|C|OpenComplexApp|4|||||
`CabinFuelLevel`|Energy and charging|C V|Glance|4|||||Combustion and hybrid parity, including the hybrid range breakdown. Views: `CabinFuelLevelView`.
`CabinAdasStatusChip`|Driver assistance and cameras|C V|Glance|4|||||One state vocabulary: off, enabled, active, driver override, error, unavailable (`CabinAdasState`). Views: `CabinAdasStatusChipView`.
`CabinAutomationStateBar`|Driver assistance and cameras|C V|Glance|4|||||Persistent, identical on every screen. Views: `CabinAutomationStateBarView`.
`CabinAdasSettingsList`|Driver assistance and cameras|C|VehicleAdjust|4|||||All assistance and alert settings in one shallow list that shows what is on and off, generated from the enabled, state and warning property triples, with a one-action personal profile.
`CabinDriverAttentionAlert`|Driver assistance and cameras|C V|Glance|4|||||Escalates visual, then haptic, then audible. The stage comes from the compliance policy (`CabinCompliance.attentionStage`, OEM thresholds; parked and idling never alert, unknown counts as moving). Views: `CabinDriverAttentionAlertView`.
`CabinCruiseStatus`|Driver assistance and cameras|C|Glance|4|||||Set speed and following gap.
`CabinCameraView`|Driver assistance and cameras|C V|Glance|4|CabinCameraChromeView||||Chrome around a Camera2 surface (EVS is deprecated): view selector, guidelines slot, hitch variant. Views: `CabinCameraChromeView`.
`CabinParkingSensorOverlay`|Driver assistance and cameras|C|Glance|4|||||
`CabinHomeScaffold`|Launcher|C|Glance|3|CabinHomeSplitScreen||||Pinned driving zone plus card area. Slots are stable across updates; positions follow the driver side, not text direction.
`CabinDrivingZone`|Launcher|C V|Glance|3|||||Pinned driver-side region for speed, warnings and assistance state, high on the display. Mirrors for left- and right-hand drive (`CabinDriverSide`, physical, not text direction). Apps never cover it. Views: `CabinDrivingZoneView`.
`CabinDock`|Launcher|C V|NavigateSimple|2|||||Pinned plus recents; editable when parked.
`CabinAppGrid` and `CabinAppIcon`|Launcher|C V|NavigateSimple|3|||||Apps blocked by terms of service or restrictions show greyed and say why. An app that is not distraction-optimized opens as OpenComplexApp. Views: `CabinAppGridView`, `CabinAppIconView`.
`CabinWidgetHost`|Launcher|C|NavigateSimple|3|||||Hosts app widgets as cards on a column grid; unavailable widgets say so.
`CabinWidgetEditMode`|Launcher|C|ParkedOnly|3|CabinWidgetPicker||||Includes the picker (`CabinWidgetPicker`). Held while moving with a hint.
`CabinRecentsSwitcher`|Launcher|C|NavigateSimple|3|||||
`CabinControlCenter`|Launcher|C V|NavigateSimple|2|||||Pull-down quick controls; editable when parked.
`CabinCalmMode`|Launcher|C|Glance|3|||||Reduced screen: time, media line, next turn.
`CabinSuggestionCard`|Launcher|C|NavigateSimple|3|||||What to do and why, with an optional dismiss.
`CabinWallpaperPicker`|Launcher|C|ParkedOnly|5|||||
`CabinPreference` family|Settings|C V|StatusDeepLinkSettings|1||CabinPreferenceCategory,CabinSwitchPreference,CabinPrimarySwitchPreference,CabinRadioPreference,CabinListPreference,CabinMultiSelectListPreference,CabinDropDownPreference,CabinEditTextPreference,CabinSeekBarPreference,CabinFooterPreference,CabinTwoActionPreference|||Parity with the car-ui-lib set: basic, category, switch, primary switch, dropdown, edit text, list, multi-select, radio, seek bar, footer, two-action (plain, icon, switch, text). Every row takes an interaction, so each is UX-restrictable: blocked rows dim and show a lock with "Available when parked" (no restricted toast). Views: `Cabin*PreferenceView` classes in `views.kit`; the Views seek bar is the platform SeekBar tinted from the look.
`CabinSettingsScaffold`|Settings|C V|NavigateSimple|3|||||Two-pane menu and detail; one pane with back below 840 dp. Views: `CabinSettingsScaffoldView`.
`CabinSettingsSearch`|Settings|C|OpenKeyboard|3|||||Hits show their path; voice while moving.
`CabinEntityHeader`|Settings|C V|Glance|3|||||App, device or profile header. Views: `CabinEntityHeaderView`.
`CabinUnitsSettings`|Settings|C|StatusDeepLinkSettings|4|||||Bound to the seven display-unit properties.
`CabinProfileSwitcher`|Users and setup|C V|NavigateSimple|2|||||Includes the guest entry required by the CDD; "Add profile" is ParkedOnly (NO_SETUP).
`CabinProfileCard`|Users and setup|C V|Glance|2||CabinProfileAvatar|||
`CabinKeyguard`|Users and setup|V|ParkedOnly|2|||||PIN and pattern (`CabinPatternView`), with the passenger-display variant (pass the zone's interaction). The host keeps and checks the credential; lockout disables entry. Content only, SystemUI owns the window.
`CabinSetupScaffold`|Users and setup|C V|ParkedOnly|5|||||Onboarding, terms, account linking, privacy notice. Views: `CabinSetupScaffoldView`.
`CabinPassengerScaffold`|Passenger and rear displays|C V|Glance|5|||||Chrome for a passenger display; own occupant zone: content is gated against the zone's own state. Views: `CabinPassengerScaffoldView` (installs the zone's compliance host).
`CabinZoneMediaControl`|Passenger and rear displays|C|MediaTransport|5|||||Zone media and volume.
`CabinDisplayLock`|Passenger and rear displays|C V|NavigateSimple|5|||||Driver locks a rear display. Views: `CabinDisplayLockView`.
`CabinHandoffAction`|Passenger and rear displays|C|NavigateSimple|5|||||Send content to another display.
`CabinSystemBar`|System chrome|V C|NavigateSimple|2|||||Stays as the preassembled slot bar; new chrome uses the element host below. Deprecation, not a break (ADR 0009).
System bar elements|System chrome|V C|NavigateSimple|2|CabinSystemBarHost|CabinBarItems|||Home, passenger home, app grid, assistant, control center, notification chip, dock slot, split control, user name panel, volume, OEM extension slot. Views: `CabinBarElement` in `CabinSystemBarHostView`, ordered by RRO string arrays; Compose: `CabinBarItem` in `CabinSystemBarHost`. Same keys and `CabinBarLayout` (cabin-foundation); each element gated by its declared interaction.
`CabinStatusBar`|System chrome|V C|StatusDeepLink|done||CabinStatusRow|||
`CabinStatusIcons`|System chrome|V C|Glance|2|CabinStatusIcons||||Bluetooth, connectivity, location, media volume (muted), mobile signal, phone call, Wi-Fi as `CabinStatusGlyph`s for the status bar. Null when there is nothing to show; an unknown reading stays visible as degraded. Shared model in `foundation.status`; ids in `CabinStatusIconIds`.
`CabinPrivacyChip`|System chrome|V C|StatusDeepLinkInformational|2|||||Microphone and camera; stays visible while moving, the panel opens when parked.
`CabinHeadsUpNotification`|System chrome|V C|NavigateSimple|2|||||Two actions at most.
`CabinNotificationCenter`|System chrome|V C|NavigateSimple|2|||||
`CabinNotificationCard`|System chrome|V C|NavigateSimple|2|||||Play and mute actions for car-extended notifications (CDD 3.8.3).
`CabinQuickControls`|System chrome|V C|per row|2|||||Quick control rows in the style of car-qc-lib.
`CabinVolumeDialog`|System chrome|V C|MediaTransport|2|||||One row per volume group.
`CabinBrightnessControl`|System chrome|V C|VehicleQuick|2|||||
`CabinUserSwitcher`|System chrome|V|NavigateSimple|2|||||Full-screen grid and transition; content only, SystemUI owns the window.
`CabinSystemDialog`|System chrome|V|NavigateSimple|2|||||Scrim plus `CabinDialogView` panel; scrim tap and Back ask to dismiss. Content only, SystemUI owns the window.
`CabinSystemToast`|System chrome|V|Glance|2|||||App icon and two lines for the platform `Toast`; no actions. Content only, SystemUI owns the window and timing.
`CabinBlockingScreen`|System chrome|V C|Glance|2|||||Shown over a non-optimized activity while driving; keeps media and call controls reachable.
`CabinHardKeyFeedback`|System chrome|V C|Glance|2|||||Brief on-screen confirmation when a physical control changes volume, temperature or drive mode, so hardware and screen never disagree.
`CabinDisplayInputLock`|System chrome|V C|NavigateSimple|2|||||Screen-cleaning mode.
`CabinPowerMenu`|System chrome|V|ParkedOnly|5|||||Views: `CabinPowerMenuView`, content for the host's window.
`CabinUpdateProgress`|System chrome|V C|Glance|5|||||Update install, a plain "what changed" card, and settings carried over. Views: `CabinUpdateProgressView`.
`CabinPanelHost`|System chrome|V|n/a|2|||||Glue that lets Cabin chrome live in Scalable UI task and decor panels, plus a reference `window_states` configuration.
`CabinArcGauge`, `CabinLinearGauge`, `CabinRadialGauge`|Cluster and gauges|C|Glance|5|||||Canvas primitives with needle and tick scale.
`CabinSpeedDisplay`|Cluster and gauges|C|Glance|5|||||Digital and dial; unit from the display-units property.
`CabinPowerMeter`|Cluster and gauges|C|Glance|5|||||Power and regen; tachometer variant.
`CabinGearIndicator`|Cluster and gauges|C|Glance|5|||||
`CabinSpeedLimitIndicator`|Cluster and gauges|C|Glance|5|||||
`CabinTelltaleStrip`|Cluster and gauges|C|Glance|5|||||Secondary indicators only, ISO 2575 color meaning (`CabinTelltaleColor`), labels never below the label role; unknown state shown muted, never hidden.
`CabinClusterNavCard`|Cluster and gauges|C|Glance|5|||||
`CabinClusterMediaCard`|Cluster and gauges|C|Glance|5|||||
`CabinClusterAssistView`|Cluster and gauges|C|Glance|5|||||Lane edges and the lead vehicle at its following gap, minimal. An unknown edge is dashed, never hidden.
`CabinClusterWarningOverlay`|Cluster and gauges|C|Glance|5|||||
`CabinClusterModeSwitcher`|Cluster and gauges|C|Glance|5|||||Full, minimal and calm.
`CabinHudPrimitives`|Cluster and gauges|C|Glance|5|||||Speed, next turn, limit. Nothing else.
`CabinClusterTheme`|Cluster and gauges|C|n/a|5|||||The six looks applied to the cluster.
"""

COLUMNS = ("label", "section", "stacks", "gate", "phase", "impl", "parts", "scaffold", "partial", "notes")


def load_catalog() -> list[dict]:
    rows: list[dict] = []
    seen: set[str] = set()
    for raw_line in _RAW.strip().splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#"):
            continue
        parts = line.split("|")
        if len(parts) != len(COLUMNS):
            raise ValueError(f"Bad catalog row ({len(parts)} cols): {line}")
        row = dict(zip(COLUMNS, (p.strip() for p in parts)))
        if row["label"] in seen:
            raise ValueError(f"Duplicate catalog label: {row['label']}")
        seen.add(row["label"])
        row["impl"] = [s for s in row["impl"].split(",") if s.strip()]
        row["parts"] = [s.strip() for s in row["parts"].split(",") if s.strip()]
        row["impl"] = [s.strip() for s in row["impl"]]
        row["scaffold"] = row["scaffold"] == "y"
        rows.append(row)
    return rows
