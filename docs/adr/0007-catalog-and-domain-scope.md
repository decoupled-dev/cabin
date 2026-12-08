# ADR 0007: Target catalog and domain scope to 1.0

- **Status:** Accepted
- **Date:** 2026-12-07
- **Resolves:** [ADR 0006](0006-material3-looks-and-tiers.md) decision 5 ("trimming the inventory is a later decision")
- **Reaffirms:** [ADR 0002](0002-views-first-platform.md) (Views-first for SystemUI) through 1.0

## Context

The inventory holds 335 entries; 4 are hand-written against a spec and 331 are
generated placeholders. The hand-written v0.2 kit (about 30 primitives and
cards) and the three reference screens are not in the inventory at all.
ADR 0006 opened only Home, Media and Climate; every other domain needed a
maintainer request.

Research in December 2026 (owner feedback across carmakers, controlled
studies, and an inventory of the AOSP Car tree) showed what a library must
cover to be complete for AAOS: modular system chrome, a car-ui-lib parity
set, launcher, settings, communications, vehicle, energy, driver assistance,
cluster and multi-display surfaces. An earlier working target of about 40
primitives, 35 cards and 12 screens does not cover that.

## Decision

1. **The target catalog is [docs/plan/components.md](../plan/components.md):**
   about 220 entries (55 primitives, 116 cards and domain controls, 20 system
   chrome, 13 cluster and gauge, 16 reference screens).
2. **All domains in that catalog are open,** in the phase order of the
   [implementation plan](../plan/README.md): navigation chrome,
   communications, voice surface, launcher, settings, users and setup,
   vehicle controls, energy and charging, driver assistance and cameras,
   passenger displays, cluster and gauges. No further maintainer request is
   needed for a component listed there. Anything not listed still needs one.
3. **127 scaffold entries get no hand-written component of their own.** They
   are merged, left to the platform, moved to OEM extensions or dropped, as
   listed under "What is cut". Scaffolds stay frozen and are removed in a
   major version.
4. **The inventory becomes the catalog's source of truth.** It gains `tier`,
   `status`, `stacks`, `aaosSurface`, `evidence` and `phase` fields and
   includes the hand-written kit and screens.
5. **Every catalog entry meets one definition of done** (spec, shared model,
   Compose and Views where marked, restricted behavior, rotary, layouts,
   accessibility, golden screenshots, catalog demo, gates).
6. **SystemUI stays Views-first through 1.0.** System chrome ships in
   `cabin-views` with a Compose twin for apps and previews. Revisit after 1.0.
7. **Still out of scope:** a full OEM launcher product, a 3D engine, a map
   renderer, a voice assistant, safety-rendered telltales, and any claim of
   Google Automotive Services compliance.

## Consequences

- AGENTS.md rule 9 points at the catalog instead of the v0.2 slice.
- The MVP v0.1 gate ("do not start domain screens") no longer blocks work; it
  remains the record of the Views chrome scope.
- The catalog is large for a small team. The cut list, the single definition
  of done and phased releases are the controls.

## Links

- [Implementation plan](../plan/README.md) · [Component plan](../plan/components.md)
- [ADR 0005](0005-compose-first-kit-foundation.md) · [ADR 0006](0006-material3-looks-and-tiers.md)
