# Quality pipeline and standards

Cabin ships safety-relevant UI and aims to be good enough for AAOS to carry it
by default ([ADR 0006](adr/0006-material3-looks-and-tiers.md)). The quality
pipeline turns the hard rules in [AGENTS.md](../AGENTS.md) and the
[AOSP-upstream bar](adoption/aosp-upstream.md) into checks that run the same
way on a laptop and in CI.

## One entry point

```bash
tools/quality.sh fast     # Python gates, under a second (also the pre-commit hook)
tools/quality.sh static   # fast + detekt + Android Lint + public API check
tools/quality.sh test     # unit tests, incl. reference-screen screenshots
tools/quality.sh all      # everything (default)

git config core.hooksPath .githooks   # once per clone: pre-commit + commit-msg hooks
```

CI (`.github/workflows/quality.yml`) runs the same script, so a green local
run means a green CI run.

## Stages

| Stage | Check | Tool | Fails on |
| --- | --- | --- | --- |
| fast | Apache-2.0 header on every source file | `tools/license_headers.py` | missing header |
| fast | Cabin rules (below) | `tools/check_cabin_rules.py` | new finding |
| fast | Soong thin deps, no umbrella module, SystemUI stays Views-only | `tools/check_soong_thin_deps.py` | violation |
| fast | Generated tokens, scaffolds and Views icons match their sources | `generate_cabin_*.py --check` | drift |
| fast | Catalog tables match `tools/cabin_catalog.py`; every public kit composable is cataloged; no row names a missing symbol | `tools/generate_cabin_catalog.py --check` | drift / gate |
| fast | Token gates: safety lock, 4.5:1 contrast, required roles | `tools/cabin_looks.py` (via token codegen) | violation |
| fast | Tool self-tests | `tools/test_*.py` | failure |
| static | Kotlin style, complexity, formatting (ktlint rules) | detekt + `config/detekt/detekt.yml` | new finding |
| static | Android Lint: accessibility, hardcoded text, API levels | `config/lint/lint.xml` | new error |
| static | Public API unchanged unless the dump is updated | binary-compatibility-validator | API diff |
| test | Unit, Robolectric and gating tests | Gradle | failure |
| test | Golden screenshots: 3 reference screens × 6 looks × day/night, plus 2 parked states | Roborazzi (`:cabin-screens:verifyRoborazziDebug`) | pixel change above 0.1 percent |
| test | Kit goldens: one per built catalog row, 6 looks × day/night, Compose beside Views | Roborazzi (`:catalog:verifyRoborazziDebug`) | pixel change above 0.1 percent |
| test | Kit coverage: every built catalog row has a specimen on exactly the stacks it is built on | `KitCoverageTest` (`:catalog:test`) | missing or extra specimen |
| PR | Conventional Commits; DCO sign-off when enforced | `tools/check_commits.py` | bad subject / no sign-off |
| PR | No new high-severity or copyleft dependencies | dependency-review | violation |
| weekly + PR | Security analysis (Kotlin/Java, Python) | CodeQL | alert |
| local, optional | Soong modules compile with an AOSP tree's toolchain | `tools/aosp_compile_check.py` | compile error |

## Golden screenshots

`cabin-screens/src/test/screenshots/` holds 38 goldens rendered by
`CabinScreenShotsTest` under Robolectric (1920 × 720 dp, mdpi). The test stage
compares every capture against them; a difference above 0.1 percent of pixels
fails, and `cabin-screens/build/outputs/roborazzi/` gets `_actual` and
`_compare` images (CI uploads them as the `showcase-shots` artifact).

When a visual change is intended, re-record and commit the new goldens with
the change, so the review shows the before and after:

```bash
./gradlew :cabin-screens:recordRoborazziDebug
```

Record on Linux; CI renders on Linux, and font rasterizing differs by OS.

### Kit goldens

`catalog/src/test/screenshots/kit/` holds one golden per built catalog row,
rendered by `KitGoldensTest` from the same specimens the catalog app's
**Kit** tab shows (`catalog/.../kit/KitSpecimens*.kt`). Each image is the
row in all six looks, day and night, with the Compose drawing beside the
Views drawing, so a review reads parity and look drift at once. A change to a
shared base (`CabinSurface`, a look token) shows up in every row that draws
through it.

`KitCoverageTest` keeps the specimens honest: a row the catalog says is built
must have a specimen, drawn on exactly the stacks it is built on. Adding a
component without a specimen, or drawing a stack the code doesn't have, fails
the unit tests.

```bash
./gradlew :catalog:recordRoborazziDebug                                  # all rows
./gradlew :catalog:recordRoborazziDebug -Dcabin.kit.only="Media"         # one section
```

Layouts (size classes) and right-to-left are not in the kit goldens yet.

