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
"""Check a local Maven repository produced by publishAllPublicationsToLocalBuildRepository.

Fails unless build/repo holds exactly the seven cabin-* library artifacts at
VERSION_NAME, each with AAR, POM, Gradle module, sources and javadoc jars,
and the framework-free modules (AGENTS rule 2) depend on no UI framework.

  python3 tools/check_publication.py [--repo build/repo] [--signed]
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GROUP_PATH = Path("dev/decoupled/cabin")
LIBRARIES = (
    "cabin-tokens", "cabin-compliance", "cabin-foundation", "cabin-views",
    "cabin-compose", "cabin-screens", "cabin-gauges", "cabin-car",
)
FRAMEWORK_FREE = ("cabin-tokens", "cabin-compliance", "cabin-foundation", "cabin-car")
UI_GROUPS = ("androidx.compose", "androidx.appcompat", "com.google.android.material", "androidx.recyclerview")
FILES = (".aar", ".pom", ".module", "-sources.jar", "-javadoc.jar")


def version_name() -> str:
    text = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    match = re.search(r"^VERSION_NAME=(.+)$", text, re.M)
    if not match:
        raise SystemExit("error: VERSION_NAME missing from gradle.properties")
    return match.group(1).strip()


def check(repo: Path, signed: bool) -> list[str]:
    version = version_name()
    errors: list[str] = []
    base = repo / GROUP_PATH
    found = sorted(p.name for p in base.iterdir() if p.is_dir()) if base.is_dir() else []
    if found != sorted(LIBRARIES):
        errors.append(f"expected artifacts {sorted(LIBRARIES)}, found {found}")
    for lib in LIBRARIES:
        vdir = base / lib / version
        for suffix in FILES:
            artifact = vdir / f"{lib}-{version}{suffix}"
            if not artifact.is_file():
                errors.append(f"missing {artifact.relative_to(repo)}")
                continue
            for checksum in (".md5", ".sha1"):
                if not Path(f"{artifact}{checksum}").is_file():
                    errors.append(f"missing checksum {artifact.name}{checksum}")
            if signed and not Path(f"{artifact}.asc").is_file():
                errors.append(f"missing signature {artifact.name}.asc")
        pom = vdir / f"{lib}-{version}.pom"
        if pom.is_file():
            text = pom.read_text(encoding="utf-8")
            for tag in ("<licenses>", "<scm>", "<developers>", "<url>"):
                if tag not in text:
                    errors.append(f"{pom.name}: POM lacks {tag}")
            if lib in FRAMEWORK_FREE:
                for group in UI_GROUPS:
                    if f"<groupId>{group}" in text:
                        errors.append(f"{lib} depends on UI framework {group} (AGENTS rule 2)")
    return errors


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--repo", type=Path, default=ROOT / "build" / "repo")
    parser.add_argument("--signed", action="store_true", help="also require .asc signatures")
    args = parser.parse_args(argv)
    errors = check(args.repo, args.signed)
    if errors:
        print("error: publication check failed:", file=sys.stderr)
        for e in errors:
            print(f"  - {e}", file=sys.stderr)
        return 1
    print(f"ok: {len(LIBRARIES)} cabin-* artifacts at {version_name()} in {args.repo}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
