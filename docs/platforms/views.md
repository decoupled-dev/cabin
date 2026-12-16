# Views platform

Guidelines for implementing and consuming Cabin with Android Views / XML —
essential for **SystemUI**, **status bar**, **CarLauncher**, other **AOSP
build-tree** apps, and legacy surfaces that cannot yet adopt Compose.

## Role of Views in Cabin

Views are not a compatibility afterthought. They are the **primary** stack for
platform chrome. Many AAOS images deliver SystemUI and vendor apps as View
hierarchies built with **Soong**. Cabin’s Views stack must be as intentional as
Compose: tokenized, compliance-aware, and parity-tested.

Compose remains first-class for apps and for platform apps that already use
it — but Compose is **not** a gate for SystemUI adoption
([build-tree](../adoption/build-tree.md)).

## Planned artifacts

| Path | Identifier | Status |
| --- | --- | --- |
| Maven (Gradle apps) | `dev.decoupled.cabin:cabin-views:<version>` | Alpha (Theme Kit + System/Status bars + ClimateTile + MediaNowPlaying) |
| Soong (build-tree) | `CabinViews` | Alpha scaffolding `cabin-views/Android.bp` |

Depends on `cabin-tokens` / `CabinTokens` and `cabin-compliance` /
`CabinCompliance` for restriction-aware bars. Does **not** depend on
`cabin-compose` / `CabinCompose`. No AppCompat / Material (platform DayNight
parent).
## Theme and attributes

Theme Kit (Alpha) lives in `cabin-views` — see
[theme-kit](../adoption/theme-kit.md).

- Styles: `Theme.Cabin` / `Theme.Cabin.DayNight`, `ThemeOverlay.Cabin`
- Attrs (`cabin_color*`) defined in `cabin-tokens`; Theme Kit binds them to
  semantic + scheme color resources (day/night via `values-night`)
- Resolve in code with `CabinThemeResolver` — no hardcoded hex in widgets
- OEM brand via theme overlay / **RRO** without forking
  ([ADR 0003](../adr/0003-tokens-via-overlay-rro.md),
  [build-tree](../adoption/build-tree.md))

```xml
<style name="Theme.Cabin" parent="@android:style/Theme.DeviceDefault.DayNight">
    <!-- Token-backed cabin_* attributes (see cabin-views res); NoActionBar via window flags -->
</style>
```

