# Phase 2 plan: system chrome

**Status:** Proposed 2026-12-10. The step 3 element contract was approved
on 2026-12-15 and is built; step 4 still waits on an AAOS tree. Part of the
[implementation plan](README.md); follows
[ADR 0009](../adr/0009-scalable-ui-panel-hosting.md).

Phase 2 ships system chrome and the first trial pack. Most of the rows are
self-contained components. Two pieces add a public contract: the system
bar's element model and `CabinPanelHost`. Those come after review. The rest
is built in the order below.

## Done so far

- Views twins of kit pieces Compose already had: PIN field, numeric keypad,
  dial pad, zone temperature, dock and sheet (2026-12-10).
- Step 1, all of it, on both stacks (2026-12-10).
- Step 2 (2026-12-10). Decision: the Views-only platform surfaces are
  content only. SystemUI owns their windows (type, insets, focus and
  lifetime) and adds `CabinSystemDialogView`, `CabinSystemToastView`,
  `CabinUserSwitcherView` and `CabinKeyguardView` to them, the same way
  every step 1 surface is panel-hostable. The keyguard keeps no
  credential: the host checks it.
- Step 5, brand overlay demo: a second fictional brand, Alderfinch Motors
  on Precision, next to Northwind Motors on Warm; the generator builds one
  pair per brand file. The reference image is still open.

- Step 3, system bar elements (2026-12-15): `CabinSystemBarHostView` with
  `CabinBarElement` on Views, `CabinSystemBarHost` with `CabinBarItem` on
  Compose, shared `CabinBarKeys` and `CabinBarLayout`. Order comes from RRO
  string arrays; the host gates every element by its interaction. Details
  and the review decisions are in the
  [system bar spec](../components/specs/system-bar.md#element-host-phase-2).

Open: step 4 (`CabinPanelHost`, needs an AAOS 16 tree with built car
stubs) and the reference image, which needs an AAOS tree that builds an
emulator image.

## Order of work

1. **Self-contained surfaces, both stacks.** Each one is panel-hostable from
   the start: it takes its size from its container, reads no window insets
   of its own, and owns no window. Every one retires its frozen scaffold.
   - Climate: `CabinDefrostControls`, then `CabinClimateBar` (temperature at
     the corners, seat heat, defrost; positions never move).
   - Media and calls: `CabinMiniPlayer`, `CabinMinimizedCall`,
     `CabinIncomingCallAlert`, `CabinMessageAlert` (honors
     `NO_TEXT_MESSAGE`, a new `UxRestriction`).
   - Notifications: `CabinNotificationCard`, `CabinHeadsUpNotification`
     (two actions at most), `CabinNotificationCenter`.
   - Controls: `CabinQuickControls` rows, `CabinVolumeDialog`,
     `CabinBrightnessControl`, `CabinHardKeyFeedback`,
     `CabinDisplayInputLock`.
   - Voice: `CabinVoiceMicButton`, `CabinListeningIndicator`.
   - Status: `CabinPrivacyChip`, status icons for the CDD set.
   - Users: `CabinProfileCard`, `CabinProfileSwitcher` (with the guest
     entry), `CabinControlCenter`.
2. **Views-only platform surfaces:** `CabinBlockingScreen` (both stacks),
   `CabinSystemDialog`, `CabinSystemToast`, `CabinUserSwitcher`,
   `CabinKeyguard` (PIN first, then pattern).
3. **System bar elements** (approved 2026-12-15, built). The sketch as reviewed:

   ```kotlin
   // shipped in cabin-views (dev.decoupled.cabin.views.bar), Experimental
   interface CabinBarElement {
       val key: String                 // stable id for OEM ordering and overlays
       val interaction: CabinInteraction
       fun createView(context: Context): View
   }
   class CabinSystemBarHostView : ViewGroup // lays out elements in start, center and end slots
   ```

   `CabinSystemBarView` stays as the preassembled slot bar beside the
   host, with a deprecation path rather than a break (ADR 0009). Elements:
   home, passenger home, app grid, assistant, control center, notification
   chip, dock slot, split control, user name panel, volume, OEM extension
   slot. The review questions (stacks, ordering, gates) are answered in the
   [system bar spec](../components/specs/system-bar.md#element-host-phase-2).
4. **`CabinPanelHost` and the reference `window_states`** (needs review and
   an AAOS 16 tree with built car stubs to verify; see
   `tools/aosp_compile_check.py`).
5. **Trial pack:** reference image and brand overlay demo.

## Rules for every Phase 2 surface

- Nothing covers the dock, the climate bar or the driving zone.
- Gates come from the catalog row and go through the Restriction Engine.
- Sizes come from `CabinKitDimens` and are parity-tested against Compose.
- Retire the matching scaffold in the same change: mark the inventory row
  handwritten (Compose) or write the hand-written `Cabin<Name>View`
  (Views), regenerate, and remove the orphaned generated file.
