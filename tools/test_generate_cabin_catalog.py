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
"""Unit tests for the Cabin component catalog generator."""

from __future__ import annotations

import copy
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

import generate_cabin_catalog as gen  # noqa: E402
from cabin_catalog import load_catalog  # noqa: E402
from cabin_components_inventory import load_inventory  # noqa: E402


def _row(label: str, stacks: str = "C V", **kw) -> dict:
    row = {
        "label": label, "section": "Test", "stacks": stacks, "gate": "Glance", "phase": "1",
        "impl": [], "parts": [], "scaffold": False, "partial": "", "notes": "",
    }
    row.update(kw)
    return row


class GenerateCabinCatalogTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.code = gen.scan_code()
        cls.inventory = load_inventory()

    def test_check_drift_clean(self) -> None:
        self.assertEqual(gen.check_drift(), 0)

    def test_catalog_labels_unique_and_complete(self) -> None:
        rows = load_catalog()
        self.assertGreater(len(rows), 150)
        self.assertEqual(len({r["label"] for r in rows}), len(rows))

    def test_status_comes_from_code(self) -> None:
        status = gen.compute_status(_row("`CabinSwitch`"), self.code, self.inventory)
        self.assertEqual(status, {"compose": "Kit", "views": "Kit"})
        # Without the hand-written CabinSwitchView, the frozen Views scaffold counts.
        code = copy.deepcopy(self.code)
        code["views"].discard("CabinSwitch")
        status = gen.compute_status(_row("`CabinSwitch`"), code, self.inventory)
        self.assertEqual(status, {"compose": "Kit", "views": "Scaffold"})
        status = gen.compute_status(_row("`CabinStatusBar`", "V C"), self.code, self.inventory)
        self.assertEqual(status, {"compose": "Spec", "views": "Spec"})
        status = gen.compute_status(_row("`CabinNoSuchThing`"), self.code, self.inventory)
        self.assertEqual(status, {"compose": "New", "views": "New"})
        status = gen.compute_status(_row("`CabinNoSuchThing`", scaffold=True), self.code, self.inventory)
        self.assertEqual(status["compose"], "Scaffold")

    def test_today_text(self) -> None:
        self.assertEqual(gen.today_text(_row("x"), {"compose": "Kit", "views": "New"}), "Kit (C), New (V)")
        self.assertEqual(gen.today_text(_row("x", "C"), {"compose": "Kit", "views": None}), "Kit")
        self.assertEqual(
            gen.today_text(_row("x", "C", partial="heat only"), {"compose": "Kit", "views": None}),
            "Kit (heat only)",
        )

    def test_gate_rejects_missing_impl_symbol(self) -> None:
        rows = copy.deepcopy(load_catalog())
        rows[0]["impl"] = ["CabinDefinitelyMissing"]
        errors = gen.check_gates(rows, self.code)
        self.assertTrue(any("CabinDefinitelyMissing" in e for e in errors))

    def test_gate_rejects_uncataloged_kit_symbol(self) -> None:
        code = copy.deepcopy(self.code)
        code["kit"].add("CabinBrandNewWidget")
        errors = gen.check_gates(load_catalog(), code)
        self.assertTrue(any("CabinBrandNewWidget" in e for e in errors))

    def test_manifest_matches_rows(self) -> None:
        import json

        manifest = json.loads(gen.MANIFEST.read_text(encoding="utf-8"))
        self.assertEqual(len(manifest["entries"]), len(load_catalog()))
        self.assertTrue(all(e["compose"] in {"Kit", "Spec", "Scaffold", "New", None} for e in manifest["entries"]))


if __name__ == "__main__":
    unittest.main()
