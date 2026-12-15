# Spec: System Bar (MVP)

Implementable contract for **v0.1** System Bar. Overview narrative:
[system-bars.md](../system-bars.md). Scope freeze: [mvp.md](../../mvp.md).

## Purpose

Persistent wayfinding chrome: slotted entries with large targets, stable
positions, and restriction-aware activation.

## Anatomy

```text
┌──────────────────────────────────────────────────────────┐
│ [leading slots…]     [center slots…]     [trailing…]     │
└──────────────────────────────────────────────────────────┘
```

| Region | Typical entries |
| --- | --- |
| Leading | Home / map |
| Center | Optional OEM mark or HVAC/media peek |
| Trailing | App grid / notifications (gated) |

Slots are data-driven — OEMs configure without forking the widget
([extension model](../extension-model.md)).

## States

| State | Behavior |
| --- | --- |
| Default | All configured slots visible per policy |
| Restricted / Moving | Complex entries Substitute or Block per [restriction-states](../../compliance/restriction-states.md) |
| Day / Night | Token schemes |
| Focused | Rotary/DPAD focus ring from tokens |
| Disabled item | Visible, non-activatable (when Substitute/Disable) |

## Sizes & type (from tokens)

| Token (stub) | Role |
| --- | --- |
| `cabin.component.systemBar.height` | Bar height |
| `cabin.component.systemBar.iconSize` | Icons |
| `cabin.component.systemBar.itemMinSize` | Touch minimum |
| `cabin.component.systemBar.gap` | Inter-item gap |
| `cabin.type.role.label` | Optional short labels |
| `cabin.color.scheme.*.container` / `onContainer` | Bar chrome fill + content |
| `cabin.color.scheme.*.outline` | Separators / unselected chrome |
| `cabin.color.scheme.*.surface` / `onSurface` | Surrounding surface roles |

Stub file: [`tokens/cabin.tokens.json`](../../../tokens/cabin.tokens.json).
Day/night schemes also carry locked `warning` / `error` / `charging` for
adjacent Status chrome — see [token-schema](../../design-language/token-schema.md).

## Compliance gates

| Interaction | Gating |
| --- | --- |
| `NavigateSimple` | Allow in Moving/Restricted |
| `MediaTransport` / `HvacPeek` | Allow (limited); no deep setup |
| `OpenComplexApp` / `OpenKeyboard` / `FilterOrSort` | Block or Substitute while Moving/Restricted |

Safety class: **Convenience** chrome — do not bury safety-critical controls
exclusively here.

Missing `CabinComplianceHost` is **fail-closed** (`GateDisposition.Block`)
for activating slot entries.

## Planned Views API (MVP primary)

```kotlin
class CabinSystemBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : ViewGroup(context, attrs) {
    fun setSlots(slots: CabinSystemBarSlots) { /* … */ }
    fun setCompliance(host: CabinComplianceHost) { /* … */ }
}
```

Alpha implementation: `dev.decoupled.cabin.views.CabinSystemBarView` in
`cabin-views` / `CabinViews`.

## Compose API (Experimental parity)

```kotlin
@Composable
fun CabinSystemBar(
    slots: CabinSystemBarSlots,
    modifier: Modifier = Modifier,
)
```

Experimental implementation: `dev.decoupled.cabin.compose.CabinSystemBar` in
`cabin-compose` / `CabinCompose`. Same Restriction Engine gates and token
roles as Views; wrap with `CabinTheme`. **Not** for SystemUI Soong adoption.

## Element host (Phase 2)

Approved 2026-12-15 ([phase 2 plan](../../plan/phase-2-chrome.md), step 3).
The bar is a host for keyed elements, so an OEM reorders, adds or drops
pieces without forking. `CabinSystemBarView` and `CabinSystemBar` stay as
the preassembled slot bar and will be deprecated, not removed
([ADR 0009](../../adr/0009-scalable-ui-panel-hosting.md)).

| Piece | Views (SystemUI) | Compose (apps) |
| --- | --- | --- |
| Element | `CabinBarElement` (`key`, `interaction`, `createView`) | `CabinBarItem` (`key`, `interaction`, `content`) |
| Host | `CabinSystemBarHostView` | `CabinSystemBarHost` |
| Standard elements | `CabinBarElements` | `CabinBarItems` |
| Keys and order | `CabinBarKeys`, `CabinBarLayout` in cabin-foundation | same |

Standard keys: `home`, `passenger_home`, `app_grid`, `assistant`,
`control_center`, `notifications`, `split`, `user`, `volume`, and
`dock_slot:<id>`. OEM elements use their own brand-prefixed key, such as
`northwind:drive_modes`, through the extension element.

Decisions on the review questions:

- **Stacks.** Elements are Views for SystemUI. Compose gets the matching
  item and host API with the same keys and layout, for apps and demos.
- **Ordering.** On Views the order comes from three string arrays,
  `cabin_system_bar_start`, `cabin_system_bar_center` and
  `cabin_system_bar_end`, which an RRO replaces. A key with no element is
  skipped, so one layout serves every trim; repeated or blank entries are
  dropped. Code can pass a `CabinBarLayout` instead (`setLayout`).
- **Gates.** An element declares its `interaction`. The host asks the
  Restriction Engine and, while the answer is not Allow, keeps the element
  in place, dims it, disables it and swallows its touches and activation
  keys, so a custom OEM view cannot skip the gate. Standard elements also
  check the gate on click (for clicks from code or accessibility). With
  no compliance host every element is blocked.
- **Windows.** The host is content only: it reads no insets and owns no
  window. SystemUI places it.

## Acceptance criteria (MVP)

- [x] Slot configuration without core fork
- [x] Matrix behavior matches restriction-states for System Bar
- [x] Touch minima from tokens
- [x] Day/night via Theme Kit
- [x] Content descriptions on icon-only entries
- [x] No dependency on `cabin-compose`

## Related

- [Status Bar spec](status-bar.md)
- [Views](../../platforms/views.md)
- [Compose](../../platforms/compose.md) (Experimental parity)
- [Build-tree](../../adoption/build-tree.md)
