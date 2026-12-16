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
"""Each Cabin rule fires on a planted violation and respects suppression."""

from __future__ import annotations

import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_cabin_rules as rules  # noqa: E402

KIT = "cabin-compose/src/main/java/dev/decoupled/cabin/compose/kit"


class CabinRulesTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name)
        self._orig = rules.ROOT
        rules.ROOT = self.root

    def tearDown(self) -> None:
        rules.ROOT = self._orig
        self.tmp.cleanup()

    def ids(self, rel: str, code: str) -> list[str]:
        path = self.root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(textwrap.dedent(code), encoding="utf-8")
        return [f.rule for f in rules.check_file(path)]

    def test_cr001_ui_free_module_imports_compose(self) -> None:
        self.assertIn("CR001", self.ids("cabin-foundation/src/main/java/A.kt", "import androidx.compose.ui.Modifier\n"))

    def test_cr002_compose_imports_views(self) -> None:
        self.assertIn("CR002", self.ids("cabin-screens/src/main/java/A.kt", "import dev.decoupled.cabin.views.X\n"))
        self.assertIn("CR002", self.ids("cabin-views/src/main/java/A.kt", "import androidx.compose.runtime.Composable\n"))

    def test_cr003_color_literal_in_kit(self) -> None:
        self.assertIn("CR003", self.ids(f"{KIT}/A.kt", "val c = Color(0xFF112233)\n"))
        self.assertNotIn("CR003", self.ids(f"{KIT}/B.kt", "val c = Color.Transparent\n"))

    def test_views_kit_color_and_text(self) -> None:
        kit = "cabin-views/src/main/java/dev/decoupled/cabin/views/kit"
        self.assertIn("CR003", self.ids(f"{kit}/A.kt", 'paint.color = Color.parseColor("#112233")\n'))
        self.assertIn("CR003", self.ids(f"{kit}/B.kt", "paint.color = 0xFF112233.toInt()\n"))
        self.assertIn("CR003", self.ids(f"{kit}/C.kt", "paint.color = Color.WHITE\n"))
        self.assertNotIn("CR003", self.ids(f"{kit}/D.kt", "background = ColorDrawable(Color.TRANSPARENT)\n"))
        self.assertIn("CR004", self.ids(f"{kit}/E.kt", 'label.text = "Available when parked"\n'))
        self.assertIn("CR004", self.ids(f"{kit}/F.kt", 'title.setText("Settings")\n'))
        self.assertNotIn("CR004", self.ids(f"{kit}/G.kt", "label.text = context.getString(R.string.x)\n"))
        self.assertIn("CR007", self.ids(f"{kit}/H.kt", "if (speedKph > 0) hide()\n"))

    def test_cr004_hardcoded_text(self) -> None:
        self.assertIn("CR004", self.ids("cabin-screens/src/main/java/A.kt", 'Text("Browse when parked")\n'))
        self.assertIn("CR004", self.ids("cabin-screens/src/main/java/B.kt", 'Modifier.semantics { contentDescription = "Play music" }\n'))
        self.assertNotIn("CR004", self.ids("cabin-screens/src/main/java/C.kt", 'contentDescription = "$label, ${state.text}"\n'))

    def test_cr005_ungated_surface(self) -> None:
        code = """
        @Composable
        fun Row(onTap: () -> Unit) {
            Surface(
                onClick = onTap,
            ) {}
        }
        """
        self.assertIn("CR005", self.ids(f"{KIT}/A.kt", code))
        gated = code.replace("Surface(", "val ok = cabinGate(CabinInteraction.Glance)\n    Surface(")
        self.assertNotIn("CR005", self.ids(f"{KIT}/B.kt", gated))

    def test_cr006_raw_clickable(self) -> None:
        self.assertIn("CR006", self.ids(f"{KIT}/A.kt", "Modifier.clickable(onClick = {})\n"))

    def test_cr007_reads_driving_state(self) -> None:
        self.assertIn("CR007", self.ids(f"{KIT}/A.kt", "if (state.speedKph!! > 5f) hide()\n"))

    def test_cr008_network_or_gms(self) -> None:
        self.assertIn("CR008", self.ids("cabin-compose/src/main/java/A.kt", "import androidx.compose.ui.text.googlefonts.GoogleFont\n"))

    def test_cr009_stdout_debugging(self) -> None:
        self.assertIn("CR009", self.ids("cabin-compose/src/main/java/A.kt", '    println("HOLD down")\n'))
        self.assertIn("CR009", self.ids("cabin-views/src/main/java/A.kt", "    e.printStackTrace()\n"))
        self.assertNotIn("CR009", self.ids("cabin-views/src/main/java/A.kt", "    writer.println(line)\n"))

    def test_cr010_visual_surface_outside_base(self) -> None:
        drawn = """
        fun Chip() {
            Surface(
                shape = look.shapes.control,
                color = look.colors.surface,
            ) {}
        }
        """
        self.assertIn("CR010", self.ids(f"{KIT}/A.kt", drawn))
        self.assertIn("CR010", self.ids("cabin-screens/src/main/java/A.kt", drawn))
        self.assertNotIn("CR010", self.ids(f"{KIT}/B.kt", drawn.replace("Surface(", "CabinSurface(")))
        interactive = drawn.replace("shape =", "onClick = { pick(Modifier.size(1.dp)) },\n        shape =")
        self.assertNotIn("CR010", self.ids(f"{KIT}/C.kt", interactive))
        views = "cabin-views/src/main/java/dev/decoupled/cabin/views/kit"
        self.assertIn("CR010", self.ids(f"{views}/A.kt", "background = roundRect(p.colors.surface, r, p.colors.outline, px(HAIRLINE))\n"))
        self.assertIn("CR010", self.ids(f"{views}/B.kt", "setActiveBackground(colors, r, edge = p.colors.outline)\n"))
        self.assertNotIn("CR010", self.ids(f"{views}/C.kt", "background = surfaceBackground(p, p.surface, r)\n"))
        # The window background is not a kit surface fill.
        self.assertIn("CR010", self.ids(f"{views}/D.kt", "background = surfaceBackground(p, p.colors.surface, r)\n"))
        allowed = drawn.replace("    Surface(", "    // cabin-rules: allow CR010 — the base itself\n    Surface(")
        self.assertNotIn("CR010", self.ids(f"{KIT}/D.kt", allowed))

    def test_cr011_kit_text_off_the_ramp(self) -> None:
        views = "cabin-views/src/main/java/dev/decoupled/cabin/views/kit"
        self.assertIn("CR011", self.ids(f"{views}/A.kt", "title.textSizeFrom(TokensR.dimen.cabin_type_role_title_size)\n"))
        self.assertIn("CR011", self.ids(f"{views}/B.kt", "label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)\n"))
        self.assertIn("CR011", self.ids(f"{views}/C.kt", "val bold = Typeface.create(null as Typeface?, 500, false)\n"))
        self.assertIn("CR011", self.ids("cabin-views/src/main/java/dev/decoupled/cabin/views/bar/A.kt", "paint.textSize = 40f\n"))
        self.assertNotIn("CR011", self.ids(f"{views}/D.kt", "title.cabinText(CabinTypeStep.Title)\n"))
        # Chrome outside the kit keeps the chrome roles.
        self.assertNotIn("CR011", self.ids(
            "cabin-views/src/main/java/dev/decoupled/cabin/views/CabinStatusBarView.kt",
            "resources.getDimension(TokensR.dimen.cabin_type_role_status_size)\n",
        ))
        self.assertIn("CR011", self.ids(f"{KIT}/A.kt", "Text(label, fontSize = 18.sp)\n"))
        self.assertIn("CR011", self.ids(f"{KIT}/B.kt", "val size = CabinTokens.Type.Role.Body.size.sp.sp\n"))
        self.assertIn("CR011", self.ids("cabin-screens/src/main/java/A.kt", "Text(label, fontSize = 24.sp)\n"))
        self.assertNotIn("CR011", self.ids(f"{KIT}/C.kt", "Text(label, style = look.type.body)\n"))
        self.assertNotIn("CR011", self.ids("cabin-compose/src/main/java/dev/decoupled/cabin/compose/CabinStatusBar.kt",
                                           "val statusSize = CabinTokens.Type.Role.Status.size.sp.sp\n"))

    def test_suppression_on_line_above(self) -> None:
        code = "// cabin-rules: allow CR003 — brand demo swatch\nval c = Color(0xFF112233)\n"
        self.assertNotIn("CR003", self.ids(f"{KIT}/A.kt", code))

    def test_generated_files_are_skipped(self) -> None:
        (self.root / KIT).mkdir(parents=True)
        (self.root / KIT / "X.generated.kt").write_text("val c = Color(0xFF000000)\n")
        self.assertEqual([], [p.name for p in rules.library_sources()])


if __name__ == "__main__":
    unittest.main()
