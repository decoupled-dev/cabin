# Roadmap

Where Cabin has been and where it goes next. The detailed forward plan lives in
the [implementation plan](plan/README.md) (accepted 2026-12-07) with its
[component plan](plan/components.md) and
[marketing site plan](plan/marketing-site.md).

## Done so far

| Track | What landed | Status |
| --- | --- | --- |
| **Docs and contracts** | Product stance, pillars, compliance suite, token schema, specs, ADRs 0001 to 0010, agent skills | Done |
| **MVP v0.1** ([mvp.md](mvp.md)) | `cabin-tokens`, Restriction Engine, Theme Kit, Views System Bar and Status Bar, Soong modules | Alpha. Open item: Maven publishing |
| **Compose kit foundation** ([ADR 0005](adr/0005-compose-first-kit-foundation.md)) | `cabin-foundation`, `cabin-compose` theme and bars, `cabin-gauges`, 331 generated scaffolds | Experimental. Scaffolds are frozen placeholders |
| **v0.2 slice** ([ADR 0006](adr/0006-material3-looks-and-tiers.md)) | Material 3 theme, six looks (Quiet default), about 30 hand-written kit primitives and cards, Home, Media and Climate reference screens in `cabin-screens`, `CarUxRestrictions` adapter | Experimental |
| **Quality** ([quality.md](quality.md)) | Cabin rules, detekt, Android Lint, public API check, AOSP compile check | In CI (compile check is local) |
| **Samples and sites** | `catalog/`, `samples/kitchen-sink`, Docusaurus docs shell, marketing site | Samples; site redesign in progress |

## Next

Phases from the [implementation plan](plan/README.md#5-phases), accepted in
[ADR 0007](adr/0007-catalog-and-domain-scope.md) to
[ADR 0010](adr/0010-release-and-support-policy.md). Phase 0 is in progress.

| Phase | Release | Focus |
| --- | --- | --- |
| **0** | v0.2.x | Docs match code, inventory schema, looks on Views, golden screenshots, Maven publishing, OEM token overlay generator, rotary foundation |
| **1** | v0.3 | Core kit: all primitives, car-ui-lib parity set, migration table |
| **2** | v0.4 | System chrome on Scalable UI panels, climate bar, mini player, reference image and brand overlay demo |
| **3** | v0.5 | Media, climate, navigation chrome, communications, launcher, settings |
| **4** | v0.6 | Vehicle controls, energy and charging, driver assistance, cameras, compliance checklist |
| **5** | v0.7 | Cluster and gauges, passenger display, assistant surface, performance numbers |
| **6** | v1.0 | API freeze, long-term-support line, full Soong build and upstream package |

## Stability labels

| Label | Meaning |
| --- | --- |
| **Experimental** | API may change without notice |
| **Alpha / Beta** | Tracking toward stable; migration notes provided |
| **Stable** | SemVer; parity and compliance tests green; pillars satisfied |

## Non-goals

- Vanity animation, phone-first patterns, kitchen-sink packs, OEM forks as
  default ([features](product/features.md))
- A full OEM launcher product, a 3D engine, a map renderer or a voice assistant
- Safety-rendered telltales, or any claim to replace Car framework APIs or
  car-ui-lib
- An umbrella module that pulls in every `cabin-*` library

## Related

- [Implementation plan](plan/README.md) · [Component plan](plan/components.md)
- [MVP v0.1](mvp.md) · [Pre-implementation](pre-implementation.md)
- [Product features](product/features.md) · [ADRs](adr/README.md)
- [Vision](vision.md) · [Architecture](architecture.md)