System/Status bar widgets: `CabinSystemBarView`, `CabinStatusBarView` (Alpha).
System bar element host: `CabinSystemBarHostView` with `CabinBarElement`s
(Experimental; see the [system bar spec](../components/specs/system-bar.md#element-host-phase-2)).
Domain: `CabinClimateTileView`, `CabinMediaNowPlayingView` (Alpha).

## Views kit (Experimental)

`dev.decoupled.cabin.views.kit` holds the hand-written Tier 1 primitives, the
Views twins of `compose.kit`. Each one takes the same sizes from
`CabinKitDimens` (cabin-foundation), the same strings, and the same
Restriction Engine contract. Planning status per component:
[component plan](../plan/components.md).

| View | Compose twin | car-ui-lib counterpart |
| --- | --- | --- |
| `CabinButtonView`, `CabinIconButtonView` | `CabinButton`, `CabinIconButton` | — |
| `CabinBackButtonView` | `CabinBackButton` | toolbar navigation icon |
| `CabinListItemView` | `CabinListItem` | `CarUiContentListItem` |
| `CabinPagedListView` | `CabinPagedList` | `CarUiRecyclerView` paging |
| `CabinAppBarView` | `CabinAppBar` | `ToolbarController` |
| `CabinDialogView`, `CabinDialog.show` | `CabinDialog` | `AlertDialogBuilder` |
| `CabinRestrictedHintView` | `CabinRestrictedHint` | — |
| `CabinProgressBarView` | `CabinProgressBar` | toolbar progress bar |
| `CabinSwitchView` | `CabinSwitch` | switch widget |
| `CabinCheckboxView`, `CabinRadioView`, `CabinRadioGroupView` | `CabinCheckbox`, `CabinRadio`, `CabinRadioGroup` | — |
| `CabinToggleButtonView`, `CabinSegmentedControlView` | `CabinToggleButton`, `CabinSegmentedControl` | — |
| `CabinSliderView`, `CabinStepperView` | `CabinSlider`, `CabinStepper` | seek bar preference |
| `CabinPanelView`, `CabinCardView` | `CabinPanel`, `CabinCard` | — |
| `CabinDividerView`, `CabinSectionHeaderView`, `CabinKeyValueRowView` | `CabinDivider`, `CabinSectionHeader`, `CabinKeyValueRow` | `CarUiHeaderListItem` |
| `CabinScrimView`, `CabinGridView`, `CabinGridCellView` | `CabinScrim`, `CabinGrid`, `CabinGridCell` | — |
| `CabinTabsView` | `CabinTabs` | toolbar `Tab` |
| `CabinFocusAreaView` | `CabinFocusArea` | `FocusArea` ([rotary](rotary.md)) |
| `CabinToastView`, `CabinToastHostView` | `CabinToast`, `CabinToastHost` | — |
| `CabinBannerView`, `CabinStateMessageView` | `CabinBanner`, `CabinStateMessage` | — |
| `CabinBadgeView`, `CabinStatusPillView` | `CabinBadge`, `CabinStatusPill` | — |
| `CabinIcons` (drawable IDs) | `CabinIcons` | — |
| `CabinTextFieldView`, `CabinSearchFieldView` | `CabinTextField`, `CabinSearchField` | — |
| `CabinMenuView` | `CabinMenu` | `CarUiShortcutsPopup` |
| `CabinHoldToConfirmButtonView` | `CabinHoldToConfirmButton` | — |
| `CabinMultiPositionSelectorView`, `CabinActionSlotView` | `CabinMultiPositionSelector`, `CabinActionSlot` | — |
| `CabinPreferenceView` and the other `Cabin*PreferenceView` classes | `CabinPreference` family | `CarUiPreference` family |

Class-by-class mapping and a worked settings screen:
[From car-ui-lib](../adoption/car-ui-lib-migration.md).

**Theme.** Kit views read the `cabin_*` attributes, so their context needs
`Theme.Cabin` or a look overlay; they throw without one.

**Gating.** Give each activating view a `CabinInteraction`. A view uses the
host passed to its `setCompliance`, or else the nearest one installed on an
ancestor:

```kotlin
CabinComplianceHost.install(screenRoot, host)   // once per screen or window
host.updateState(vehicleUiState)                 // from your adapter
```

With no host anywhere the view fails closed: it dims and ignores taps,
including accessibility clicks. Product availability (`setEnabled(false)`)
combines with the gate; it never overrides a block.

**System back.** `CabinBackButtonView.handleSystemBack = true` (or the same
property on `CabinAppBarView`) registers with the platform
`OnBackInvokedDispatcher` on Android 13 and later, only while the button is
shown and allowed. On older releases, route back to the listener yourself.

**Paged list.** `CabinPagedListView` pages a platform `ListView` fed by a
`ListAdapter`, so `CabinViews` takes no RecyclerView dependency. Derive
`contentLimit` from `LIMIT_CONTENT` in your restrictions adapter; the view
never reads drive state.

**Preferences.** Each preference view has a `bind(...)` with the same
arguments as its Compose twin; state is hoisted, so bind again after a
change. The list, multi-select and edit-text dialogs gate their rows and OK
action with the preference's host, since a dialog window sits outside the
screen's view tree. The seek bar preference is the platform `SeekBar`
tinted from the look.

**Selection controls.** Checkbox, radio, toggle, segmented control, slider
and stepper hoist their state like the Compose kit: a tap reports the
requested value and the caller sets it. The slider is the platform
`SeekBar`, so arrow keys and rotary nudges step it; the Compose rotary
adjust on focused controls has no Views twin yet.

**Not yet on Views:** the look's active style (underline, outline), edge style
and label font. Selected rows use the primary container, and labels use the
platform font at token sizes.
### Kit text

Kit text comes from the token type ramp (`cabin.type.ramp`,
[ADR 0012](../adr/0012-one-type-ramp.md)), the same ramp Compose
`CabinTheme.look.type` reads. `CabinThemeResolver.resolveTextStyle(context,
step)` returns size, line height, the look's family name and weight, tabular
figures, and for `Label` the look's casing and tracking. Family names map to
typefaces through `CabinTypefaces`: install a resolver for bundled or system
fonts; unmapped names fall back to monospace, serif or sans serif by the same
rule as Compose. Bars and chrome tiles keep the chrome roles (`type.role`).

## Implementation guidelines

| Topic | Cabin rule |
| --- | --- |
| Inflation | Safe in system UI contexts; avoid Compose-only assumptions |
| Configuration | Handle day/night and locale without losing vehicle state |
| State binding | Explicit `bind()` / adapters; no hidden global singletons |
| Focus / rotary | `focusable`, orderly `nextFocus*`, visible focus from tokens |
| Accessibility | `contentDescription`, important-for-accessibility set correctly |
| Performance | Avoid overdraw in persistent chrome; flatten where practical |
| Testing | Robolectric/instrumentation + screenshot; shared fixtures with Compose; on-image tests for SystemUI |

## Compliance wiring

```kotlin
val host = CabinComplianceHost(initialState = VehicleUiState.parked())
systemBar.setCompliance(host)
statusBar.setCompliance(host)
host.updateState(adapterState) // map CarUxRestrictions → VehicleUiState
```

Gated click listeners disable or substitute interactions consistently with
Compose ([driving](../compliance/driving-restrictions.md)). Null compliance
host is fail-closed (`Block`) so chrome cannot activate ungated.

## Parity contracts with Compose

Same table as [compose.md](compose.md): shared state/actions, token sizes,
gating, unavailable UI, day/night roles. Views may use XML layouts for
driving substitutes (`layout` / `layout-driving` patterns or programmatic
swap) but outcomes must match Compose substitutes.

## System UI and build-tree adoption

Primary Views consumers:

| Target | Consumption |
| --- | --- |
| SystemUI / status + system bars | Soong: `CabinTokens` + `CabinCompliance` + `CabinViews` |
| CarLauncher | Soong Views path; Compose only if that subtree already uses it |
| Platform media (Views) | Soong `CabinViews` |
| Gradle-built legacy apps | Maven `cabin-views` |

Rules:

- Keep dependencies minimal — tokens + compliance + views only
  ([packaging](../adoption/packaging.md), [build-tree](../adoption/build-tree.md)).
- Never pull `CabinCompose`, catalog, or samples into SystemUI.
- Prefer source-in-tree over AAR prebuilts for privileged chrome.
- Soong engineering notes: [soong](soong.md).

## Interop

- Host Compose islands via `ComposeView` when a subtree is Compose-first
  (apps / Compose-capable platform modules only).
- Do not create a cyclic Gradle or Soong dependency between stacks.

## Do not

- Reintroduce handheld-sized touch targets via AppCompat defaults without
  Cabin style overlays.
- Encode OEM brand in widget source.
- Skip unavailable/stale signal UI because “Views make it hard.”
- Document or implement SystemUI adoption as a Gradle `implementation` of
  Cabin AARs.

## Related

- [Build-tree](../adoption/build-tree.md)
- [Soong](soong.md)
- [Compose](compose.md)
- [System bars](../components/system-bars.md)
- [Status bars](../components/status-bars.md)
- [Integration](../adoption/integration.md)
