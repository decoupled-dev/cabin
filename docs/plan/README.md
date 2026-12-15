# Implementation plan

**Status:** Accepted by the maintainer on 2026-12-07; decisions are recorded in
ADRs 0007 to 0010 (see [Decisions](#decisions)). Everything described here is
**planned** unless a section says it exists today.

**Goal:** make Cabin complete from an Android Automotive OS (AAOS) standpoint
and easy enough to try that a carmaker or Tier-1 supplier will evaluate it in
a day and build on it.

Companion documents:

- [Component plan](components.md): every component, its stack, gate, current
  state and phase.
- [Marketing site plan](marketing-site.md): what `apps/www` must show and when.
- [Phase 2 plan: system chrome](phase-2-chrome.md): order of work and the element contract up for review.

## 1. Where Cabin is today

| Area | State |
| --- | --- |
| Tokens | Six looks (Quiet default) and a locked safety tier, generated to Kotlin, Android resources and CSS |
| Compliance | Restriction Engine with 15 interaction classes, `Signal`, a `CarUxRestrictions` adapter covering 6 of the platform's 11 flags |
| Compose kit | About 30 hand-written primitives and cards on Material 3 |
| Reference screens | Home, Media, Climate, rendered at one size (1920 x 720) |
| Views | System Bar, Status Bar, Climate Tile, Media Now Playing and the Theme Kit. Views do not have the six looks yet |
| Inventory | 335 entries; 4 hand-written, 331 generated placeholders. The hand-written kit is not in the inventory |
| Soong | All seven modules compile against an AOSP 17 tree's prebuilts; no full `m` build yet |
| Missing | Rotary and focus in the kit, golden screenshot tests, a buildable brand overlay, Maven publishing, performance numbers, a Figma kit, a ready-to-run image, a release and support policy, named maintainers |
| Docs | Roadmap, MVP, pre-implementation and feature plan still describe the Views-first v0.1 and predate ADR 0006 |

## 2. What the research says

Full report: `reports/Automotive UI UX OEM user feedback.md` (local, not in
the repository; it ranks 15 patterns to adopt and 14 to avoid with sources), building on `reports/Automotive UI UX state 2026.md`. The
findings that shape this plan:

### What works with drivers

1. **Frequent functions one action away, in a fixed place.** Vi Bilägare
   timed four everyday tasks at 10.0 s in a 2005 button car against 13.5 to
   44.9 s in eleven touchscreen cars. Euro NCAP's first 2026 results scored
   driving controls from 100 percent (BMW iX3) down to 0 to 20 percent for
   several touch-reliant models. Volkswagen, Mercedes-Benz, Audi, Porsche,
   Ferrari and Tesla (turn-signal stalk) all reversed toward physical
   controls between 2023 and 2026.
2. **Fewer, stable choices beat bigger targets.** A University of Washington
   and Toyota Research Institute study found visual search, not target size,
   is the bottleneck. Vi Bilägare's 2026 re-run found a touchscreen-only
   Tesla improved while a button-heavy car scored below average: execution
   matters more than buttons versus screens.
3. **One layout has won.** Tesla, Rivian, Lucid, Polestar, Hyundai, GM,
   Toyota and the Chinese stacks converged on a map-plus-cards home, a
   persistent dock, a fixed climate strip, a pull-down control center and a
   minimized media player.
4. **Execution over feature count.** J.D. Power's 2026 studies (read through
   trade press) put infotainment at about a quarter of all reported problems
   and the only category that got worse. In China the execution index fell
   for the first time in four years, and practical functions outscored
   generative showpieces.
5. **Alerts should escalate visual, then haptic, then audible.** IIHS found
   visual speed alerts left on in 71 percent of cars and audible ones in
   14 percent. Which? found 54 percent of owners switch off at least one
   assistance feature.
6. **Voice suits long input, not safety functions.** ADAC's 40-car test found
   no car could switch on hazard lights by voice; voice was best for
   addresses.
7. **Projection is a dealbreaker for about a third of buyers.** GM partly
   reversed its removal in September 2026 by showing projection as a card
   beside native apps with the climate bar still visible.
8. **Do not move learned controls in an update.** Owners welcome new
   capability and resent forced restyling and relocated controls.
9. **Passenger screens and gestures are not worth designing around.**
   35 percent of owners with a passenger screen have never used it.

### What carmakers and suppliers need

1. **The platform direction is fixed.** AAOS 16 and later fail CTS with
   Scalable UI disabled; Car System UI is modular; system bars, heads-up
   notifications and the minimized media and dialer controls are panels.
   Rotary support for Compose arrived in AAOS 25Q4. The OEM design-token
   overlays use Material 3 tonal palettes (six palettes of 13 tones).
2. **Google still ships no Compose component library for cars.** car-ui-lib
   is View-only, its OEM plugin interface is on its ninth factory version,
   and Google calls its Compose support alpha-level. Google's Compose
   investment is DesignCompose, a Figma-driven renderer.
3. **The closest competitor is closed.** SnappOS is Compose from apps to
   SystemUI with Figma-synced tokens and a "theme in two weeks" claim, but
   only its maps component is open source.
4. **Adoption blockers are licensing, intellectual property and long-term
   support.** A 2026 Perforce and Eclipse survey put licensing problems at
   49 percent and lack of long-term support at 45 percent.
5. **Try-in-a-day assets have precedent:** emulator images installable from
   Android Studio, the AOSP token overlay template, Figma-synced tokens and
   reference apps. No one publishes a compliance checklist mapped to the CDD
   and Euro NCAP, or performance numbers on a reference board. Those two
   would set Cabin apart.

### Limits of the evidence

J.D. Power figures are second-hand (the site blocked access). Owner-forum
evidence is thin. No layout detail was found for BYD DiLink. No first-person
complaints from carmaker or supplier engineers were found, and Google
Automotive Services (GAS) requirements are not public, so Cabin must not
claim GAS compliance. Rules about animation, latency and range format are
design judgment, not evidence.

## 3. Strategy

**Position:** the open, Apache-2.0 component library for AAOS that Google has
not shipped: typed Compose components for apps, Views for platform chrome,
one token contract aligned with the platform's OEM tokens, and driving rules
enforced in code.

Five commitments follow from the research:

1. **Encode the evidence.** Each pattern rule above becomes a Restriction
   Engine behavior, a lint rule or a component constraint, and each component
   cites its evidence in the inventory.
2. **Ship the winning layout, done well.** Dock, climate bar, map-plus-cards
   home, control center, mini player. No novel information architecture.
3. **Stay stable.** Pinned slots that do not move between versions, an API
   stability policy, and a support window tied to AAOS releases.
4. **Fit the platform as it is now.** Scalable UI panels, modular system bar
   elements, OEM token overlays, rotary, multi-display.
5. **Be trivially easy to try.** A reference image, a brand overlay demo, a
   Figma kit, a migration table from car-ui-lib and a public compliance
   checklist.

Not goals: a full OEM launcher product, a 3D engine, a map renderer, a voice
assistant, safety-rendered telltales, any claim to replace car-ui-lib or
Car framework APIs.

## 4. Workstreams

### A. Foundations

| Item | Plan |
| --- | --- |
| Inventory schema | Add `tier`, `status`, `stacks`, `aaosSurface`, `evidence` and `phase` to `tools/cabin_components_inventory.py`; add the hand-written kit and screens; generate the site kit page and coverage doc from it |
| Naming | Resolve kit and scaffold name clashes (`CabinButton`, `CabinToggleButton`, `CabinStepper`, `CabinPanel`, two `CabinSystemBar`) |
| Tokens | Add tonal palettes that map one-to-one to the platform `oemColor*Palette*` families; audit the type scale against Design for Driving minimums; add breakpoints at 690, 840, 1280 and 1920 dp wide; add haptic and sound feedback tokens; a reduced-graphics tier for older hardware; a look can bind ambient light and cluster skin as one scene |
| OEM overlays | Generator that emits one buildable OEM design-token overlay (RRO) per look, shaped like AOSP's `oem-design-tokens` template; a sample second brand |
| Views look parity | Theme Kit attributes generated from the looks so Views and Compose render the same look |
| Compliance | Cover all 11 `CarUxRestrictions` flags; add an alert-escalation policy (visual, haptic, audible, attention-aware); document `ParkedOnly` in the restriction matrix |
| Focus and rotary | Focus area, nudge, parking and direct manipulation for Compose and Views; a rotary pass over the existing kit and screens |
| Layout | Size classes tied to the CDD minimum and the platform breakpoints; portrait, ultrawide and compact reference layouts; right-to-left |
| Car adapters | Thin bindings from `CarPropertyManager`, display units, occupant zones and audio volume groups to `Signal` and kit state. In the new `cabin-car` module ([ADR 0008](../adr/0008-cabin-car-adapter-module.md)); built 2026-12-15 as Experimental, see [cabin-car.md](cabin-car.md) |

### B. Components and screens

The [component plan](components.md): about 220 catalog entries in three tiers plus
system chrome and gauges, each with the same definition of done.

### C. Platform fit

| Item | Plan |
| --- | --- |
| Scalable UI | `CabinPanelHost` and a reference `window_states` configuration that places Cabin bars, climate bar, mini player and heads-up notifications as panels |
| SystemUI | A buildable reference CarSystemUI overlay using `CabinViews`, replacing the documentation-only sketch |
| Launcher | A reference launcher sample built from the kit (sample, not a product) |
| Soong | Clean-tree `m` build of every module, `api/current.txt`, METADATA, OWNERS, license files for an `external/cabin` drop |
| DesignCompose | A coexistence note: when to use Figma-driven rendering and when typed components |

### D. Quality and proof

| Item | Plan |
| --- | --- |
| Golden screenshots | Roborazzi (or equivalent) pixel-diff gate: every component in six looks, day and night, four layouts |
| Instrumented tests | Emulator runs for rotary, TalkBack and multi-display |
| Performance | Macrobenchmarks and baseline profiles; cold-start budgets for climate and camera surfaces; interruptible motion; publish cold start, frame time and memory for the reference screens on a named reference board and on the emulator |
| Flow budgets | A test per reference flow that counts steps and screens against a budget, since step count and stability predict task time better than control count |
| Accessibility and localization | Font scale, right-to-left, text expansion and contrast tests; pseudo-locale builds |
| Compliance checklist | A public table mapping Cabin behaviors to CDD section 2.5 IDs, `CarUxRestrictions` flags, NHTSA guideline numbers and Euro NCAP 2026 control expectations. No GAS claims |
| Tested-on statement | Per release: which AAOS release, which suites, known failures |

### E. Adoption pack ("try it in a day")

| Asset | Plan |
| --- | --- |
| Reference image | An AAOS emulator image definition (AVD) with the Cabin reference SystemUI, launcher and screens preinstalled; redistribution terms checked first |
| Brand overlay demo | Install one overlay, the whole image changes brand; second sample brand included |
| Figma kit | Library whose variables export to the same token JSON |
| One-command sample | `./gradlew :catalog:installDebug` plus a prebuilt APK on each release. `catalog` and the former `samples/kitchen-sink` are one app with one launcher entry (Showcase, catalog, component inspector). (Merged 2026-12-08.) |
| Maven | Publish `dev.decoupled.cabin:cabin-*` |
| Migration | Table from car-ui-lib classes to Cabin equivalents, with a worked example |
| Agent support | Machine-readable component manifest with props and gates, `llms-full.txt`, updated skills, optional MCP server |

### F. Governance and releases

| Item | Plan |
| --- | --- |
| Maintainers | Fill `MAINTAINERS.md`; one contributing guide; OWNERS for the AOSP drop |
| Release policy | SemVer; a changelog; each minor supports the two most recent AAOS golden releases; a named long-term-support line from 1.0 |
| Stability | Publish the API stability policy that the existing API check already enforces; deprecation window of two minors |
| Provenance | DCO enforced, SPDX headers, a software bill of materials and third-party notices per release |
| Stewardship | After 1.0, approach a foundation (Eclipse SDV or COVESA) and pursue the AOSP `external/` path |

### G. Marketing site

The [marketing site plan](marketing-site.md).

### H. Screens track (rich screens, not only components)

Added 2026-12-08 after the first run on a Pixel Tablet with AAOS 17 and a
look at the stock AAOS 17 launcher and Tesla's screen. Production car UIs are
built from screen-level pieces (a map backdrop with floating cards, a
tappable vehicle view, gauges and charts), and Cabin has those only as
frozen scaffolds in Phases 3 to 5. This track brings them forward so an OEM
can build that kind of screen from the library. Scheduled later; not started.

| Step | Plan |
| --- | --- |
| 1. Fluid layout | Reference screens fit any window, not only 1920 x 720 dp, by scaling and not only by breakpoints: a window scale with token floors for touch and type, plus size classes for structure ([ADR 0011](../adr/0011-fluid-layout-window-scale.md), proposed; steps 1a to 1e there). Breakpoints in each screen (`f1eddd7`) fix the tablet for now. Verify on the device at each size class |
| 2. Map-first layout | `CabinMapContainer`: the map as full-screen backdrop with floating, dockable Cabin cards and safe insets for bars, like the stock AAOS 17 launcher. The OEM supplies the map |
| 3. Vehicle view | `CabinVehicleModelSlot` for OEM 2D or 3D art plus `CabinVehicleHotspots` (doors, trunk, frunk, charge port, lights), each gated through the Restriction Engine. Cabin ships a neutral original silhouette, never a real car model |
| 4. Data visualization | Arc, radial and linear gauges, `CabinSparkline`, energy-flow diagram and consumption chart; tokens only, safety colors locked |
| 5. Reference screens | A map-first Home and a full-screen Vehicle screen (vehicle view, hotspots, drive mode, charging, tire pressure). Original designs inspired by common patterns, not copies of any carmaker's look |

Other findings from the same device run, to fix with step 1: the Views
system bar's Home icon draws as a black square; the Views status bar shows
placeholder values; secondary text in the sample app is too
faint in both schemes.

## 5. Phases

Phases are ordered by dependency. Each ends with a tagged release.

| Phase | Release | Focus | Exit criteria |
| --- | --- | --- | --- |
| **0** | v0.2.x | Truth and foundations | Docs match code; inventory schema and catalog in place; decisions below recorded as ADRs; looks on Views; golden screenshot gate; Maven publishing; overlay generator; rotary foundation |
| **1** | v0.3 | Core kit | All Tier 1 primitives on both stacks where marked; car-ui-lib parity set (app bar, list, preferences, dialog); migration table |
| **2** | v0.4 | System chrome and first trial pack | Modular system bar, status icons, notifications, control center, quick controls, volume, user switcher, keyguard, blocking screen, climate bar, mini player; Scalable UI reference; reference image and brand overlay demo |
| **3** | v0.5 | Daily-drive domains | Media, climate, navigation chrome, communications, launcher and settings complete; nine screens; four layouts each |
| **4** | v0.6 | Vehicle, energy, assistance | Vehicle controls, charging, driver assistance, cameras; car adapters; compliance checklist published |
| **5** | v0.7 | Beyond the center display | Cluster and gauges, passenger display, assistant surface, setup; performance numbers published |
| **6** | v1.0 | Hardening | API freeze, long-term-support line, accessibility and localization audit, full Soong build and upstream package, Figma kit final |

Phase 0 work items in order:

1. Record decisions as ADR 0007 to 0010. (Done 2026-12-07.)
2. Rewrite roadmap, MVP banner, pre-implementation, feature plan and support
   matrix to match the code; mark the token file as live.
3. Inventory schema change and kit entries; resolve name clashes. (Done
   2026-12-08: `tools/cabin_catalog.py` is the catalog source, its status is
   computed from the code, and the 36 kit names no longer get Compose
   scaffolds.)
4. Golden screenshot gate on the existing three screens. (Done 2026-12-08:
   Roborazzi, 38 goldens, in `tools/quality.sh test`.)
5. Views look parity and overlay generator. (Done 2026-12-08: six looks on
   Views with Quiet as the shared default; per-look OEM token RROs and a
   sample brand in `overlays/`.)
6. Rotary and focus foundation; pass over the existing kit. (Done
   2026-12-08 as a foundation; limits under RotaryService in
   [rotary](../platforms/rotary.md).)
7. Maven publishing and a first tagged release with a changelog.
   (Publishing, changelog and release workflow done 2026-12-08; the `v0.2.0`
   tag and the Maven Central upload wait on the Central namespace and signing
   setup in [releasing](../releasing.md).)

## 6. Risks

| Risk | Mitigation |
| --- | --- |
| Scope: about 220 catalog entries for a small team | Strict definition of done, the cut list, phases that each ship something usable, agent-first workflow with a manifest and lint |
| Platform churn (Scalable UI, tokens, Compose versions) | Support two AAOS releases; keep platform glue in thin adapter code; compile check against AOSP in CI |
| Looks drift between Views and Compose | One generator, golden tests on both stacks |
| Quality reads as generic | Design review gate per phase with the maintainer; no component ships on scaffold visuals |
| Claims outrun evidence | Compliance checklist cites public sources only; "planned" labels enforced on the site |
| Redistribution of system images | Check license terms before publishing; fall back to a build script |

## Decisions

Accepted 2026-12-07.

| # | Decision | Record |
| --- | --- | --- |
| 1 | The larger catalog in [components.md](components.md) is the target; 127 scaffolds are cut | [ADR 0007](../adr/0007-catalog-and-domain-scope.md) |
| 2 | All domains in the catalog are open, by phase | [ADR 0007](../adr/0007-catalog-and-domain-scope.md) |
| 3 | SystemUI stays Views-first through 1.0 | [ADR 0007](../adr/0007-catalog-and-domain-scope.md), [ADR 0002](../adr/0002-views-first-platform.md) |
| 4 | Car API bindings live in a new opt-in module `cabin-car` | [ADR 0008](../adr/0008-cabin-car-adapter-module.md) |
| 5 | System chrome is built from elements and hosted in Scalable UI panels | [ADR 0009](../adr/0009-scalable-ui-panel-hosting.md) |
| 6 | SemVer, two AAOS releases per minor, a long-term-support line from 1.0 | [ADR 0010](../adr/0010-release-and-support-policy.md) |

## Related

- [Roadmap](../roadmap.md)
- [ADR 0006](../adr/0006-material3-looks-and-tiers.md)
- [AOSP upstream bar](../adoption/aosp-upstream.md)
- [Quality pipeline](../quality.md)
