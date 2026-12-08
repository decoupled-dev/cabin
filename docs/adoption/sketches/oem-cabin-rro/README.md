# OEM Cabin RRO sketch (illustrative)

Documentation-only sketch for a platform **Runtime Resource Overlay** that
rebrands Cabin Theme Kit without forking widgets ([ADR 0003](../../adr/0003-tokens-via-overlay-rro.md),
[theme-kit](../theme-kit.md)).

Not a buildable product module in this repo — copy into the OEM Android tree.

For the AAOS OEM design token shared library (stock car apps), don't start
from this sketch: use the generated token base + RRO pairs in
[`overlays/`](../../../../overlays/README.md) (one per look, plus a sample
brand), produced by `tools/generate_cabin_overlays.py`.

## Layout

```text
OemCabinThemeRRO/
├── Android.bp
├── AndroidManifest.xml
└── res/values/colors.xml
```

## Android.bp

```bp
runtime_resource_overlay {
    name: "OemCabinThemeRRO",
    resource_dirs: ["res"],
    manifest: "AndroidManifest.xml",
    sdk_version: "system_current",
}
```

## AndroidManifest.xml

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.oem.cabin.theme.rro">
    <application android:hasCode="false" />
    <!-- targetPackage: the APK that hosts Theme.Cabin / CabinViews resources -->
    <overlay
        android:targetPackage="com.android.systemui"
        android:isStatic="true"
        android:priority="10" />
</manifest>
```

## res/values/colors.xml

```xml
<resources>
    <!-- Brand-facing only. Theme.Cabin binds the default look, so remap
         the default look's primary (values/ and values-night/ as needed). -->
    <color name="cabin_look_default_primary">#1565C0</color>
    <color name="cabin_look_default_onPrimary">#FFFFFF</color>

    <!-- Do NOT override (locked safety tier, same under every look):
         cabin_safety_warning, cabin_safety_error, cabin_safety_charging
         and their *Container colors -->
</resources>
```

Widgets keep resolving `?attr/cabin_colorPrimary` via Theme Kit; the RRO
changes the underlying resource.
