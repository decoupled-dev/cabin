# Cabin marketing site: craft brief (v2)

**Audience:** humans and agents editing `apps/www`.
**Status:** authoritative for visual and copy craft on this surface.
**Live:** [cabindesign.dev](https://cabindesign.dev) (also [cabin-www.vercel.app](https://cabin-www.vercel.app)).

v2 (2026-12) replaced the v1 "instrument chrome" site (forest green, Syne,
six routes, toggle-heavy demo panels). The lesson from v1: the site described
a beautiful car UI but showed grey wireframes. v2 shows the product first.

---

## Thesis

**The car screens are the hero.** Cabin's pitch is that car software can be
calm and beautiful, and that carmakers can theme it instead of redesigning it.
The site proves both by rendering the real reference screens, live, in every
look. Copy supports the screens; it never stands in for them.

| This surface is | This surface is not |
| --- | --- |
| A product reveal: screens first, few words | A docs shell (that is `website/`, Docusaurus) |
| Editorial: large light type, wide margins, quiet chrome | SaaS landing chrome, feature bingo |
| Honest: Alpha / Experimental / planned labeled as such | A claim that anything ships that doesn't |
| Built from generated tokens (`cabin.looks.css`) | A consumer of Android `cabin-*` modules |

Pillars every section must respect: **glanceable · quiet · safe by default ·
one language two skins · thin by design** ([pillars](../../docs/product/pillars.md)).

---

## Brand

- **The site wears the Quiet look**, the default preset. Day is paper
  (`background` `#F4F1EC`), night is warm graphite; the accent is Quiet's
  champagne `primary`. All site roles (`--site-*` in `globals.css`) map to
  `--cabin-look-*` vars on `<html data-cabin-look="quiet">`. No hex in site
  code; presentation-only derivations use `color-mix`.
- **Other looks live only inside their screens and swatches.** Graphic's
  violet, Precision's lime and Glass's backdrop glow belong to those looks and
  never become site brand, washes or gradients.
- **Type:** Manrope for the site (light 300 display, tight tracking), IBM Plex
  Mono for eyebrows, captions and code. Each look's own typeface (from the
  token file) is loaded only for its screens, not preloaded.
- **Primary button** is ink on paper (inverted), not the accent: the accent is
  reserved for the car screens' own primary.
- **One scheme toggle**, in the site header. Every HMI render and swatch
  follows it.
- **Safety colors** (warning, error, charging) are shown, never restyled.

---

## Information architecture

Four routes. The v1 routes redirect (`next.config.ts`).

| Route | Job |
| --- | --- |
| `/` | Hero (live Home screen + look switcher) → six looks → safe by default (Media, Parked/Driving) → locked safety tier → two toolkits → AOSP bar → start |
| `/looks` | One look at a time on Home / Media / Climate, its spec and its real token values; three steps from preset to brand. `?look=<id>` deep-links |
| `/kit` | Tier 1 primitives, tier 2 cards (including honest signal states), tier 3 screens; one sticky look picker; then the index of every catalog component by domain, rendered from `src/lib/cabin.catalog.json` (never typed by hand) |
| `/develop` | Status, Gradle and Soong paths, module table, quality gates, agent skills, links |

---

## The HMI renderer

`src/components/hmi/` draws the reference screens at their design size,
**1920 × 720 dp**, and scales them to the container. It is the site's
centerpiece; protect its fidelity.

- **Mirror the Kotlin.** Layouts, weights, sample data and gating follow
  `cabin-screens` (`CabinScreenFrame`, `CabinHomeSplitScreen` 980:520:388,
  `CabinMediaScreen`, `CabinClimateScreen`) and `CabinRestrictionEngine`.
  When those change, update the renderer. Don't invent controls the kit
  doesn't have.
- **Tokens only.** `hmi.css` lays things out; every color, radius and display
  weight is a `--cabin-look-*` / `--cabin-safety-*` var. Look style switches
  (`activeStyle`, `edge`) come from `src/lib/looks.ts`, mirrored from the token
  file.
