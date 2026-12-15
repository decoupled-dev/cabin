# Support matrix

What Cabin builds against today and what it commits to. Do not raise a floor
without an ADR. Release-time rules are in
[ADR 0010](adr/0010-release-and-support-policy.md).

## Android and AAOS

| Item | Today | Commitment |
| --- | --- | --- |
| `minSdk` | **29** (Android 10) | Unchanged before 1.0 |
| `compileSdk` | See `gradle/libs.versions.toml` | Tracks the current stable SDK |
| AAOS releases | Compile-verified against one AOSP 17 tree ([aosp-upstream](adoption/aosp-upstream.md)) | Each minor supports the two most recent AAOS golden releases and states what it was tested on (planned) |
| Scalable UI panel hosting | Not implemented | AAOS 16 and later ([ADR 0009](adr/0009-scalable-ui-panel-hosting.md)) |
| Rotary and focus | Foundation: token focus ring, `CabinFocusArea` restore and in-app nudge, rotary adjust on slider, stepper, picker and multi-position selector (Compose); focus ring and `nextFocus*` order (Views). Rotation verified under RotaryService on AAOS 17 hardware. No direct-manipulation request or RotaryService-visible focus areas yet ([rotary](platforms/rotary.md)) | Android 14 and later; limited on 12 and 13 (planned) |

## Toolchains

| Item | Gradle build | AOSP build |
| --- | --- | --- |
| Kotlin | 2.2.0 | The tree's `external/kotlinc` (2.2 in AOSP 17) |
| Android Gradle Plugin | 8.6.1 | n/a |
| Compose | BOM 2026.06.01 (UI 1.11.4, Material 3 1.4.0) | The tree's AndroidX prebuilts (Material 3 1.5.0-alpha16 in AOSP 17) |

The two builds use different Kotlin and Compose versions. Code must compile on
both; `tools/aosp_compile_check.py` checks the AOSP side locally. Closing that
gap in CI is a Phase 0 item.

## Build-tree targets

| Target | Status |
| --- | --- |
| SystemUI status and system bars through `CabinViews` | Alpha |
| Full system chrome on Scalable UI panels | Planned, Phase 2 |
| Reference launcher sample | Planned, Phase 3 |
| Compose kit and screens in platform apps (`CabinCompose`, `CabinScreens`) | Experimental; never a SystemUI dependency |
| Catalog and website apps on an image | Never part of the `cabin-*` publish graph |

## Related

- [Implementation plan](plan/README.md) · [API contracts](api-contracts.md)
- [Build-tree](adoption/build-tree.md) · [Testing](testing.md)
