# Marketing site plan

**Status:** Content plan accepted (2026-12-07); visual direction is still open. Part of the
[implementation plan](README.md). Covers `apps/www` (Next.js, Vercel). The
Docusaurus docs site under `website/` is separate and only gets the changes
listed at the end.

`apps/www/DESIGN.md` stays the authority for visual craft. This plan decides
what the site must contain and in what order. It does not decide how it looks.

## Who the site is for

| Visitor | What they need in the first minute | What makes them try Cabin |
| --- | --- | --- |
| HMI lead or designer at a carmaker | Proof that it looks good and can carry their brand | Their brand colors on real screens |
| Engineer at a Tier-1 supplier or carmaker | Proof that it fits AAOS as it is today, and is maintained | A running image, a Soong example, a migration table |
| Engineering manager or architect | License, support window, governance, compliance evidence | A plain status page and a compliance checklist |
| Design and Android community | A reason to share it | The screens, the looks, the evidence pages |

## Principles

1. **Show the product.** Real screens first. Where the site shows a component,
   it shows the kit's own render, not a web imitation, once golden screenshots
   exist (Phase 0 of the main plan).
2. **Every claim has a status.** Alpha, Experimental or Planned on each
   module, component and asset. Generated from the inventory, not typed by
   hand.
3. **Evidence is a feature.** Each pattern links to the research that
   supports it, with sources.
4. **Art direction before build.** A small sample for the maintainer before
   any page is rolled out. Avoid the template patterns listed in
   `apps/www/DESIGN.md`.
5. **No invented proof.** No logos, adoption counts or testimonials until
   they are real.

## Site map (target)

| Route | Purpose | Main content | Depends on |
| --- | --- | --- | --- |
| `/` | Overview | Live screens cycling the six looks; the drive-state selector that shows gating; locked safety colors; two toolkits; specification table | Exists (redesign pending approval) |
| `/looks` | Six looks | Look explorer with typeface, shape and active-state per look | Exists (old layout) |
| `/brand` | Theme it yourself | Enter brand colors and a typeface, see Home, Media and Climate restyle live, contrast and safety checks run in the page, export the token file and the platform overlay | Overlay generator (Phase 0) |
| `/kit` | Component browser | Every component from the inventory with tier, status, stacks, gate, render in six looks, restricted-state behavior and code sample; filter by domain and status | Inventory schema and golden screenshots (Phase 0) |
| `/screens` | Reference screens | Each screen in four layouts, day and night, with its state and action types | Layouts (Phase 3) |
| `/safety` | Driving rules | Interactive restriction matrix; alert escalation demo; the public compliance checklist mapped to CDD, `CarUxRestrictions`, NHTSA and Euro NCAP | Checklist (Phase 4); matrix demo can ship earlier |
| `/evidence` | Why it is designed this way | One short page per rule (fixed climate access, fewer stable choices, alert escalation, voice for long input, stable layout) with numbers and sources | Research report |
| `/adopt` | Try it in a day | Reference image, brand overlay demo, Gradle and Soong setup, car-ui-lib migration table, Figma kit | Adoption pack (Phase 2 onward) |
| `/platform` | AAOS fit | Scalable UI hosting, system chrome coverage against CarSystemUI, tested-on table, performance numbers | Phases 2 and 5 |
| `/status` | Honest status | Module table, roadmap by phase, release and support policy, changelog link, maintainers | Phase 0 |
| `/develop` | Developer entry | Modules, install, quality gates, agent skills and manifest | Exists (old layout) |

The four existing redirects stay. `/develop` and `/adopt` may merge if they
overlap in practice.

## Stages

| Stage | With main-plan phase | Deliverables |
| --- | --- | --- |
| **S0** | 0 | Maintainer approves or corrects the redesigned home page; restyle `/looks`, `/kit`, `/develop` to match; rewrite `apps/www/DESIGN.md` for the approved direction; commit the site; `/status` page |
| **S1** | 0 to 1 | `/kit` generated from the inventory; kit renders from CI screenshots; `/evidence` first five pages; `/safety` matrix demo |
| **S2** | 1 to 2 | `/brand` playground with token and overlay export |
| **S3** | 2 | `/adopt` with the reference image, overlay demo and migration table; `/platform` chrome coverage |
| **S4** | 3 to 4 | `/screens` in four layouts; compliance checklist on `/safety` |
| **S5** | 5 to 6 | Performance numbers; tested-on table; Figma kit; 1.0 launch page |

## The three demos that carry the site

1. **Drive-state selector.** One control (Park, Drive) and the screens gate
   live. Already on the home page. Extend it to show substitution (slider to
   stepper, keyboard to voice) and the restricted hint.
2. **Brand playground.** Two colors and a typeface in, three screens out,
   with the safety colors visibly unchanged and a contrast check that can
   fail. Export gives a token file and an overlay. This is the "theme, not
   redesign" pitch made concrete, and the closest competitor's best-covered
   demo was dynamic theming.
3. **Reference image.** A short video and install steps for an emulator
   image that boots into Cabin chrome, then changes brand when one overlay
   is installed.

## Content rules

- Status labels come from the inventory. A component marked Planned shows as
  Planned.
- Compliance wording: "maps to", "designed against", never "certified" or
  "GAS compliant".
- Numbers carry their source and year. Second-hand figures say so.
- American English; restrained tone; no slogans.

## Launch checklist

| Item | Notes |
| --- | --- |
| Domain | `cabindesign.dev` (bought 2026-12-08, registered through Vercel); `www` redirects to it |
| Social preview images | Generated from real screen renders, one per route |
| Performance | Core Web Vitals in the green on a mid-range laptop; looks' typefaces loaded only for their screens |
| Accessibility | Keyboard reachable, reduced motion respected, contrast checked in day and night |
| Analytics | Privacy-friendly, no cookies banner needed |
| Search | Titles, descriptions, sitemap, structured data for the software project |
| Link check | In CI for both sites |

## Getting it in front of carmakers and suppliers

Sequenced so each step has something new to show.

| When | Action |
| --- | --- |
| After S0 | Short write-up of the looks and the drive-state demo for the design community |
| After S2 | Brand playground post: "your brand on an AAOS screen in a minute" |
| After S3 | Reference image announcement to AAOS developer communities and meetups; talk proposals for Android and automotive software conferences |
| After S4 | Compliance checklist as a standalone reference; outreach to supplier HMI teams with the migration table |
| At 1.0 | Launch page, long-term-support statement, foundation conversation |

## Docs site (`website/`)

- Add the plan, component specs, ADRs 0001 to 0005, testing and agent docs to
  the sidebars.
- Replace the "Planned, not implemented" components guide with the generated
  catalog.
- Add versioned docs from the first tagged release.

## Related

- [Implementation plan](README.md) · [Component plan](components.md)
- [Marketing craft](../website/marketing-craft.md) · [Site plan (v1)](../website/site-plan.md)
