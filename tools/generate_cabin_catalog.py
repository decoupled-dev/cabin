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
"""Generate the catalog tables and manifest from tools/cabin_catalog.py.

Outputs:
  - docs/plan/components.md: rows of every "Component | Stacks | Gate |
    Today | Phase | Notes" table (prose stays hand-written)
  - components/cabin.catalog.json: machine-readable catalog for sites and
    agents
  - apps/www/src/lib/cabin.catalog.json: the same manifest, inside the
    marketing site's Vercel root so its status labels come from the code

"Today" is computed from the code, so it cannot go stale:
  Kit       a hand-written public symbol exists in compose.kit, cabin-screens
            or cabin-gauges (Compose), or a hand-written Cabin<Name>View
            exists in cabin-views (Views)
  Spec      the symbol is one of the ADR 0005 era hand-written components
            (inventory rows with handwritten=true)
  Scaffold  only a frozen generated scaffold covers it
  New       nothing exists yet

Gates (fail generation and --check):
  - every public hand-written kit composable is named by a catalog row
    (label, impl or parts) or listed in HELPERS
  - every impl / parts symbol exists
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

from cabin_catalog import load_catalog  # noqa: E402
from cabin_components_inventory import load_inventory  # noqa: E402

DOC = ROOT / "docs" / "plan" / "components.md"
MANIFEST = ROOT / "components" / "cabin.catalog.json"
WWW_MANIFEST = ROOT / "apps" / "www" / "src" / "lib" / "cabin.catalog.json"
# The catalog app's kit browser reads the same rows, so its section list and
# its coverage test cannot drift from the catalog.
KOTLIN_MANIFEST = (
    ROOT / "catalog" / "src" / "main" / "java" / "dev" / "decoupled" / "cabin" / "catalog" / "kit"
    / "KitManifest.generated.kt"
)

KOTLIN_HEADER = """/*
 * Copyright (C) 2026 The Cabin Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
"""

COMPOSE_SPEC_DIR = ROOT / "cabin-compose" / "src" / "main" / "java" / "dev" / "decoupled" / "cabin" / "compose"
# Hand-written Compose: every non-generated file under compose/ except the
# top-level ADR 0005 spec files (bars, climate tile, now playing).
COMPOSE_KIT_DIRS = (
    COMPOSE_SPEC_DIR,
    ROOT / "cabin-screens" / "src" / "main" / "java",
    ROOT / "cabin-gauges" / "src" / "main" / "java",
)
VIEWS_DIR = ROOT / "cabin-views" / "src" / "main" / "java"

TABLE_HEADER = "| Component | Stacks | Gate | Today | Phase | Notes |"

# Public kit symbols that are building blocks of several rows rather than
# catalog entries of their own. Keep this short; prefer `parts` on a row.
HELPERS: dict[str, str] = {
    "CabinKitMetrics": "dimension constants",
    "CabinLabel": "text primitive inside buttons and chips",
    "CabinBackdrop": "look backdrop behind screens",
    "CabinArtworkPlaceholder": "artwork well for media cards",
    "CabinTrackInfo": "title and artist block inside media cards",
    "CabinMediaMetrics": "media kit dimension constants",
    "CabinControlMetrics": "system control dimension constants",
    "CabinVoiceMetrics": "voice kit dimension constants",
    "CabinProfileMetrics": "profile kit dimension constants",
    "CabinNavMetrics": "navigation chrome dimension constants",
    "CabinLauncherMetrics": "launcher dimension constants",
    "CabinZoneMetrics": "driving zone and entity header dimension constants",
    "CabinSettingsMetrics": "settings scaffold dimension constants",
    "CabinMediaScreen": "Tier 3 reference screen (table kept by hand)",
    "CabinScreenFrame": "frame shared by the reference screens",
    "CabinDestinations": "dock destinations for the reference screens",
    "CabinSampleMap": "stand-in map for demos",
    "CabinScreenSamples": "fictional sample content for previews and tests",
    "CabinGaugeHost": "gauges scaffold host, not a production gauge",
    "CabinTheme": "theme entry point (foundation, not a component)",
    "CabinThemeAccessors": "theme accessors object",
    "CabinFonts": "font resolver hooks; no fonts ship",
    "CabinScaffoldHost": "host for the frozen generated scaffolds",
}

_FUN_RE = re.compile(r"^(?:public\s+)?fun\s+(?:<[^>]+>\s+)?(Cabin[A-Z][A-Za-z0-9]*)\s*\(", re.M)
_OBJ_RE = re.compile(r"^(?:public\s+)?(?:data\s+)?object\s+(Cabin[A-Z][A-Za-z0-9]*)\b", re.M)
_LOWER_FUN_RE = re.compile(r"^(?:public\s+)?fun\s+(?:<[^>]+>\s+)?(?:[A-Za-z.<>]+\.)?(cabin[A-Z][A-Za-z0-9]*)\s*\(", re.M)
_VIEW_RE = re.compile(r"^(?:public\s+)?(?:open\s+)?class\s+(Cabin[A-Z][A-Za-z0-9]*)View\b", re.M)


def _sources(directory: Path, *, recursive: bool = True) -> list[Path]:
    pattern = "**/*.kt" if recursive else "*.kt"
    return sorted(p for p in directory.glob(pattern) if not p.name.endswith(".generated.kt"))


