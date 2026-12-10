# Kit primitives (settings and detail screens)

Hand-written Compose primitives in `dev.decoupled.cabin.compose.kit`
(`cabin-compose`), added under the v0.2 kit slice
([ADR 0006](../adr/0006-material3-looks-and-tiers.md)). They complement the
existing buttons, steppers and cards with the pieces settings, detail and
notification surfaces need.

**Status:** Experimental Compose. Views equivalents are **planned**, not
shipped. Behavior below is the parity contract a Views port must match.

## Component set

| Composable | Role | Interaction | Safety class |
| --- | --- | --- | --- |
| `CabinSwitch` | On/off switch in the look's colors | Required `interaction` | Convenience |
| `CabinSwitchRow` | Settings row; the whole row toggles | Required `interaction` | Convenience |
| `CabinListItem` (read-only) | Headline / supporting / leading icon / trailing slot | None (`Glance`) | Informational |
| `CabinListItem` (`onClick`) | Row that opens something | Required `interaction` | Convenience |
| `CabinSectionHeader` | Group heading with optional trailing action | None | Informational |
| `CabinChip` / `CabinChipGroup` | Selectable chip; single-select row of chips | Required `interaction` | Convenience |
| `CabinSlider` | Stepped slider with value readout | Required `interaction` | Convenience |
| `CabinBadge` | Dot or count (capped at 99+); see the feedback kit for a custom cap | None | Informational |

`CabinBanner` moved to the feedback kit below.

New `CabinIcons`: `Info`, `Warning`, `Fault`, `ChevronRight`, `Check`,
`Volume`, `Settings`. New `CabinKitMetrics`: `listItemMin`, `iconWell`,
`badge`, `sliderTrack`.

## Layout, list and navigation

Containers, lists and in-app navigation (`CabinLayoutKit.kt`,
`CabinListLayoutKit.kt`, `CabinNavKit.kt`). Same Experimental status; Views
ports are planned.

| Composable | Role | Interaction | Safety class |
| --- | --- | --- | --- |
| `CabinCard` | Container; clickable and selectable when `onClick` is set | Required `interaction` when clickable | Convenience |
| `CabinDivider` | Hairline between rows or groups, optional inset | None | Informational |
| `CabinKeyValueRow` | Read-only label and value, announced as one item | None | Informational |
| `CabinScrim` | Dim layer behind a sheet; tap to dismiss | `NavigateSimple` (fixed) | Convenience |
| `CabinSheet` | Panel sliding in from the end or bottom edge over a scrim | Dismiss via scrim | Convenience |
| `CabinExpandableSection` | Header row that shows or hides content | Required `interaction` | Convenience |
| `CabinFocusArea` | Groups focusable children, draws the focus ring, restores the last focused child, nudges to the adjacent area ([rotary](../platforms/rotary.md)) | None | Informational |
| `CabinListItem` (typed trailing) | Row with `CabinListItemTrailing`: None, Chevron, Text, Switch, Checkbox, Radio, Action; `selected` style | Required when the row activates | Convenience |
| `CabinListHeader` | Heading row inside a list | None | Informational |
| `CabinPagedList` | Lazy list with page up/down buttons and an optional content limit | `NavigateSimple` (fixed) | Convenience |
| `CabinGrid` / `CabinGridCell` | Fixed-column grid; icon-over-label tile | Required `interaction` per cell | Convenience |
| `CabinAppBar` | Title bar with `CabinAppBarNav` (None, Back, Close), up to 3 actions, tabs and progress | Per action | Convenience |
| `CabinBackButton` | Back arrow that mirrors in right-to-left layouts | `NavigateSimple` by default | Convenience |
| `CabinTabs` | Up to 5 text tabs | Required `interaction` | Convenience |
| `CabinPager` / `CabinPageIndicator` | Horizontal pager; dots announced "Page n of m" | Swipe gated as `NavigateSimple` | Convenience |
| `CabinNavigationRail` | Start-edge rail of `CabinRailItem` destinations | Required `interaction` | Convenience |

New `CabinIcons`: `ChevronUp`, `ChevronDown`, `ChevronForward`, `ArrowBack`,
`Close`. Strings in `cabin_kit_layout_strings.xml`.

**Not yet:** `CabinBackButton` does not handle the system back action (needs
`androidx.activity:activity-compose`); `CabinFocusArea` is not a RotaryService
focus area and Cabin has no focus parking view
([rotary](../platforms/rotary.md)); `CabinAppBar` has no search mode; `CabinPagedList` has no
alphabet jump.

## Selection and entry

Choice controls and text or number entry (`CabinSelectionKit.kt`,
`CabinEntryKit.kt`). Same Experimental status; Views ports are planned.

