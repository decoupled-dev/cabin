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
"""Look presets (cabin.look.*) and the locked safety tier (cabin.safety.*).

Used by tools/generate_cabin_tokens.py. Kept separate so the v0.1 scheme
pipeline stays untouched (ADR 0006).

Outputs:
  - cabin-tokens/.../CabinLooks.generated.kt  (framework-free Kotlin values)
  - tokens/generated/cabin.looks.css          ([data-cabin-look][data-cabin-scheme] vars)

Validation (fails codegen and --check):
  - every look defines every scheme role for night and day
  - no look defines a safety role (warning/error/charging + containers)
  - every safety token carries extensions["cabin.lock"] = "safety"
  - WCAG contrast >= 4.5:1 for text roles on their surfaces (translucent
    surfaces are composited over the look's background first)
  - cabin.type.ramp: every step present, sizes >= 24 sp, known font/weight slots
"""

from __future__ import annotations

LOOK_ORDER = ("quiet", "precision", "warm", "glass", "graphic", "mono")
SCHEMES = ("night", "day")

SCHEME_ROLES = (
    "background",
    "surface",
    "surfaceContainerHigh",
    "outline",
    "onSurface",
    "onSurfaceVariant",
    "onSurfaceMuted",
    "primary",
    "onPrimary",
    "primaryContainer",
    "onPrimaryContainer",
)
OPTIONAL_ROLES = ("backdropGlowStart", "backdropGlowEnd")

SAFETY_ROLES = (
    "warning",
    "warningContainer",
    "error",
    "errorContainer",
    "charging",
    "chargingContainer",
)
SAFETY_LOCK = "safety"

ACTIVE_STYLES = {"tonal": "Tonal", "underline": "Underline", "solid": "Solid", "invert": "Invert"}
EDGES = {"none": "None", "line": "Line", "glass": "Glass"}

# Kit type ramp (cabin.type.ramp, ADR 0012): one ramp for Compose and Views.
# Order is the CabinTypeStep enum order.
RAMP_STEPS = (
    "numeralHero",
    "numeralLarge",
    "numeralMedium",
    "numeralSmall",
    "title",
    "titleSmall",
    "body",
    "label",
)
RAMP_FONTS = {"ui": "Ui", "display": "Display", "label": "Label"}
RAMP_WEIGHTS = {"display": "Display", "title": "Title", "label": "Label", "regular": "Regular"}
# Driving-safe floor for kit text (pillar: glanceable).
RAMP_MIN_SP = 24

MIN_TEXT_CONTRAST = 4.5

# (foreground role, background roles) pairs that carry text.
TEXT_PAIRS: tuple[tuple[str, tuple[str, ...]], ...] = (
    ("onSurface", ("background", "surface", "surfaceContainerHigh")),
    ("onSurfaceVariant", ("background", "surface", "surfaceContainerHigh")),
    ("onSurfaceMuted", ("background", "surface")),
    ("onPrimary", ("primary",)),
    ("onPrimaryContainer", ("primaryContainer",)),
)

# Safety colors used as text/icons on their containers and on look surfaces.
SAFETY_TEXT_PAIRS: tuple[tuple[str, str], ...] = (
    ("warning", "warningContainer"),
    ("error", "errorContainer"),
    ("charging", "chargingContainer"),
)


# ---------------------------------------------------------------- color math


def rgba(value: str) -> tuple[int, int, int, float]:
    raw = value.removeprefix("#")
    if len(raw) == 6:
        return int(raw[0:2], 16), int(raw[2:4], 16), int(raw[4:6], 16), 1.0
    if len(raw) == 8:  # stub order RRGGBBAA
        return (
            int(raw[0:2], 16),
            int(raw[2:4], 16),
            int(raw[4:6], 16),
            int(raw[6:8], 16) / 255.0,
        )
    raise ValueError(f"Unsupported color: {value}")


def composite(top: str, bottom: str) -> tuple[int, int, int]:
    r, g, b, a = rgba(top)
    br, bg, bb, _ = rgba(bottom)
    return (
        round(r * a + br * (1 - a)),
        round(g * a + bg * (1 - a)),
        round(b * a + bb * (1 - a)),
    )


