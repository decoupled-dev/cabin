# Theme Kit (Views-first)

Alpha **Theme Kit** lives in `cabin-views` / `CabinViews`. It resolves the
Cabin looks (`cabin.look.*`), the locked safety tier (`cabin.safety.*`) and
the remaining semantic tokens onto theme attributes so widgets never hardcode
hex and OEMs brand without forking chrome
([ADR 0003](../adr/0003-tokens-via-overlay-rro.md),
[ADR 0006](../adr/0006-material3-looks-and-tiers.md)).

> System Bar / Status Bar Views chrome also lives in `cabin-views` and consumes
> Theme Kit for day/night container / outline / safety roles (MVP #4).
> Compose resolves the same looks through `CabinTheme` in `cabin-compose`
> (**Experimental**). Under the same look, Views and Compose resolve the same
> colors; a Robolectric parity test checks every look in day and night.

## Artifacts

| Path | Identifier |
| --- | --- |
| Gradle | `dev.decoupled.cabin:cabin-views` (Alpha source module) |
| Soong | `CabinViews` |
| Package | `dev.decoupled.cabin.views.theme` |

Theme Kit itself needs `cabin-tokens` / `CabinTokens` only. Full Views chrome
(bars) also depends on `cabin-compliance` / `CabinCompliance`. **No** AppCompat,
Material, or Compose.

## What resolves

All look and safety roles flip day/night through `values` / `values-night`.
The look column mirrors Compose's `CabinLookTheme.toCabinColors()`.

| Theme attr | Source | Notes |
| --- | --- | --- |
| `cabin_colorPrimary` / `OnPrimary` | look `primary` / `onPrimary` | Brand overlays remap these |
| `cabin_colorSecondary` / `OnSecondary` | look `primaryContainer` / `onPrimaryContainer` | |
| `cabin_colorBackground` | look `background` | New |
| `cabin_colorSurface` / `OnSurface` | look `background` / `onSurface` | |
| `cabin_colorSurfaceVariant` / `SurfaceContainerHigh` | look `surfaceContainerHigh` | `SurfaceContainerHigh` is new |
| `cabin_colorOnSurfaceVariant` / `OnSurfaceMuted` | look roles | New |
| `cabin_colorOutline` | look `outline` | |
| `cabin_colorContainer` / `OnContainer` | look `surface` / `onSurface` | Glass surfaces are translucent |
| `cabin_colorPrimaryContainer` / `OnPrimaryContainer` | look roles | New |
| `cabin_colorFocusRing` | look `primary` | |
| `cabin_colorWarning` / `Error` / `Charging` | `cabin.safety.*` | Locked; never from a look |
| `cabin_colorWarningContainer` / `ErrorContainer` / `ChargingContainer` | `cabin.safety.*` | New; locked |
| `cabin_colorSuccess` / `Climate` / `MediaAccent` / `Scrim` / `Critical` / `AdasActive` / `Privacy` | `cabin_color_semantic_*` | Looks don't define these |
| `cabin_shapeCornerLarge` / `Medium` / `Control` | look `shape.*` (dp) | New; control >= 999dp means pill |
| `cabin_activeStyle` | look `style.activeStyle` | Integer: 0 tonal, 1 underline, 2 solid, 3 invert. Read with `CabinThemeResolver.resolveActiveStyle`; unset means tonal |
| `cabin_labelAllCaps` | look `type.labelAllCaps` | Boolean. Buttons, tabs, segments, section headers and field labels set their text in capitals (display only; `getText()` is unchanged). Read with `CabinThemeResolver.resolveLabelAllCaps`; unset means false |
| `cabin_labelTracking` | look `type.labelTracking` | Float, letter spacing in em for the same labels. Read with `CabinThemeResolver.resolveLabelTracking`; unset means 0 |

Styles:

- `Theme.Cabin` / `Theme.Cabin.DayNight` — platform DayNight parent, default look (Quiet)
- `ThemeOverlay.Cabin` — layer Cabin attrs on an existing host theme (SystemUI), default look
- `ThemeOverlay.Cabin.Look.{Quiet,Precision,Warm,Glass,Graphic,Mono}` — generated look overlays
- `ThemeOverlay.Cabin.OemBrandDemo` — illustrative brand remap (primary only)

Kotlin: `CabinThemes` (`lookOverlay(look)`), `CabinThemeResolver.resolveColors(context)`,
`resolveLookColors(context)`, `resolveShape(context)`, `wrap(context, look)`.

## Looks

The six looks from `tokens/cabin.tokens.json` are generated into
`cabin-views/src/main/res/values{,-night}/cabin_look_*_generated.xml` by
`tools/generate_cabin_tokens.py`; `--check` guards them. Each
`ThemeOverlay.Cabin.Look.*` inherits `ThemeOverlay.Cabin` and rebinds the look
roles and corner radii. It cannot change warning, error or charging.

`Theme.Cabin` and `ThemeOverlay.Cabin` bind the default look
(`cabin.look.default`, Quiet) through the generated `cabin_look_default_*`
aliases, so an app that never picks a look matches Compose's default.

Apply a look:

```xml
<!-- On a subtree, or on an activity over Theme.Cabin -->
<FrameLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:theme="@style/ThemeOverlay.Cabin.Look.Warm" />
```

```kotlin
val warm = CabinThemeResolver.wrap(context, CabinLook.Warm)
val colors = CabinThemeResolver.resolveColors(warm)
val radii = CabinThemeResolver.resolveShape(warm)
```

Layer a brand overlay on top of the look (`ThemeOverlay.Cabin.Look.Warm`, then
your brand overlay), not underneath; the look overlay rebinds `primary`.

Fonts are not part of the Views look overlays: Cabin libraries ship no fonts.
Apply the look's type families through your product's text appearances.

## Apply (Gradle apps)

```xml
<application android:theme="@style/Theme.Cabin">
```

```kotlin
val colors = CabinThemeResolver.resolveColors(context)
// colors.outline / container flip with UiMode night
```

SystemUI and other build-tree targets use Soong `CabinViews` + theme overlay —
not Gradle `implementation` of Cabin AARs ([build-tree](build-tree.md)).

## OEM overlay / RRO (demoable without forking widgets)

Brand at the **token / theme boundary**. Widgets keep resolving `cabin_*`
attrs; products never copy Theme Kit or future bar sources.

### Apps (Gradle theme overlay)

1. Create an OEM module that depends only on `cabin-tokens` (optional thin
   overlay AAR) **or** ship overlay styles in the product APK.
2. Remap brand-facing roles:

```xml
<style name="ThemeOverlay.Oem.Cabin" parent="">
    <item name="cabin_colorPrimary">@color/oem_brand_primary</item>
    <item name="cabin_colorOnPrimary">@color/oem_brand_on_primary</item>
    <!-- Do NOT remap cabin_colorWarning / cabin_colorError for decoration -->
</style>
```

3. Apply over Cabin:

```xml
android:theme="@style/Theme.Cabin"
<!-- activity / ContextThemeWrapper also applies ThemeOverlay.Oem.Cabin -->
```

Cabin ships `ThemeOverlay.Cabin.OemBrandDemo` as a **demoable** pattern —
Robolectric tests prove primary remaps while warning/error/charging stay
locked.

### Platform (RRO + optional Soong token overlay)

Prefer **Runtime Resource Overlays** on device images:

```bp
// Illustrative — product tree, not Cabin core
runtime_resource_overlay {
    name: "OemCabinThemeRRO",
    resource_dirs: ["res"],
    manifest: "AndroidManifest.xml",
    sdk_version: "system_current",
    // target package: SystemUI or the package hosting Theme.Cabin
}
```

RRO `res/values/colors.xml` overrides the color resources Theme Kit binds
(`cabin_look_default_primary`, `cabin_look_<look>_*`) or product theme
overlays remap the same `cabin_*` attrs. Since the default theme binds the
default look, an RRO that overrides `cabin_color_semantic_primary` no longer
changes `cabin_colorPrimary`. Never overlay `cabin_safety_*`. Do **not**
overlay layout XML for bars just to change brand colors.

Optional: `OemCabinTokens` Soong module depending on `CabinTokens` that
supplies brand color resources; Theme Kit attrs continue to point at stable
resource names.

Sketch XML for an RRO color remap:
[`sketches/oem-cabin-rro/`](sketches/oem-cabin-rro/README.md).

### Stock AAOS apps (OEM design token RROs)

To apply a Cabin look to apps that read the AAOS OEM design tokens
(`com.android.oem.tokens`), use the generated token base + RRO pairs in
[`overlays/oem-design-tokens/`](../../overlays/README.md), one per look, shaped
like AOSP's `car_product/rro/oem-design-tokens` template. Two fictional sample
brands live in `overlays/brand-sample/`, one pair per file in `tokens/brands/`:
Northwind Motors on Warm and Alderfinch Motors on Precision. Enable one brand's
RRO and the image changes brand; switch to the other for the second brand. The
generator refuses safety overrides.
Regenerate with `python3 tools/generate_cabin_overlays.py`.

### Locked roles

| Role | Rule |
| --- | --- |
| `warning` / `error` / `charging` (+ containers) | Locked safety tier — same under every look; no decorative remaps |
| Night `warning` / `error` / `charging` | Contrast-locked (no soft-wash) |
| `onSurface` / `onContainer` | Neutral body text — never domain accents |

See [token-schema](../design-language/token-schema.md).

## Thin deps

SystemUI-shaped targets pull tokens + compliance + views:

```bp
static_libs: ["CabinTokens", "CabinCompliance", "CabinViews"]
// Do NOT add CabinCompose, catalog, or samples
```

Copy-ready fragment:
[sketches/systemui-cabin](sketches/systemui-cabin/).

Theme-only experiments can omit `CabinCompliance`; restriction-aware bars need it.

## Verification

```bash
./gradlew :cabin-views:test
```

Day/night resolution, look parity with `CabinLooks` for every look (colors,
safety, corner radii) and OEM overlay smoke are covered by Robolectric unit
tests (`CabinThemeResolverTest`, `CabinLookParityTest`; [testing](../testing.md)).

## Related

- [MVP #3](../mvp.md)
- [ADR 0003](../adr/0003-tokens-via-overlay-rro.md)
- [Views platform](../platforms/views.md)
- [Build-tree](build-tree.md)
- [API contracts](../api-contracts.md)
