# ADR 0008: `cabin-car` adapter module for Car API bindings

- **Status:** Accepted
- **Date:** 2026-12-07

## Context

Kit components and screens take state and emit actions; rule CR007 forbids
them from reading speed or gear. Someone still has to turn `android.car`
values into that state: vehicle properties into `Signal`, the seven
display-unit properties into formatting, occupant zones into display
profiles, audio volume groups into volume rows. Today the only binding is
`CarUxRestrictionsSource` inside `cabin-compliance`, with `android.car` as a
compile-only library. Every adopter would otherwise rewrite the same glue.

## Decision

1. **Add an opt-in module `cabin-car` / Soong `CabinCar`** (planned, starts
   Experimental). It holds thin adapters from Car APIs to Cabin state:
   `CarPropertyManager` to `Signal`, display units, `CarOccupantZoneManager`,
   `CarAudioManager` volume groups, HVAC and energy state builders.
2. **Dependencies:** `cabin-car` depends on `cabin-foundation` and
   `cabin-compliance`, with `android.car` compile-only. It has **no UI
   framework dependency**. No kit, screens, Views or gauges module depends on
   it.
3. **`CarUxRestrictionsSource` stays in `cabin-compliance`,** because the
   Restriction Engine is not usable on a car without it.
4. **Vendor properties** (drive modes, ambient light, sunroof and similar,
   which have no standard constants) are reached through small interfaces the
   OEM implements; `cabin-car` ships no vendor IDs.
5. **Failure is explicit:** a missing permission, an unavailable property or
   an error becomes `Signal.Unavailable` or `Signal.Fault`, never a default
   value.

## Consequences

- Hard rule 2 (no UI framework in tokens, compliance, foundation) extends to
  `cabin-car`.
- Apps that bind their own data keep using the kit without this module.
- `check_soong_thin_deps.py` and CR001 gain `cabin-car` when it lands.

## Links

- [ADR 0004](0004-compliance-separate-module.md) · [Implementation plan](../plan/README.md)
