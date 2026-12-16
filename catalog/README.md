# Cabin sample app

The one Cabin sample app: live reference screens, tokens and chrome, and a
component inspector in a single APK with one launcher entry ("Cabin").
**Not** a product library and **not** a SystemUI / Soong dependency.

## Sections

`CatalogActivity` is the only activity. It opens on the Showcase; the
**Kit** button there opens a section bar with the other sections, and
Back returns to the Showcase.

| Section | What it shows |
| --- | --- |
| **Showcase** | Home (H1), Media (M2) and Climate (C4) reference screens from `cabin-screens`, with controls in the status row to cycle the look, switch day/night and step the simulated drive state (Parked → Idling → Moving → Restricted). Bundles the looks' OFL fonts; see [fonts/README.md](fonts/README.md) |
| **Catalog** | Tokens and chrome: Theme Kit, Restriction Engine, Compose and Views bars, signals, the hand-written kit and the scaffold family index |
| **Components** | Inventory browser, per-component inspector (states, variants, Restriction Engine) and composed screens (formerly the separate kitchen-sink app) |
| **Kit** | Every hand-written component by catalog section, its Compose and Views drawings side by side in any look, scheme and drive state; **Compare looks** puts one row in all six looks, day and night. Rows come from the generated `KitManifest`; the same specimens render the kit goldens ([docs/quality.md](../docs/quality.md#kit-goldens)) |

## What it demos

| Area | Stack | Notes |
| --- | --- | --- |
| Theme Kit day/night | Compose colors + Views `Theme.Cabin` | outline, container, locked warning / error / charging |
| System Bar + Status Bar | **Views (Alpha)** via `AndroidView` | Restriction Engine–gated |
| System Bar + Status Bar | **Compose (Experimental)** | Same fixtures; parity smoke |
| Restriction Engine | Parked / Idling / Moving / Restricted | Gates activations on both stacks |
| Signals + tones | Status items | unavailable / stale / fault + Warning / Charging |
| Kit family index | Compose scaffolds (+ gauges) | Search/filter by YAML id; size-class switcher |

Handwritten chrome stays at the top. Generated components are Experimental
scaffolds (`@CabinScaffold`) — they render and gate; they are not production
visuals.

## Packaging

```text
catalog  →  cabin-compose → cabin-foundation → cabin-compliance → cabin-tokens
         →  cabin-views   → cabin-foundation → …
         →  cabin-gauges  → cabin-compose → …
```

`cabin-*` modules never depend on `catalog`. Do not install this APK on
production user images ([packaging](../docs/adoption/packaging.md)).
**No `Android.bp`** here — catalog must stay out of SystemUI `static_libs`
and Soong product images ([build-tree](../docs/adoption/build-tree.md)).

## Run

Requires JDK 17+ and Android SDK (`local.properties` → `sdk.dir=`).

```bash
# From repo root
./gradlew :catalog:assembleDebug

# Install on a device / emulator (API 29+)
./gradlew :catalog:installDebug
adb shell am start -n dev.decoupled.cabin.catalog/.CatalogActivity
```

Android Studio: open the repo, select the **catalog** run configuration, Run.

## Tests

```bash
./gradlew :catalog:test
```

Covers demo fixtures (signals / tones / interactions), day-night Theme Kit
resolution for the Views host context, Restriction Engine fixture modes, the
Showcase and section navigation, the component inspector, and a packaging
guard that product modules do not depend on `:catalog`.

## Layout

Compose shell hosts both stacks in one activity (cleaner than two APKs for this
thin slice). Views chrome is embedded with `AndroidView` under
`Theme.Cabin` + explicit day/night `Configuration`.

## Tokens

Catalog binds **generated** `CabinTokens` (Kotlin / Theme Kit). After editing
[`tokens/cabin.tokens.json`](../tokens/cabin.tokens.json), regenerate:

```bash
python3 tools/generate_cabin_tokens.py
```
