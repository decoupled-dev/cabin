# CLAUDE.md — `apps/www` (marketing site)

Next.js 16 (App Router, Turbopack) + React 19 + Tailwind 3 + TypeScript.
Product/marketing surface for OEMs and designers — **not** the developer docs
(that is `website/`, Docusaurus). Deployed on Vercel with this folder as the
Root Directory.

The craft brief is authoritative and imported below. Read its anti-vibecode
blacklist and merge checklist before any visual or copy change.

@DESIGN.md

## Commands

Run from `apps/www/` (Node 20+):

```bash
npm install
npm run dev     # http://localhost:3000
npm run lint    # eslint, zero warnings allowed
npm run build   # must pass before finishing
```

## Layout

| Path | What |
| --- | --- |
| `src/app/` | Routes: `/`, `/looks`, `/kit`, `/workbench`, `/develop`, `/privacy`; gated `/source`, owner-only `/insights` (v1 routes redirect in `next.config.ts`) |
| `src/app/globals.css` | Site roles (`--site-*`), all mapped from the Quiet look; Tailwind components |
| `src/styles/hmi.css` | HMI renderer styles: layout only, every color/radius/weight a `--cabin-look-*` or `--cabin-safety-*` var |
| `src/styles/cabin.looks.css` | **Generated**: six look presets (`data-cabin-look` × `data-cabin-scheme`) plus the locked safety tier. Never hand-edit; change `tokens/cabin.tokens.json` and run `python3 tools/generate_cabin_tokens.py` from repo root. Drives the site and every HMI render |
| `src/styles/cabin.tokens.css` | **Generated**, kept for the `--check` gate; not imported by the site |
| `src/components/hmi/` | HMI renderer: `hmi.tsx` (frame, Home / Media / Climate, kit parts), `map-art.tsx`, `artwork.tsx` |
| `src/components/` | Site chrome (`site-header`, `site-footer`, `scheme-provider`, `controls`, `section`), page sections (`home-sections`, `looks-explorer`, `kit-gallery`), `glyphs` |
| `src/lib/` | `site.ts` (nav, links), `looks.ts` (look copy + style switches mirrored from the token file), `catalog.ts` (component status and counts, server-side) |
| `src/lib/cabin.catalog.json` | **Generated** by `python3 tools/generate_cabin_catalog.py` (repo root) from the Kotlin code; the catalog drift gate keeps it current. Never hand-edit; never import it into a client component |

## Source gate and visitor insights

- Every link to the GitHub repository goes through `/source`: the visitor
  signs in (GitHub, Google or Microsoft, via Better Auth in `src/lib/auth.ts`)
  and `/source/open?to=<target>` records the open and redirects. The repo
  address lives only in `src/lib/source.ts` (server only). Never link to
  GitHub directly or put the repo URL in client code or page metadata.
- Signed-in page views are recorded by `components/activity-beacon.tsx` →
  `/api/activity` into `cabin_activity` (`db/activity.sql`). Anonymous
  visitors are counted only by Vercel Web Analytics (`<Analytics />`), which
  identifies no one. Keep `/privacy` in step with what is recorded.
- `/insights` lists signed-in visitors and their activity for the emails in
  `INSIGHTS_EMAILS`; anyone else gets 404.
- Environment: `.env.example`. Tables: `npm run db:setup` (Better Auth's
  tables, then `db/activity.sql`; safe to rerun).

## Rules for edits here

- No dependency on Android `cabin-*` modules; tokens arrive only as generated CSS.
- One day/night toggle only (site header). Verify both schemes after any visual change.
- Safety colors (warning / error / charging) keep locked contrast at night; never brand-remap them.
- No purple/indigo or glassmorphism as site chrome (looks keep their own colors inside their screens); no fake logos, vanity metrics, or buzzword copy (see blacklist above).
- Max one primary CTA per section. Real SVG glyphs only (`glyphs.tsx`), no emoji.
- HMI renders mirror `cabin-screens` layouts, sample data and Restriction Engine gating. If the Kotlin changes, update the renderer.
- Demos must not claim unshipped Cabin APIs — label planned work as planned.
- American English, calm and specific copy.

<!-- BEGIN:nextjs-agent-rules -->

# This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->
