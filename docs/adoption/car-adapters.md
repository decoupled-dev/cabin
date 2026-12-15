# Car adapters (`cabin-car`)

**Experimental.** Opt-in module that turns Car API values into the state the
kits take, so an app does not rewrite the same glue. Design:
[ADR 0008](../adr/0008-cabin-car-adapter-module.md) ·
[plan](../plan/cabin-car.md).

## Add it

| Build | Dependency |
| --- | --- |
| Gradle | `implementation("dev.decoupled.cabin:cabin-car:<version>")` |
| Soong | `static_libs: ["CabinCar"]`, with `libs: ["android.car"]` |

`android.car` is compile-only and never packaged. Construct the sources
only where `PackageManager.FEATURE_AUTOMOTIVE` is present; without a car
service every value reads as `Signal.Unavailable`. The property
permissions are the app's to declare and hold. A property the app may not
read is hidden by the car service, so it reads as `Signal.Unavailable`,
never as a value:

| Adapter | Permissions (`android.car.permission.*`) |
| --- | --- |
| `CabinCarClimate` | `CONTROL_CAR_CLIMATE` (signature or privileged: platform apps only) |
| `CabinCarEnergy.batteryPercent`, `fuelPercent` | `CAR_ENERGY` (runtime) and `CAR_INFO` (the capacity) |
| `CabinCarEnergy.rangeMeters`, `charging` | `CAR_ENERGY` |
| `CabinCarUnits` | `READ_CAR_DISPLAY_UNITS`; selecting also needs `CONTROL_CAR_DISPLAY_UNITS` |

## Climate bar

```kotlin
val connection = CabinCarConnection(context)
val car = CarPropertySource(connection)

fun climateState() = CabinCarClimate.state(car) { seatArea -> zoneLabel(seatArea) }

var state by mutableStateOf(climateState())
val watch = car.observe(ClimateProperties) { state = climateState() }

CabinClimateBar(state, onAction = { CabinCarClimate.apply(car, car, it) })

// When the screen goes away:
watch.close()
connection.close()
```

`ClimateProperties` is the set of `VehiclePropertyIds.HVAC_*` IDs the
screen shows, and `zoneLabel` returns a localized string resource for the
seat area. `apply` returns false, and writes nothing, when the vehicle
lacks the property or its current value is unknown.

## Units, energy and zones

```kotlin
val distance = CabinCarUnits.setting(car, CabinUnitProperty.Distance) { unit -> unitLabel(unit) }
val energy = CabinCarEnergy.energyState(car, formatRange = { meters, unit -> formatDistance(meters, unit) })
val zones = CarOccupantZoneSource(connection) { occupants -> showZones(occupants) }
```

## What stays with the host

- **Volume groups.** Reading and setting a group's level is system API.
  A privileged host reads the values, builds rows with
  `CabinCarAudio.group(...)`, and rebuilds them on `CarVolumeEvents`.
- **Vendor properties** (drive modes, ambient light, sunroof). The OEM
  implements `CabinVendorSource` over its own property IDs.
- **Labels and formatting.** Unit names, zone names and range text are
  localized by the host; `cabin-car` passes the unit to the formatter.

## Known gaps

`connectedDebugAndroidTest` runs units, energy and the denied-climate
path against a real car service (verified on an AAOS 17 Pixel Tablet,
2026-12-15). Climate with the permission needs a privileged app and has
not been run on a device. Climate switches are
`Signal<Boolean>`: one the vehicle cannot read shows as unavailable and
cannot be toggled, never as off.
