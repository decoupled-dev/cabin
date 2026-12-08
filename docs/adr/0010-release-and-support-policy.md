# ADR 0010: Release and support policy

- **Status:** Accepted
- **Date:** 2026-12-07

## Context

Cabin has no tagged release, changelog, published artifacts or support
statement. Surveys of automotive software teams name licensing, intellectual
property and lack of long-term support as the main barriers to adopting open
source, and vehicle programs run for years between sourcing and production.

## Decision

1. **Semantic versioning** for every `cabin-*` artifact, released together
   under one version. Before 1.0, minor versions may break Experimental APIs;
   Alpha and later APIs get migration notes.
2. **Stability labels** (Experimental, Alpha, Beta, Stable) are part of the
   public contract and are enforced by the existing public API check.
3. **Deprecation window:** from 1.0, a Stable API is deprecated for at least
   two minor releases before removal in a major.
4. **Platform support:** each minor release supports the two most recent
   AAOS golden releases and states what it was tested on (release, suites,
   known failures).
5. **Long-term support:** from 1.0, one line is named long-term support and
   receives security and safety-gate fixes for 24 months.
6. **Layout stability:** pinned slots and default control positions are
   treated as API. Moving one is a breaking change.
7. **Every release ships** a changelog, a software bill of materials,
   third-party notices and a prebuilt catalog APK. Contributions require DCO
   sign-off.
8. **Maven coordinates** are `dev.decoupled.cabin:cabin-*`; Soong module
   names stay as in [api-contracts](../api-contracts.md).

## Consequences

- Phase 0 adds Maven publishing, a changelog and the first tag.
- `MAINTAINERS.md` must name maintainers before 1.0.
- Supporting two platform releases means the AOSP compile check runs against
  two trees.

## Links

- [API contracts](../api-contracts.md) · [Quality](../quality.md)
- [Implementation plan](../plan/README.md)
