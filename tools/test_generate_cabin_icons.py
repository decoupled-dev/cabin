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
"""Unit tests for the Views icon generator."""

from __future__ import annotations

import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

import generate_cabin_icons as gen  # noqa: E402


class IconGeneratorTest(unittest.TestCase):
    def setUp(self) -> None:
        self.icons = {i.name: i for i in gen.load_icons()}

    def test_reads_every_source_file(self) -> None:
        for name in ("Home", "Search", "Close", "Success", "Bolt"):
            self.assertIn(name, self.icons)

    def test_joins_concatenated_paths(self) -> None:
        sun = self.icons["Sun"].path
        self.assertIn("M12 2v2", sun)
        self.assertIn("M2 12h2", sun)
        self.assertNotIn('"', sun)

    def test_stroke_width_and_style(self) -> None:
        self.assertEqual(self.icons["Home"].width, "2")
        self.assertEqual(self.icons["Plus"].width, "2.4")
        self.assertEqual(self.icons["Close"].width, "2.4")  # CabinIconsLayout's own default
        self.assertTrue(self.icons["Play"].filled)
        self.assertFalse(self.icons["Home"].filled)

    def test_mirroring(self) -> None:
        self.assertTrue(self.icons["ArrowBack"].auto_mirror)
        self.assertFalse(self.icons["ChevronUp"].auto_mirror)
        self.assertIn('android:autoMirrored="true"', gen.drawable_xml(self.icons["ChevronForward"]))

    def test_resource_names_are_snake_case(self) -> None:
        self.assertEqual(self.icons["AirConditioning"].resource, "cabin_ic_air_conditioning")
        self.assertEqual(self.icons["ChevronForward"].resource, "cabin_ic_chevron_forward")

    def test_kotlin_object_lists_every_icon(self) -> None:
        text = gen.kotlin_object(list(self.icons.values()))
        for icon in self.icons.values():
            self.assertIn(f"val {icon.name}: Int = R.drawable.{icon.resource}", text)

    def test_outputs_are_current(self) -> None:
        outputs = gen.collect_outputs()
        stale = [p for p, text in outputs.items() if not p.exists() or p.read_text(encoding="utf-8") != text]
        self.assertEqual(stale, [])
        self.assertEqual(gen.stale_drawables(outputs), [])


if __name__ == "__main__":
    unittest.main()
