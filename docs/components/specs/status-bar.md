# Spec: Status Bar (MVP)

Implementable contract for **v0.1** Status Bar. Overview narrative:
[status-bars.md](../status-bars.md). Scope freeze: [mvp.md](../../mvp.md).

## Purpose

Glanceable vehicle/system status: connectivity, clock, battery/SOC, alerts.
Honest unavailable/stale/fault presentation. Deep links gated by Restriction
Engine.

## Anatomy

```text
┌──────────────────────────────────────────────────────────┐
│ 🕒  📶  🔋 80%  72°F                    ⚠ (alerts)       │
└──────────────────────────────────────────────────────────┘
```

Items are an ordered list; overflow policy is program-defined but must not
drop active **fault** affordances.

## States

| State | Behavior |
| --- | --- |
| Normal | Items show live values |
| Warning / fault present | Semantic warning/error tokens; persistent until cleared |
| Charging | Charging accent recognizable |
| Signal unavailable / stale | Explicit degraded UI — never fake “off” |
| Restricted | Settings deep links Block/Substitute per matrix |
| Day / Night | Token schemes |

Live warning / charging accents are selected via
`CabinStatusEmphasis` on `CabinStatusGlyph`. Signal unavailable / stale /
fault always override emphasis. Missing `CabinComplianceHost` is
**fail-closed** (`GateDisposition.Block`) for activating deep links.

## Sizes & type (from tokens)

| Token (stub) | Role |
| --- | --- |
| `cabin.component.statusBar.height` | Bar height |
| `cabin.component.statusBar.iconSize` | Icons |
| `cabin.component.statusBar.itemGap` | Gap |
| `cabin.type.role.status` | Status typography |
| `cabin.color.scheme.*.warning` / `error` / `charging` | Feedback / domain (night contrast locked) |
| `cabin.color.scheme.*.container` / `onContainer` / `outline` | Bar chrome |

Stub file: [`tokens/cabin.tokens.json`](../../../tokens/cabin.tokens.json).
See [token-schema](../../design-language/token-schema.md) for day/night role
table.

## Compliance gates

| Interaction | Gating |
| --- | --- |
| Glance display | Always |
| `StatusDeepLink` informational | Substitute while Moving/Restricted |
| `StatusDeepLink` settings/setup | Block while Moving/Restricted |
| `OpenKeyboard` | Block outside Parked |

Safety class: mostly **Informational**; fault presentation is
safety-adjacent ([safety-critical](../../compliance/safety-critical.md)).

## Planned Views API (MVP primary)

```kotlin
class CabinStatusBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : ViewGroup(context, attrs) {
    fun setItems(items: List<CabinStatusItem>) { /* … */ }
    fun setCompliance(host: CabinComplianceHost) { /* … */ }
}
```

Alpha implementation: `dev.decoupled.cabin.views.CabinStatusBarView` in
`cabin-views` / `CabinViews`. `Signal` lives in `cabin-compliance`.

## Compose API (Experimental parity)

```kotlin
@Composable
fun CabinStatusBar(
    items: List<CabinStatusItem>,
    modifier: Modifier = Modifier,
)
```

Experimental implementation: `dev.decoupled.cabin.compose.CabinStatusBar` in
`cabin-compose` / `CabinCompose`. Same Signal / emphasis / deep-link gating as
Views; wrap with `CabinTheme`. **Not** for SystemUI Soong adoption.

## Status icons (Phase 2, Experimental)

`CabinStatusIcons` (Compose `compose.kit`, Views `views.kit`, same names
and rules) builds glyphs for the automotive status icon set: Bluetooth,
connectivity, location, media volume (muted), mobile signal, phone call
and Wi-Fi. The model lives in `cabin-foundation` (`foundation.status`):
`CabinBluetoothStatus`, `CabinConnectivity`, `CabinSignalLevel`, and the
stable ids in `CabinStatusIconIds` (with a reference order).

| Rule | Behavior |
| --- | --- |
| Nothing to show | Radio off, no call, location idle, not muted, connected: returns null |
| Unknown, stale or fault | Returns a glyph carrying the signal, so the bar shows it degraded |
| Detail | Icon only; level and state are in the spoken description ("Wi-Fi, 3 of 4 bars") |
| Connectivity | Offline and no-internet use the warning emphasis; airplane mode does not |

```kotlin
// Compose
CabinStatusBar(listOfNotNull(
    CabinStatusIcons.phoneCall(call),
    CabinStatusIcons.wifi(wifiLevel),
    CabinStatusIcons.bluetooth(bluetooth),
))

// Views
bar.setItems(listOfNotNull(
    CabinStatusIcons.phoneCall(context, call),
    CabinStatusIcons.wifi(context, wifiLevel),
))
```

## Acceptance criteria (MVP)

- [x] Exhaustive unavailable/stale/fault rendering for signal-backed items
- [x] Matrix behavior matches restriction-states for Status Bar
- [x] Fault/warning contrast day/night
- [x] Content descriptions present
- [x] No dependency on `cabin-compose`

## Related

- [System Bar spec](system-bar.md)
- [Restriction states](../../compliance/restriction-states.md)
- [Compose](../../platforms/compose.md) (Experimental parity)
- [EV](../ev.md) (SOC item semantics; full EV screens post-MVP)
