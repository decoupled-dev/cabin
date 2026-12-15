# Rotary and focus

How Cabin's Compose kit and hand-written Views behave under a rotary
controller and D-pad, how that maps to car-ui-lib's `FocusArea` and
`FocusParkingView`, and where the limits are.

**Status:** foundation (Phase 0). Experimental in Compose, Alpha in Views.
Verified with Robolectric unit tests, and rotation under RotaryService on AAOS
17 hardware (a Pixel Tablet car build) with
[`tools/rotary_device_check.py`](../../tools/rotary_device_check.py).

## What AAOS does

On AAOS the rotary controller is driven by **RotaryService**
(`packages/apps/Car/RotaryController`), an accessibility service. Apps don't
receive the controller's input directly:

| Controller input | What RotaryService does |
| --- | --- |
| Rotate | Moves focus to the next or previous focusable node (`FOCUS_FORWARD` / `FOCUS_BACKWARD` order) through accessibility actions |
| Rotate in direct manipulation (DM) mode | If the focused node is marked "rotate directly", performs `ACTION_SCROLL_FORWARD` / `ACTION_SCROLL_BACKWARD` on it. Otherwise injects a `MotionEvent` (`ACTION_SCROLL`, `SOURCE_ROTARY_ENCODER`, `AXIS_SCROLL`; clockwise positive) into the app |
| Nudge (`KEYCODE_SYSTEM_NAVIGATION_*`) | Consumes the key and moves focus to the nearest focus area in that direction. In DM mode it injects plain `KEYCODE_DPAD_*` keys instead |
| Center button | Injects `KEYCODE_DPAD_CENTER` into the focused window, or clicks the node. A "rotate directly" node enters DM mode instead |

RotaryService recognizes a focus area by its accessibility class name
(`com.android.car.ui.FocusArea`), a focus parking view by
`com.android.car.ui.FocusParkingView` (or the generic
`com.android.car.rotary.FocusParkingView`), and DM requests by an
accessibility event whose class name is
`com.android.car.ui.utils.DIRECT_MANIPULATION` (what car-ui-lib's
`DirectManipulationHelper` sends). A Compose host without explicit focus
areas is treated as one implicit focus area.

## What Cabin does

### Compose (`cabin-compose`, `dev.decoupled.cabin.compose.kit`)

| Contract | Behavior |
| --- | --- |
| Focus ring | `Modifier.cabinFocusIndication(shape)` strokes the theme's `focusRing` color at the token ring width (`cabin.focus.ring.width`) while the control is focused, and draws nothing otherwise. Every focusable kit control applies it (buttons, toggles, segments, chips, switches, rows, cards, tabs, rail and dock items, checkbox, radio, multi-position positions, picker arrows, entry fields, slider, menu items, action slots, paged-list buttons, grid cells) |
| Gating | Controls the Restriction Engine blocks are disabled, so they can't take focus. D-pad and rotary moves skip them |
| `CabinFocusArea` | A `focusGroup` with the ring drawn while any child has focus |
| Restore | When focus comes back into a `CabinFocusArea` (a nudge or `initialFocus`), it returns to the child that last had focus, through Compose's `focusRestorer` (opted in narrowly; still Experimental in Compose 1.11). With nothing remembered it goes to `defaultFocus`, or the first focusable child |
| Initial focus | `initialFocus = true` moves focus into the area after its first frame. In touch mode kit controls aren't focusable, so this does nothing until the user switches to rotary or D-pad |
| Nudge | On `KEYCODE_SYSTEM_NAVIGATION_UP/DOWN/LEFT/RIGHT`, and on Shift + D-pad as a keyboard and emulator stand-in, focus moves to the nearest other `CabinFocusArea` in that direction on the same Compose host (FocusFinder-style beam and distance rules). With no area that way the key is left unhandled. Plain D-pad keys keep Compose's one-step moves |
| Direct manipulation | While focused, `CabinSlider` (one tick per detent, or 1/20 of the range when continuous), `CabinStepper` (one increment or decrement per detent), `CabinPicker` (one item) and `CabinMultiPositionSelector` (one position) handle `Modifier.onRotaryScrollEvent`. Clockwise increases. The turn goes through the same `cabinGate(interaction)` as touch: when the gate is not `Allow` the event is consumed and nothing changes |

### Views (`cabin-views`)

| Contract | Behavior |
| --- | --- |
| Focus ring | `CabinFocus.installRing(view)` sets a foreground that strokes `cabin_colorFocusRing` at the token ring width only in the focused state, and turns off the platform's default focus highlight. Applied to the system bar entries, deep-linked status bar items, climate tile buttons, media source and transport buttons, and the scaffold's activate control |
| Focus order | `CabinFocus.linkRow`, `linkGrid` and `linkForward` set `nextFocus*` IDs. The climate tile links its − / + pairs as a grid, the media view links source then transport, the bars link their entries in slot order. Links are rebuilt when the layout direction changes |
| Gating | Blocked controls are disabled; the framework skips them when following `nextFocus*` links |
| `CabinFocusAreaView` | Reports the accessibility class name `com.android.car.ui.FocusArea`, so RotaryService treats it as a focus area, and handles `ACTION_FOCUS` by moving focus inside. Remembers the last focused child (else `defaultFocusId`, else the first focusable). Draws the ring around the area while a child has focus. Handles nudge keys that reach the app, like the Compose area |

