# ADR 0011: Fluid layout with a window scale, token floors and size classes

- **Status:** Proposed
- **Date:** 2026-12-08
- **Extends:** [ADR 0005](0005-compose-first-kit-foundation.md),
  [ADR 0006](0006-material3-looks-and-tiers.md)
- **Related:** [ADR 0009](0009-scalable-ui-panel-hosting.md) (AAOS "Scalable
  UI" panels: a different thing; see Naming below)

## Context

Every kit dimension lives in `CabinKitMetrics`, an `object` of fixed dp
values tuned for a 1920 × 720 dp center display. Type sizes come from the
look's type roles, also fixed. That gives one good layout at one window size.

The first run on real hardware showed the problem. On a Pixel Tablet with
AAOS 17 the app window is about 1675 × 851 dp. On 2026-12-08:

- At first AAOS ran the app in display compatibility, a blind density
  override (0.7) that made the layout about 30% narrower. Cards and labels
  truncated and the passenger climate zone fell off screen. The app now opts
  out (see [integration](../adoption/integration.md)). Scaling every size by
  one factor without limits is exactly how that bug happened.
- Commit `f1eddd7` then made the reference screens adapt with breakpoints in
  each screen (1400 dp for Home, 1440 and 1180 dp for the system bar, 640 dp
  for climate modes, plus 300, 320 and 200 dp for cards). They fit now, but
  sizes stay fixed: 1675 dp gets the 1920 dp spacing and type, and a
  2560 dp-wide display leaves empty space. The thresholds also differ from
  screen to screen.
- `cabin-foundation` already has `CabinWindowSizeClass` and
  `CabinDisplayProfile`, but nothing computes them yet.

OEM displays range from 1024 × 768 head units through 1920 × 720 and 16:10
tablets to pillar-to-pillar ultrawides. Cabin should look designed on all of
them without per-screen magic numbers and without breaking safety minimums.

## Decision

Cabin layouts use two mechanisms, both computed once in `cabin-foundation`
(pure Kotlin, no UI dependencies, shared by Compose and Views):

1. **A continuous window scale** for sizes.
2. **Size classes** for structure.

### 1. Window scale

```
s = clamp(min(widthDp / 1920, heightDp / 720), scaleMin, scaleMax)
```

- The reference frame (1920 × 720 dp) and the clamp limits are tokens:
  `cabin.layout.reference.width`, `cabin.layout.reference.height`,
  `cabin.layout.scale.min` (proposed 0.85) and `cabin.layout.scale.max`
  (proposed 1.5). OEMs can change them with an RRO like any other token.
- Taking the minimum of the two axes makes the design fit both ways. Extra
  room on the other axis goes to the size class, not to bigger elements.
- **What scales:** spacing, corner radii, icon sizes, fixed card and panel
  sizes (artwork, panel widths) and type roles.
- **What never goes below its floor:**
  - **Touch targets** never go below `cabin.size.touch.minimum` (76 dp). A
    compliance profile can raise that, never lower it.
  - **Type roles** never go below a per-role floor token,
    `cabin.type.role.<role>.minSize`. Proposed floors: display 34, headline
    24, title 20, body 16, label 14, status 14. Safety-critical text (warnings,
    gear, speed, restriction hints) never scales below its token size.
  - **Safety colors and contrast** don't change with scale.
- The user's font scale (accessibility) still applies on top of `s`. Floors
  apply after it.
- **Policy:**
  - `Fluid`, the default for apps, uses `s` as computed above.
  - `Fixed` keeps `s = 1`. It's the default for SystemUI chrome, where the
    OEM tunes density per display and panels are sized by Scalable UI (ADR
    0009).
  - `Custom(s)` is for programs that size from physical millimeters and
    viewing distance (a later extension of `CabinDisplayProfile`).

### 2. Size classes

Structure (how many columns, list versus grid, which secondary controls
show) changes only at size classes, never at ad hoc widths inside a screen.
Classes come from the **design width** `widthDp / s`, which is the window as
the reference design sees it after scaling:

| Size class | Rule (design dp unless noted) |
| --- | --- |
| `Cluster`, `Passenger`, `RearSeat` | From the display role in `CabinDisplayProfile`, not from width |
| `TallPortrait` | height > width (window dp) |
| `Ultrawide` | aspect ≥ 2.8 or design width ≥ 2400 |
| `CompactCenter` | design width < 1400 |
| `StandardLandscape` | everything else |

Thresholds are tokens (`cabin.layout.class.*`). `LargeLandscape` is folded
into `StandardLandscape` for now, because the scale already covers larger
standard displays.

With these rules the tablet window (1675 × 851 dp) gets `s ≈ 0.87` and a
design width of 1920, so it renders exactly like the reference design,
slightly smaller. A 1024 × 768 head unit gets `s = 0.85` (clamped), a design
width of about 1205 and `CompactCenter`. A 2560 × 1080 dp display gets
`s = 1.33` and the reference layout, larger.

Components may still adapt to their **own** slot with `BoxWithConstraints`,
for example a card stacking its label when its column is narrow. Screens
pick their arrangement from the size class.

### 3. API shape (Experimental)

- **Foundation:** `CabinLayoutScale` (scale, design width and height, size
  class, policy) and `CabinLayoutScale.compute(widthDp, heightDp, profile,
  policy, limits)`. No Android dependencies; unit tested.
- **Compose:**
  - `CabinTheme(layout = CabinLayoutPolicy.Fluid)` computes the scale from
    the window and exposes `CabinTheme.layout` and `CabinTheme.metrics`.
    `metrics` is an instance of the kit metrics with scaled, floored values.
    `look.type` is scaled the same way.
  - The `CabinKitMetrics` object stays as the reference (s = 1) values.
  - Kit code reads `CabinTheme.metrics`, and a `cabin-rules` check stops new
    direct `CabinKitMetrics.` uses in `compose.kit` and `cabin-screens`.
- **Views:** `CabinThemeResolver.layout(context)` returns the same
  `CabinLayoutScale`. The hand-written views apply it to their token
  dimensions. SystemUI views default to `Fixed`, and only an OEM turns on
  fluid scaling there. This is additive to the Alpha API.

### Rejected: overriding `LocalDensity` (or `Configuration.densityDpi`)

Providing a scaled `Density` to the content would scale everything,
Material internals included, with one line. It is rejected because:

- it can't keep floors: touch targets and safety text shrink with it;
- it fights the OEM's per-display density and the user's font scale;
- it is the same mechanism as AAOS display compatibility, which produced the
  bug above.

### Naming

AAOS "Scalable UI" means system panels and window states (ADR 0009). To avoid
confusion this ADR says **fluid layout** and **window scale**, never
"scalable UI".

## Consequences

- **Kit migration.** Every component switches from `CabinKitMetrics.x` to
  `CabinTheme.metrics.x`. That's mechanical but touches every component.
  These are Experimental APIs, so an `apiDump` and a changelog entry are
  enough.
- **Screens.** The per-screen thresholds from `f1eddd7` are replaced by size
  classes (Home's narrow arrangement becomes `CompactCenter`, and so on).
  Component-level `BoxWithConstraints` stays where it adapts to its own slot.
- **Goldens.** The 1920 × 720 goldens don't change (s = 1). New goldens are
  added for the size sweep.
- **Compliance.** Floors make it safe to scale down. The floor values need a
  check against `docs/compliance/` before acceptance, and the touch floor
  must come from the compliance profile once the profile carries it.
- **Views parity.** Both stacks share the math and the tokens, so a Views and
  a Compose screen at the same window get the same scale (pillar 4).
- **Thin modules.** The math is in `cabin-foundation`, which already has no UI
  dependencies, so no new module edges (rules 1 to 3) and nothing new for
  Soong.

## Plan

Track H step 1 in the [implementation plan](../plan/README.md):

| Step | Work | Done when |
| --- | --- | --- |
| 1a | Tokens (`cabin.layout.*`, `minSize` per type role) and `CabinLayoutScale` in foundation | Unit tests cover the scale formula, clamping, each size class rule and the sample windows above; codegen drift gates pass |
| 1b | Compose: `CabinTheme(layout)`, `CabinTheme.layout`, scaled `metrics` and type with floors; migrate `compose.kit`; `cabin-rules` check | No direct `CabinKitMetrics.` in kit or screens; 1920 × 720 goldens unchanged |
| 1c | Screens: arrangement by size class; remove the per-screen thresholds | Home, Media and Climate have no width literals; `CompactCenter` and `StandardLandscape` arrangements documented in the specs |
| 1d | Views: `CabinThemeResolver.layout`, used by the hand-written views; SystemUI defaults to `Fixed` | Robolectric parity test: Views and Compose report the same scale and metrics for the same window |
| 1e | Verification and catalog | The size sweep (1920 × 720, 1675 × 851, 1280 × 720, 1024 × 768, 2560 × 1080) becomes a golden gate, with checks that no title or label overflows and every clickable meets the touch floor at each size. The catalog gets a window-size simulator next to the drive-state one. Checked on the Pixel Tablet |

Docs: `docs/platforms/compose.md`, `docs/platforms/views.md`,
`docs/adoption/integration.md`, the token schema and the component specs for
Home, Media and Climate.

## Open questions

1. Floor values per type role (proposed above) and whether `status` may go
   below 14.
2. Whether `scaleMax` should depend on the size class (an ultrawide may not
   want 1.5).
3. When `CabinDisplayProfile` carries physical size and viewing distance,
   does `Custom` become the default for OEM programs?

## Links

- [Implementation plan, track H](../plan/README.md)
- [Compliance](../compliance/README.md)
- [Token schema](../design-language/token-schema.md)
- [Integration: display compatibility](../adoption/integration.md)
