# Architecture

Planned multi-module architecture for Cabin. Nothing below is published yet;
coordinates and module names are **planned** contracts for implementers.

## Goals

- Dual-stack UI without duplicating tokens or compliance.
- **Dual build systems** — same sources via Gradle (Maven) and Soong
  (`Android.bp`) for build-tree apps ([build-tree](adoption/build-tree.md)).
- OEM theming without forking (apps: overlays; platform: RROs).
- Minimal footprint in AAOS images and app APKs.
- Clear dependency direction (tokens/compliance → UI → samples).
- **Views-first for platform** — SystemUI adopts `cabin-views` / `CabinViews`;
  Compose is not a gate for chrome.

## Planned repository layout

```text
cabin/                          # synced to Android tree via repo manifest
├── Android.bp                  # CabinAndroidLibraryDefaults only (no CabinAll)
├── cabin-tokens/               # design tokens only
│   ├── build.gradle.kts        # Maven (apps)
│   └── Android.bp              # Soong CabinTokens (Alpha scaffolding)
├── cabin-compliance/           # driving / UX / a11y / safety policies
│   ├── build.gradle.kts
│   └── Android.bp              # CabinCompliance
├── cabin-foundation/           # size classes + shared State/Action (no UI toolkit)
│   ├── build.gradle.kts
│   └── Android.bp              # CabinFoundation
├── cabin-compose/              # Jetpack Compose components + theme
│   ├── build.gradle.kts
│   └── Android.bp              # CabinCompose (opt-in; never SystemUI)
├── cabin-views/                # View/XML components + attrs (primary for SystemUI)
│   ├── build.gradle.kts
│   └── Android.bp              # CabinViews
├── cabin-gauges/               # cluster / HUD stubs (opt-in; never SystemUI)
├── catalog/                    # the one sample app: showcase, catalog, inspector (not a product dep; no Android.bp)
├── website/                    # public docs site
└── docs/                       # this documentation set (present now)
```

## Dual consumption

| Path | Artifact | Primary consumers |
| --- | --- | --- |
| **Gradle / Maven** | `dev.decoupled.cabin:cabin-*` (**planned**) | App developers |
| **Soong** | `CabinTokens`, `CabinCompliance`, `CabinViews`, `CabinCompose` (**Alpha scaffolding**) | SystemUI, CarLauncher, platform media |

Same Kotlin/Java/resources; two build graphs. Prefer source-in-tree Soong for
SystemUI; AAR prebuilts are secondary ([build-tree](adoption/build-tree.md)).

## Planned artifacts

| Module | Planned Maven coordinate | Planned Soong name | Depends on | Contains |
| --- | --- | --- | --- | --- |
| `cabin-tokens` | `dev.decoupled.cabin:cabin-tokens` | `CabinTokens` | — | Color, type, space, elevation, motion, icon semantic tokens |
| `cabin-compliance` | `dev.decoupled.cabin:cabin-compliance` | `CabinCompliance` | tokens | Driving gates, UX rules, a11y baselines, safety defaults |
| `cabin-foundation` | `dev.decoupled.cabin:cabin-foundation` | `CabinFoundation` | tokens, compliance | Size classes, shared State/Action, no UI toolkit |
| `cabin-compose` | `dev.decoupled.cabin:cabin-compose` | `CabinCompose` | tokens, compliance, foundation | Compose theme + Experimental kit |
| `cabin-views` | `dev.decoupled.cabin:cabin-views` | `CabinViews` | tokens, compliance, foundation | Views theme + chrome + build-tree subset |
| `cabin-gauges` | `dev.decoupled.cabin:cabin-gauges` | `CabinGauges` | tokens, compliance, foundation, compose | Cluster/HUD stubs (never SystemUI) |
| `cabin-car` | `dev.decoupled.cabin:cabin-car` | `CabinCar` | tokens, compliance, foundation (`android.car` compile-only) | Car API adapters to `Signal` and kit state; no UI toolkit ([ADR 0008](adr/0008-cabin-car-adapter-module.md)) |

Samples, catalog, and website are **not** published as runtime AARs and are
**not** Soong deps for SystemUI.

## Dependency rules

