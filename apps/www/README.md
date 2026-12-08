# Cabin marketing site (`apps/www`)

User-facing marketing site for **Cabin**. The car screens are the hero: the
reference screens render live in the browser, in all six looks, from the
generated tokens. Separate from the developer docs shell.

| Surface | Path | Audience |
| --- | --- | --- |
| **Marketing (this app)** | `apps/www` | OEMs, Tier-1s, product / design discovery |
| **Developer docs** | repo `website/` → [GitHub Pages](https://decoupled-dev.github.io/cabin/) | Engineers integrating Cabin |

This package has **zero** dependency on Android `cabin-tokens` /
`cabin-compliance` Gradle modules. Colors, radii and type come from generated
CSS (`src/styles/cabin.looks.css`, from
[`tokens/cabin.tokens.json`](../../tokens/cabin.tokens.json)).

## Pages (v2)

- `/`: live Home screen with the look switcher, six looks, driving restrictions, locked safety tier, two toolkits, AOSP bar
- `/looks`: one look at a time on Home / Media / Climate, with its token values (`?look=warm`)
- `/kit`: primitives, cards and reference screens, live in any look
- `/develop`: module status and dependencies, Gradle and Soong paths, quality gates, agent skills

The v1 routes (`/foundations`, `/use-cases`, `/components`, `/compliance`)
redirect permanently (see `next.config.ts`).

## Local development

Requires Node 20+.

```bash
cd apps/www
npm install
npm run dev
```

Open [http://localhost:3000](http://localhost:3000).

```bash
npm run build   # production build
npm run start   # serve .next
npm run lint
```

## Vercel deploy

Point a Vercel project at **`apps/www`** as the Root Directory.

- Framework preset: Next.js
- Install: `npm install`
- Build: `npm run build`
- `vercel.json` is included for defaults

CI/CD wiring (project + domain) is owned by the platform teammate — this app
only needs a clean `npm run build`.

Suggested production hostname (optional): marketing on a custom domain;
keep docs on `decoupled-dev.github.io/cabin/`.

## Design notes

**Authoritative craft brief:** [DESIGN.md](./DESIGN.md) — read before changing
layout, color, motion, or copy (anti-vibecode).

- The site wears the Quiet look (the default preset): paper in day, warm graphite at night, one scheme toggle in the header
- Manrope for the site; IBM Plex Mono for labels; each look's own typeface inside its screens
- The HMI renderer (`src/components/hmi/`) draws the reference screens at 1920 × 720 dp and scales them to fit

## Explicit non-goals

- Does **not** replace or modify `website/` Docusaurus docs
- No full interactive component catalog
- Not a contribution README — product-first IA