def luminance(rgb: tuple[int, int, int]) -> float:
    def channel(c: int) -> float:
        s = c / 255.0
        return s / 12.92 if s <= 0.03928 else ((s + 0.055) / 1.055) ** 2.4

    r, g, b = (channel(c) for c in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(fg: tuple[int, int, int], bg: tuple[int, int, int]) -> float:
    la, lb = luminance(fg), luminance(bg)
    hi, lo = max(la, lb), min(la, lb)
    return (hi + 0.05) / (lo + 0.05)


def argb_int(value: str) -> int:
    r, g, b, a = rgba(value)
    argb = (round(a * 255) << 24) | (r << 16) | (g << 8) | b
    return argb - 0x100000000 if argb >= 0x80000000 else argb


def argb_hex(value: str) -> str:
    r, g, b, a = rgba(value)
    return f"0x{round(a * 255):02X}{r:02X}{g:02X}{b:02X}"


def css_rgba(value: str) -> str:
    r, g, b, a = rgba(value)
    if a >= 1.0:
        return f"#{r:02X}{g:02X}{b:02X}"
    return f"rgba({r}, {g}, {b}, {a:.3g})"


# ---------------------------------------------------------------- validation


def _val(node: dict) -> object:
    return node["value"]


def validate(doc: dict) -> list[str]:
    cabin = doc["cabin"]
    errors: list[str] = []
    looks = cabin.get("look")
    safety = cabin.get("safety")
    if not isinstance(looks, dict):
        return ["missing cabin.look"]
    if not isinstance(safety, dict):
        return ["missing cabin.safety"]

    default = _val(looks.get("default", {"value": None}))
    if default not in LOOK_ORDER:
        errors.append(f"cabin.look.default must be one of {LOOK_ORDER}, found {default!r}")

    for scheme in SCHEMES:
        roles = safety.get(scheme, {})
        for role in SAFETY_ROLES:
            node = roles.get(role)
            if node is None:
                errors.append(f"missing cabin.safety.{scheme}.{role}")
                continue
            lock = node.get("extensions", {}).get("cabin.lock")
            if lock != SAFETY_LOCK:
                errors.append(
                    f'cabin.safety.{scheme}.{role} must set extensions["cabin.lock"] = '
                    f'"{SAFETY_LOCK}" (found {lock!r})'
                )
        for fg, bg in SAFETY_TEXT_PAIRS:
            if fg in roles and bg in roles:
                ratio = contrast(composite(_val(roles[fg]), "#000000"), composite(_val(roles[bg]), "#000000"))
                if ratio < MIN_TEXT_CONTRAST:
                    errors.append(
                        f"cabin.safety.{scheme}.{fg} on {bg}: contrast {ratio:.2f} < {MIN_TEXT_CONTRAST}"
                    )

    for name in LOOK_ORDER:
        look = looks.get(name)
        if look is None:
            errors.append(f"missing cabin.look.{name}")
            continue
        style = look["style"]
        if _val(style["activeStyle"]) not in ACTIVE_STYLES:
            errors.append(f"cabin.look.{name}.style.activeStyle invalid")
        if _val(style["edge"]) not in EDGES:
            errors.append(f"cabin.look.{name}.style.edge invalid")
        for scheme in SCHEMES:
            roles = look["scheme"].get(scheme, {})
            for role in SCHEME_ROLES:
                if role not in roles:
                    errors.append(f"missing cabin.look.{name}.scheme.{scheme}.{role}")
            for role in roles:
                if role in SAFETY_ROLES:
                    errors.append(
                        f"cabin.look.{name}.scheme.{scheme}.{role}: looks must not define "
                        "safety roles (locked in cabin.safety)"
                    )
                elif role not in SCHEME_ROLES and role not in OPTIONAL_ROLES:
                    errors.append(f"cabin.look.{name}.scheme.{scheme}.{role}: unknown role")
            if any(role not in roles for role in SCHEME_ROLES):
                continue
            base = _val(roles["background"])
            if rgba(base)[3] < 1.0:
                errors.append(f"cabin.look.{name}.scheme.{scheme}.background must be opaque")
                continue

            def solid(role: str) -> tuple[int, int, int]:
                return composite(_val(roles[role]), base)

            for fg, bgs in TEXT_PAIRS:
                for bg in bgs:
                    bg_rgb = solid(bg)
                    fg_rgb = composite(_val(roles[fg]), "#{:02X}{:02X}{:02X}".format(*bg_rgb))
                    ratio = contrast(fg_rgb, bg_rgb)
                    if ratio < MIN_TEXT_CONTRAST:
                        errors.append(
                            f"cabin.look.{name}.scheme.{scheme}: {fg} on {bg} contrast "
                            f"{ratio:.2f} < {MIN_TEXT_CONTRAST}"
                        )
            # Safety text on every opaque-composited look surface.
            for role in ("warning", "error", "charging"):
                color = _val(safety[scheme][role])
                for bg in ("background", "surface"):
                    ratio = contrast(composite(color, "#000000"), solid(bg))
                    if ratio < MIN_TEXT_CONTRAST:
                        errors.append(
                            f"cabin.safety.{scheme}.{role} on look {name} {bg}: contrast "
                            f"{ratio:.2f} < {MIN_TEXT_CONTRAST}"
                        )
    errors.extend(validate_ramp(doc))
    return errors


def validate_ramp(doc: dict) -> list[str]:
    """cabin.type.ramp: every step, positive sizes, known slots, >= RAMP_MIN_SP."""
    ramp = doc["cabin"].get("type", {}).get("ramp")
    if not isinstance(ramp, dict):
        return ["missing cabin.type.ramp"]
    errors: list[str] = []
    steps = [k for k in ramp if k != "comment"]
    if tuple(steps) != RAMP_STEPS:
        errors.append(f"cabin.type.ramp steps must be {RAMP_STEPS} in order, found {tuple(steps)}")
    for step in steps:
        node = ramp[step]
        where = f"cabin.type.ramp.{step}"
        missing = [k for k in ("size", "lineHeight", "font", "weight", "tabular") if k not in node]
        if missing:
            errors.append(f"{where}: missing {missing}")
            continue
        size = float(_val(node["size"]))
        line = float(_val(node["lineHeight"]))
        if node["size"].get("unit") != "sp" or node["lineHeight"].get("unit") != "sp":
            errors.append(f"{where}: size and lineHeight must be in sp")
        if size < RAMP_MIN_SP:
            errors.append(f"{where}.size {size:g}sp is below the {RAMP_MIN_SP}sp kit floor")
        if line < size:
            errors.append(f"{where}.lineHeight {line:g}sp is smaller than its size {size:g}sp")
        if _val(node["font"]) not in RAMP_FONTS:
            errors.append(f"{where}.font must be one of {tuple(RAMP_FONTS)}")
        if _val(node["weight"]) not in RAMP_WEIGHTS:
            errors.append(f"{where}.weight must be one of {tuple(RAMP_WEIGHTS)}")
        if not isinstance(_val(node["tabular"]), bool):
            errors.append(f"{where}.tabular must be a boolean")
    return errors


# ---------------------------------------------------------------- codegen

HEADER_KT = """\
/*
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


def _kt_string(value: str) -> str:
    return '"' + value.replace("\\", "\\\\").replace('"', '\\"') + '"'


def _scheme_kt(roles: dict, indent: str) -> str:
    lines = [f"{indent}CabinLookScheme("]
    for role in SCHEME_ROLES:
        lines.append(f"{indent}    {role} = {argb_hex(_val(roles[role]))}.toInt(),")
    for role in OPTIONAL_ROLES:
        value = f"{argb_hex(_val(roles[role]))}.toInt()" if role in roles else "null"
        lines.append(f"{indent}    {role} = {value},")
    lines.append(f"{indent})")
    return "\n".join(lines)


def _safety_kt(roles: dict, indent: str) -> str:
    lines = [f"{indent}CabinSafetyScheme("]
    for role in SAFETY_ROLES:
        lines.append(f"{indent}    {role} = {argb_hex(_val(roles[role]))}.toInt(),")
    lines.append(f"{indent})")
    return "\n".join(lines)


def build_kotlin(doc: dict, version: str) -> str:
    cabin = doc["cabin"]
    looks = cabin["look"]
    safety = cabin["safety"]
    default = _val(looks["default"])
    out: list[str] = [HEADER_KT]
    out.append("@file:JvmName(\"CabinLooksGenerated\")\n")
    out.append("package dev.decoupled.cabin.tokens\n")
    out.append(
        "/**\n"
        " * Look presets and the locked safety tier, generated from\n"
        " * `tokens/cabin.tokens.json` (`cabin.look.*`, `cabin.safety.*`).\n"
        " *\n"
        " * Do not edit by hand -- run `python3 tools/generate_cabin_tokens.py`.\n"
        f" * Source version: {version}\n"
        " */\n"
        "object CabinLooks {\n"
        f"    const val SOURCE_VERSION: String = {_kt_string(version)}\n"
    )
    out.append(f"    /** Preset used when a product does not pick one. */\n"
               f"    val Default: CabinLook = CabinLook.{default.capitalize()}\n")
    out.append("    /** Locked across every look (ADR 0006). */\n    object Safety {")
    for scheme in SCHEMES:
        out.append(f"        val {scheme}: CabinSafetyScheme =\n{_safety_kt(safety[scheme], '            ')}")
    out.append("    }\n")
    out.append("    /** Every preset, in canvas order. */\n"
               "    val all: List<CabinLookSpec> by lazy {\n"
               "        listOf(" + ", ".join(n.capitalize() for n in LOOK_ORDER) + ")\n    }\n")
    out.append("    /** Spec for [look]. */\n"
               "    fun spec(look: CabinLook): CabinLookSpec = when (look) {")
    for n in LOOK_ORDER:
        out.append(f"        CabinLook.{n.capitalize()} -> {n.capitalize()}")
    out.append("    }\n")
    for n in LOOK_ORDER:
        lk = looks[n]
        t, sh, st = lk["type"], lk["shape"], lk["style"]
        fam = t["family"]
        out.append(f"    private val {n.capitalize()}: CabinLookSpec = CabinLookSpec(")
        out.append(f"        look = CabinLook.{n.capitalize()},")
        out.append(f"        displayName = {_kt_string(lk['meta']['displayName'])},")
        out.append(f"        description = {_kt_string(lk['meta']['description'])},")
        out.append(f"        uiFontFamily = {_kt_string(_val(fam['ui']))},")
        out.append(f"        displayFontFamily = {_kt_string(_val(fam['display']))},")
        out.append(f"        labelFontFamily = {_kt_string(_val(fam['label']))},")
        out.append(f"        displayWeight = {int(_val(t['displayWeight']))},")
        out.append(f"        titleWeight = {int(_val(t['titleWeight']))},")
        out.append(f"        labelWeight = {int(_val(t['labelWeight']))},")
        out.append(f"        labelAllCaps = {'true' if _val(t['labelAllCaps']) else 'false'},")
        out.append(f"        labelTrackingEm = {float(_val(t['labelTracking']))}f,")
        out.append(f"        cornerLargeDp = {float(_val(sh['large']))}f,")
        out.append(f"        cornerMediumDp = {float(_val(sh['medium']))}f,")
        out.append(f"        cornerControlDp = {float(_val(sh['control']))}f,")
        out.append(f"        activeStyle = CabinActiveStyle.{ACTIVE_STYLES[_val(st['activeStyle'])]},")
        out.append(f"        edge = CabinEdgeStyle.{EDGES[_val(st['edge'])]},")
        for scheme in SCHEMES:
            out.append(f"        {scheme} =\n{_scheme_kt(lk['scheme'][scheme], '            ')},")
        out.append("    )\n")
    out.append("}\n")
    return "\n".join(out)


def build_type_ramp_kotlin(doc: dict, version: str) -> str:
    ramp = doc["cabin"]["type"]["ramp"]
    out: list[str] = [HEADER_KT]
    out.append("@file:JvmName(\"CabinTypeRampGenerated\")\n")
    out.append("package dev.decoupled.cabin.tokens\n")
    out.append(
        "/**\n"
        " * The kit type ramp, generated from `tokens/cabin.tokens.json`\n"
        " * (`cabin.type.ramp`, ADR 0012). Compose and Views both read it, so kit text\n"
        " * has one size, family and weight per step on either stack.\n"
        " *\n"
        " * Do not edit by hand -- run `python3 tools/generate_cabin_tokens.py`.\n"
        f" * Source version: {version}\n"
        " */\n"
        "object CabinTypeRamp {\n"
        f"    const val SOURCE_VERSION: String = {_kt_string(version)}\n"
        f"    /** Nothing in the ramp is smaller than this (sp). */\n"
        f"    const val MIN_SIZE_SP: Float = {float(RAMP_MIN_SP)}f\n"
        "    /** Spec for [step]. */\n"
        "    fun spec(step: CabinTypeStep): CabinTypeStepSpec = when (step) {"
    )
    for step in RAMP_STEPS:
        out.append(f"        CabinTypeStep.{step[0].upper() + step[1:]} -> {step[0].upper() + step[1:]}")
    out.append("    }\n")
    for step in RAMP_STEPS:
        node = ramp[step]
        name = step[0].upper() + step[1:]
        comment = node["size"].get("comment")
        if comment:
            out.append(f"    /** {comment}. */")
        out.append(f"    private val {name}: CabinTypeStepSpec = CabinTypeStepSpec(")
        out.append(f"        sizeSp = {float(_val(node['size']))}f,")
        out.append(f"        lineHeightSp = {float(_val(node['lineHeight']))}f,")
        out.append(f"        font = CabinFontSlot.{RAMP_FONTS[_val(node['font'])]},")
        out.append(f"        weight = CabinWeightSlot.{RAMP_WEIGHTS[_val(node['weight'])]},")
        out.append(f"        tabular = {'true' if _val(node['tabular']) else 'false'},")
        out.append("    )\n")
    out.append("}\n")
    return "\n".join(out)


def build_css(doc: dict, version: str) -> str:
    cabin = doc["cabin"]
    looks = cabin["look"]
    safety = cabin["safety"]
    default = _val(looks["default"])

    def kebab(s: str) -> str:
        return "".join("-" + c.lower() if c.isupper() else c for c in s)

    out = [
        "/*",
        " * Cabin look presets -- generated from tokens/cabin.tokens.json.",
        " * Do not edit by hand -- run `python3 tools/generate_cabin_tokens.py`.",
        f" * Source version: {version}",
        " * Usage: <div data-cabin-look=\"quiet\" data-cabin-scheme=\"night\">",
        " */",
        "",
    ]
    for scheme in SCHEMES:
        sel = f'[data-cabin-scheme="{scheme}"]'
        out.append(f"{sel} {{")
        for role in SAFETY_ROLES:
            out.append(f"  --cabin-safety-{kebab(role)}: {css_rgba(_val(safety[scheme][role]))};")
        out.append("}\n")
    for n in LOOK_ORDER:
        lk = looks[n]
        fam = lk["type"]["family"]
        selector = f'[data-cabin-look="{n}"]'
        if n == default:
            selector = f":root, {selector}"
        out.append(f"{selector} {{")
        out.append(f"  --cabin-look-font-ui: '{_val(fam['ui'])}', system-ui, sans-serif;")
        out.append(f"  --cabin-look-font-display: '{_val(fam['display'])}', system-ui, sans-serif;")
        out.append(f"  --cabin-look-font-label: '{_val(fam['label'])}', system-ui, sans-serif;")
        out.append(f"  --cabin-look-display-weight: {_val(lk['type']['displayWeight'])};")
        out.append(f"  --cabin-look-title-weight: {_val(lk['type']['titleWeight'])};")
        out.append(f"  --cabin-look-label-weight: {_val(lk['type']['labelWeight'])};")
        out.append(f"  --cabin-look-radius-large: {_val(lk['shape']['large'])}px;")
        out.append(f"  --cabin-look-radius-medium: {_val(lk['shape']['medium'])}px;")
        out.append(f"  --cabin-look-radius-control: {_val(lk['shape']['control'])}px;")
        out.append("}\n")
        for scheme in SCHEMES:
            out.append(f'[data-cabin-look="{n}"][data-cabin-scheme="{scheme}"] {{')
            roles = lk["scheme"][scheme]
            for role in SCHEME_ROLES + OPTIONAL_ROLES:
                if role in roles:
                    out.append(f"  --cabin-look-{kebab(role)}: {css_rgba(_val(roles[role]))};")
            out.append("}\n")
    return "\n".join(out)


# ---------------------------------------------------------------- Views (cabin-views)
#
# Views look parity: per-look color/dimen resources and ThemeOverlay.Cabin.Look.*
# styles. The attr mapping mirrors Compose `CabinLookTheme.toCabinColors()` so a
# Views widget and a Compose component under the same look resolve the same
# colors. Safety attrs always come from cabin.safety.*, never from a look.

# Theme attr suffix (cabin_color<Suffix>) -> look scheme role.
VIEWS_LOOK_ATTRS: tuple[tuple[str, str], ...] = (
    ("Primary", "primary"),
    ("OnPrimary", "onPrimary"),
    ("Secondary", "primaryContainer"),
    ("OnSecondary", "onPrimaryContainer"),
    ("Background", "background"),
    ("Surface", "background"),
    ("OnSurface", "onSurface"),
    ("SurfaceVariant", "surfaceContainerHigh"),
    ("SurfaceContainerHigh", "surfaceContainerHigh"),
    ("OnSurfaceVariant", "onSurfaceVariant"),
    ("OnSurfaceMuted", "onSurfaceMuted"),
    ("Outline", "outline"),
    ("Container", "surface"),
    ("OnContainer", "onSurface"),
    ("PrimaryContainer", "primaryContainer"),
    ("OnPrimaryContainer", "onPrimaryContainer"),
    ("FocusRing", "primary"),
)

# Theme attr suffix -> locked safety role.
VIEWS_SAFETY_ATTRS: tuple[tuple[str, str], ...] = (
    ("Warning", "warning"),
    ("WarningContainer", "warningContainer"),
    ("Error", "error"),
    ("ErrorContainer", "errorContainer"),
    ("Charging", "charging"),
    ("ChargingContainer", "chargingContainer"),
)

# Theme attr suffix (cabin_shapeCorner<Suffix>) -> cabin.look.<name>.shape key.
VIEWS_SHAPE_ATTRS: tuple[tuple[str, str], ...] = (
    ("Large", "large"),
    ("Medium", "medium"),
    ("Control", "control"),
)

# cabin.look.<name>.style.activeStyle -> cabin_activeStyle integer. Same order
# as the CabinActiveStyle enum in cabin-tokens; the Views resolver maps it back.
VIEWS_ACTIVE_STYLE_VALUES: dict[str, int] = {"tonal": 0, "underline": 1, "solid": 2, "invert": 3}

# cabin.look.<name>.style.edge -> cabin_edgeStyle integer. Same order as the
# CabinEdgeStyle enum in cabin-tokens; the Views resolver maps it back.
VIEWS_EDGE_STYLE_VALUES: dict[str, int] = {"none": 0, "line": 1, "glass": 2}

# cabin.look.<name>.type.family.<slot> -> theme attr (a family name string).
VIEWS_FONT_ATTRS: tuple[tuple[str, str], ...] = (
    ("ui", "cabin_fontFamilyUi"),
    ("display", "cabin_fontFamilyDisplay"),
    ("label", "cabin_fontFamilyLabel"),
)

# cabin.look.<name>.type.<key>Weight -> theme attr (an integer weight).
VIEWS_WEIGHT_ATTRS: tuple[tuple[str, str], ...] = (
    ("display", "cabin_fontWeightDisplay"),
    ("title", "cabin_fontWeightTitle"),
    ("label", "cabin_fontWeightLabel"),
)


def look_integer_res(look: str, key: str) -> str:
    return f"cabin_look_{look}_{key}"


# New color attrs the looks introduce (the rest already exist in THEME_ATTRS).
VIEWS_NEW_COLOR_ATTRS: tuple[str, ...] = (
    "Background",
    "SurfaceContainerHigh",
    "OnSurfaceVariant",
    "OnSurfaceMuted",
    "PrimaryContainer",
    "OnPrimaryContainer",
    "WarningContainer",
    "ErrorContainer",
    "ChargingContainer",
)


def android_color(value: str) -> str:
    """#AARRGGBB (Android order) from a stub #RRGGBB / #RRGGBBAA value."""
    r, g, b, a = rgba(value)
    return f"#{round(a * 255):02X}{r:02X}{g:02X}{b:02X}"


def dp_value(value: object) -> str:
    number = float(value)  # type: ignore[arg-type]
    text = str(int(number)) if number.is_integer() else f"{number:g}"
    return f"{text}dp"


def look_color_res(look: str, role: str) -> str:
    return f"cabin_look_{look}_{role}"


def safety_color_res(role: str) -> str:
    return f"cabin_safety_{role}"


def look_dimen_res(look: str, key: str) -> str:
    return f"cabin_look_{look}_corner_{key}"


def look_style_name(look: str) -> str:
    return f"ThemeOverlay.Cabin.Look.{look.capitalize()}"


def _xml_doc(comment: str, body: list[str]) -> str:
    return "\n".join(
        [
            '<?xml version="1.0" encoding="utf-8"?>',
            f"<!-- GENERATED from tokens/cabin.tokens.json by tools/generate_cabin_tokens.py. {comment} Do not edit. -->",
            "<resources>",
            *body,
            "</resources>",
            "",
        ]
    )


def build_views_colors(doc: dict, scheme: str) -> str:
    cabin = doc["cabin"]
    looks = cabin["look"]
    safety = cabin["safety"][scheme]
    default = _val(looks["default"])
    body: list[str] = [f"    <!-- Locked safety tier ({scheme}); identical under every look. -->"]
    for role in SAFETY_ROLES:
        body.append(f'    <color name="{safety_color_res(role)}">{android_color(_val(safety[role]))}</color>')
    for name in LOOK_ORDER:
        roles = looks[name]["scheme"][scheme]
        body.append("")
        body.append(f"    <!-- Look: {name} ({scheme}) -->")
        for role in SCHEME_ROLES:
            body.append(
                f'    <color name="{look_color_res(name, role)}">{android_color(_val(roles[role]))}</color>'
            )
    if scheme == "day":
        # Default aliases live in values/ only; each alias resolves per config.
        body.append("")
        body.append(f"    <!-- Default look ({default}): Theme.Cabin / ThemeOverlay.Cabin bind these. -->")
        for role in SCHEME_ROLES:
            body.append(
                f'    <color name="{look_color_res("default", role)}">@color/{look_color_res(default, role)}</color>'
            )
    title = "Day look + safety colors." if scheme == "day" else "Night look + safety colors."
    return _xml_doc(title, body)


def build_views_dimens(doc: dict) -> str:
    looks = doc["cabin"]["look"]
    default = _val(looks["default"])
    body: list[str] = ["    <!-- Corner radii per look; >= 999dp means fully rounded (pill). -->"]
    for name in LOOK_ORDER:
        shape = looks[name]["shape"]
        for _suffix, key in VIEWS_SHAPE_ATTRS:
            body.append(f'    <dimen name="{look_dimen_res(name, key)}">{dp_value(_val(shape[key]))}</dimen>')
    body.append("")
    body.append(f"    <!-- Default look ({default}). -->")
    for _suffix, key in VIEWS_SHAPE_ATTRS:
        body.append(
            f'    <dimen name="{look_dimen_res("default", key)}">@dimen/{look_dimen_res(default, key)}</dimen>'
        )
    body.append("")
    body.append("    <!-- Active (selected / on) style per look: 0 tonal, 1 underline, 2 solid, 3 invert. -->")
    for name in LOOK_ORDER:
        style = _val(looks[name]["style"]["activeStyle"])
        body.append(f'    <integer name="{look_integer_res(name, "active_style")}">{VIEWS_ACTIVE_STYLE_VALUES[style]}</integer>')
    body.append(
        f'    <integer name="{look_integer_res("default", "active_style")}">'
        f'@integer/{look_integer_res(default, "active_style")}</integer>'
    )
    body.append("")
    body.append("    <!-- Edge style per look: 0 none, 1 line, 2 glass (a hairline in the outline color). -->")
    for name in LOOK_ORDER:
        edge = _val(looks[name]["style"]["edge"])
        body.append(f'    <integer name="{look_integer_res(name, "edge_style")}">{VIEWS_EDGE_STYLE_VALUES[edge]}</integer>')
    body.append(
        f'    <integer name="{look_integer_res("default", "edge_style")}">'
        f'@integer/{look_integer_res(default, "edge_style")}</integer>'
    )
    body.append("")
    body.append("    <!-- Label casing and tracking (em) per look. -->")
    for name in LOOK_ORDER:
        t = looks[name]["type"]
        caps = "true" if _val(t["labelAllCaps"]) else "false"
        body.append(f'    <bool name="{look_integer_res(name, "label_all_caps")}">{caps}</bool>')
        body.append(
            f'    <item name="{look_integer_res(name, "label_tracking")}" type="dimen" format="float">'
            f'{float(_val(t["labelTracking"]))}</item>'
        )
    body.append(
        f'    <bool name="{look_integer_res("default", "label_all_caps")}">'
        f'@bool/{look_integer_res(default, "label_all_caps")}</bool>'
    )
    body.append(
        f'    <item name="{look_integer_res("default", "label_tracking")}" type="dimen" format="float">'
        f'@dimen/{look_integer_res(default, "label_tracking")}</item>'
    )
    body.append("")
    body.append("    <!-- Font family names (no font files ship) and weights per look; the kit type ramp")
    body.append("         (cabin_type_ramp_*) picks a slot per step (ADR 0012). -->")
    for name in LOOK_ORDER:
        t = looks[name]["type"]
        for slot, _attr in VIEWS_FONT_ATTRS:
            body.append(
                f'    <string name="{look_integer_res(name, "font_" + slot)}" translatable="false">'
                f"{_val(t['family'][slot])}</string>"
            )
        for key, _attr in VIEWS_WEIGHT_ATTRS:
            body.append(f'    <integer name="{look_integer_res(name, key + "_weight")}">{int(_val(t[key + "Weight"]))}</integer>')
    for slot, _attr in VIEWS_FONT_ATTRS:
        body.append(
            f'    <string name="{look_integer_res("default", "font_" + slot)}" translatable="false">'
            f'@string/{look_integer_res(default, "font_" + slot)}</string>'
        )
    for key, _attr in VIEWS_WEIGHT_ATTRS:
        body.append(
            f'    <integer name="{look_integer_res("default", key + "_weight")}">'
            f'@integer/{look_integer_res(default, key + "_weight")}</integer>'
        )
    return _xml_doc("Look corner radii, active and edge style, label casing, fonts and weights.", body)


def views_look_items(look: str) -> list[tuple[str, str]]:
    """(attr, resource reference) pairs a theme binds for [look] ("default" allowed)."""
    items: list[tuple[str, str]] = []
    for suffix, role in VIEWS_LOOK_ATTRS:
        items.append((f"cabin_color{suffix}", f"@color/{look_color_res(look, role)}"))
    for suffix, role in VIEWS_SAFETY_ATTRS:
        items.append((f"cabin_color{suffix}", f"@color/{safety_color_res(role)}"))
    for suffix, key in VIEWS_SHAPE_ATTRS:
        items.append((f"cabin_shapeCorner{suffix}", f"@dimen/{look_dimen_res(look, key)}"))
    items.append(("cabin_activeStyle", f"@integer/{look_integer_res(look, 'active_style')}"))
    items.append(("cabin_edgeStyle", f"@integer/{look_integer_res(look, 'edge_style')}"))
    items.append(("cabin_labelAllCaps", f"@bool/{look_integer_res(look, 'label_all_caps')}"))
    items.append(("cabin_labelTracking", f"@dimen/{look_integer_res(look, 'label_tracking')}"))
    for slot, attr in VIEWS_FONT_ATTRS:
        items.append((attr, f"@string/{look_integer_res(look, 'font_' + slot)}"))
    for key, attr in VIEWS_WEIGHT_ATTRS:
        items.append((attr, f"@integer/{look_integer_res(look, key + '_weight')}"))
    return items


def build_views_themes(doc: dict) -> str:
    looks = doc["cabin"]["look"]
    body: list[str] = [
        "    <!--",
        "      Look overlays. Each inherits ThemeOverlay.Cabin (semantic roles + default",
        "      look) and rebinds the look roles. Safety attrs always point at",
        "      cabin_safety_*; a look cannot change them. Layer an OEM brand overlay",
        "      on top of a look, not underneath.",
        "    -->",
    ]
    for name in LOOK_ORDER:
        display = looks[name]["meta"]["displayName"]
        body.append("")
        body.append(f"    <!-- {display} -->")
        body.append(f'    <style name="{look_style_name(name)}" parent="ThemeOverlay.Cabin">')
        for attr, ref in views_look_items(name):
            body.append(f'        <item name="{attr}">{ref}</item>')
        body.append("    </style>")
    return _xml_doc("Views look overlays.", body)
