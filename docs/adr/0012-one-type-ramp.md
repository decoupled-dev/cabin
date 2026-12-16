# ADR 0012: One type ramp for both stacks

- **Status:** Accepted
- **Date:** 2026-12-16
- **Extends:** [ADR 0006](0006-material3-looks-and-tiers.md) (looks and tiers)
- **Related:** [ADR 0011](0011-fluid-layout-window-scale.md) (a window scale
  would scale this ramp, above its floor)

## Context

The kit goldens (one image per component, Compose beside Views in all six
looks) showed Views kit text at about 0.6× the Compose size, and look fonts
missing from Views altogether. The kit had two type ramps:

- **Compose** built `CabinLookType` from sizes typed into `lookType()` in
  `CabinLookTheme.kt`: 112, 72, 48 and 40 sp numerals, 32 sp title, 28 sp
  small title, 24 sp body and label. Families and weights came from the
  look tokens.
- **Views** used the token roles `cabin.type.role.*` (display 40, title 22,
  body 18, label 16, status 14 sp) with one fixed medium system typeface.
  Only label casing and tracking followed the look.

Neither ramp was wrong on its own; they just never met. Any fix on one stack
left the other behind, which is the drift the product pillar "one language,
two skins" rules out.

## Decision

1. **One ramp in the token file.** `cabin.type.ramp.<step>` holds the eight
   kit steps: numeralHero, numeralLarge, numeralMedium, numeralSmall, title,
   titleSmall, body and label. Each step has a size and line height in sp,
   a font slot (`ui`, `display` or `label`), a weight slot (`display`,
   `title`, `label` or `regular` = 400) and `tabular`. Sizes are the same
   in every look; the slots pick the look's families and weights from
   `cabin.look.<name>.type`. The values are the old Compose values, so
   Compose output does not change.
2. **Generated for both stacks.** `cabin-tokens` gets `CabinTypeRamp` and
   `CabinTypeStep` (framework-free), plus `cabin_type_ramp_*` dimens that an
   RRO can override. Views themes get the look's family names and weights
   as attrs (`cabin_fontFamily*`, `cabin_fontWeight*`).
3. **One resolution rule.** Compose `lookType()` and Views
   `CabinThemeResolver.resolveTextStyle()` both read a step's spec and the
   look's slots. An unmapped family name falls back through
   `CabinGenericFamily` (Mono → monospace, Serif → serif, else sans) on both
   stacks; hosts map names to real fonts with `CabinFonts` (Compose) or
   `CabinTypefaces` (Views). Cabin still ships no font files.
4. **A floor.** The generator fails any step below 24 sp, the kit's
   driving-safe minimum.
5. **A guard.** Rule CR011 fails kit code that sets text outside the ramp:
   chrome roles, raw sp literals, `setTextSize` or hand-made typefaces.
6. **`type.role` stays the chrome ramp.** The status bar, system bar and
   the chrome tiles use `type.role.*` on both stacks and already match.
   SystemUI and OEM overlays depend on those dimens, so they are unchanged.

## Consequences

- Views kit text grows to the Compose size, and Views layouts sized around
  the old text need a pass. The goldens show where.
- Precision's monospace labels and Mono's serif numerals now reach Views.
- A new ramp step or a size change happens once, in the token file.
- Compose sizes come from generated Kotlin and Views sizes from resources,
  as with every other token, so an RRO that overrides `cabin_type_ramp_*`
  changes Views only. That is the existing split for all tokens
  ([ADR 0003](0003-tokens-via-overlay-rro.md)).
