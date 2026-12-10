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
"""Unit tests for the OEM design token overlay generator."""

from __future__ import annotations

import copy
import os
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

import generate_cabin_overlays as gen  # noqa: E402

AOSP_TEMPLATE = Path(
    os.environ.get(
        "CABIN_AOSP_OEM_TOKENS",
        str(
            Path(os.environ.get("CABIN_AOSP", "/nonexistent"))
            / "packages/services/Car/car_product/rro/oem-design-tokens"
        ),
    )
)


def find_aapt2() -> Path | None:
    """aapt2 from $CABIN_AAPT2, PATH, or the SDK (env or local.properties)."""
    explicit = os.environ.get("CABIN_AAPT2")
    if explicit and Path(explicit).is_file():
        return Path(explicit)
    on_path = shutil.which("aapt2")
    if on_path:
        return Path(on_path)
    sdks = [os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT")]
    props = ROOT / "local.properties"
    if props.is_file():
        for line in props.read_text(encoding="utf-8").splitlines():
            if line.startswith("sdk.dir="):
                sdks.append(line.split("=", 1)[1].strip())
    for sdk in filter(None, sdks):
        tools = Path(sdk) / "build-tools"
        if not tools.is_dir():
            continue
        preferred = tools / "34.0.0" / "aapt2"
        if preferred.is_file():
            return preferred
        for candidate in sorted(tools.glob("*/aapt2"), reverse=True):
            return candidate
    return None


class GenerateCabinOverlaysTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.doc = gen.load_doc()
        cls.brand = gen.load_brand()
        cls.outputs = gen.collect_outputs(cls.doc, cls.brand)

    def test_check_drift_clean(self) -> None:
        self.assertEqual(gen.check_drift(), 0)

    def test_one_pair_per_look_plus_brand(self) -> None:
        for look in gen.cabin_looks.LOOK_ORDER:
            prefix = f"CabinLook{look.capitalize()}"
            self.assertIn(gen.LOOKS_OUT / f"{prefix}TokenBase" / "Android.bp", self.outputs)
            rro_bp = self.outputs[gen.LOOKS_OUT / f"{prefix}RRO" / "Android.bp"]
            self.assertIn(f'name: "{prefix}RRO"', rro_bp)
            self.assertIn(f'"{prefix}TokenBase"', rro_bp)
            self.assertIn('"token-shared-lib-prebuilt"', rro_bp)
            self.assertIn('"--no-resource-deduping"', rro_bp)
            manifest = self.outputs[gen.LOOKS_OUT / f"{prefix}RRO" / "src/main/AndroidManifest.xml"]
            self.assertIn(f'package="dev.decoupled.cabin.look.{look}.rro"', manifest)
            self.assertIn('android:resourcesMap="@xml/overlays"', manifest)
        self.assertIn(gen.BRAND_OUT / "CabinBrandNorthwindRRO" / "Android.bp", self.outputs)

    def test_every_brand_file_gets_a_pair(self) -> None:
        outputs = gen.collect_outputs(self.doc, brands=gen.load_brands())
        files = sorted(gen.BRANDS_DIR.glob("*.json"))
        self.assertGreaterEqual(len(files), 2, "the brand overlay demo needs a second sample brand")
        for data, _ in gen.load_brands():
            prefix = f"CabinBrand{data['id'].capitalize()}"
            self.assertIn(gen.BRAND_OUT / f"{prefix}RRO" / "Android.bp", outputs)
            self.assertIn(data["name"], outputs[gen.OUT / "README.md"])

    def test_duplicate_brand_ids_are_refused(self) -> None:
        with self.assertRaises(SystemExit):
            gen.collect_outputs(self.doc, brands=[(self.brand, gen.SAMPLE_BRAND), (self.brand, gen.SAMPLE_BRAND)])

    def test_safety_error_comes_from_safety_tier(self) -> None:
        safety = self.doc["cabin"]["safety"]
        for look in gen.cabin_looks.LOOK_ORDER:
            for scheme, folder in (("day", "values"), ("night", "values-night")):
                colors = self.outputs[
                    gen.LOOKS_OUT / f"CabinLook{look.capitalize()}TokenBase"
                    / "src/main/res" / folder / "colors.xml"
                ]
                error = gen.cabin_looks.android_color(safety[scheme]["error"]["value"])
                self.assertIn(f'<color name="color_error">{error}</color>', colors)

    def test_no_invented_tokens(self) -> None:
        text = "\n".join(self.outputs.values())
        for role in ("onSurfaceMuted", "warning", "charging"):
            self.assertNotIn(f"color_{role}", text)
        self.assertNotRegex(text, r"color_(warning|charging|on_surface_muted)\b")
        readme = self.outputs[gen.OUT / "README.md"]
        for role, _tier in gen.UNMAPPED_ROLES:
            self.assertIn(f"`{role}`", readme)

    def test_pill_control_maps_to_full_otherwise_small(self) -> None:
        warm = self.outputs[gen.LOOKS_OUT / "CabinLookWarmTokenBase/src/main/res/values/dimens.xml"]
        self.assertIn('name="shape_corner_full">999dp<', warm)
        quiet = self.outputs[gen.LOOKS_OUT / "CabinLookQuietTokenBase/src/main/res/values/dimens.xml"]
        self.assertIn('name="shape_corner_small">24dp<', quiet)
        self.assertNotIn("shape_corner_full", quiet)

    def test_brand_overrides_primary_only(self) -> None:
        base = self.outputs[gen.BRAND_OUT / "CabinBrandNorthwindTokenBase/src/main/res/values/colors.xml"]
        warm = self.outputs[gen.LOOKS_OUT / "CabinLookWarmTokenBase/src/main/res/values/colors.xml"]
        self.assertIn('<color name="color_primary">#FF1D5A85</color>', base)
        strip = re.compile(r'<color name="color_(on_)?primary">[^<]*</color>')
        self.assertEqual(strip.sub("", base), strip.sub("", warm))

    def test_brand_refuses_safety_override(self) -> None:
        for role in gen.cabin_looks.SAFETY_ROLES:
            with self.subTest(role=role):
                brand = copy.deepcopy(self.brand)
                brand["override"]["night"][role] = "#FF0000"
                with self.assertRaises(SystemExit) as ctx:
                    gen.brand_spec(self.doc, brand)
                self.assertIn("safety roles are locked", str(ctx.exception))

    def test_brand_refuses_unknown_role_and_low_contrast(self) -> None:
        brand = copy.deepcopy(self.brand)
        brand["override"]["day"]["sparkle"] = "#FF0000"
        with self.assertRaises(SystemExit):
            gen.brand_spec(self.doc, brand)
        brand = copy.deepcopy(self.brand)
        brand["override"]["day"]["onPrimary"] = "#2A6A95"
        with self.assertRaises(SystemExit) as ctx:
            gen.brand_spec(self.doc, brand)
        self.assertIn("onPrimary on primary", str(ctx.exception))

    def test_unexpected_file_is_drift(self) -> None:
        stray = gen.LOOKS_OUT / "stray.txt"
        self.assertFalse(stray.exists())
        stray.write_text("x", encoding="utf-8")
        try:
            self.assertIn(
                "unexpected overlays/oem-design-tokens/stray.txt",
                gen.stale_files(self.outputs),
            )
        finally:
            stray.unlink()

    def test_xml_outputs_carry_license(self) -> None:
        for path, text in self.outputs.items():
            if path.suffix in {".xml", ".bp"}:
                self.assertIn("Licensed under the Apache License", text, path)

    @unittest.skipUnless(AOSP_TEMPLATE.is_dir(), "AOSP oem-design-tokens template not available")
    def test_names_exist_in_aosp_template(self) -> None:
        values = AOSP_TEMPLATE / "OEMDesignTokenBase" / "src" / "main" / "res" / "values"
        colors = (values / "colors.xml").read_text(encoding="utf-8")
        dimens = (values / "dimens.xml").read_text(encoding="utf-8")
        style = (
            AOSP_TEMPLATE / "OEMDesignTokenRRO" / "src" / "main" / "res" / "values" / "styles.xml"
        ).read_text(encoding="utf-8")
        for res, attr, _source in gen.COLOR_MAP:
            self.assertIn(f'name="{res}"', colors)
            self.assertIn(f'"{gen.TOKEN_NAMESPACE}:{attr}">@color/{res}<', style)
        for res, attr in (
            ("shape_corner_small", "shapeCornerSmall"),
            ("shape_corner_medium", "shapeCornerMedium"),
            ("shape_corner_large", "shapeCornerLarge"),
            ("shape_corner_full", "shapeCornerFull"),
        ):
            self.assertIn(f'name="{res}"', dimens)
            self.assertIn(f'"{gen.TOKEN_NAMESPACE}:{attr}">@dimen/{res}<', style)

    def test_res_dirs_compile_with_aapt2(self) -> None:
        aapt2 = find_aapt2()
        if aapt2 is None:
            self.skipTest("aapt2 not found (set CABIN_AAPT2 or sdk.dir)")
        with tempfile.TemporaryDirectory() as tmp:
            tmp_root = Path(tmp)
            res_dirs: set[Path] = set()
            for path, text in self.outputs.items():
                rel = path.relative_to(gen.ROOT)
                target = tmp_root / rel
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(text, encoding="utf-8")
                if "res" in rel.parts:
                    idx = rel.parts.index("res")
                    res_dirs.add(tmp_root.joinpath(*rel.parts[: idx + 1]))
            self.assertEqual(len(res_dirs), 2 * (len(gen.cabin_looks.LOOK_ORDER) + 1))
            for res in sorted(res_dirs):
                out = res.parent / "compiled.zip"
                result = subprocess.run(
                    [str(aapt2), "compile", "--dir", str(res), "-o", str(out)],
                    capture_output=True,
                    text=True,
                    check=False,
                )
                self.assertEqual(
                    result.returncode, 0, f"{res.relative_to(tmp_root)}: {result.stderr}"
                )


if __name__ == "__main__":
    unittest.main()
