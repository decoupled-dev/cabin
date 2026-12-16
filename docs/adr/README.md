# Architecture Decision Records

ADRs capture **frozen** decisions that implementers and agents must not
quietly reverse. New ADRs get the next number (`0012-…`).

## Index

| ADR | Title | Status |
| --- | --- | --- |
| [0001](0001-dual-gradle-soong.md) | Dual Gradle + Soong distribution | Accepted |
| [0002](0002-views-first-platform.md) | Views-first for platform / SystemUI | Accepted |
| [0003](0003-tokens-via-overlay-rro.md) | OEM theming via token overlay + RRO | Accepted |
| [0004](0004-compliance-separate-module.md) | Compliance as a separate module | Accepted |
| [0005](0005-compose-first-kit-foundation.md) | Compose-first app kit; Views for build-tree; shared foundation | Accepted (scaffolds frozen by 0006) |
| [0006](0006-material3-looks-and-tiers.md) | Material 3 base, look presets, three tiers, AOSP-upstream bar | Accepted |
| [0007](0007-catalog-and-domain-scope.md) | Target catalog and domain scope to 1.0 | Accepted |
| [0008](0008-cabin-car-adapter-module.md) | `cabin-car` adapter module for Car API bindings | Accepted |
| [0009](0009-scalable-ui-panel-hosting.md) | System chrome as elements hosted in Scalable UI panels | Accepted |
| [0010](0010-release-and-support-policy.md) | Release and support policy | Accepted |
| [0011](0011-fluid-layout-window-scale.md) | Fluid layout: window scale, token floors, size classes | Proposed |
| [0012](0012-one-type-ramp.md) | One type ramp for both stacks | Accepted |

## Format

Each ADR: Context → Decision → Consequences → Links.

## Related

- [Pre-implementation](../pre-implementation.md)
- [Architecture](../architecture.md)
- [MVP](../mvp.md)