## Cabin rules

`python3 tools/check_cabin_rules.py --list` prints the catalog.

| ID | Rule | Why |
| --- | --- | --- |
| CR001 | UI-free modules (`tokens`, `compliance`, `foundation`) import no UI toolkit | AGENTS rule 2 |
| CR002 | Compose and Views never import each other | AGENTS rule 3 |
| CR003 | No color literals in kit or screens | Colors come from the look so OEM theming and safety locks hold |
| CR004 | No hardcoded user-visible strings in library code | AAOS localizes resources, not literals |
| CR005 | Clickable surfaces in kit or screens call the Restriction Engine | AGENTS rule 7 |
| CR006 | No raw `clickable` / `toggleable` / `selectable` in kit or screens | Cabin controls enforce 76 dp targets, semantics and gating |
| CR007 | Kit and screens never read speed, gear or driving flags | Policy lives in the Restriction Engine |
| CR008 | No GMS, network or downloadable fonts in libraries | Must work on any AAOS build, offline |
| CR009 | No `println`, `printStackTrace` or `System.out` in libraries | Debug output spams logcat on every car |
| CR010 | A non-interactive `Surface` in Compose kit, screens or gauges is drawn with `CabinSurface` (or `CabinPanel`, `CabinCard`, `CabinStatusPill` on top of it); a Views kit background that carries the outline uses `surfaceBackground`, which follows the look's edge style | A component that draws its own surface copies the look's shape, fill and edge, then stops following the base when it changes |
| CR011 | Kit text (Compose kit and screens, Views kit and bar elements) comes from the type ramp: `CabinTheme.look.type.<step>` or Views `cabinText(CabinTypeStep.<step>)`; no chrome `type.role` sizes, sp literals, `setTextSize` or hand-made typefaces | Text sized on one stack only drifts from the other (ADR 0012) |

A deliberate exception is suppressed on its line or the line above, with a
reason:

```kotlin
// cabin-rules: allow CR005 — gated by the caller (UpNextPanel checks MediaComplex).
Surface(onClick = { onSelect(item) }, ...)
```

## Standards the checks encode

- **Kotlin:** Kotlin coding conventions via ktlint (Android Studio style,
  trailing commas, no wildcard imports), 140-column lines; see `.editorconfig`.
- **Compose API guidelines:** `modifier` is the first optional parameter,
  state is hoisted, slots for content. Lint's `ModifierParameter` enforces the
  first point; the frozen generated scaffolds are the only baselined exception.
- **Accessibility:** content descriptions on icon-only controls, state
  descriptions on toggles, 76 dp minimum targets, 24 sp minimum text, 4.5:1
  contrast. Enforced by lint, Cabin rules, token codegen and tests.
- **Public API:** each library's API lives in `<module>/api/<module>.api` (our
  `api/current.txt`). An API change fails CI until the dump is updated with
  `./gradlew apiDump` and reviewed in the same PR.
- **Commits:** [Conventional Commits](https://www.conventionalcommits.org/),
  subject ≤ 100 chars, blank second line. DCO sign-off (`git commit -s`) is
  required once the repository variable `CABIN_ENFORCE_DCO` is `true`.
- **Licensing:** Apache-2.0 headers; dependency review blocks GPL/AGPL/LGPL;
  sample-only fonts are OFL with license files alongside.

## Baselines

Findings that existed when a check was introduced are recorded so that only
**new** findings fail. Fix baselined items when you touch the code, then shrink
the baseline. Never add entries by hand.

| Baseline | Contents at introduction (2026-11-06) | Refresh |
| --- | --- | --- |
| `<module>/detekt-baseline.xml` | 46 findings (magic numbers, long lines, a few complex functions) | `./gradlew detektBaseline` |
| `<module>/lint-baseline.xml` | 313 `ModifierParameter` in generated scaffolds; 7 `SetTextI18n` in `CabinClimateTileView`; a few sample-app items | delete the file, run `./gradlew lintDebug` |
| `config/cabin-rules/baseline.txt` | none | `tools/check_cabin_rules.py --update-baseline` |

The kit (`compose.kit`) and `cabin-screens` started with zero lint and Cabin
rule findings.

## Fixing findings

```bash
./gradlew detekt --auto-correct       # formatting fixes
./gradlew apiDump                     # accept an intended public API change
python3 tools/license_headers.py --fix
python3 tools/generate_cabin_tokens.py && python3 tools/generate_cabin_components.py
python3 tools/generate_cabin_catalog.py    # after kit changes or tools/cabin_catalog.py edits
```

Reports: `<module>/build/reports/detekt/`, `<module>/build/reports/lint-results-debug.html`.
In CI, detekt and lint SARIF results appear under the repository's code
scanning alerts.
