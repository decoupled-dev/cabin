# Changelog

All notable changes to Cabin. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow
[Semantic Versioning](https://semver.org/) as set out in
[ADR 0010](docs/adr/0010-release-and-support-policy.md): every `cabin-*`
artifact ships under one version, and before 1.0 a minor version may break
Experimental APIs.

## [Unreleased]

### Changed

- One kit type ramp for both stacks (ADR 0012). The token file gains
  `cabin.type.ramp`: eight steps with size, line height and which of the
  look's font and weight slots they use. Compose `CabinLookType` now reads it
  (no visual change); the Views kit now resolves text through it with
  `CabinThemeResolver.resolveTextStyle` and `CabinTypefaces`, so Views kit
  text is the Compose size (it was about 0.6×) and takes the look's fonts
  (Precision mono labels, Mono serif numerals). New quality rule CR011 keeps
  kit text on the ramp. `type.role` is unchanged and stays the chrome ramp.

### Added

- Catalog app **Kit** tab: every hand-written component by catalog section,
  Compose beside Views, in any look, scheme and drive state, with a page that
  shows one component in all six looks, day and night. The same specimens
  render one golden per component (`:catalog:verifyRoborazziDebug`), and
  `KitCoverageTest` fails when a built component has no specimen. The
  component list is generated from the catalog (`KitManifest`).
- `CabinSurface` (Compose) and `surfaceBackground` (Views kit): the one
  visual surface every non-interactive kit surface is drawn with: look shape,
  fill, content color and the look's edge. `CabinPanel`, `CabinCard`,
  `CabinStatusPill`, `CabinAdasStatusChip`, `CabinEtaChip` and 26 other
  components now draw through it instead of building their own `Surface`, so
  a change to a look's surface or edge reaches all of them. New quality rule
  CR010 fails a hand-built visual surface in the kit, screens or gauges.

- `CabinStatusIcons` on both stacks: glyphs for the automotive status icon
  set (Bluetooth, connectivity, location, muted media, mobile signal,
  phone call, Wi-Fi) for the status bar. Shared model in
  `cabin-foundation` `foundation.status`. New icons: `Airplane`,
  `VolumeOff`.

- `cabin-compliance`: driver attention alert policy. `AttentionPolicy` and
  `CabinCompliance.attentionStage` map the drive state and how long the
  driver has been inattentive to a stage, using OEM `AttentionThresholds`.
  Parked and idling never alert; an unknown drive state counts as moving.
  `CabinAttentionStage` in foundation is now an alias of `AttentionStage`.

- New opt-in module `cabin-car` / Soong `CabinCar` (Experimental,
  ADR 0008): adapters from Car APIs to kit state. `CarPropertySource`
  reads `CarPropertyManager` as `Signal`s (unavailable, error and missing
  permission stay explicit); `CabinCarUnits` (the seven display-unit
  properties as `CabinUnitSetting`), `CabinCarClimate` (builds
  `CabinClimateState`, applies `CabinClimateAction`), `CabinCarEnergy`
  (battery, fuel, range), `CabinCarOccupants` and `CarOccupantZoneSource`,
  `CabinCarAudio` and `CarVolumeEvents` (volume group rows; reading levels
  stays with the privileged host), and `CabinVendorSource` for OEM vendor
  properties. `android.car` is compile-only; no UI framework.

- System bar element host: `CabinSystemBarHostView` with
  `CabinBarElement` (Views) and `CabinSystemBarHost` with `CabinBarItem`
  (Compose). Standard elements: home, passenger home, app grid,
  assistant, control center, notification chip, split, volume, user
  panel, dock slots and an OEM extension. Order comes from
  RRO-replaceable string arrays (`cabin_system_bar_start`, `_center`,
  `_end`) or a `CabinBarLayout`; each element is gated by its declared
  interaction, fail closed. Foundation `CabinBarKeys`, `CabinBarSlot`,
  `CabinBarLayout`. Icons `Notifications`, `Split`, `ControlCenter`.

- `CabinClusterAssistView` (cabin-gauges): lane edges and the lead
  vehicle at its following gap; foundation `CabinClusterAssistState` and
  `CabinLaneSide`.

- `CabinSetupScaffold` / `CabinSetupScaffoldView`: setup steps
  (onboarding, terms, account linking, privacy notice) with step count,
  progress, a content slot, and Back, Skip and Next or a per-step label
  such as "Agree"; every action is `ParkedOnly` (NO_SETUP). Foundation
  `CabinSetupStep` and `CabinSetupAction`.

- `CabinVideoPlayerChrome` (the picture is removed, not covered, unless
  the engine allows `ParkedOnly`; audio controls stay),
  `CabinValetModeFlow` (limits, turn on, turn off through the host's PIN
  check) and `CabinWallpaperPicker` (selectable cards, host thumbnails).
  Foundation `CabinValetState`/`Action` and `CabinWallpaper`. Replaces the
  generated `CabinVideoPlayerChrome` and `CabinWallpaperPicker` scaffolds.

- System chrome: `CabinPowerMenuView` (turn off screen, restart, power
  off; `ParkedOnly`) and `CabinUpdateProgress` / `CabinUpdateProgressView`
  (download and install progress, Install when parked, Try again, and a
  plain "what changed" card with the settings carried over). Foundation
  `CabinPowerOption`, `CabinUpdatePhase` and `CabinUpdateState`. Replaces
  the generated `CabinUpdateProgress` scaffold.

- Passenger displays: `CabinPassengerScaffold` / `CabinPassengerScaffoldView`
  (content gated by the Restriction Engine against the display's own
  occupant-zone state; lock panel while the driver has it locked),
  `CabinZoneMediaControl` (mini player and zone volume),
  `CabinDisplayLock` / `CabinDisplayLockView` and `CabinHandoffAction`.
  Foundation `CabinZoneDisplay` and `CabinHandoffTarget`. Replaces the
  generated `CabinPassengerScaffold` and `CabinDisplayLock` scaffolds.

- Voice: `CabinAssistantSurface` / `CabinAssistantSurfaceView`
  (indicator, transcript, response, close and a content slot; changes
  announced politely), `CabinSuggestionChips` ("You can say"),
  `CabinVoiceResultCard` (numbered so the driver can say the number) and
  `CabinVoiceConfirm` (confirm or cancel before a vehicle action). All
  `NavigateSimple`: voice stays usable while moving. Foundation
  `CabinAssistantState` and `CabinVoiceResult`. Replaces the generated
  `CabinAssistantSurface` and `CabinSuggestionChips` scaffolds.

- Cluster in `cabin-gauges`: `CabinTelltaleStrip` (secondary indicators,
  ISO 2575 color meaning from tokens, unknown state shown muted, labels
  never below the label role), `CabinClusterNavCard`,
  `CabinClusterMediaCard`, `CabinClusterWarningOverlay`,
  `CabinClusterModeSwitcher` (full, minimal, calm), `CabinHudPrimitives`
  (speed, next turn, limit) and `CabinClusterTheme` (any look, night by
  default). Foundation `CabinTelltale`, `CabinTelltaleColor` and
  `CabinClusterMode`. Replaces the generated `CabinTelltaleStrip` and
  `CabinClusterModeSwitcher` scaffolds.

- Cluster gauges in `cabin-gauges`: `CabinArcGauge`, `CabinRadialGauge`
  (tick scale and needle) and `CabinLinearGauge`, all with warning and
  critical bands; `CabinSpeedDisplay` (digits or dial), `CabinPowerMeter`
  (power and regeneration around zero; tachometer with a 0-based scale),
  `CabinGearIndicator` and `CabinSpeedLimitIndicator`. Foundation
  `cluster` package: `CabinGaugeScale`, `CabinGear`, `CabinGearState`.
  Replaces the generated `CabinRadialGauge`, `CabinLinearGauge`,
  `CabinArcGauge`, `CabinPowerMeter`, `CabinGearIndicator` and
  `CabinSpeedLimitIndicator` scaffolds; the component generator now skips
  kit rows in the gauges family.

- Docs: [compliance checklist](docs/compliance/checklist.md) with the
  full gate matrix for every interaction and a pre-ship checklist.

- Trips and air: `CabinChargingStationCard` (connector chips with power
  and free count; none free is a warning), `CabinChargingStopCard`,
  `CabinTripChargePlanner` (arrival charge, total time, stops, Start) and
  `CabinAirQualityCard` (inside and outside bands, PM2.5, recirculation
  offer on `HvacQuick`). Foundation `CabinConnector`,
  `CabinChargingStation`, `CabinChargingStop`, `CabinTripChargePlan`,
  `CabinAirQuality` and `CabinAirQualityState`. Replaces the generated
  `CabinChargingStationCard` and `CabinTripChargePlanner` scaffolds.

- Schedules: `CabinDateTimePicker` (day picker over the coming days, then
  `CabinTimePicker`), `CabinChargingSchedule` (switch rows such as
  "Mon–Fri · 11:00 PM–6:00 AM", host editor on tap, Add) and
  `CabinPreconditionScheduler` (on/off, ready-by time, repeat days in the
  locale's week order). All `ParkedOnly`. Foundation `CabinScheduleWindow`,
  `CabinScheduleAction`, `CabinPreconditionState` and
  `CabinPreconditionAction`. Replaces the generated `CabinChargingSchedule`
  scaffold.

- `CabinUnitsSettings` (the seven display-unit properties, one segmented
  choice each), `CabinAudioSettingsPanel` (fade, balance, equalizer and
  reset; `VehicleAdjust`; the host persists per user) and
  `CabinWaypointList` (ordered stops with move and remove; editing is
  `MediaComplex`). Foundation `CabinUnitProperty`/`Option`/`Setting`,
  `CabinAudioSettingsState`/`Action`, `CabinEqBand`, `CabinWaypoint` and
  `CabinWaypointAction`. Replaces the generated `CabinWaypointList`
  scaffold.

- Cameras: `CabinCameraView` / `CabinCameraChromeView` (selector, Camera2
  surface slot and guidelines slot, hitch variant; switching is
  `VehicleQuick`) and `CabinParkingSensorOverlay` (front and rear zones,
  nearest distance spoken). Foundation `CabinCamera`, `CabinCameraState`
  and `CabinParkingSensorState`. Replaces the generated `CabinCameraView`
  scaffold.

- Driver assistance: `CabinAdasStatusChip` / `CabinAdasStatusChipView`
  with one state vocabulary (`CabinAdasState`), `CabinAutomationStateBar`
  / `CabinAutomationStateBarView`, `CabinAdasSettingsList` (one shallow
  list plus a one-action personal profile), `CabinDriverAttentionAlert` /
  `CabinDriverAttentionAlertView` (stage from the host; haptics from
  Haptic up; sound is the host's) and `CabinCruiseStatus`. New foundation
  package `adas`. Replaces the generated `CabinAdasStatusChip` scaffold.

- Energy: `CabinRangeDisplay` / `CabinRangeDisplayView` (percent and
  distance together), `CabinFuelLevel` / `CabinFuelLevelView` (with the
  hybrid electric range), `CabinChargeSessionCard`, `CabinChargeLimitControl`
  (stepped), `CabinChargePortControl`, `CabinSparkline`,
  `CabinConsumptionChart` and `CabinEnergyFlowDiagram`. Foundation
  `CabinChargeSessionState`, `CabinChargeLimitState`,
  `CabinChargePortState`/`Action`, `CabinFuelState`,
  `CabinConsumptionPoint` and `CabinEnergyFlow`. Replaces the generated
  `CabinChargeSessionCard`, `CabinEnergyFlowDiagram`,
  `CabinConsumptionChart` and `CabinFuelLevel` scaffolds.

- Vehicle status: `CabinTirePressureCard` (display unit, vehicle's low
  flag), `CabinVehicleStatusCard` (open doors, windows, trunk; unknown is
  never counted as closed), `CabinWarningList` (most severe first,
  service reminders), `CabinTripComputerCard` (reset is hold-to-confirm
  and `ParkedOnly`), `CabinVehicleModelSlot` (OEM view or a neutral
  outline), `CabinVehicleHotspots` (each gated by its own interaction)
  and `CabinAmbientLightCard`. Foundation `CabinPressureUnit` and
  `cabinFormatPressure`, `CabinTire`, `CabinOpening`,
  `CabinVehicleWarning`, `CabinTripStat`, `CabinHotspot` and the ambient
  light state. Replaces the generated `CabinWarningList` scaffold.

- Adjust controls: `CabinPositionControl` (press-and-hold jog for
  `_POS`/`_MOVE` pairs; every Start is paired with a Stop, including
  when the gate closes mid-press), `CabinWindowControl` (with rear window
  lock), `CabinMirrorControl`, `CabinSeatAdjust`, `CabinSeatMemory`
  (recall `VehicleAdjust`, save `ParkedOnly`), `CabinSteeringAdjust`
  (`ParkedOnly`), `CabinTrunkControl` (hold to confirm) and
  `CabinWiperSettings` (settings only). Replaces the generated
  `CabinWindowControl`, `CabinMirrorControl`, `CabinTrunkControl` and
  `CabinSeatMemory` scaffolds.

- Quick vehicle controls (`VehicleQuick`, usable while moving):
  `CabinDoorLockControl` / `CabinDoorLockControlView`, `CabinLightControl`
  (requested switch plus actual lamp state), `CabinDriveModeSelector` /
  `CabinDriveModeSelectorView` and `CabinRegenSelector`. New foundation
  package `vehicle` with `CabinLightMode`, `CabinLightState`,
  `CabinDriveMode`, `CabinDriveModeState` and `CabinRegenState`. Replaces
  the generated `CabinLightControl`, `CabinDriveModeSelector` and
  `CabinRegenSelector` scaffolds.

- `CabinHomeScaffold`: H1 Split home layout with the driving zone pinned
  on the driver's physical side, a primary area and a fixed column of
  card slots that stay put when content comes and goes.

- `CabinClimatePanelView`: the full climate panel for Views hosts (zone
  temperatures, fan, A/C, recirculation, sync, airflow presets, defrost,
  seat climate with steering-wheel heat), content only for an overlay the
  host owns.

- `CabinMediaBrowse`: one level of a media browse tree; folders and
  playable items follow the app's content-style hints (`CabinContentStyle`
  list or grid), back through the path, loading and empty states, and a
  hint while the engine holds browsing. Foundation `CabinMediaItem`,
  `CabinMediaBrowseState` and `CabinMediaBrowseAction`.

- Launcher widgets: `CabinWidgetHost` (cards on a column grid, spans,
  unavailable notice), `CabinWidgetPicker` and `CabinWidgetEditMode`
  (remove, move earlier, add, done; `ParkedOnly`, held with a hint while
  moving). Foundation `CabinWidget` and `CabinWidgetEditAction`. Replaces
  the generated `CabinWidgetHost`, `CabinWidgetPicker` and
  `CabinWidgetEditMode` scaffolds.

- `CabinNavSearch` (voice first, typed search held while moving, recents,
  POI chips, empty state) and `CabinProjectionCard` /
  `CabinProjectionCardView` (projected surface while connected; status and
  Reconnect otherwise). Foundation `CabinProjectionState`,
  `CabinProjectionStatus` and `CabinProjectionAction`.

- Settings: `CabinSettingsScaffold` / `CabinSettingsScaffoldView` (menu
  and page side by side from 840 dp, one pane with back below) and
  `CabinSettingsSearch` (hits with their path, empty state, voice while
  moving). Foundation `CabinSettingsPage` and `CabinSettingsSearchResult`.
  Replaces the generated `CabinSettingsSearch` scaffold.

- Climate: seat ventilation (`CabinClimateZone.seatVentLevel`,
  `CabinSeatVentButton` / `CabinSeatVentButtonView`), heated steering
  wheel (`CabinClimateState.steeringHeatOn`), `CabinSeatClimateControl` /
  `CabinSeatClimateControlView`, and `CabinAirflowSelector` (presets from
  `CabinAirflow`, `HvacAdjust`). New `CabinClimateAction` cases
  `SeatVentCycle`, `ToggleSteeringHeat` and `SetAirflow`: hosts with an
  exhaustive `when` over the actions must handle them.

- `CabinDrivingZone` / `CabinDrivingZoneView` (speed, warning and
  assistance slots on the driver's physical side, `CabinDriverSide`),
  `CabinCalmMode` (time, media line, next turn) and `CabinEntityHeader` /
  `CabinEntityHeaderView` for app, device and profile pages.

- Launcher: `CabinAppGrid` and `CabinAppIcon` with Views twins
  `CabinAppGridView` and `CabinAppIconView` (an app that is not
  distraction-optimized opens as `OpenComplexApp`, so the engine greys it
  while moving; unavailable apps stay greyed; both say why),
  `CabinRecentsSwitcher` and `CabinSuggestionCard`. Foundation
  `CabinLauncherApp` and `CabinRecentTask`. Replaces the generated
  `CabinAppGrid`, `CabinAppIcon`, `CabinRecentsSwitcher` and
  `CabinSuggestionCard` scaffolds.

- Communications (Compose): `CabinDialer` (Recents, Contacts and Keypad
  tabs), `CabinInCallCard` (mute, keypad in place, end),
  `CabinContactList` and `CabinContactRow`, `CabinConversationList`
  (message text only when parked; read aloud and reply by voice while
  driving), `CabinCannedReplyChips` (four at most), `CabinDeviceList`
  ("Add device" ParkedOnly) and `CabinBluetoothPairingFlow` (ParkedOnly,
  `NO_SETUP`). Foundation `comms` phone, message and Bluetooth models.
  Replaces the generated `CabinDialer`, `CabinContactList`,
  `CabinConversationList`, `CabinCannedReplyChips` and `CabinDeviceList`
  scaffolds.
- `CabinCompliance.allowsDialpad` for `NO_DIALPAD`: the Compose
  `CabinDialPad` shows a restricted hint and `CabinDialPadView` turns its
  keys off while it is active.

- Navigation chrome (Compose): `CabinMapContainer` (OEM map backdrop and
  four corner slots inside the bars' insets), `CabinLaneGuidance`,
  `CabinSpeedLimitBadge` (ring or rectangle sign; over the limit is
  visual only), `CabinRouteCard` (three options at most, then Start),
  `CabinTripSummary`, `CabinPlaceCard` (Go, and Call with a phone
  number), `CabinPoiChips` and `CabinNavWidget` (next turn during
  guidance, otherwise "Where to?" with two saved places). Foundation
  `maps` models carry provider-formatted strings; Cabin never computes
  routes. Replaces the generated `CabinMapContainer`, `CabinRouteCard`,
  `CabinLaneGuidance`, `CabinPlaceCard`, `CabinPoiChips`,
  `CabinTripSummary` and `CabinNavWidget` scaffolds.

- Media library pieces: `CabinQueueList` (current item marked, capped
  under `LIMIT_CONTENT`), `CabinSourceSwitcher` with a Views twin
  `CabinSourceSwitcherView` (unavailable sources greyed), `CabinRadioCard`
  (band, frequency, station, broadcast text, seek and play) and
  `CabinRadioPresets` (at most six), all `MediaTransport` or as the
  catalog gates them, and `CabinMediaErrorState` for sign-in and error
  states with one resolution action (CDD 3.14). Foundation
  `CabinMediaQueueItem`, `CabinMediaSource`, `CabinRadioState`,
  `CabinRadioStation` and their actions. Replaces the generated
  `CabinQueueList`, `CabinSourceSwitcher` and `CabinRadioPresets`
  scaffolds; their generated foundation models stay.

- Brand overlay demo: `tools/generate_cabin_overlays.py` now builds one
  token base and RRO pair per file in `tokens/brands/`, and a second
  fictional brand, Alderfinch Motors on the Precision look, joins
  Northwind Motors. Brand ids must be unique.

- `CabinKeyguardView` (Views, content only): PIN keypad or pattern grid,
  whose lock screen it is, and one message line for a wrong entry, the
  lockout countdown or "Available when parked". Entry is `ParkedOnly` by
  default; a passenger display passes its zone's interaction. The host
  keeps and checks the credential: foundation `CabinKeyguardState` carries
  only how much has been entered, and `CabinKeyguardAction` reports
  digits, deletes and pattern cells. `CabinPatternView` adds a dot skipped
  over in a straight line, as the platform does.

- Views platform surfaces, content only (SystemUI owns their windows):
  `CabinSystemDialogView` (scrim plus dialog panel; the scrim tap and Back
  ask to dismiss), `CabinSystemToastView` (app icon and two lines, no
  actions) and `CabinUserSwitcherView` (full-screen profile grid with the
  guest entry, plus the "Switching to…" transition).

- `CabinBlockingScreen` / `CabinBlockingScreenView`: shown over an app that
  is not distraction-optimized while driving; names the app, offers an
  optional exit, and keeps a bottom slot for the mini player or minimized
  call so media and call controls stay reachable.

- `CabinControlCenter` / `CabinControlCenterView`: the pull-down panel,
  composed of the profile card, brightness and quick controls; every
  control keeps its own gate and the edit entry is `ParkedOnly`.

- Profiles on both stacks: `CabinProfileAvatar`, `CabinProfileCard` and
  `CabinProfileSwitcher` (current profile marked, the CDD guest entry
  always present, "Add profile" gated `ParkedOnly`), with Views twins.
  Foundation `CabinProfile`, `CabinProfileSwitcherState`,
  `CabinProfileAction` and `cabinInitials`; `Person` and `PersonAdd`
  icons. Replaces the generated `CabinProfileSwitcher` and
  `CabinProfileCard` scaffolds; their generated foundation models stay.

- `CabinQuickControls` / `CabinQuickControlsView`: quick control rows in
  the style of car-qc-lib (switch, action, stepped level), each gated by
  its own interaction. Foundation `CabinQuickControl`,
  `CabinQuickControlKind` and `CabinQuickControlAction`.

- `CabinPrivacyChip` / `CabinPrivacyChipView`: microphone and camera
  in-use chip for the status bar, hidden when idle, small pill with a full
  touch target; the privacy panel follows `StatusDeepLinkInformational`
  (held while moving, the chip stays visible). New `Wifi`, `Location` and
  `Camera` icons complete the CDD status icon set.

- Voice on both stacks: `CabinVoiceMicButton` (filled while listening,
  inert when unavailable, `NavigateSimple`) and `CabinListeningIndicator`
  (bars sized from the host's input level, no animation of its own, polite
  live region), with Views twins. Foundation `CabinVoicePhase` and
  `cabinListeningBarHeights`. Replaces the generated `CabinVoiceMicButton`
  and `CabinListeningIndicator` scaffolds; their generated foundation
  models stay.

- `CabinHardKeyFeedback` / `CabinHardKeyFeedbackView` (brief, read-only
  confirmation of a physical control change, polite live region; the host
  times it) and `CabinDisplayInputLock` / `CabinDisplayInputLockView`
  (screen-cleaning mode that swallows touches and unlocks on a full hold).
  New `Thermometer` icon and `HARD_KEY_FEEDBACK_WIDTH`.

- `CabinVolumeDialog` / `CabinVolumeDialogView` (one row per volume group,
  mute and a stepped slider, `MediaTransport`) and `CabinBrightnessControl`
  / `CabinBrightnessControlView` (slider plus an optional adaptive toggle,
  `VehicleQuick`); both work while moving and are panel-hostable. Foundation
  models `CabinVolumeGroup`, `CabinVolumeAction`, `CabinBrightnessState` and
  `CabinBrightnessAction`.

- Notifications on both stacks: `CabinNotificationCard`,
  `CabinHeadsUpNotification` (two buttons at most) and
  `CabinNotificationCenter` (clear all, `LIMIT_CONTENT`, empty state), with
  Views twins. Message text follows `allowsMessageText`; play and mute
  buttons get icons (CDD 3.8.3). Foundation models `CabinNotification`,
  `CabinNotificationButton` and `CabinNotificationAction`. Replaces the
  generated `CabinNotificationCenter` and `CabinHeadsUpNotification`
  scaffolds; their generated foundation models stay.

- Call and message alerts on both stacks: `CabinIncomingCallAlert`,
  `CabinMinimizedCall` (panel-hostable, call time, mute, end) and
  `CabinMessageAlert` (read aloud and reply by voice, two actions at most),
  with Views twins. New foundation models `CabinCallState`,
  `CabinMessageAlertState` and `cabinFormatCallTime`, and the `MicOff`,
  `CallEnd` and `Message` icons.
- `UxRestriction.NoTextMessage`, mapped from `UX_RESTRICTIONS_NO_TEXT_MESSAGE`,
  and `CabinCompliance.allowsMessageText(state)` (parked only, fails closed);
  hosts on both stacks expose it.

- `CabinMiniPlayer` / `CabinMiniPlayerView`: minimized media bar on
  `CabinMediaNowPlayingState` (artwork slot, title and artist, transport
  allowed in every drive state, open-source gated as `NavigateSimple`, thin
  progress line), panel-hostable. Replaces the generated `CabinMiniPlayer`
  scaffold; its generated foundation models stay.

- Climate bar and defrost controls on both stacks: `CabinClimateBar` /
  `CabinClimateBarView` (zones by physical side in every layout direction,
  positions never move, panel-hostable) and `CabinDefrostControls` /
  `CabinDefrostControlsView`. `CabinClimateState` gains optional
  `maxDefrostOn` and `mirrorHeatOn`, with `ToggleMaxDefrost` and
  `ToggleMirrorHeat` actions (exhaustive `when` over `CabinClimateAction`
  needs the two new branches). New `CabinSeatHeatButtonView` and the
  `MirrorHeat` icon.

- Views twins for kit pieces Compose already had: `CabinPinFieldView`,
  `CabinNumericKeypadView`, `CabinDialPadView` (keys keep telephone order
  in right-to-left layouts), `CabinZoneTemperatureView`, `CabinDockView` and
  `CabinSheetView` (end and bottom). Their sizes moved into `CabinKitDimens`
  (pin cells, keys, bar control, dock, sheet) and are parity-tested; the
  Compose dock no longer hardcodes its icon and padding.

- Alphabet jump on both stacks: `cabinAlphaBuckets(labels)` in
  `cabin-foundation`, the `CabinAlphaJump` / `CabinAlphaJumpView` letter
  grids (gated, `NavigateSimple` by default) and `CabinPagedListView.jumpTo`.

- App bar search mode on both stacks: `CabinAppBar(search = { ... })` and
  `CabinAppBarView.setSearch(view)` put a search field in place of the
  title and tabs, keeping navigation and actions (car-ui-lib
  `Toolbar.State.SEARCH` parity).
- `CabinBackButton(handleSystemBack = true)` takes the system back action
  while the Restriction Engine allows it, like the Views button.
  `cabin-compose` now declares `androidx.activity:activity-compose` 1.8.2,
  which Material 3 already brought in.

- `CabinButtonStyle.Outline` on both stacks: no fill, a 2 dp edge in the
  look's outline color (`CabinKitDimens.OUTLINE_STROKE`).

- Views labels follow the look's casing and tracking, as Compose `CabinLabel`
  does: new theme attrs `cabin_labelAllCaps` and `cabin_labelTracking`, bound
  by every look, apply to buttons, hold-to-confirm, multi-position selectors,
  action slots, field labels, section headers, tabs, toggle buttons and
  segmented controls. Precision and Graphic set labels in capitals.

- LIMIT_STRING_LENGTH and LIMIT_CONTENT reach the widgets. `VehicleUiState`
  gains `maxStringLength` and `maxContentItems` (filled by
  `CarUxRestrictionsSource` from `CarUxRestrictions`), `UxRestriction` gains
  `LimitContent` and `NoDialpad`, and `CabinCompliance` gains
  `maxStringLength(state)` and `maxContentItems(state)`, which default to the
  AAOS values (120 and 21) when the platform gives none. On both stacks,
  text and search fields cap input, list and menu rows cut their text with
  an ellipsis, and paged lists and menus cap their items. See
  `docs/compliance/restriction-states.md`.

- Views `CabinIcons`: the whole Compose icon set as vector drawables
  (`cabin_ic_*`) plus an object of resource IDs with the same names,
  generated from the Compose paths by `tools/generate_cabin_icons.py`
  (drift-checked in `tools/quality.sh`). The Views close icon now uses the
  same 2.4 stroke as Compose.
- **Views kit** (`dev.decoupled.cabin.views.kit`, Experimental): the first
  Tier 1 primitives on Views, matching their Compose twins in size, gating
  and meaning. `CabinButtonView` and `CabinIconButtonView` (filled, tonal,
  plain), `CabinBackButtonView` (also handles system back through
  `OnBackInvokedDispatcher` on Android 13+), `CabinListItemView` (chevron,
  text, switch, checkbox, radio and action trailing), `CabinPagedListView`
  (page buttons, position indicator, content limit; pages a platform
  `ListView`), `CabinAppBarView` (back or close, title, tabs slot, up to three
  actions, progress), `CabinDialogView` with `CabinDialog.show`,
  `CabinRestrictedHintView` and `CabinProgressBarView`. This is the
  car-ui-lib parity set for toolbar, list and dialog. `CabinSwitchView`
  joins it, with state hoisted like the Compose `CabinSwitch`.
- Views selection kit: `CabinCheckboxView`, `CabinRadioView`,
  `CabinRadioGroupView`, `CabinToggleButtonView`, `CabinSegmentedControlView`,
  `CabinSliderView` and `CabinStepperView`; `CabinKitDimens.controlInset`.
- Views feedback kit: `CabinToastView` with `CabinToastHostView` (timeout
  callback), `CabinBannerView`, `CabinStateMessageView`, `CabinBadgeView`
  and `CabinStatusPillView`, taking one `CabinFeedbackAction`. Same
  severity colors, live regions and spoken prefixes as Compose.
  `CabinSeverity` and `CabinStateKind` move to
  `dev.decoupled.cabin.foundation.kit` so both stacks share them; Compose
  keeps typealiases, so source using `compose.kit.CabinSeverity` still
  compiles. `CabinKitDimens` gains the toast, badge, pill and state message
  sizes.
- Views layout kit: `CabinPanelView`, `CabinCardView`, `CabinDividerView`,
  `CabinSectionHeaderView` (optional action; `CabinPreferenceCategoryView`
  now extends it), `CabinKeyValueRowView`, `CabinScrimView`, `CabinGridView`
  with `CabinGridCellView`, `CabinTabsView` and `CabinFocusAreaView`. The
  Views focus area reports itself as `com.android.car.ui.FocusArea`, so
  RotaryService treats it as a focus area. `CabinKitDimens` gains
  `controlLarge` and `TABS_MAX`.
- **`CabinPreference` family** on both stacks (Experimental), with
  car-ui-lib preference parity: basic, category, switch, primary switch,
  radio, list, multi-select, dropdown, edit text, seek bar, footer and
  two-action (plain, icon, switch, text). Compose: `CabinPreference`,
  `CabinSwitchPreference`, … in `compose.kit`; Views: `CabinPreferenceView`,
  `CabinSwitchPreferenceView`, … in `views.kit`. Every activating row takes
  a `CabinInteraction`, so each one is UX-restrictable.
- [From car-ui-lib](docs/adoption/car-ui-lib-migration.md): a class map from
  car-ui-lib to Cabin on both stacks, with a worked settings screen.
- `CabinComplianceHost.install(root, host)` and `nearest(view)`: kit views
  use the nearest installed host when they have none of their own, and fail
  closed (blocked) when there is none.
- `CabinKitDimens` in `cabin-foundation`: kit sizes in dp shared by both
  stacks (including `MENU_MAX_ITEMS`); a Compose test pins `CabinKitMetrics`
  to it.

### Changed

- Views kit: surfaces follow the look's edge style, as Compose already did.
  New theme attribute `cabin_edgeStyle` (generated per look, resolved by
  `CabinThemeResolver.resolveEdgeStyle`). Panels, dialogs, toasts, banners,
  tonal buttons and other kit backgrounds no longer draw a hairline outline
  in looks without edges (Quiet, Warm, Graphic, Mono). An OEM theme that does
  not set the attribute keeps the outline (resolves to Line).
- `CabinEtaChip` uses the shared pill spacing (16 dp sides, 76 dp minimum
  height) instead of its own 28 and 14 dp padding.
- The frozen `compose.surface.CabinSurface(state)` scaffold is removed; the
  name belongs to the kit's `CabinSurface`. Its foundation model stays.

- Toolchain: Compose BOM 2026.06.01 (Compose UI 1.11.4, Material 3 1.4.0),
  Kotlin 2.2.0, Android Gradle Plugin 8.6.1, `compileSdk` 35. Apps that use
  `cabin-compose`, `cabin-screens` or `cabin-gauges` need `compileSdk` 35 or
  later and AGP 8.6 or later; `minSdk` is unchanged (29). The reason is
  rotary: under RotaryService, Compose UI 1.7 doesn't report its focused
  composable, so the controller could not move focus inside a Cabin Compose
  screen. Verified on AAOS 17 hardware with the new
  `tools/rotary_device_check.py`. Kotlin 2.2 compiles interface default
  methods as JVM default methods, so Java implementers of `CabinCompliance`
  inherit `allowsDialpad`, `allowsMessageText`, `attentionStage`,
  `maxContentItems` and `maxStringLength` instead of having to implement
  them. This matches what the AOSP tree's
  kotlinc 2.2 already produces.

- **Breaking (Experimental):** `CabinClimateState` switches (`fanAuto`,
  `acOn`, `recirculationOn`, the defrosts, `zonesSynced`, and the optional
  max defrost, mirror and steering heat) are now `Signal<Boolean>`. An
  unknown or stale switch shows as unavailable and cannot be toggled,
  instead of reading as off. Helpers: `shownOn`, `toggleable`.
  `CabinToggleButton` takes `enabled`; `CabinToggleButtonView` has
  `available`; `CabinClimateModeItem` holds the signal.

- **Breaking (Experimental scaffolds):** the generated Views scaffolds
  `views.action.CabinButtonView`, `views.collection.CabinListItemView`,
  `views.collection.CabinPagedListView`, `views.feedback.CabinDialogView`,
  `views.selection.CabinSwitchView`, `views.settings.CabinPreferenceView`,
  `views.input.CabinSliderView`, `views.input.CabinStepperView` and
  `views.navigation.CabinFocusAreaView` are removed, and so is the Compose scaffold `compose.settings.CabinPreference`;
  the hand-written kit classes replace them. The
  component generator now skips a Views scaffold whenever a hand-written
  `Cabin<Name>View` exists, and `--check` reports orphaned scaffold files.
- The Cabin rules (`tools/check_cabin_rules.py`) now cover the Views kit:
  no color literals, no hardcoded user-visible strings, no drive-state reads.

### Fixed

- Views selected and on states now follow the look's active style, as
  Compose does: toggle button, segmented control, tabs, selected card and
  list row, checkbox and radio marks fill with the primary container, and
  the Underline look (Precision) draws a raised surface with a primary bar.
  Before, Views filled them with solid primary in every look. New theme attr
  `cabin_activeStyle`, bound by every look overlay, and
  `CabinThemeResolver.resolveActiveStyle`.
- `CabinHoldToConfirmButton` (Compose) timed the hold with an animation,
  which the system animator scale shortens: with "Remove animations" on, a
  touch confirmed at once. The hold is now timed on frame times, so it
  always lasts `holdMillis`.
- `CabinHoldToConfirmButton` (Compose) no longer prints debug lines to
  stdout, and now gives haptic feedback when the hold completes. New Cabin
  rule CR009 bans `println`, `printStackTrace` and `System.out` in library
  code.

- Generated Views look resources are renamed from `cabin_look_*.generated.xml`
  to `cabin_look_*_generated.xml`. aapt2 in the AOSP toolchain rejects dots
  in resource file names, so `CabinViews` resources did not compile under
  Soong.
- Views kit buttons and list rows refuse `performClick()` while the
  Restriction Engine blocks them; a disabled view would otherwise still run
  its listener from accessibility click actions.

## [0.2.0] - unreleased

First version prepared for Maven Central (`dev.decoupled.cabin:cabin-*`).
Not tagged yet; see [docs/releasing.md](docs/releasing.md).

### Added

- **Looks.** Six look presets (Quiet default, Precision, Warm, Glass,
  Graphic, Mono) over one token schema, with a locked safety tier that no look
  or brand can remap (ADR 0006). Compose: `CabinTheme(look = …)` on
  Material 3. Views: generated `ThemeOverlay.Cabin.Look.*`, new
  `cabin_color*` roles and `cabin_shapeCorner*` attributes, and
  `CabinThemeResolver.wrap(base, look)`.
- **Compose kit** (`compose.kit`, Experimental):
  - settings and detail primitives: `CabinSwitch`, `CabinSwitchRow`,
    `CabinListItem`, `CabinSectionHeader`, `CabinChip`, `CabinChipGroup`,
    `CabinSlider`, `CabinBadge`;
  - layout, list and navigation: `CabinCard`, `CabinDivider`,
    `CabinKeyValueRow`, `CabinScrim`, `CabinSheet`, `CabinExpandableSection`,
    `CabinFocusArea`, `CabinListHeader`, `CabinPagedList`, `CabinGrid`,
    `CabinAppBar`, `CabinBackButton`, `CabinTabs`, `CabinPager`,
    `CabinPageIndicator`, `CabinNavigationRail`;
  - selection and entry: `CabinCheckbox`, `CabinRadio`, `CabinRadioGroup`,
    `CabinMultiPositionSelector`, `CabinHoldToConfirmButton`,
    `CabinActionSlot`, `CabinMenu`, `CabinTextField`, `CabinSearchField`,
    `CabinPinField`, `CabinNumericKeypad`, `CabinDialPad`, `CabinPicker`,
    `CabinTimePicker`;
  - feedback: `CabinBanner`, `CabinDialog`, `CabinToast`, `CabinToastHost`,
    `CabinStatusPill`, `CabinStateMessage`, `CabinProgressRing`,
    `CabinSkeleton`, `CabinStepProgress`, on one `CabinSeverity`;
  - domain cards and reference screens (Home, Media, Climate) in the opt-in
    `cabin-screens`.
- **Rotary and focus foundation.** `Modifier.cabinFocusIndication`; a
  `CabinFocusArea` that restores its last focused child and nudges between
  areas; rotary adjust on `CabinSlider`, `CabinStepper`, `CabinPicker` and
  `CabinMultiPositionSelector`, gated like touch. Views: `CabinFocus` ring and
  explicit focus order on the bars, climate tile and now playing. Limits under
  AAOS RotaryService are in [docs/platforms/rotary.md](docs/platforms/rotary.md).
- **OEM design-token overlays.** `tools/generate_cabin_overlays.py` emits one
  RRO per look shaped like AOSP's `oem-design-tokens` template, plus a sample
  second brand (`overlays/`).
- **Compliance.** `CarUxRestrictions` adapter, `HvacQuick` and `VehicleQuick`
  interaction classes, drive-state simulator in the catalog.
- **Catalog.** `tools/cabin_catalog.py` is the component catalog (ADR 0007);
  the status in `docs/plan/components.md` and `components/cabin.catalog.json`
  is computed from the code.
- **Quality.** `tools/quality.sh` pipeline (license headers, Cabin rules,
  Soong thin deps, codegen drift, detekt, Android Lint, public API check, unit
  tests) and a Roborazzi golden screenshot gate for the reference screens.
- **Publishing.** Maven publications for the seven libraries, a local
  publication check (`tools/check_publication.py`) and a tag-triggered release
  workflow.

### Changed

- **Views default colors (Alpha behavior change).** `Theme.Cabin` and
  `ThemeOverlay.Cabin` now resolve the Quiet look instead of the old base
  palette, so Views and Compose share one default. Warning, error and charging
  come from the locked safety tier (night warning `#FFB300` → `#FFB020`).
  Brand RROs should target `cabin_look_default_*`; overriding
  `cabin_color_semantic_primary` no longer changes `cabin_colorPrimary`.
- `CabinFocusArea` gained `defaultFocus` and `initialFocus` parameters
  (binary change to an Experimental API).
- Tokens are marked `alpha` (no longer a planned stub).
- The samples are one app: `catalog` now holds the Showcase, the catalog and
  the component inspector behind one launcher entry ("Cabin"). The separate
  `samples/kitchen-sink` app is gone.
- Reference screens adapt to narrower windows (Experimental). Home uses
  narrower map weights and a one-column quick-control list below 1400 dp;
  Media sizes its artwork and up-next panel to the window; Climate shares
  width and steps the zone numerals down; the system bar drops seat heat and
  fan below 1440 dp. Kit additions: `compact` on `CabinDock`,
  `CabinEnergyCard` and `CabinQuickControlTile`. Now-playing titles wrap to
  two lines before they ellipsize.
- The catalog sample declares itself an automotive app and opts out of AAOS
  display compatibility, which scaled it to about 343 dpi on a 240 dpi
  display. See `docs/adoption/integration.md`.

### Removed

- **Experimental scaffold composables** whose names now belong to
  `compose.kit` (36, for example `compose.action.CabinButton`,
  `compose.feedback.CabinDialog`). Use the `compose.kit` versions. Their
  foundation `*State` models and Views scaffolds remain.
- The title/tone `CabinBanner(title, tone, …)` and the public
  `CabinNoticeTone`, `CabinNoticeColors` and `noticeColors`; use
  `CabinBanner(message, severity, …)` with `CabinSeverity`.