| Composable | Role | Interaction | Safety class |
| --- | --- | --- | --- |
| `CabinCheckbox` | Checkbox with optional label; the row is the target | Required `interaction` | Convenience |
| `CabinRadio` / `CabinRadioGroup` | Single choice; group is a vertical list | Required `interaction` | Convenience |
| `CabinMultiPositionSelector` | Off / low / medium / high style level row | Required `interaction` | Convenience |
| `CabinHoldToConfirmButton` | Press and hold to fire; release early resets; one activation for accessibility services | Required `interaction` | Safety-relevant actions (unlock, reset) |
| `CabinActionSlot` | Driver-assigned shortcut tile; empty slot shows an add outline; edit mode | Required `interaction` | Convenience |
| `CabinMenu` | Short anchored menu of `CabinMenuItem`, at most `maxItems` rows, no scroll | Required `interaction` | Convenience |
| `CabinTextField` | Single-line field; declare `OpenKeyboard`. When blocked: read-only, shows `restrictedHint`, offers voice if `onVoiceRequest` is set | Required `interaction` | Distraction-sensitive |
| `CabinSearchField` | Text field with search icon, clear button and search key | Required `interaction` | Distraction-sensitive |
| `CabinPinField` | PIN progress dots; never shows digits | None (display) | Informational |
| `CabinNumericKeypad` | 1–9, optional done, 0, delete; telephone order in RTL | Required `interaction` | Distraction-sensitive |
| `CabinDialPad` | 1–9, star, 0, pound with letter groups | Required `interaction` | Distraction-sensitive |
| `CabinPicker` | Previous / current / next between up and down buttons; no drag | Required `interaction` | Convenience |
| `CabinTimePicker` | Hour and minute pickers, 12 or 24 hour | Required `interaction` | Convenience |

New `CabinIcons`: `Search`, `Backspace`, `Edit` (`Close` and the up/down
chevrons come from the layout kit). Strings in `cabin_kit_input_strings.xml`.

**Not yet:** `CabinTextField` takes `maxLength` but does not read
`LIMIT_STRING_LENGTH`; `CabinDialPad` does not read `NO_DIALPAD`;
`CabinMenu` caps rows with a fixed count, not by drive state;
`CabinHoldToConfirmButton` has no haptic on commit; no date picker.

## Feedback

Notices, dialogs, loading and status (`CabinFeedbackKit.kt`). Same
Experimental status; Views ports are planned.

`CabinSeverity` (Info, Success, Warning, Error) is the one meaning set for
`CabinBanner`, `CabinToast`, `CabinStatusPill` and `CabinStateMessage`.
Success, Warning and Error use the locked safety colors (Success is the
charging role); the brand primary never carries severity.

| Composable | Role | Interaction | Safety class |
| --- | --- | --- | --- |
| `CabinBanner` | Full-width inline notice: severity icon, optional title, message, one `CabinBannerAction`, optional dismiss; `icon` override | Action gated by its own interaction; dismiss `NavigateSimple` | Informational; Error may be safety-relevant |
| `CabinDialog` | Modal panel over the scrim: title, text or short select list, at most two `CabinDialogAction`s | Per action; scrim tap does nothing | Convenience |
| `CabinToast` / `CabinToastHost` | One-line message with one optional `CabinToastAction`; host places it and times it out | Per action | Informational |
| `CabinStatusPill` | Read-only status label in the severity container | None | Informational |
| `CabinStateMessage` | Empty, Error, Offline, SignedOut, PlanExpired, NoPermission explanation with one resolution action | Per action | Informational |
| `CabinProgressRing` | Determinate or indeterminate circular progress | None | Informational |
| `CabinSkeleton` / `CabinSkeletonLines` | Loading placeholders; one "Loading" announcement | None | Informational |
| `CabinStepProgress` | Numbered steps for a short flow, "Step n of m" | None | Informational |
| `CabinBadge` (`count`, `max`) | Count badge with a custom cap | None | Informational |

New `CabinIcons`: `Success`, `Empty`, `Offline`, `SignedOut`, `PlanExpired`,
`NoPermission`. Strings in `cabin_kit_feedback_strings.xml`. Motion respects
the system animator scale; loops stop when motion is reduced.

For a charging status use `CabinSeverity.Success` with
`icon = CabinIcons.Bolt`.

## Preferences

