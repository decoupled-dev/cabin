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
"""Check that RotaryService moves focus through a Cabin Compose screen.

Drives an attached AAOS device with `cmd car_service inject-rotary` and reads
RotaryService's own log ("mFocusedNode set to ..."). It does not use
uiautomator: registering UiAutomation unbinds accessibility services, which
restarts RotaryService and loses its focus state.

Requires RotaryService to be enabled for the current user and the catalog app
to be installed (`./gradlew :catalog:installDebug`). Changes nothing on the
device apart from launching the catalog and moving focus.

    python3 tools/rotary_device_check.py [--serial SERIAL] [--clicks 6]

Exit status 0 when focus stays inside the app and visits more than one node
in each direction; 1 otherwise. Rotation does not wrap at the ends of the
focus order, so a direction can report fewer moves than detents.
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
import time

PACKAGE = "dev.decoupled.cabin.catalog"
ACTIVITY = f"{PACKAGE}/.CatalogActivity"
FOCUS_LINE = re.compile(
    r"RotaryController: mFocusedNode set to: .*?"
    r"boundsInScreen: Rect\(([^)]*)\).*?packageName: ([^;]*);"
)


def adb(serial: str | None, *args: str) -> str:
    cmd = ["adb"] + (["-s", serial] if serial else []) + list(args)
    return subprocess.run(cmd, check=True, capture_output=True, text=True).stdout


def current_user(serial: str | None) -> str:
    return adb(serial, "shell", "am", "get-current-user").strip()


def rotary_enabled(serial: str | None, user: str) -> bool:
    services = adb(
        serial, "shell", "settings", "--user", user, "get", "secure",
        "enabled_accessibility_services",
    )
    return "com.android.car.rotary" in services


def turn(serial: str | None, clockwise: bool, clicks: int) -> list[tuple[str, str]]:
    adb(serial, "logcat", "-c")
    for _ in range(clicks):
        adb(serial, "shell", "cmd", "car_service", "inject-rotary",
            "-c", "true" if clockwise else "false")
        time.sleep(1.0)
    log = adb(serial, "logcat", "-d", "-s", "RotaryController:D")
    return [(m.group(2), m.group(1)) for m in FOCUS_LINE.finditer(log)]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--serial", help="adb serial, when more than one device")
    parser.add_argument("--clicks", type=int, default=6, help="detents per direction")
    args = parser.parse_args()

    user = current_user(args.serial)
    if not rotary_enabled(args.serial, user):
        print(f"RotaryService is not enabled for user {user}; nothing to check.")
        return 1

    adb(args.serial, "shell", "am", "start", "--user", user, "-W", "-n", ACTIVITY)
    time.sleep(2.0)
    # A first detent in touch mode only shows where focus is; start from there.
    turn(args.serial, True, 1)

    ok = True
    for clockwise in (True, False):
        moves = turn(args.serial, clockwise, args.clicks)
        label = "clockwise" if clockwise else "counterclockwise"
        outside = sorted({pkg for pkg, _ in moves if pkg != PACKAGE})
        distinct = {bounds for pkg, bounds in moves if pkg == PACKAGE}
        print(f"{label}: {len(moves)} focus moves, {len(distinct)} distinct nodes in {PACKAGE}")
        if outside:
            print(f"  focus left the app for: {', '.join(outside)}")
            ok = False
        if len(distinct) < 2:
            print("  focus did not move between nodes")
            ok = False

    print("rotary: ok" if ok else "rotary: FAILED")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