- **Honest signals.** Stale, unavailable and fault render the way
  `cabinSignalText` formats them. Never invent a value.
- **Gating is shown, not described.** Driving blocks browsing
  (`OpenComplexApp`, `FilterOrSort`); transport and single-tap climate stay
  allowed. Use the real interaction names when labeling.
- **Original art only.** Map and cover art are SVG drawn for the site. No
  photography, no stock cockpits, no real album covers or brands.
- **Thumbnails are inert** (`interactive={false}`): no focus, no clock.
- Text inside a render must stay legible at the hero size (≈1340 px wide on
  desktop). If you add content, check it at that scale.

---

## Anti-vibecode blacklist

Reject a change that drifts toward any of these.

- Purple / indigo gradients, glows or washes as **site** chrome (looks may use
  their own colors inside their screens)
- Blob meshes, glassmorphism card stacks, frosted grids as page layout
- Fake logos, avatars, "trusted by" rows, testimonials
- Vanity metrics without a sourced fact
- Buzzwords: *reimagine, seamless, next-gen, revolutionize, unlock,
  supercharge, delight, magic*
- Decorative animation unrelated to state; bounce or elastic easing
- More than one primary CTA per section
- Stock car photography or cockpit lifestyle shots
- Toggle panels that make the visitor operate a test harness (v1's
  Live/Stale/Empty/Fault rows). Show states side by side instead.
- Kitchen-sink feature grids

---

## Craft rules

### Layout
- One job per section: eyebrow, one headline, one supporting paragraph, then
  the proof (a screen, a grid, code). Headline left, paragraph right on wide
  screens.
- `container-site` (max 1440 px). Sections are separated by space
  (`mt-36`/`mt-48`), not boxes or rules.
- Screens sit on the `Stage` bezel: one quiet ring and one soft shadow.

### Type
- Use the Tailwind scale: `text-hero`, `text-display`, `text-headline`,
  `text-title`, `text-lead`, `text-body`, `text-small`, `eyebrow`. No one-off
  sizes outside the HMI.

### Motion
- Entrance `animate-rise` on page heads only; look and scheme changes
  cross-fade colors (360–420 ms, `cubic-bezier(0.2, 0, 0, 1)`).
- No infinite loops beyond the playing track's progress bar.
- Respect `prefers-reduced-motion` (handled in `globals.css`).

### Copy
- Calm, specific, automotive. Name the real thing (Restriction Engine,
  `CabinHomeSplitScreen`, Soong module names).
- Status is always visible: Alpha vs Experimental, "not on Maven Central yet",
  "coordinates planned".
- American English. No em-dash-heavy marketing cadence.

### Dependencies
- No `cabin-*` Android modules. Tokens arrive as generated CSS only.
- No new runtime npm dependencies without a reason in the PR.

---

## Checklist before merge

- [ ] The first viewport shows the headline and the live Home screen
- [ ] Day and night both checked; safety colors unchanged
- [ ] All six looks checked in any HMI change (Precision's line edges and Glass's blur are the usual breakers)
- [ ] HMI still mirrors `cabin-screens` layout, data and gating
- [ ] No hex in site code; HMI styles use look / safety vars only
- [ ] Status labels honest; nothing unshipped presented as shipped
- [ ] At most one primary CTA per section
- [ ] 390 px wide: header fits, nothing scrolls sideways
- [ ] `npm run lint` and `npm run build` pass

---

## Related

- App README: [README.md](./README.md)
- Docs pointer: [docs/website/marketing-craft.md](../../docs/website/marketing-craft.md)
- Pillars: [docs/product/pillars.md](../../docs/product/pillars.md)
- Stance: [docs/product/stance.md](../../docs/product/stance.md)
- ADR 0006 (looks, tiers, AOSP bar): [docs/adr/0006-material3-looks-and-tiers.md](../../docs/adr/0006-material3-looks-and-tiers.md)
- Tokens source of truth: [`tokens/cabin.tokens.json`](../../tokens/cabin.tokens.json)