```text
                    ┌─────────────────┐
                    │  cabin-tokens   │
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │cabin-compliance │
                    └────────┬────────┘
                             │
                    ┌────────▼────────┐
                    │cabin-foundation │
                    └────────┬────────┘
          ┌──────────────────┼──────────────────┐
          ▼                  ▼                  ▼
   ┌────────────┐     ┌────────────┐     ┌────────────┐
   │cabin-compose│     │ cabin-views│     │cabin-gauges│
   └──────┬─────┘     └──────┬─────┘     └──────┬─────┘
          │                  │                  │
          └──────────────────┴────────┬─────────┘
                                      ▼
                               samples / catalog
```

**Hard rules (planned lint / module checks):**

1. `cabin-tokens` / `CabinTokens` must not depend on Compose, AppCompat, or Material.
2. `cabin-compliance` / `CabinCompliance` must not depend on Compose UI or View widgets.
3. `cabin-foundation` / `CabinFoundation` must not depend on Compose or Views widgets.
4. `cabin-compose` must not depend on `cabin-views`, and vice versa (same for Soong names).
5. OEM brand overlays / RROs depend on tokens (+ optional compliance), never on
   samples.
6. Apps may depend on one UI stack only.
7. SystemUI Soong deps must not include `CabinCompose`, `CabinGauges`, catalog, or samples.

## Extension and theming points

### Token overlay

OEMs supply a brand overlay that remaps semantic tokens
([tokens](design-language/tokens.md)):

```kotlin
// Planned API sketch — not implemented (Gradle / Compose apps)
CabinTheme(
    tokens = CabinTokens.fromOemOverlay(OemBrandTokens),
    compliance = CabinCompliance.fromConfig(productConfig),
) {
    MediaNowPlaying(/* … */)
}
```

On platform images, prefer **RROs** and optional Soong token overlay modules
([build-tree](adoption/build-tree.md)).
### Compliance policy injection

Driving and UX policies are injectable so programs can tighten baselines
without forking components ([compliance](compliance/README.md)):

```kotlin
// Planned
interface DrivingRestrictionPolicy {
    fun isInteractionAllowed(interaction: CabinInteraction, state: VehicleUiState): Boolean
}
```

### Component slots / extension screens

Product-specific surfaces compose Cabin primitives and register with the
extension model ([extension model](components/extension-model.md)).

## Anti-bloat packaging

| Technique | Intent |
| --- | --- |
| Split AARs / Soong modules | Adopt Compose without Views (or reverse) |
| Views-only SystemUI | Platform chrome never pulls Compose |
| Token-only apps | Headless theming / cross-stack consistency checks |
| No transitive Material forcing | Where Cabin wraps Material, keep optional; do not force full M3 into system UI |
| Explicit feature modules in samples | Demonstrate selective adoption |
| R8 / consumer ProGuard rules (planned) | Keep public API surface tight |

See [packaging](adoption/packaging.md) and [build-tree](adoption/build-tree.md).

## Parity contracts

Each component specification lists:

- States and state transitions
- Minimum touch targets and typography roles
- Compliance hooks (which gates apply)
- Compose API shape (**planned**)
- Views API shape (**planned**)

Catalog and screenshot tests (later phases) enforce parity.

## Runtime integration sketch (AAOS)

```text
┌────────────────────────────────────────────────────────────┐
│                 Build-tree (Soong)      │  Apps (Gradle)   │
│  SystemUI / Launcher / platform media   │  Feature APKs    │
│  ┌─────────────┐                        │ ┌─────────────┐  │
│  │ CabinViews  │  (Compose opt-in only) │ │cabin-compose│  │
│  └──────┬──────┘                        │ │ cabin-views │  │
│         │                               │ └──────┬──────┘  │
│  CabinCompliance + CabinTokens  ◄───────────────┘         │
│                  │                                         │
│         Vehicle signals / Car APIs                         │
└────────────────────────────────────────────────────────────┘
```

Cabin does not replace Car framework APIs; it consumes vehicle/UI state
adapters supplied by the product. Platform consumption mirrors familiar
Soong library patterns; it is not a replacement claim for `car-ui-lib` or Car
services ([build-tree](adoption/build-tree.md)).

## Related

- [Principles](principles.md)
- [Design language](design-language/README.md)
- [Platforms: Compose](platforms/compose.md) · [Views](platforms/views.md) · [Soong](platforms/soong.md)
- [Adoption: packaging](adoption/packaging.md) · [build-tree](adoption/build-tree.md)
- [Roadmap](roadmap.md)
