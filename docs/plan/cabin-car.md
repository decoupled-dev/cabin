# Plan: `cabin-car` adapters

**Status:** Built 2026-12-15 as Experimental, following
[ADR 0008](../adr/0008-cabin-car-adapter-module.md). Part of the
[implementation plan](README.md) (Phase 4 car adapters).

## Shape

`cabin-car` / Soong `CabinCar` turns Car API values into the state the
kits already take. It depends on `cabin-foundation` and `cabin-compliance`;
`android.car` is compile-only and never packaged. No UI framework, and no
kit, screens, Views or gauges module depends on it.

Two layers, so the logic is testable on the JVM:

1. **Pure builders** read through `CabinPropertyReader`, an interface with
   one method per question (value as a `Signal`, area IDs, min and max,
   config array). Fakes implement it in tests. Property IDs and units are
   the public `VehiclePropertyIds` and `VehicleUnit` constants, which
   Kotlin inlines, so no Car class loads at run time. The two values the
   public API lacks (window areas, fan directions) are mirrored from the
   VHAL AIDL with a source note.
2. **Sources** touch `android.car`: `CabinCarConnection` (the `Car`
   connection), `CarPropertySource` (a `CabinPropertyReader` over
   `CarPropertyManager`, with change callbacks and writes) and
   `CarOccupantZoneSource` and `CarVolumeEvents`. Only construct them where
   `FEATURE_AUTOMOTIVE` is present.

| Adapter | Builds | Notes |
| --- | --- | --- |
| Property signals | `Signal<T>` | Available, unavailable, error and read failures map to `Value`, `Unavailable` and `Fault`; never a default value |
| Display units | `CabinUnitSetting` for the seven `*_DISPLAY_UNITS` | Options from the config array; labels come from the host (localized) |
| Climate | `CabinClimateState`, and applies `CabinClimateAction` | Zones from `HVAC_TEMPERATURE_SET` areas, ordered by seat; °C set point with the config array's range and step |
| Energy | `CabinEnergyState`, `CabinFuelState` | Percent from level over capacity; range text from a host formatter given meters and the distance unit |
| Occupant zones | `CabinOccupantZone` per zone | Driver, front passenger, rear left and right by seat |
| Audio | `CabinVolumeGroup` and its kind from audio usages | Reading and setting group volume is system API: the privileged host reads the values and passes them to `CabinCarAudio.group`; `CarVolumeEvents` says when to read again |
| Vendor | `CabinVendorSource<T>` | Drive modes, ambient light and similar have no public IDs; the OEM implements the interface |

## Known gaps (for review)

- `CabinClimateState` holds `acOn`, `fanAuto`, `recirculationOn`, the
  defrosts and `zonesSynced` as plain booleans. While one is unknown the
  adapter reports it as off. Making them `Signal`s is a foundation
  contract change and needs a maintainer decision.
- Volume groups need `CAR_CONTROL_AUDIO_VOLUME` and system API; apps get
  only the change callback.
- Nothing is verified on a car or emulator yet; the AOSP compile check
  needs built `android.car` stubs in the tree.