## What reaches Cabin under RotaryService, and what doesn't

Be precise about this when adopting:

- **Rotation (not DM):** RotaryService moves focus itself. Cabin's
  contribution is a visible ring and a sensible order (Views `nextFocusForward`
  links; Compose's own traversal order). Compose needs a recent Compose UI
  here: RotaryService asks the window for its input focus through
  accessibility, and Compose UI 1.7 answers with the host's root node, which
  isn't marked focused. RotaryService then reports "Failed to find rotate
  target" and focus can't move inside the screen. Compose UI 1.11 (BOM
  2026.06.01, what Cabin builds against) returns the focused composable, and
  rotation moves through the screen in both directions. (RotaryService's own
  tests in AOSP 17 exercise a `ComposeView` built with the tree's 1.12
  prebuilts; Cabin has not run its Soong build on a device.)
- **Rotation in DM:** the injected `ACTION_SCROLL` events reach Cabin's
  rotary handlers. **Cabin does not request DM mode yet.** Neither stack sends
  the `DIRECT_MANIPULATION` accessibility event or marks nodes "rotate
  directly" (that marker reuses the content description, which would break
  TalkBack). Until it does, a rotary turn over a Cabin slider moves focus as
  usual. The handlers already work wherever rotary scroll events reach the
  focused composable (non-AAOS rotary input, projection, tests).
- **Nudge:** RotaryService consumes `KEYCODE_SYSTEM_NAVIGATION_*`. A
  `CabinFocusArea` does not report itself as a RotaryService focus area yet,
  so the whole Compose host is one implicit area. Cabin's nudge handling
  applies when those keys reach the app (no RotaryService, keyboards,
  emulators via Shift + arrows, tests). Compose UI 1.11 exposes
  `semantics { accessibilityClassName }`, so reporting `CabinFocusArea` as
  `com.android.car.ui.FocusArea`, with the focus-area actions RotaryService
  performs on it, is now possible and planned.
- **Parking:** Cabin has no focus parking view. "Restore" above is
  per-area memory, not RotaryService's window-level parking.

## Mapping to car-ui-lib

| car-ui-lib | Cabin today |
| --- | --- |
| `FocusArea` (nudge target, focus memory, `app:defaultFocus`, highlight) | `CabinFocusArea` (Compose): focus memory, `defaultFocus`, ring, in-app nudge; not recognized by RotaryService (see above). `CabinFocusAreaView` (Views): the same, and recognized by RotaryService through its class name. Nudge shortcuts and boundary offsets are not implemented |
| `FocusParkingView` (holds focus when nothing should look focused; restores on window focus; hides the IME) | None |
| `DirectManipulationHelper` | None; rotary handlers exist, DM request planned |
| `CarUiRecyclerView` rotary scrolling | `CabinPagedList` page buttons; no rotary container scroll |

Cabin depends on no car-ui-lib code (AGENTS rule 1) and does not claim to
replace it.

## When to keep car-ui-lib's host

Platform apps that must pass AAOS rotary requirements today (nudge between
regions, parking, DM sliders) should keep car-ui-lib's `FocusParkingView` and
`FocusArea` in their Views layout and place Cabin Views, or a Compose host,
inside those areas. Cabin's rings and focus order work inside a car-ui-lib
`FocusArea`. Use `CabinFocusArea` for regions within one Compose host, and
for apps that don't run under RotaryService.

## Limits

- One device verified (AAOS 17 Pixel Tablet), for rotation only. Nudge, DM
  and parking have no device coverage.
- No DM request, no RotaryService-visible focus areas, no parking (above).
- `CabinHoldToConfirmButton` is not focusable, so rotary can't reach it.
- `CabinScrim`'s dismiss target is focusable but draws no ring (it covers the
  screen).
- Rotary turns are counted as `round(|pixels| / scaledVerticalScrollFactor)`
  detents, at least one per event.

## Tests

- `cabin-compose/src/test/.../CabinFocusTest.kt`: D-pad moves, blocked
  controls skipped, nudge by system navigation key and Shift + D-pad, restore
  of the last focused child, `defaultFocus`, `initialFocus`, rotary on slider,
  stepper, picker and multi-position selector, and no change when the gate
  closes.
- `cabin-views/src/test/.../CabinFocusViewsTest.kt`: ring only while focused,
  theme color and token width, climate, media and system bar focus order,
  blocked controls can't take focus.
- `tools/rotary_device_check.py`: on an attached AAOS device with
  RotaryService enabled, turns the controller through the catalog in both
  directions and fails if focus leaves the app or doesn't move. It reads
  RotaryService's log instead of using uiautomator, because registering
  UiAutomation restarts accessibility services and resets RotaryService's
  focus.

Related: [Compose](compose.md) · [Views](views.md) ·
[kit primitives](../components/kit-primitives.md) ·
[UX restrictions](../compliance/ux-restrictions.md)
