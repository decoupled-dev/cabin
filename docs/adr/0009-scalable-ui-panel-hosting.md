# ADR 0009: System chrome as elements hosted in Scalable UI panels

- **Status:** Accepted
- **Date:** 2026-12-07
- **Extends:** [ADR 0002](0002-views-first-platform.md)

## Context

`CabinSystemBarView` is one view that assumes it owns its window. The
platform moved: Car System UI is modular, the system bar is assembled from
element packages (home, app grid, assistant, control center, dock,
notification chip, privacy, split, user name, volume, an OEM extension
point), and from Android 16 a device fails CTS with Scalable UI disabled.
In Android 17 system bars, heads-up notifications and minimized media and
dialer controls are Scalable UI panels.

## Decision

1. **The system bar becomes a host plus elements.** Each element is a small
   Views component with its own state, gate and tokens. `CabinSystemBarView`
   keeps working as a preassembled default.
2. **Every chrome surface is panel-hostable:** it makes no assumption about
   owning a window, takes its size from its container and reads insets from
   the host. This covers bars, the climate bar, the mini player, minimized
   call controls, heads-up notifications and the control center.
3. **`CabinPanelHost`** provides the glue for decor and task panels, and Cabin
   ships a reference `window_states` configuration as a sample, not as a
   product layout.
4. **Layering rule:** nothing covers the dock, the climate bar or the driving
   zone. Floating windows and projection respect that safe area.
5. **Minimum platform for panel hosting is AAOS 16.** On older releases the
   same components run in the classic overlay path.

## Consequences

- The System Bar spec is revised in Phase 2; the existing Alpha API gets a
  deprecation path, not a silent break.
- Phase 2 needs a buildable reference CarSystemUI overlay to prove the
  hosting.

## Links

- [Spec: System Bar](../components/specs/system-bar.md)
- [Component plan, system chrome](../plan/components.md#system-chrome)
