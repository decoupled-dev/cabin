# Component plan

**Status:** Accepted (2026-12-07, [ADR 0007](../adr/0007-catalog-and-domain-scope.md)). Nothing in this file is shipped unless the
**Today** column says so. Part of the [implementation plan](README.md).

This is the target catalog for Cabin 1.0: every component, which stack it ships
on, how the Restriction Engine gates it, what exists today, and what it takes
to finish. It replaces the 335-entry scaffold inventory as the planning source.

The table rows are generated from `tools/cabin_catalog.py`
by `python3 tools/generate_cabin_catalog.py`, which also writes
`components/cabin.catalog.json`. Edit
rows there, not here; prose outside the tables is hand-written.

## How to read the tables

| Column | Meaning |
| --- | --- |
| **Stacks** | `C` Compose (`cabin-compose` kit, or `cabin-screens` / `cabin-gauges`), `V` Views (`cabin-views`, the SystemUI and build-tree path) |
| **Gate** | Interaction class from `CabinInteraction` that the component declares to the Restriction Engine |
| **Today** | Computed from the code, per stack: `Kit` hand-written (`compose.kit`, `cabin-screens`, `cabin-gauges`, or a hand-written `Cabin…View`) · `Spec` hand-written against a spec (ADR 0005 era) · `Scaffold` only a frozen generated placeholder · `New` nothing yet. When the stacks differ it reads like `Kit (C), New (V)`. A word after the status (`heat only`) marks a partial implementation |
| **Phase** | Release phase from the [implementation plan](README.md#5-phases) |

Counts (table rows; a few rows group close variants): 55 primitives, 116 cards
and domain controls, 20 system chrome, 13 cluster and gauge, 16 reference
screens. About 220 catalog entries replace 335 scaffolds; 127 scaffold entries
are merged, left to the platform, moved to OEM extensions or dropped (see
[What is cut](#what-is-cut)).

## Definition of done (applies to every row)

A component is done when all of the following hold. Per-row notes below only
add what is specific to that component.

1. **Spec.** A page under `docs/components/specs/` following the
   `cabin-component-spec` skill: purpose, anatomy, states, tokens used,
   interaction class, restricted-state behavior, parity notes.
2. **Inventory.** An entry in `tools/cabin_components_inventory.py` with the
   new `tier`, `status`, `stacks`, `aaosSurface` and `evidence` fields
   (schema change in Phase 0), regenerated with
   `tools/generate_cabin_components.py`.
3. **Shared model.** State and Action types in `cabin-foundation` (no UI
   imports), with `Signal` for any vehicle value so Stale, Unavailable and
   Fault render honestly.
4. **Compose implementation** in `compose.kit` on Material 3, tokens only (no
   color literals, dimensions from tokens or `CabinKitMetrics`, strings from
   resources), every clickable routed through `cabinGate()`.
5. **Views implementation** when the Stacks column includes `V`, themed from
   the same look through the Theme Kit attributes.
6. **Restricted behavior.** For each of Parked, Idling, Moving, Restricted and
   Unknown the component allows, substitutes (for example slider to stepper,
   keyboard to voice) or blocks, and shows `CabinRestrictedHint` when blocked.
7. **Focus and rotary.** Reachable and operable with rotary and D-pad; focus
   ring from tokens; direct manipulation for continuous values.
8. **Layout.** Correct at the CDD minimum (750 x 480 dp), standard landscape,
   ultrawide and tall portrait; right-to-left mirrored; 200 percent font scale
   does not clip.
9. **Accessibility.** Content and state descriptions, 76 dp touch target,
   4.5:1 text contrast in all six looks, day and night.
10. **Tests.** Unit tests for state and gating; a golden screenshot for six
    looks times two schemes; a Robolectric semantics test.
11. **Catalog and docs.** A catalog demo with the drive-state stepper, KDoc
    with a sample, and a row on the marketing site kit page generated from the
    inventory.
12. **Gates.** `tools/quality.sh` green, `./gradlew apiDump` for the public
    API, `tools/aosp_compile_check.py` green.

## Tier 1: primitives

Small, domain-free building blocks. All ship in `cabin-compose`
(`compose.kit`); the ones marked `V` also ship in `cabin-views` because
SystemUI and car-ui-lib migrations need them.

### Actions and selection

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinButton` | C V | NavigateSimple | Kit | 1 | Filled, tonal, outline and text styles. Both kits have filled, tonal, plain and outline (a 2 dp outline-color edge, `CabinKitDimens.OUTLINE_STROKE`). Views: `CabinButtonView`. |
| `CabinIconButton` | C V | NavigateSimple | Kit | 1 | Icon sizes 44, 36 and 24 dp per Design for Driving. Views: `CabinIconButtonView` with settable button and icon size. |
| `CabinToggleButton` | C V | per use | Kit | 1 | State must be readable without color alone. |
| `CabinSegmentedControl` | C V | per use | Kit | 1 | Max five segments; replaces ButtonGroup. |
| `CabinHoldToConfirmButton` | C V | VehicleAdjust | Kit | 1 | Merges LongPressButton, SafetyActionButton and ConfirmSafetyAction. For trunk, charge port, factory reset. Progress fill, haptic on commit. |
| `CabinChip` and `CabinChipGroup` | C | FilterOrSort or NavigateSimple | Kit | 1 | Assist, filter and suggestion variants. Matches Car App Library 1.9 chips. |
| `CabinSwitch` | C V | per use | Kit | 1 | Views: `CabinSwitchView`, state hoisted like Compose. |
| `CabinCheckbox` | C V | per use | Kit | 1 | car-ui-lib checkbox list item parity. |
| `CabinRadio` and `CabinRadioGroup` | C V | per use | Kit | 1 | |
| `CabinMultiPositionSelector` | C V | per use | Kit | 1 | Off, low, medium, high style levels. Generalizes `CabinLevelDots` and seat heat. Absorbs TriStateToggle. |
| `CabinActionSlot` | C V | per action | Kit | 1 | A user-pinned shortcut slot (dock, control center, steering-wheel key mapping). A small fixed number of slots, not a free canvas. |
| `CabinMenu` | C V | NavigateSimple | Kit | 1 | Short action menu; car-ui-lib shortcuts popup parity. Max items limited while moving. Both kits cap rows with maxItems, lowered by the Restriction Engine under LIMIT_CONTENT, and cut labels under LIMIT_STRING_LENGTH. |

### Input

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinSlider` | C V | per use | Kit | 1 | Tap-to-set and stepped; substitutes to a stepper while moving, because precision drag fails in motion. |
| `CabinStepper` | C V | per use | Kit | 1 | Press-and-hold repeat built in (absorbs PressHoldRepeater). |
| `CabinTextField` | C V | OpenKeyboard | Kit | 1 | Blocked while moving with a voice handoff; honors LIMIT_STRING_LENGTH through the Restriction Engine (`maxStringLength`) on both kits. |
| `CabinSearchField` | C V | OpenKeyboard | Kit | 1 | Voice first; keyboard only when parked. Absorbs Autocomplete. |
| `CabinPinField` | C V | ParkedOnly | Kit | 2 | Keyguard and valet. |
| `CabinNumericKeypad` | C V | ParkedOnly | Kit | 2 | |
| `CabinDialPad` | C V | OpenKeyboard | Kit | 3 | Honors NO_DIALPAD through `CabinCompliance.allowsDialpad`: Compose shows a restricted hint, Views turns the keys off. |
| `CabinPicker` | C | ParkedOnly | Kit | 3 | One wheel or list picker for numbers, options and durations. Merges NumberPicker, WheelPicker, ListPicker, OptionPicker, Dropdown and DurationPicker. Compose kit is the stepped list picker plus CabinTimePicker; no wheel, no date. |
| `CabinDateTimePicker` | C | ParkedOnly | Kit | 4 | Charging and preconditioning schedules. |

### Surfaces and layout

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinBackdrop` | C | Glance | Kit | done | |
| `CabinPanel` | C V | Glance | Kit | 1 | Edge style from the look (none, line, glass). `CabinSurface` (Views: `surfaceBackground`) is the one visual surface every non-interactive kit surface is drawn with (rule CR010). Resolve scaffold name clash. |
| `CabinCard` | C V | NavigateSimple | Kit | 1 | Clickable container; absorbs Tile and SelectionCard. |
| `CabinDivider` | C V | Glance | Kit | 1 | |
| `CabinSectionHeader` | C V | Glance | Kit | 1 | Design for Driving subheader. |
| `CabinScrim` | C V | Glance | Kit | 1 | |
| `CabinSheet` | C V | NavigateSimple | Kit | 2 | Side and bottom variants. Never covers the dock or the driving zone. Merges SideSheet, BottomSheet, ModalDrawer, SideDrawer. |
| `CabinExpandableSection` | C | NavigateSimple | Kit | 3 | Merges Accordion and ExpandableContainer. |
| `CabinAdaptiveScaffold` | C | Glance | Kit | 1 | Single pane, list-detail, supporting pane, split. Add breakpoints at 690, 840, 1280 and 1920 dp wide to match the AOSP OEM token overlays. |
| `CabinPagedList` | C V | NavigateSimple | Kit | 1 | Paged scrolling with up and down buttons, position indicator, alphabet jump, content limiting under LIMIT_CONTENT. CarUiRecyclerView parity. Merges PagedScroll, ScrollButtons, ScrollPositionIndicator, SectionedList, GroupedList, JumpList. Both kits have page buttons, position indicator and content limit; the limit also follows LIMIT_CONTENT through the Restriction Engine (`maxContentItems`). Alphabet jump: `cabinAlphaBuckets` in foundation, `CabinAlphaJump` / `CabinAlphaJumpView` letter grids, `CabinPagedListView.jumpTo`. The Views kit pages a platform ListView, so it adds no RecyclerView dependency. |
| `CabinListItem` | C V | NavigateSimple | Kit | 1 | Content, header, checkbox, radio, switch and two-action variants. Views kit draws selected rows on the primary container; the look's active style (underline, outline) is Compose only so far. |
| `CabinGrid` | C V | NavigateSimple | Kit | 1 | Adaptive columns; app and media grids. |
| `CabinKeyValueRow` | C V | Glance | Kit | 1 | Merges InfoRow and DescriptionList. |
| `CabinAppBar` | C V | NavigateSimple | Kit | 1 | Nav button modes, title, tabs, menu items, search mode, progress. car-ui-lib Toolbar parity. Both kits have nav modes, title, actions, tabs, progress and search mode (a slot that replaces the title and tabs); both back buttons can take system back. |
| `CabinTabs` | C V | NavigateSimple | Kit | 1 | |
| `CabinBackButton` | C V | NavigateSimple | Kit | 1 | Includes the hardware back handler. Views kit handles system back through the platform OnBackInvokedDispatcher (Android 13+), gated; Compose kit lacks it (needs activity-compose). |
| `CabinPager` and `CabinPageIndicator` | C | NavigateSimple | Kit | 3 | Absorbs Carousel. |
| `CabinNavigationRail` | C | NavigateSimple | Kit | 3 | In-app navigation. Absorbs BottomBar. |
| `CabinFocusArea` | C V | Glance | Kit | 1 | Rotary focus area, nudge and focus parking. Wraps car-ui-lib FocusArea in Views; Compose uses the rotary support added in AAOS 25Q4. Compose kit: ring, restore of the last focused child, defaultFocus, initialFocus and in-app nudge (system navigation keys, Shift + D-pad); not yet a RotaryService focus area, no parking. See docs/platforms/rotary.md. |

### Feedback and status

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinDialog` | C V | NavigateSimple | Kit | 1 | Alert, confirm and list-select. AlertDialogBuilder parity. Two actions at most while moving. Views: `CabinDialogView` panel and `CabinDialog.show`. |
| `CabinToast` | C V | Glance | Kit | 1 | Merges Snackbar. One line, one optional action. |
| `CabinBanner` | C V | Glance | Kit | 1 | Merges InlineMessage and Callout. Severity uses the locked safety tier. Compose kit: one CabinBanner on CabinSeverity (Info, Success, Warning, Error); CabinSeverity is shared by toast, pill and state message. |
| `CabinProgressBar` | C V | Glance | Kit | 1 | |
| `CabinProgressRing` | C | Glance | Kit | 1 | |
| `CabinSkeleton` | C | Glance | Kit | 1 | Loading placeholder; absorbs LoadingCollection. |
| `CabinStateMessage` | C V | Glance | Kit | 1 | Empty, error, offline, signed-out, expired-plan and no-permission variants with one resolution action. Service failures are among the most reported problems on AAOS cars. |
| `CabinRestrictedHint` | C V | Glance | Kit | 1 | The single way to say "not while driving". |
| `CabinBadge` | C V | Glance | Kit | 1 | Merges Tag. |
| `CabinStatusPill` | C V | Glance | Kit | 1 | |
| `CabinStepProgress` | C | Glance | Kit | 3 | Setup and pairing flows. |
| `CabinLabel` | C | Glance | Kit | done | |
| `CabinSignalText` | C | Glance | Kit | done | Renders Value, Stale, Unavailable and Fault. |
| `CabinLevelDots` | C | Glance | Kit | done | |
| `CabinIcons` | C V | n/a | Kit | 1 to 4 | Grow to the full set the catalog needs; original drawings only. Views drawables and `views.kit.CabinIcons` are generated from the Compose paths (`tools/generate_cabin_icons.py`). |

## Tier 2: cards and domain controls

Compositions with a vehicle or app domain. Compose first; `V` only where
SystemUI hosts the surface.

### Climate

Evidence: fixed, one-action climate access is the best-supported rule in the
research (Vi Bilägare 2022 and 2026, ADAC, Euro NCAP 2026). Reviewers single
out vent aiming and temperature buried in menus.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinClimateBar` | C V | HvacQuick | Kit | 2 | Persistent strip: driver and passenger temperature at the corners, seat heat, defrost. Positions never move. Hostable as a Scalable UI decor panel. |
| `CabinClimateTile` | C V | HvacPeek | Spec | done | |
| `CabinZoneTemperature` | C V | HvacQuick | Kit | 2 | Plus and minus targets at least 76 dp (Polestar 3 was faulted for small ones). |
| `CabinFanSelector` | C | HvacAdjust | Kit | done | |
| `CabinClimateModeToggle` | C | HvacQuick | Kit | 3 | Add max A/C, eco and auto recirculation. |
| `CabinDefrostControls` | C V | HvacQuick | Kit | 2 | Front, rear, max and mirror heat. Always allowed. |
| `CabinSeatClimateControl` | C V | HvacQuick | Kit | 3 | Heat and ventilation levels; steering-wheel heat. Views: `CabinSeatClimateControlView`, `CabinSeatVentButtonView`. |
| `CabinAirflowSelector` | C | HvacAdjust | Kit | 3 | Preset directions from `HVAC_FAN_DIRECTION_AVAILABLE`. No free-drag vent aiming. |
| `CabinClimatePanel` | C V | HvacAdjust | Kit | 3 | Full panel as an overlay over any app. Views: `CabinClimatePanelView` (content only; the host owns the window). |
| `CabinAirQualityCard` | C | Glance | Kit | 4 | |
| `CabinPreconditionScheduler` | C | ParkedOnly | Kit | 4 | |

### Media

Evidence: CDD 3.14 media rules; AAOS 26Q4 adds minimized media controls
between the system bars; missing steering-wheel track skip drew criticism.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinMediaNowPlaying` | C V | MediaTransport | Spec | done | |
| `CabinNowPlayingCard` | C | MediaTransport | Kit | done | |
| `CabinMiniPlayer` | C V | MediaTransport | Kit | 2 | Minimized control bar; hostable between system bars per 26Q4. Absorbs DockPlayer. |
| `CabinMediaTransport` | C | MediaTransport | Kit | 3 | Add custom-action slots (replaces RatingLike, PodcastControls, ShuffleRepeat). |
| `CabinMediaProgress` | C | MediaTransport | Kit | done | Seek is tap-to-set while moving. |
| `CabinTrackInfo` and `CabinArtwork` | C | Glance | Kit | done | |
| `CabinMediaBrowse` | C | MediaComplex | Kit | 3 | Browse tree honoring browsable and playable content-style hints (`CabinContentStyle`). Folders are MediaComplex; playing is MediaTransport. |
| `CabinQueueList` | C | MediaComplex | Kit | 3 | Current item marked "Now playing"; LIMIT_CONTENT caps the rows. |
| `CabinSourceSwitcher` | C V | NavigateSimple | Kit | 3 | Unavailable sources stay listed, greyed. Views: `CabinSourceSwitcherView`. |
| `CabinRadioCard` | C | MediaTransport | Kit | 3 | Tuner, band, metadata; seek and presets stay usable while driving. |
| `CabinRadioPresets` | C | MediaTransport | Kit | 3 | At most six in a row (`CabinRadioMaxPresets`). |
| `CabinAudioSettingsPanel` | C | VehicleAdjust | Kit | 4 | Fade, balance, equalizer; per-user persistence. |
| `CabinMediaErrorState` | C | NavigateSimple | Kit | 3 | Sign-in or error with a resolution action (CDD 3.14). |
| `CabinVideoPlayerChrome` | C | ParkedOnly | Kit | 5 | Honors NO_VIDEO through the `ParkedOnly` gate: the picture is removed unless parked. A dedicated video check in `cabin-compliance` is a contract change awaiting review. |

### Navigation chrome

Cabin does not render maps. It provides the chrome around a map surface.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinMapContainer` | C | Glance | Kit | 3 | Slot with safe insets for bars and cards; map as backdrop with floating, dockable cards (screens track). The host passes the bar insets as `contentPadding`; four corner slots. |
| `CabinNextTurnCard` | C | Glance | Kit | done | |
| `CabinEtaChip` | C | Glance | Kit | done | |
| `CabinLaneGuidance` | C | Glance | Kit | 3 | |
| `CabinSpeedLimitBadge` | C | Glance | Kit | 3 | Visual first; no beep by default. |
| `CabinRouteCard` | C | NavigateSimple | Kit | 3 | Route options, at most three. |
| `CabinTripSummary` | C | Glance | Kit | 3 | ETA, distance, arrival charge. |
| `CabinPlaceCard` | C | NavigateSimple | Kit | 3 | |
| `CabinPoiChips` | C | FilterOrSort | Kit | 3 | |
| `CabinNavSearch` | C | OpenKeyboard | Kit | 3 | Voice is the default path (a leading "Say a destination" button that works while moving); destination entry is the worst touch task in the studies. |
| `CabinWaypointList` | C | MediaComplex | Kit | 4 | |
| `CabinChargingStopCard` | C | Glance | Kit | 4 | Charging stops inside a route. |
| `CabinNavWidget` | C | NavigateSimple | Kit | 3 | Home card. |

### Communications

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinDialer` | C | OpenComplexApp | Kit | 3 | Recents, contacts and dial pad tabs. Calling from a list is NavigateSimple; the keypad is OpenKeyboard and honors NO_DIALPAD. |
| `CabinIncomingCallAlert` | C V | NavigateSimple | Kit | 2 | Heads-up form; answer and decline only. |
| `CabinInCallCard` | C | NavigateSimple | Kit | 3 | Mute, keypad, end; call timer chip. |
| `CabinMinimizedCall` | C V | NavigateSimple | Kit | 2 | Minimized dialer controls per 26Q4. |
| `CabinContactList` and `CabinContactRow` | C | NavigateSimple | Kit | 3 | LIMIT_CONTENT caps the rows. |
| `CabinMessageAlert` | C V | NavigateSimple | Kit | 2 | Read aloud and reply by voice; honors NO_TEXT_MESSAGE. |
| `CabinConversationList` | C | ParkedOnly | Kit | 3 | Message text only when parked; read aloud and reply by voice stay available while driving, opening a thread is ParkedOnly. |
| `CabinCannedReplyChips` | C | NavigateSimple | Kit | 3 | |
| `CabinBluetoothPairingFlow` | C | ParkedOnly | Kit | 3 | Honors NO_SETUP. |
| `CabinDeviceList` | C | NavigateSimple | Kit | 3 | |
| `CabinProjectionCard` | C V | NavigateSimple | Kit | 3 | Views: `CabinProjectionCardView`. Phone projection as a card with native climate and status staying visible. Projection connectivity is the largest quality complaint in the surveys. |

### Voice and assistant

Evidence: ADAC found voice best for long inputs and useless for hazards; a
J.D. Power and Tongji study found most Chinese users cut back on AI controls
over trust. So: visible confirmation, never the only path.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinAssistantSurface` | C V | Glance | Kit | 5 | Listening, thinking, speaking and result states. Never covers the dock, climate bar or driving zone. Views: `CabinAssistantSurfaceView`. |
| `CabinVoiceMicButton` | C V | NavigateSimple | Kit | 2 | |
| `CabinListeningIndicator` | C V | Glance | Kit | 2 | |
| `CabinSuggestionChips` | C | NavigateSimple | Kit | 5 | "You can say" prompts. |
| `CabinVoiceResultCard` | C | NavigateSimple | Kit | 5 | |
| `CabinVoiceConfirm` | C | NavigateSimple | Kit | 5 | Confirm or cancel before any vehicle action. |

### Vehicle controls

Evidence: export reviews of several cars fault mirrors, steering wheel, regen
and drive modes hidden behind multi-step flows. The VHAL shapes drive three
control patterns: position plus jog, state versus switch, and enabled plus
state plus warning.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinQuickControlTile` | C | VehicleQuick | Kit | done | |
| `CabinPositionControl` | C | VehicleAdjust | Kit | 4 | Generic position plus jog control for the `_POS` and `_MOVE` property pairs. |
| `CabinDoorLockControl` | C V | VehicleQuick | Kit | 4 | Never guesses: an unavailable lock signal shows a dash and does nothing. Views: `CabinDoorLockControlView`. |
| `CabinWindowControl` | C | VehicleAdjust | Kit | 4 | Includes window lock. |
| `CabinMirrorControl` | C | VehicleAdjust | Kit | 4 | Fold, tilt, adjust in one place. |
| `CabinTrunkControl` | C | VehicleAdjust | Kit | 4 | Hold to confirm. |
| `CabinLightControl` | C | VehicleQuick | Kit | 4 | Shows actual state separately from the requested switch. |
| `CabinWiperSettings` | C | VehicleAdjust | Kit | 4 | Settings only. Wipers, indicators, hazards and horn stay physical (Euro NCAP 2026). |
| `CabinDriveModeSelector` | C V | VehicleQuick | Kit | 4 | One screen, one tap per mode. Views: `CabinDriveModeSelectorView`. |
| `CabinRegenSelector` | C | VehicleQuick | Kit | 4 | |
| `CabinSeatAdjust` and `CabinSeatMemory` | C | VehicleAdjust | Kit | 4 | Recall is VehicleAdjust; saving a preset is ParkedOnly. |
| `CabinSteeringAdjust` | C | ParkedOnly | Kit | 4 | Jog pad on `CabinPositionControl`. |
| `CabinAmbientLightCard` | C | VehicleAdjust | Kit | 4 | Can follow the active look. Vendor property; ships with an adapter interface. |
| `CabinTirePressureCard` | C | Glance | Kit | 4 | Unit from the display-units property. |
| `CabinVehicleStatusCard` | C | Glance | Kit | 4 | Doors, windows, trunk open map. |
| `CabinWarningList` | C | Glance | Kit | 4 | Includes service reminders. |
| `CabinTripComputerCard` | C | Glance | Kit | 4 | |
| `CabinValetModeFlow` | C | ParkedOnly | Kit | 5 | |
| `CabinVehicleModelSlot` | C | Glance | Kit | 4 | Slot for an OEM 2D or 3D vehicle view. Cabin ships no 3D engine and no real car model; a neutral silhouette only. |
| `CabinVehicleHotspots` | C | per action | Kit | 4 | Tap points over the vehicle view (doors, trunk, frunk, charge port, lights), each gated through the Restriction Engine (screens track). |

### Energy and charging

Evidence: practical functions (charging, vehicle health) outscore generative
showpieces in the J.D. Power China data.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinEnergyCard` | C | Glance | Kit | done | |
| `CabinRangeDisplay` | C V | Glance | Kit | 4 | Percent and distance together, both as Signals. Views: `CabinRangeDisplayView`. |
| `CabinChargeSessionCard` | C | Glance | Kit | 4 | Rate, time remaining, limit. |
| `CabinChargeLimitControl` | C | VehicleAdjust | Kit | 4 | Stepped. |
| `CabinChargingSchedule` | C | ParkedOnly | Kit | 4 | |
| `CabinChargePortControl` | C | VehicleAdjust | Kit | 4 | |
| `CabinChargingStationCard` | C | NavigateSimple | Kit | 4 | With connector chips. |
| `CabinEnergyFlowDiagram` | C | Glance | Kit | 4 | |
| `CabinConsumptionChart` | C | Glance | Kit | 4 | |
| `CabinSparkline` | C | Glance | Kit | 4 | Token-only trend line for cards (energy, range, trip) (screens track). |
| `CabinTripChargePlanner` | C | OpenComplexApp | Kit | 4 | |
| `CabinFuelLevel` | C V | Glance | Kit | 4 | Combustion and hybrid parity, including the hybrid range breakdown. Views: `CabinFuelLevelView`. |

### Driver assistance and cameras

Evidence: IIHS found visual speed alerts left on in 71 percent of cars and
audible ones in 14 percent; Which? found more than half of owners switch off
at least one feature. Alert escalation and a single place to manage alerts
are the design answer.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinAdasStatusChip` | C V | Glance | Kit | 4 | One state vocabulary: off, enabled, active, driver override, error, unavailable (`CabinAdasState`). Views: `CabinAdasStatusChipView`. |
| `CabinAutomationStateBar` | C V | Glance | Kit | 4 | Persistent, identical on every screen. Views: `CabinAutomationStateBarView`. |
| `CabinAdasSettingsList` | C | VehicleAdjust | Kit | 4 | All assistance and alert settings in one shallow list that shows what is on and off, generated from the enabled, state and warning property triples, with a one-action personal profile. |
| `CabinDriverAttentionAlert` | C V | Glance | Kit | 4 | Escalates visual, then haptic, then audible. The stage comes from the compliance policy (`CabinCompliance.attentionStage`, OEM thresholds; parked and idling never alert, unknown counts as moving). Views: `CabinDriverAttentionAlertView`. |
| `CabinCruiseStatus` | C | Glance | Kit | 4 | Set speed and following gap. |
| `CabinCameraView` | C V | Glance | Kit | 4 | Chrome around a Camera2 surface (EVS is deprecated): view selector, guidelines slot, hitch variant. Views: `CabinCameraChromeView`. |
| `CabinParkingSensorOverlay` | C | Glance | Kit | 4 | |

### Launcher

Evidence: every stack studied converged on a home with map, media and phone
visible plus a persistent dock; fixed card content and non-editable docks were
criticized; moving learned controls in an update is resented.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinHomeScaffold` | C | Glance | Kit | 3 | Pinned driving zone plus card area. Slots are stable across updates; positions follow the driver side, not text direction. |
| `CabinDrivingZone` | C V | Glance | Kit | 3 | Pinned driver-side region for speed, warnings and assistance state, high on the display. Mirrors for left- and right-hand drive (`CabinDriverSide`, physical, not text direction). Apps never cover it. Views: `CabinDrivingZoneView`. |
| `CabinDock` | C V | NavigateSimple | Kit | 2 | Pinned plus recents; editable when parked. |
| `CabinAppGrid` and `CabinAppIcon` | C V | NavigateSimple | Kit | 3 | Apps blocked by terms of service or restrictions show greyed and say why. An app that is not distraction-optimized opens as OpenComplexApp. Views: `CabinAppGridView`, `CabinAppIconView`. |
| `CabinWidgetHost` | C | NavigateSimple | Kit | 3 | Hosts app widgets as cards on a column grid; unavailable widgets say so. |
| `CabinWidgetEditMode` | C | ParkedOnly | Kit | 3 | Includes the picker (`CabinWidgetPicker`). Held while moving with a hint. |
| `CabinRecentsSwitcher` | C | NavigateSimple | Kit | 3 | |
| `CabinControlCenter` | C V | NavigateSimple | Kit | 2 | Pull-down quick controls; editable when parked. |
| `CabinCalmMode` | C | Glance | Kit | 3 | Reduced screen: time, media line, next turn. |
| `CabinSuggestionCard` | C | NavigateSimple | Kit | 3 | What to do and why, with an optional dismiss. |
| `CabinWallpaperPicker` | C | ParkedOnly | Kit | 5 | |

### Settings

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinPreference` family | C V | StatusDeepLinkSettings | Kit | 1 | Parity with the car-ui-lib set: basic, category, switch, primary switch, dropdown, edit text, list, multi-select, radio, seek bar, footer, two-action (plain, icon, switch, text). Every row takes an interaction, so each is UX-restrictable: blocked rows dim and show a lock with "Available when parked" (no restricted toast). Views: `Cabin*PreferenceView` classes in `views.kit`; the Views seek bar is the platform SeekBar tinted from the look. |
| `CabinSettingsScaffold` | C V | NavigateSimple | Kit | 3 | Two-pane menu and detail; one pane with back below 840 dp. Views: `CabinSettingsScaffoldView`. |
| `CabinSettingsSearch` | C | OpenKeyboard | Kit | 3 | Hits show their path; voice while moving. |
| `CabinEntityHeader` | C V | Glance | Kit | 3 | App, device or profile header. Views: `CabinEntityHeaderView`. |
| `CabinUnitsSettings` | C | StatusDeepLinkSettings | Kit | 4 | Bound to the seven display-unit properties. |

### Users and setup

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinProfileSwitcher` | C V | NavigateSimple | Kit | 2 | Includes the guest entry required by the CDD; "Add profile" is ParkedOnly (NO_SETUP). |
| `CabinProfileCard` | C V | Glance | Kit | 2 | |
| `CabinKeyguard` | V | ParkedOnly | Kit | 2 | PIN and pattern (`CabinPatternView`), with the passenger-display variant (pass the zone's interaction). The host keeps and checks the credential; lockout disables entry. Content only, SystemUI owns the window. |
| `CabinSetupScaffold` | C V | ParkedOnly | Kit | 5 | Onboarding, terms, account linking, privacy notice. Views: `CabinSetupScaffoldView`. |

### Passenger and rear displays

Evidence: 35 percent of owners with a passenger screen never use it and it
carries a high problem rate, so this family stays minimal. AAOS still
requires correct multi-display behavior.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinPassengerScaffold` | C V | Glance | Kit | 5 | Chrome for a passenger display; own occupant zone: content is gated against the zone's own state. Views: `CabinPassengerScaffoldView` (installs the zone's compliance host). |
| `CabinZoneMediaControl` | C | MediaTransport | Kit | 5 | Zone media and volume. |
| `CabinDisplayLock` | C V | NavigateSimple | Kit | 5 | Driver locks a rear display. Views: `CabinDisplayLockView`. |
| `CabinHandoffAction` | C | NavigateSimple | Kit | 5 | Send content to another display. |

## System chrome

Views first (`cabin-views`), because this is what SystemUI links. Each has a
Compose twin for apps and previews. From Phase 2 the system bar is assembled
from elements, the way CarSystemUI now is, and every surface must be hostable
inside a Scalable UI panel (AAOS 16 and later fail CTS with Scalable UI
disabled).

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinSystemBar` | V C | NavigateSimple | Spec | 2 | Stays as the preassembled slot bar; new chrome uses the element host below. Deprecation, not a break (ADR 0009). |
| System bar elements | V C | NavigateSimple | Kit | 2 | Home, passenger home, app grid, assistant, control center, notification chip, dock slot, split control, user name panel, volume, OEM extension slot. Views: `CabinBarElement` in `CabinSystemBarHostView`, ordered by RRO string arrays; Compose: `CabinBarItem` in `CabinSystemBarHost`. Same keys and `CabinBarLayout` (cabin-foundation); each element gated by its declared interaction. |
| `CabinStatusBar` | V C | StatusDeepLink | Spec | done | |
| `CabinStatusIcons` | V C | Glance | Kit | 2 | Bluetooth, connectivity, location, media volume (muted), mobile signal, phone call, Wi-Fi as `CabinStatusGlyph`s for the status bar. Null when there is nothing to show; an unknown reading stays visible as degraded. Shared model in `foundation.status`; ids in `CabinStatusIconIds`. |
| `CabinPrivacyChip` | V C | StatusDeepLinkInformational | Kit | 2 | Microphone and camera; stays visible while moving, the panel opens when parked. |
| `CabinHeadsUpNotification` | V C | NavigateSimple | Kit | 2 | Two actions at most. |
| `CabinNotificationCenter` | V C | NavigateSimple | Kit | 2 | |
| `CabinNotificationCard` | V C | NavigateSimple | Kit | 2 | Play and mute actions for car-extended notifications (CDD 3.8.3). |
| `CabinQuickControls` | V C | per row | Kit | 2 | Quick control rows in the style of car-qc-lib. |
| `CabinVolumeDialog` | V C | MediaTransport | Kit | 2 | One row per volume group. |
| `CabinBrightnessControl` | V C | VehicleQuick | Kit | 2 | |
| `CabinUserSwitcher` | V | NavigateSimple | Kit | 2 | Full-screen grid and transition; content only, SystemUI owns the window. |
| `CabinSystemDialog` | V | NavigateSimple | Kit | 2 | Scrim plus `CabinDialogView` panel; scrim tap and Back ask to dismiss. Content only, SystemUI owns the window. |
| `CabinSystemToast` | V | Glance | Kit | 2 | App icon and two lines for the platform `Toast`; no actions. Content only, SystemUI owns the window and timing. |
| `CabinBlockingScreen` | V C | Glance | Kit | 2 | Shown over a non-optimized activity while driving; keeps media and call controls reachable. |
| `CabinHardKeyFeedback` | V C | Glance | Kit | 2 | Brief on-screen confirmation when a physical control changes volume, temperature or drive mode, so hardware and screen never disagree. |
| `CabinDisplayInputLock` | V C | NavigateSimple | Kit | 2 | Screen-cleaning mode. |
| `CabinPowerMenu` | V | ParkedOnly | Kit | 5 | Views: `CabinPowerMenuView`, content for the host's window. |
| `CabinUpdateProgress` | V C | Glance | Kit | 5 | Update install, a plain "what changed" card, and settings carried over. Views: `CabinUpdateProgressView`. |
| `CabinPanelHost` | V | n/a | New | 2 | Glue that lets Cabin chrome live in Scalable UI task and decor panels, plus a reference `window_states` configuration. |

## Cluster and gauges

`cabin-gauges`, opt-in, never a SystemUI dependency. These are quality-managed
content only. Legally required telltales belong to the OEM's safety renderer
(AAOS Display Safety); Cabin does not draw them as the source of truth.

Evidence: drivers want less on the cluster; dense forward-view content hurts.
A 2024 recall of about 2.2 million cars was for warning text below the
3.2 mm legal minimum, so text size on the cluster is a tested rule.

| Component | Stacks | Gate | Today | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| `CabinArcGauge`, `CabinLinearGauge`, `CabinRadialGauge` | C | Glance | Kit | 5 | Canvas primitives with needle and tick scale. |
| `CabinSpeedDisplay` | C | Glance | Kit | 5 | Digital and dial; unit from the display-units property. |
| `CabinPowerMeter` | C | Glance | Kit | 5 | Power and regen; tachometer variant. |
| `CabinGearIndicator` | C | Glance | Kit | 5 | |
| `CabinSpeedLimitIndicator` | C | Glance | Kit | 5 | |
| `CabinTelltaleStrip` | C | Glance | Kit | 5 | Secondary indicators only, ISO 2575 color meaning (`CabinTelltaleColor`), labels never below the label role; unknown state shown muted, never hidden. |
| `CabinClusterNavCard` | C | Glance | Kit | 5 | |
| `CabinClusterMediaCard` | C | Glance | Kit | 5 | |
| `CabinClusterAssistView` | C | Glance | Kit | 5 | Lane edges and the lead vehicle at its following gap, minimal. An unknown edge is dashed, never hidden. |
| `CabinClusterWarningOverlay` | C | Glance | Kit | 5 | |
| `CabinClusterModeSwitcher` | C | Glance | Kit | 5 | Full, minimal and calm. |
| `CabinHudPrimitives` | C | Glance | Kit | 5 | Speed, next turn, limit. Nothing else. |
| `CabinClusterTheme` | C | n/a | Kit | 5 | The six looks applied to the cluster. |

## Tier 3: reference screens

`cabin-screens`, opt-in, apps only. Each screen takes state and emits actions;
no vehicle access inside.

| Screen | Today | Phase | Notes |
| --- | --- | --- | --- |
| Home (H1 Split) | Done | 3 | Add widget editing, calm mode and the projection card. |
| Media (M2 Art hero) | Done | 3 | Add browse, queue, sources and radio. |
| Climate (C4 Panel) | Done | 3 | Add airflow, rear zone and ventilation. |
| Navigation overview | Planned | 3 | Chrome around a map slot. |
| Phone | Planned | 3 | |
| App launcher | Planned | 3 | |
| Notification and control center | Planned | 2 | |
| Settings | Planned | 3 | |
| Vehicle controls | Planned | 4 | |
| Energy and charging | Planned | 4 | |
| Driver assistance | Planned | 4 | |
| Cameras | Planned | 4 | |
| Profiles and setup | Planned | 5 | |
| Assistant | Planned | 5 | |
| Cluster reference | Planned | 5 | In the gauges sample, not `cabin-screens`. |
| Passenger home | Planned | 5 | |

Every screen ships in four layouts: CDD minimum (750 x 480 dp), standard
landscape, ultrawide and tall portrait. Today only 1920 x 720 is rendered.

## What is cut

127 scaffold entries do not get a hand-written component of their own. The scaffolds
stay frozen until removed in a major version.

| Disposition | Entries |
| --- | --- |
| **Merged into another component** | ButtonGroup, LongPressButton, SafetyActionButton, PressHoldRepeater, TriStateToggle, ToggleTile, SelectionCard, Tile, Snackbar, InlineMessage, Callout, Tag, Accordion, SideSheet, BottomSheet, ModalDrawer, SideDrawer, PagedScroll, ScrollButtons, ScrollPositionIndicator, SectionedList, GroupedList, JumpList, InfoRow, DescriptionList, Carousel, BottomBar, NumberPicker, WheelPicker, ListPicker, OptionPicker, Dropdown, DurationPicker, TimePicker, DatePicker, Autocomplete, DockPlayer, ShuffleRepeat, RatingLike, PodcastControls, HdMetadataCard, StationList, EmptyState, ErrorState, OfflineState, NoPermissionState, LoadingCollection, SteeringWheelHeat, MirrorHeat, RecircToggle, AutoAcToggle, EcoToggle, HitchView, ViewSelector, ServiceReminder, HybridRangeBreakdown, ChargePrecondition, ConnectorTypeChip, WidgetPicker, ProfileCreate, EulaConsent, AccountLinking, PrivacyNotice, OnboardingWizard |
| **Left to the platform or the app** | SplashScreen, BiometricPrompt, RotaryTextEntry, DeepLinkHelper, HardwareBackHandler (folded into back button), JunctionView, TrafficIndicator, RangeOnMap, ParkingAvailability, FavoritesList, MessageBubble, Voicemail |
| **OEM extension, not core** | FragranceControl, SunroofControl, SuspensionControl, SteeringFeel, TractionControl, DigitalKey, AutoParkFlow, DashcamControls, RecordingsList, V2xControls, EcallUi, LyricsView, AudioVisualizer, VehicleModelView (slot only) |
| **Dropped as phone-first or low value** | Fab, SplitButton, ActionRow, MultiSelectToolbar, Breadcrumbs, WizardStepper, Spacer, StickyHeader, PullFreeRefresh, DataTable, TimelineList, SectionContainer, Tooltip, OtpField, MaskedInput, MultilineText, RangeSlider, DialKnob, ColorPicker, RatingInput, GesturePad, TranscriptionField, BargeInIndicator, MultiZoneVoice, YouCanSayBar, EcoScore, FluidLevels, Battery12v, GForce, SegmentedGauge, Screensaver, WelcomeScreen, ChildLockNotice, SharedContentPattern, ClusterCenterHandoff, PaneDivider, CollapsibleSidePanel |

OEM extensions are supported through slots and the
[extension model](../components/extension-model.md), not core components.

## Related

- [Implementation plan](README.md)
- [Marketing site plan](marketing-site.md)
- [Inventory taxonomy](../components/README.md)
- [ADR 0006](../adr/0006-material3-looks-and-tiers.md)
