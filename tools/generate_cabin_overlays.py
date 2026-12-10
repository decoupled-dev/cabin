#!/usr/bin/env python3
#
# Copyright (C) 2026 The Cabin Authors
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
"""Generate AAOS OEM design token overlays from Cabin looks.

Emits one token base + RRO pair per look under overlays/oem-design-tokens/,
shaped like AOSP's packages/services/Car/car_product/rro/oem-design-tokens
template (OEMDesignTokenBase / OEMDesignTokenRRO), plus a sample brand pair
under overlays/brand-sample/ built from tokens/brands/*.json.

Cabin roles map to the template's resource names (color_*, shape_corner_*)
and OemStyle items (com.android.oem.tokens:*) per docs/adoption/aosp-upstream.md.
Cabin roles with no AAOS token are not invented; overlays/README.md lists them.
A brand file may override look roles only: safety roles are refused.

Usage:
    python3 tools/generate_cabin_overlays.py
    python3 tools/generate_cabin_overlays.py --check   # CI drift gate
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import cabin_looks  # noqa: E402
import license_headers  # noqa: E402

ROOT = Path(__file__).resolve().parents[1]
TOKENS_JSON = ROOT / "tokens" / "cabin.tokens.json"
BRANDS_DIR = ROOT / "tokens" / "brands"
OUT = ROOT / "overlays"
LOOKS_OUT = OUT / "oem-design-tokens"
BRAND_OUT = OUT / "brand-sample"
SAMPLE_BRAND = BRANDS_DIR / "northwind-motors.json"

# Template values (AOSP 17 OEMDesignTokenRRO manifest / Android.bp).
TARGET_PACKAGE = "oem.demo.sharedlib"
OVERLAY_PRIORITY = 2001
SHARED_LIB = "token-shared-lib-prebuilt"
TOKEN_NAMESPACE = "com.android.oem.tokens"

# (template base color resource, OemStyle attr, source) where source is
# ("look", role) or ("safety", role). Names exist in the AOSP 17 template.
COLOR_MAP: tuple[tuple[str, str, tuple[str, str]], ...] = (
    ("color_primary", "colorPrimary", ("look", "primary")),
    ("color_on_primary", "colorOnPrimary", ("look", "onPrimary")),
    ("color_primary_container", "colorPrimaryContainer", ("look", "primaryContainer")),
    ("color_on_primary_container", "colorOnPrimaryContainer", ("look", "onPrimaryContainer")),
    ("color_error", "colorError", ("safety", "error")),
    ("color_error_container", "colorErrorContainer", ("safety", "errorContainer")),
    ("color_outline", "colorOutline", ("look", "outline")),
    ("color_surface", "colorSurface", ("look", "background")),
    ("color_on_surface", "colorOnSurface", ("look", "onSurface")),
    ("color_on_surface_variant", "colorOnSurfaceVariant", ("look", "onSurfaceVariant")),
    ("color_surface_container", "colorSurfaceContainer", ("look", "surface")),
    ("color_surface_container_high", "colorSurfaceContainerHigh", ("look", "surfaceContainerHigh")),
)

# Cabin roles with no AAOS OEM design token (not invented in the overlay).
UNMAPPED_ROLES: tuple[tuple[str, str], ...] = (
    ("onSurfaceMuted", "look"),
    ("warning", "safety (locked)"),
    ("warningContainer", "safety (locked)"),
    ("charging", "safety (locked)"),
    ("chargingContainer", "safety (locked)"),
)

# AAOS OemStyle tokens the generated RRO does not set (no Cabin source role).
UNSET_AAOS_TOKENS: tuple[str, ...] = (
    "colorOnError, colorOnErrorContainer",
    "colorSecondary, colorOnSecondary, colorSecondaryContainer, colorOnSecondaryContainer",
    "colorTertiary, colorOnTertiary, colorTertiaryContainer, colorOnTertiaryContainer",
    "colorSurfaceVariant, colorSurfaceInverse, colorOnSurfaceInverse, colorPrimaryInverse",
    "colorSurfaceTint, colorOutlineVariant, colorScrim, colorShadow",
    "colorSurfaceDim, colorSurfaceBright, colorSurfaceContainerLow, "
    "colorSurfaceContainerLowest, colorSurfaceContainerHighest",
    "colorBlue*, colorGreen*, colorYellow* families",
    "color*Palette* tonal palettes",
    "textAppearance* (Cabin libraries ship no fonts)",
    "shapeCornerNone, shapeCornerExtraSmall, shapeCornerExtraLarge, and whichever "
    "of shapeCornerSmall / shapeCornerFull the look's control radius does not use",
)

ID_RE = re.compile(r"^[a-z][a-z0-9]*$")


# ---------------------------------------------------------------- model


def _val(node: dict) -> object:
    return node["value"]


class OverlaySpec:
    """One token base + RRO pair."""

    def __init__(
        self,
        *,
        module_prefix: str,
        package_prefix: str,
        title: str,
        look: str,
        schemes: dict[str, dict[str, str]],
        safety: dict[str, dict[str, str]],
        shape: dict[str, float],
    ) -> None:
        self.module_prefix = module_prefix
        self.package_prefix = package_prefix
        self.title = title
        self.look = look
        self.schemes = schemes
        self.safety = safety
        self.shape = shape

    @property
    def base_module(self) -> str:
        return f"{self.module_prefix}TokenBase"

    @property
    def rro_module(self) -> str:
        return f"{self.module_prefix}RRO"

    @property
    def control_is_pill(self) -> bool:
        return self.shape["control"] >= 999

    def shape_items(self) -> list[tuple[str, str, float]]:
        """(template dimen, OemStyle attr, dp)."""
        control = (
            ("shape_corner_full", "shapeCornerFull")
            if self.control_is_pill
            else ("shape_corner_small", "shapeCornerSmall")
        )
        return [
            (control[0], control[1], self.shape["control"]),
            ("shape_corner_medium", "shapeCornerMedium", self.shape["medium"]),
            ("shape_corner_large", "shapeCornerLarge", self.shape["large"]),
        ]

    def color(self, scheme: str, source: tuple[str, str]) -> str:
        kind, role = source
        table = self.schemes if kind == "look" else self.safety
        return table[scheme][role]


def _look_tables(doc: dict, look: str) -> tuple[dict, dict, dict]:
    cabin = doc["cabin"]
    lk = cabin["look"][look]
    schemes = {
        scheme: {role: str(_val(node)) for role, node in lk["scheme"][scheme].items()}
        for scheme in cabin_looks.SCHEMES
    }
    safety = {
        scheme: {role: str(_val(cabin["safety"][scheme][role])) for role in cabin_looks.SAFETY_ROLES}
        for scheme in cabin_looks.SCHEMES
    }
    shape = {key: float(_val(lk["shape"][key])) for key in ("large", "medium", "control")}  # type: ignore[arg-type]
    return schemes, safety, shape


def look_specs(doc: dict) -> list[OverlaySpec]:
    errors = cabin_looks.validate(doc)
    if errors:
        raise SystemExit("error: look / safety tier check failed:\n  - " + "\n  - ".join(errors))
    specs = []
    for look in cabin_looks.LOOK_ORDER:
        schemes, safety, shape = _look_tables(doc, look)
        display = doc["cabin"]["look"][look]["meta"]["displayName"]
        specs.append(
            OverlaySpec(
                module_prefix=f"CabinLook{look.capitalize()}",
                package_prefix=f"dev.decoupled.cabin.look.{look}",
                title=f"Cabin look: {display}",
                look=look,
                schemes=schemes,
                safety=safety,
                shape=shape,
            )
        )
    return specs


def brand_spec(doc: dict, brand: dict) -> OverlaySpec:
    """Validate a brand file and merge its overrides onto its base look."""
    errors: list[str] = []
    name = brand.get("name")
    brand_id = brand.get("id", "")
    look = brand.get("look")
    override = brand.get("override", {})
    if not isinstance(name, str) or not name:
        errors.append("brand.name is required")
    if not ID_RE.match(str(brand_id)):
        errors.append(f"brand.id must match {ID_RE.pattern}, found {brand_id!r}")
    if look not in cabin_looks.LOOK_ORDER:
        errors.append(f"brand.look must be one of {cabin_looks.LOOK_ORDER}, found {look!r}")
    if not isinstance(override, dict):
        errors.append("brand.override must be an object keyed by scheme")
        override = {}
    for scheme, roles in override.items():
        if scheme not in cabin_looks.SCHEMES:
            errors.append(f"brand.override.{scheme}: unknown scheme")
            continue
        for role, value in roles.items():
            if role in cabin_looks.SAFETY_ROLES:
                errors.append(
                    f"brand.override.{scheme}.{role}: safety roles are locked and cannot be "
                    "overridden by a brand"
                )
            elif role not in cabin_looks.SCHEME_ROLES:
                errors.append(f"brand.override.{scheme}.{role}: unknown role")
            else:
                try:
                    cabin_looks.rgba(value)
                except (ValueError, TypeError):
                    errors.append(f"brand.override.{scheme}.{role}: invalid color {value!r}")
    if errors:
        raise SystemExit("error: brand check failed:\n  - " + "\n  - ".join(errors))

    look_errors = cabin_looks.validate(doc)
    if look_errors:
        raise SystemExit("error: look / safety tier check failed:\n  - " + "\n  - ".join(look_errors))
    schemes, safety, shape = _look_tables(doc, look)
    for scheme, roles in override.items():
        schemes[scheme].update({role: str(value) for role, value in roles.items()})

    # The brand must keep text contrast on the merged scheme.
    for scheme in cabin_looks.SCHEMES:
        roles = schemes[scheme]
        base = roles["background"]

        def solid(role: str, roles: dict = roles, base: str = base) -> tuple[int, int, int]:
            return cabin_looks.composite(roles[role], base)

        for fg, bgs in cabin_looks.TEXT_PAIRS:
            for bg in bgs:
                bg_rgb = solid(bg)
                fg_rgb = cabin_looks.composite(roles[fg], "#{:02X}{:02X}{:02X}".format(*bg_rgb))
                ratio = cabin_looks.contrast(fg_rgb, bg_rgb)
                if ratio < cabin_looks.MIN_TEXT_CONTRAST:
                    errors.append(
                        f"brand {brand_id} ({scheme}): {fg} on {bg} contrast {ratio:.2f} "
                        f"< {cabin_looks.MIN_TEXT_CONTRAST}"
                    )
    if errors:
        raise SystemExit("error: brand check failed:\n  - " + "\n  - ".join(errors))

    return OverlaySpec(
        module_prefix=f"CabinBrand{brand_id.capitalize()}",
        package_prefix=f"dev.decoupled.cabin.brand.{brand_id}",
        title=f"{name} (on Cabin look {look})",
        look=look,
        schemes=schemes,
        safety=safety,
        shape=shape,
    )


# ---------------------------------------------------------------- emitters

GENERATED = "GENERATED by tools/generate_cabin_overlays.py from tokens/. Do not edit."


def _xml(body: list[str], comment: str = GENERATED) -> str:
    return "\n".join(
        ['<?xml version="1.0" encoding="utf-8"?>', f"<!-- {comment} -->", "<resources>", *body, "</resources>", ""]
    )


def _dp(value: float) -> str:
    return cabin_looks.dp_value(value)


def base_colors(spec: OverlaySpec, scheme: str) -> str:
    body = [
        f'    <color name="{res}">{cabin_looks.android_color(spec.color(scheme, source))}</color>'
        f"  <!-- {source[0]}.{source[1]} -->"
        for res, _attr, source in COLOR_MAP
    ]
    return _xml(body)


def base_dimens(spec: OverlaySpec) -> str:
    body = [f'    <dimen name="{res}">{_dp(dp)}</dimen>' for res, _attr, dp in spec.shape_items()]
    return _xml(body)


def base_bools(light: bool) -> str:
    return _xml([f'    <bool name="is_light_theme">{"true" if light else "false"}</bool>'])


def rro_styles(spec: OverlaySpec) -> str:
    body = ['    <style name="OemStyle">']
    for res, attr, _source in COLOR_MAP:
        body.append(f'        <item name="{TOKEN_NAMESPACE}:{attr}">@color/{res}</item>')
    body.append("")
    for res, attr, _dp_value in spec.shape_items():
        body.append(f'        <item name="{TOKEN_NAMESPACE}:{attr}">@dimen/{res}</item>')
    body.append("    </style>")
    return _xml(body)


def rro_bools() -> str:
    return _xml(['    <bool name="enable_oem_tokens">true</bool>'])


def rro_overlays_xml() -> str:
    return "\n".join(
        [
            '<?xml version="1.0" encoding="utf-8"?>',
            f"<!-- {GENERATED} -->",
            "<overlay>",
            '    <item target="bool/enable_oem_tokens" value="@bool/enable_oem_tokens"/>',
            '    <item target="style/OemStyle" value="@style/OemStyle"/>',
            "</overlay>",
            "",
        ]
    )


def base_manifest(spec: OverlaySpec) -> str:
    return "\n".join(
        [
            '<?xml version="1.0" encoding="utf-8"?>',
            f"<!-- {GENERATED} -->",
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android"',
            f'          package="{spec.package_prefix}.base">',
            "</manifest>",
            "",
        ]
    )


def rro_manifest(spec: OverlaySpec) -> str:
    return "\n".join(
        [
            '<?xml version="1.0" encoding="utf-8"?>',
            f"<!-- {GENERATED} -->",
            "<!-- targetPackage: the OEM design token shared library on the device (template default). -->",
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android"',
            f'          package="{spec.package_prefix}.rro" android:versionCode="1">',
            '    <application android:hasCode="false"/>',
            f'    <overlay android:priority="{OVERLAY_PRIORITY}"',
            f'             android:targetPackage="{TARGET_PACKAGE}"',
            '             android:resourcesMap="@xml/overlays"/>',
            "</manifest>",
            "",
        ]
    )


def base_bp(spec: OverlaySpec) -> str:
    return "\n".join(
        [
            f"// {GENERATED}",
            f"// {spec.title}: token values (OEMDesignTokenBase shape).",
            "",
            "android_library {",
            f'    name: "{spec.base_module}",',
            '    resource_dirs: ["src/main/res"],',
            '    manifest: "src/main/AndroidManifest.xml",',
            '    sdk_version: "current",',
            "}",
            "",
        ]
    )


def rro_bp(spec: OverlaySpec) -> str:
    return "\n".join(
        [
            f"// {GENERATED}",
            f"// {spec.title}: applies {spec.base_module} to the OEM design token",
            "// shared library (OEMDesignTokenRRO shape).",
            "",
            "android_app {",
            f'    name: "{spec.rro_module}",',
            '    resource_dirs: ["src/main/res"],',
            '    manifest: "src/main/AndroidManifest.xml",',
            '    sdk_version: "current",',
            "    aaptflags: [",
            '        "--no-resource-deduping",',
            '        "--no-resource-removal",',
            "    ],",
            "    libs: [",
            f'        "{SHARED_LIB}",',
            "    ],",
            "    enforce_uses_libs: false,",
            "    static_libs: [",
            f'        "{spec.base_module}",',
            "    ],",
            "    dex_preopt: {",
            "        enabled: false,",
            "    },",
            "}",
            "",
        ]
    )


def spec_outputs(spec: OverlaySpec, root: Path) -> dict[Path, str]:
    base = root / spec.base_module
    rro = root / spec.rro_module
    return {
        base / "Android.bp": base_bp(spec),
        base / "src" / "main" / "AndroidManifest.xml": base_manifest(spec),
        base / "src" / "main" / "res" / "values" / "colors.xml": base_colors(spec, "day"),
        base / "src" / "main" / "res" / "values-night" / "colors.xml": base_colors(spec, "night"),
        base / "src" / "main" / "res" / "values" / "dimens.xml": base_dimens(spec),
        base / "src" / "main" / "res" / "values" / "bools.xml": base_bools(light=True),
        base / "src" / "main" / "res" / "values-night" / "bools.xml": base_bools(light=False),
        rro / "Android.bp": rro_bp(spec),
        rro / "src" / "main" / "AndroidManifest.xml": rro_manifest(spec),
        rro / "src" / "main" / "res" / "values" / "styles.xml": rro_styles(spec),
        rro / "src" / "main" / "res" / "values" / "bools.xml": rro_bools(),
        rro / "src" / "main" / "res" / "xml" / "overlays.xml": rro_overlays_xml(),
    }


def readme(looks: list[OverlaySpec], brands: list[tuple[OverlaySpec, Path]]) -> str:
    lines = [
        "# Cabin OEM design token overlays",
        "",
        "Generated by `tools/generate_cabin_overlays.py` from",
        "[`tokens/cabin.tokens.json`](../tokens/cabin.tokens.json). Do not edit by hand;",
        "run `python3 tools/generate_cabin_overlays.py` and commit the result.",
        "`--check` (part of `tools/quality.sh fast`) fails on drift.",
        "",
        "Each pair follows the AAOS template in",
        "`packages/services/Car/car_product/rro/oem-design-tokens` (AOSP 17):",
        "",
        "- `<Prefix>TokenBase`: `android_library` holding the values, day in `values/`,",
        "  night in `values-night/` (template `OEMDesignTokenBase`).",
        "- `<Prefix>RRO`: `android_app` overlaying `style/OemStyle` and",
        "  `bool/enable_oem_tokens` in the OEM design token shared library",
        f"  (`{TARGET_PACKAGE}`, the template's target; set your device's shared library",
        "  package if it differs). Template `OEMDesignTokenRRO`.",
        "",
        "These modules build inside an AAOS tree that provides",
        f"`{SHARED_LIB}`. This repo only checks that every resource directory",
        "compiles with `aapt2 compile` (`tools/test_generate_cabin_overlays.py`).",
        "",
        "## Modules",
        "",
        "| Overlay | Base module | RRO module | RRO package |",
        "| --- | --- | --- | --- |",
    ]
    for spec in looks:
        lines.append(
            f"| {spec.title} | `oem-design-tokens/{spec.base_module}` | "
            f"`oem-design-tokens/{spec.rro_module}` | `{spec.package_prefix}.rro` |"
        )
    for brand, _ in brands:
        lines.append(
            f"| {brand.title} | `brand-sample/{brand.base_module}` | "
            f"`brand-sample/{brand.rro_module}` | `{brand.package_prefix}.rro` |"
        )
    lines += [
        "",
        "## Role mapping",
        "",
        "Per [AOSP upstream readiness](../docs/adoption/aosp-upstream.md#mapping-to-aaos-oem-design-tokens).",
        f"OemStyle items live in the `{TOKEN_NAMESPACE}` namespace.",
        "",
        "| Cabin role | Base resource | OemStyle item |",
        "| --- | --- | --- |",
    ]
    for res, attr, (kind, role) in COLOR_MAP:
        label = f"safety `{role}`" if kind == "safety" else f"`{role}`"
        lines.append(f"| {label} | `color/{res}` | `{attr}` |")
    lines += [
        "| shape `large` | `dimen/shape_corner_large` | `shapeCornerLarge` |",
        "| shape `medium` | `dimen/shape_corner_medium` | `shapeCornerMedium` |",
        "| shape `control` (pill, >= 999dp) | `dimen/shape_corner_full` | `shapeCornerFull` |",
        "| shape `control` (otherwise) | `dimen/shape_corner_small` | `shapeCornerSmall` |",
        "",
        "## Cabin roles with no AAOS token",
        "",
        "Not emitted. Cabin's own Views and Compose themes still carry them.",
        "",
        "| Cabin role | Tier |",
        "| --- | --- |",
    ]
    for role, tier in UNMAPPED_ROLES:
        lines.append(f"| `{role}` | {tier} |")
    lines += [
        "",
        "## AAOS tokens these overlays do not set",
        "",
        "An RRO replaces `OemStyle` as a whole, so tokens missing here are unset while",
        "the overlay is enabled. Before shipping, merge the generated items into your",
        "product's complete `OemStyle` (for example, start from the template's",
        "`OEMDesignTokenBase` values and replace the mapped entries).",
        "",
    ]
    for item in UNSET_AAOS_TOKENS:
        lines.append(f"- {item}")
    lines += [
        "",
        "Glass uses translucent surface colors; they are passed through as ARGB.",
        "",
        "## Brand samples",
        "",
        "`brand-sample/` is generated from the files in `tokens/brands/`: fictional",
        "brands that override look roles on top of one look. Enable one brand's RRO",
        "and every app reading the OEM design tokens changes brand; switch to the",
        "other to see the same image in a second brand. The generator refuses any",
        "safety role (`warning`, `error`, `charging` and their containers) in a",
        "brand file and re-checks 4.5:1 text contrast on the merged colors.",
        "",
    ]
    for brand, path in brands:
        rel = path.relative_to(ROOT).as_posix()
        lines.append(f"- {brand.title}: [`{rel}`](../{rel})")
    lines.append("")
    return "\n".join(lines)


# ---------------------------------------------------------------- driver


def load_doc() -> dict:
    return json.loads(TOKENS_JSON.read_text(encoding="utf-8"))


def load_brand(path: Path = SAMPLE_BRAND) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def load_brands() -> list[tuple[dict, Path]]:
    """Every brand file in tokens/brands/, by file name."""
    return [(load_brand(path), path) for path in sorted(BRANDS_DIR.glob("*.json"))]


def collect_outputs(
    doc: dict,
    brand: dict | None = None,
    brand_file: Path = SAMPLE_BRAND,
    *,
    brands: list[tuple[dict, Path]] | None = None,
) -> dict[Path, str]:
    """Outputs for every look plus [brands], or the one [brand] when given."""
    if brands is None:
        brands = [(brand if brand is not None else load_brand(brand_file), brand_file)]
    looks = look_specs(doc)
    branded = [(brand_spec(doc, data), path) for data, path in brands]
    ids = [spec.base_module for spec, _ in branded]
    if len(set(ids)) != len(ids):
        raise SystemExit(f"error: brand ids must be unique, found {ids}")
    outputs: dict[Path, str] = {}
    for spec in looks:
        outputs.update(spec_outputs(spec, LOOKS_OUT))
    for spec, _ in branded:
        outputs.update(spec_outputs(spec, BRAND_OUT))
    outputs[OUT / "README.md"] = readme(looks, branded)
    return {path: license_headers.apply(path, text) for path, text in outputs.items()}


def generate(*, write_files: bool = True) -> dict[Path, str]:
    outputs = collect_outputs(load_doc(), brands=load_brands())
    if write_files:
        for path, content in outputs.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
            print(f"wrote {path.relative_to(ROOT)}")
    return outputs


def stale_files(outputs: dict[Path, str]) -> list[str]:
    """Drifted or missing outputs, plus files under overlays/ no longer generated."""
    problems: list[str] = []
    for path, expected in outputs.items():
        rel = path.relative_to(ROOT).as_posix()
        if not path.is_file():
            problems.append(f"missing {rel}")
        elif path.read_text(encoding="utf-8") != expected:
            problems.append(f"stale {rel}")
    if OUT.is_dir():
        for path in sorted(p for p in OUT.rglob("*") if p.is_file()):
            if path not in outputs:
                problems.append(f"unexpected {path.relative_to(ROOT).as_posix()}")
    return problems


def check_drift() -> int:
    problems = stale_files(generate(write_files=False))
    if problems:
        print("error: overlay codegen drift detected:", file=sys.stderr)
        for item in problems:
            print(f"  - {item}", file=sys.stderr)
        print("\nRun: python3 tools/generate_cabin_overlays.py", file=sys.stderr)
        return 1
    print("ok: overlays/ match tokens/cabin.tokens.json and tokens/brands/")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="Exit non-zero on drift (CI)")
    args = parser.parse_args(argv)
    try:
        if args.check:
            return check_drift()
        generate(write_files=True)
        return 0
    except SystemExit as exc:
        code = exc.code
        if isinstance(code, int):
            return code
        if code is None:
            return 0
        print(str(code), file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
