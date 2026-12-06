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
| `CabinBanner` | Inline notice: Info / Warning / Error / Charging | Action only, optional | Informational; Error may be safety-relevant |
| `CabinBadge` | Dot or count (capped at 99+) | None | Informational |

New `CabinIcons`: `Info`, `Warning`, `Fault`, `ChevronRight`, `Check`,
`Volume`, `Settings`. New `CabinKitMetrics`: `listItemMin`, `iconWell`,
`badge`, `sliderTrack`.

## Compliance

- Every activating primitive asks `cabinGate(interaction)`; no driving policy
  lives in the widget (AGENTS rule 7). A missing compliance local fails
  closed.
- When the gate is not `Allow`, the control **stays in place**, dims to the
  kit's disabled alpha, and ignores input. Values (switch state, slider value,
  selected chip) stay visible.
- `CabinListItem` with `onClick` swaps its chevron for a lock and announces
  "Available when parked" as its state, so the reason is visible and spoken.
- `CabinBanner` shows its action only when `actionLabel`, `onAction` and
  `actionInteraction` are all set; there is no ungated default.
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
- `CabinBanner` merges into "Tone: title. detail"; Warning is a polite live
  region and Error an assertive one.
- `CabinBadge` describes itself ("3 new" / "New"); merge it into the parent.
- `CabinSectionHeader` is marked as a heading.

## Tokens

Colors come from `CabinTheme.look.colors` only. Banner Warning / Error /
Charging use the locked safety roles (`warning`, `error`, `charging` and their
containers), which are the same in every look and never brand-remapped.
Shapes come from `look.shapes`; type from `look.type`; strings from
`cabin_kit_strings.xml`.

## Example

```kotlin
CabinBanner(
    title = stringResource(R.string.tire_pressure_low),
    tone = CabinNoticeTone.Warning,
    actionLabel = stringResource(R.string.details),
    onAction = onDetails,
    actionInteraction = CabinInteraction.VehicleAdjust,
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
gating, the fail-closed default, chip selection, the banner action rule, and
badge capping.