def scan_code() -> dict[str, set[str]]:
    """Public hand-written symbols per stack."""
    kit: set[str] = set()
    helpers: set[str] = set()
    for directory in COMPOSE_KIT_DIRS:
        for path in _sources(directory):
            if path.parent == COMPOSE_SPEC_DIR:
                continue
            text = path.read_text(encoding="utf-8")
            kit.update(_FUN_RE.findall(text))
            kit.update(_OBJ_RE.findall(text))
            helpers.update(_LOWER_FUN_RE.findall(text))
    spec: set[str] = set()
    for path in _sources(COMPOSE_SPEC_DIR, recursive=False):
        spec.update(_FUN_RE.findall(path.read_text(encoding="utf-8")))
    views: set[str] = set()
    views_classes: set[str] = set()
    views_objects: set[str] = set()
    for path in _sources(VIEWS_DIR):
        text = path.read_text(encoding="utf-8")
        found = _VIEW_RE.findall(text)
        views.update(found)
        views_classes.update(f"{name}View" for name in found)
        views_objects.update(_OBJ_RE.findall(text))
    # The Views icon set is generated from the Compose icons, not a frozen scaffold.
    icons = VIEWS_DIR / "dev" / "decoupled" / "cabin" / "views" / "kit" / "CabinIcons.generated.kt"
    if icons.exists():
        views.update(_OBJ_RE.findall(icons.read_text(encoding="utf-8")))
    return {
        "kit": kit,
        "spec": spec,
        "views": views,
        "views_classes": views_classes,
        "views_objects": views_objects,
        "helpers": helpers,
    }


def row_symbols(row: dict) -> list[str]:
    return re.findall(r"`(Cabin[A-Z][A-Za-z0-9]*)`", row["label"])


def compute_status(row: dict, code: dict[str, set[str]], inventory: list[dict]) -> dict:
    names = row_symbols(row) + row["impl"]
    handwritten = {f"Cabin{i['typeName']}" for i in inventory if i["handwritten"]}
    scaffolds = {f"Cabin{i['typeName']}" for i in inventory if not i["handwritten"]}
    views_scaffolds = {
        f"Cabin{i['typeName']}" for i in inventory if not i["handwritten"] and "views" in i["stacks"]
    }

    if any(n in handwritten for n in names):
        compose = "Spec"
    elif any(n in code["kit"] or n in code["helpers"] for n in names):
        compose = "Kit"
    elif row["scaffold"] or any(n in scaffolds for n in names):
        compose = "Scaffold"
    else:
        compose = "New"

    stacks = row["stacks"].split()
    views = None
    if "V" in stacks:
        # A Views twin under another name is listed in impl by its class name.
        # A Views factory object counts only when the row names it in impl.
        if any(n in code["views"] or n in code["views_classes"] for n in names) or any(
            n in code.get("views_objects", set()) for n in row["impl"]
        ):
            views = "Spec" if compose == "Spec" else "Kit"
        elif row["scaffold"] or any(n in views_scaffolds for n in names):
            views = "Scaffold"
        else:
            views = "New"
    return {"compose": compose if "C" in stacks else None, "views": views}


def today_text(row: dict, status: dict) -> str:
    compose, views = status["compose"], status["views"]
    partial = row["partial"]
    if compose is None:
        compose, views = views, None
    if views is None or views == compose:
        return f"{compose} ({partial})" if partial else compose
    left = f"{compose} (C, {partial})" if partial else f"{compose} (C)"
    return f"{left}, {views} (V)"


def check_gates(rows: list[dict], code: dict[str, set[str]]) -> list[str]:
    errors: list[str] = []
    known = code["kit"] | code["spec"] | code["helpers"] | code["views_classes"]
    named: set[str] = set()
    for row in rows:
        named.update(row_symbols(row))
        for sym in row["impl"] + row["parts"]:
            named.add(sym)
            if sym not in known:
                errors.append(f"{row['label']}: impl/parts symbol {sym} does not exist")
    for sym in sorted(code["kit"] - named - set(HELPERS)):
        errors.append(f"kit symbol {sym} is not in the catalog (add it to a row's parts, or to HELPERS)")
    for sym in sorted(set(HELPERS) - code["kit"]):
        errors.append(f"HELPERS lists {sym}, which no longer exists")
    return errors