Settings rows with car-ui-lib preference parity (`CabinPreferenceKit.kt`;
Views twins in `views.kit`, see [views](../platforms/views.md#views-kit-experimental)).
State is hoisted: each one reports the requested value and the caller
stores it. Rows are `CabinListItem`s underneath, so blocked rows dim and show
the lock in place of car-ui-lib's restricted toast.

| Composable | car-ui-lib | Interaction |
| --- | --- | --- |
| `CabinPreference` | `CarUiPreference` | Optional; required with `onClick` |
| `CabinPreferenceCategory` | `PreferenceCategory` | None |
| `CabinSwitchPreference` / `CabinPrimarySwitchPreference` | `CarUiSwitchPreference` / `CarUiPrimarySwitchPreference` | Required |
| `CabinRadioPreference` | `CarUiRadioButtonPreference` | Required |
| `CabinListPreference` / `CabinMultiSelectListPreference` | `CarUiListPreference` / `CarUiMultiSelectListPreference` | Gates the row and OK; Cancel is `NavigateSimple` |
| `CabinDropDownPreference` | `CarUiDropDownPreference` | Gates the row and the menu; five entries at most |
| `CabinEditTextPreference` | `CarUiEditTextPreference` | Gates the row and OK; the field is `OpenKeyboard` |
| `CabinSeekBarPreference` | `CarUiSeekBarDialogPreference` | Gates the inline slider |
| `CabinFooterPreference` | `CarUiFooterPreference` | None |
| `CabinTwoActionPreference` + `CabinPreferenceSecondary` | `CarUiTwoAction*Preference` | Main and second control gated separately |

Strings (OK, Cancel) in `cabin_kit_layout_strings.xml`. Migration guide:
[From car-ui-lib](../adoption/car-ui-lib-migration.md).

## Compliance

- Every activating primitive asks `cabinGate(interaction)`; no driving policy
  lives in the widget (AGENTS rule 7). A missing compliance local fails
  closed.
- When the gate is not `Allow`, the control **stays in place**, dims to the
  kit's disabled alpha, and ignores input. Values (switch state, slider value,
  selected chip) stay visible.
- `CabinListItem` with `onClick` swaps its chevron for a lock and announces
  "Available when parked" as its state, so the reason is visible and spoken.
- `CabinBanner`, `CabinToast`, `CabinDialog` and `CabinStateMessage` actions
  are typed (`label`, `onClick`, `interaction`), so there is no ungated action.
- Pick the narrowest interaction: `HvacQuick` / `VehicleQuick` for single taps
  that must work while moving (defrost, lock); `VehicleAdjust`,
  `HvacAdjust` or `MediaComplex` for multi-step settings. Prefer
  `CabinStepper` or `CabinSegmentedControl` over `CabinSlider` for anything
  adjusted at speed.

## Accessibility

- Touch targets: at least `CabinKitMetrics.touchMin` (76 dp); list rows at
  least `listItemMin`.
- `CabinSwitchRow` merges into one node with `Role.Switch` and an On/Off state
  description. Chips announce Selected / Not selected.
- `CabinBanner` and `CabinToast` merge into "Severity: title. message"; they
  are live regions, polite by default and assertive for Error.
- `CabinBadge` describes itself ("3 new" / "New"); merge it into the parent.
- `CabinSectionHeader` is marked as a heading.

## Tokens

Colors come from `CabinTheme.look.colors` only. Success, Warning and Error
severities use the locked safety roles (`warning`, `error`, `charging` and their
containers), which are the same in every look and never brand-remapped.
Shapes come from `look.shapes`; type from `look.type`; strings from
`cabin_kit_strings.xml`.

## Example

```kotlin
CabinBanner(
    message = stringResource(R.string.tire_pressure_low),
    severity = CabinSeverity.Warning,
    action = CabinBannerAction(
        label = stringResource(R.string.details),
        onClick = onDetails,
        interaction = CabinInteraction.VehicleAdjust,
    ),
)
CabinSectionHeader(stringResource(R.string.vehicle))
CabinSwitchRow(
    headline = stringResource(R.string.rear_defrost),
    checked = rearDefrost,
    onCheckedChange = onRearDefrost,
    interaction = CabinInteraction.HvacQuick,
    leadingIcon = CabinIcons.RearDefrost,
)
CabinListItem(
    headline = stringResource(R.string.software),
    supporting = stringResource(R.string.update_ready),
    onClick = onSoftware,
    interaction = CabinInteraction.VehicleAdjust,
    leadingIcon = CabinIcons.Settings,
)
CabinSlider(
    value = limit,
    onValueChange = onLimit,
    interaction = CabinInteraction.VehicleAdjust,
    contentDescription = stringResource(R.string.charge_limit),
    valueRange = 50f..100f,
    steps = 4,
    valueText = "${limit.roundToInt()}%",
)
```

## Tests

`cabin-compose/src/test/.../CabinKitControlsTest.kt` covers Parked vs Moving
gating, the fail-closed default, chip selection and badge capping. `src/test/.../compose/kit/` holds one test class per kit file
(`CabinLayoutKitTest`, `CabinListKitTest`, `CabinNavKitTest`, …) covering
gating, semantics and limits.
