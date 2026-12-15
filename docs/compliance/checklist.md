# Compliance checklist

What an app or platform team checks before shipping Cabin UI in a vehicle.
Each item names the library behavior it relies on, so a reviewer can see
what Cabin does for you and what stays your job.

> Cabin does not certify anything. This checklist helps a program line up
> its own review (driver distraction guidelines, CDD, internal safety
> process) with what the library already enforces.

## Gate matrix

This is the matrix in `CabinRestrictionEngine` today, for every
`CabinInteraction`. A = allow, S = substitute (show a safer form, such as
read-only or voice), B = block (dimmed, with "Available when parked").
`Unknown` vehicle state is treated as `Restricted` by default.

| Interaction | Parked | Idling | Moving | Restricted / Unknown |
| --- | --- | --- | --- | --- |
| `Glance` | A | A | A | A |
| `NavigateSimple` | A | A | A | A |
| `MediaTransport` | A | A | A | A |
| `HvacPeek` | A | A | A | A |
| `HvacQuick` | A | A | A | A |
| `VehicleQuick` | A | A | A | A |
| `HvacAdjust` | A | A | B | B |
| `VehicleAdjust` | A | A | B | B |
| `StatusDeepLinkInformational` | A | A | S | S |
| `StatusDeepLinkSettings` | A | S | B | B |
| `MediaComplex` | A | S | B | B |
| `OpenComplexApp` | A | S | B | B |
| `OpenKeyboard` | A | B | B | B |
| `FilterOrSort` | A | B | B | B |
| `ParkedOnly` | A | B | B | B |

The row for each component is in the [catalog](../plan/components.md)
(its interaction column). Change policy by supplying your own
`CabinCompliance`, never inside a widget.

## Before you ship

### Vehicle state

- [ ] Vehicle state comes from real signals (gear, speed, park brake,
      `CarUxRestrictions`) through an adapter, not a constant. The
      simulator is for development only.
- [ ] An unknown state stays restricted. If you change `treatUnknownAs`,
      record why.
- [ ] Every vehicle value reaches the kit as a `Signal`, so unavailable,
      stale and fault states render as such and are spoken as such.

### Interaction and content

- [ ] Every tappable element you add passes an interaction; you did not
      pick `Glance` or `VehicleQuick` to get around a block.
- [ ] Lists that can grow honor `maxContentItems()` while moving (the kit
      list layouts, media browse and library, nav search, notifications,
      phone lists, settings, waypoints and trip plans already do).
- [ ] No keyboard, video or free-form search opens while moving; voice is
      the substitute.
- [ ] Safety actions (defrost, hazard, emergency call) are never blocked.

### Glanceability and accessibility

- [ ] Touch targets meet the token minimum (`touchMin`); you did not
      shrink kit controls.
- [ ] Text uses the type roles; nothing below the label size on a driving
      surface.
- [ ] Every control has a spoken name and state, and changes that matter
      while driving are live regions (automation bar, parking sensors).
- [ ] Day and night both pass contrast with your brand overlay applied.
- [ ] Warning, error and charging colors are the locked semantic colors;
      the brand overlay did not remap them.

### Alerts

- [ ] Driver attention and assistance warnings escalate visual, then
      haptic, then audible. The stage comes from
      `CabinCompliance.attentionStage` with the program's own
      `AttentionThresholds`; the host owns sound.
- [ ] Alerts do not cover the driving zone, dock or climate bar.

### Platform

- [ ] SystemUI and other build-tree chrome use the Views stack through
      Soong (`CabinTokens`, `CabinCompliance`, `CabinViews`), not Compose.
- [ ] `tools/quality.sh` passes on your fork, including the golden
      screenshots for any look you ship.

## Related

- [Restriction states](restriction-states.md)
- [Driving restrictions](driving-restrictions.md)
- [UX restrictions](ux-restrictions.md)
- [Accessibility and glanceability](accessibility-glanceability.md)
- [Safety-critical UI](safety-critical.md)