def render_doc(rows: list[dict], statuses: list[dict], doc_text: str) -> str:
    by_section: dict[str, list[str]] = {}
    for row, status in zip(rows, statuses):
        line = (
            f"| {row['label']} | {row['stacks']} | {row['gate']} | {today_text(row, status)} | "
            f"{row['phase']} | {row['notes']} |".replace("|  |", "| |")
        )
        by_section.setdefault(row["section"], []).append(line)

    out: list[str] = []
    lines = doc_text.split("\n")
    h2 = h3 = None
    i = 0
    seen: set[str] = set()
    while i < len(lines):
        line = lines[i]
        if line.startswith("## "):
            h2, h3 = line[3:].strip(), None
        elif line.startswith("### "):
            h3 = line[4:].strip()
        if line.startswith(TABLE_HEADER):
            section = h3 or h2
            if section not in by_section:
                raise SystemExit(f"error: catalog has no rows for doc section {section!r}")
            if section in seen:
                raise SystemExit(f"error: doc has two catalog tables under {section!r}")
            seen.add(section)
            out.append(line)
            out.append(lines[i + 1])  # separator
            i += 2
            while i < len(lines) and lines[i].startswith("|"):
                i += 1
            out.extend(by_section[section])
            continue
        out.append(line)
        i += 1
    missing = set(by_section) - seen
    if missing:
        raise SystemExit(f"error: doc has no table for catalog sections {sorted(missing)}")
    return "\n".join(out)


def render_manifest(rows: list[dict], statuses: list[dict]) -> str:
    entries = []
    for row, status in zip(rows, statuses):
        entries.append(
            {
                "label": re.sub(r"`", "", row["label"]),
                "symbols": row_symbols(row) + row["impl"],
                "parts": row["parts"],
                "section": row["section"],
                "stacks": row["stacks"].split(),
                "gate": row["gate"],
                "phase": row["phase"],
                "compose": status["compose"],
                "views": status["views"],
                "partial": row["partial"] or None,
            }
        )
    return json.dumps({"version": 1, "source": "tools/cabin_catalog.py", "entries": entries}, indent=2) + "\n"


def kotlin_string(text: str) -> str:
    return '"' + text.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def kotlin_status(value: str | None) -> str:
    return "null" if value is None else f"KitStatus.{value}"


def render_kotlin_manifest(manifest: str) -> str:
    entries = json.loads(manifest)["entries"]
    lines = [
        KOTLIN_HEADER,
        "package dev.decoupled.cabin.catalog.kit",
        "",
        "/**",
        " * GENERATED from tools/cabin_catalog.py. Do not edit by hand: run",
        " * python3 tools/generate_cabin_catalog.py. One row per catalog component,",
        " * in catalog order, with its status on each stack as the code shows it.",
        " */",
        "internal object KitManifest {",
        "    val rows: List<KitRow> = listOf(",
    ]
    for e in entries:
        lines.append(
            "        KitRow("
            f"label = {kotlin_string(e['label'])}, "
            f"section = {kotlin_string(e['section'])}, "
            f"gate = {kotlin_string(e['gate'])}, "
            f"compose = {kotlin_status(e['compose'])}, "
            f"views = {kotlin_status(e['views'])}"
            "),"
        )
    lines += [
        "    )",
        "",
        "    /** Section names in catalog order. */",
        "    val sections: List<String> = rows.map { it.section }.distinct()",
        "}",
        "",
    ]
    return "\n".join(lines)


def collect_outputs() -> dict[Path, str]:
    rows = load_catalog()
    code = scan_code()
    errors = check_gates(rows, code)
    if errors:
        raise SystemExit("error: catalog gate failed:\n  - " + "\n  - ".join(errors))
    inventory = load_inventory()
    statuses = [compute_status(r, code, inventory) for r in rows]
    manifest = render_manifest(rows, statuses)
    return {
        DOC: render_doc(rows, statuses, DOC.read_text(encoding="utf-8")),
        MANIFEST: manifest,
        WWW_MANIFEST: manifest,
        KOTLIN_MANIFEST: render_kotlin_manifest(manifest),
    }


def check_drift() -> int:
    drifted = []
    for path, expected in collect_outputs().items():
        rel = path.relative_to(ROOT).as_posix()
        if not path.is_file():
            drifted.append(f"missing {rel}")
        elif path.read_text(encoding="utf-8") != expected:
            drifted.append(f"stale {rel}")
    if drifted:
        print("error: catalog drift detected:", file=sys.stderr)
        for item in drifted:
            print(f"  - {item}", file=sys.stderr)
        print("\nRun: python3 tools/generate_cabin_catalog.py", file=sys.stderr)
        return 1
    print("ok: catalog tables and manifest match tools/cabin_catalog.py and the code")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate the Cabin component catalog")
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args(argv)
    if args.check:
        return check_drift()
    for path, content in collect_outputs().items():
        path.write_text(content, encoding="utf-8")
        print(f"wrote {path.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
