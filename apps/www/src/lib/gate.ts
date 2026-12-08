/**
 * Web mirror of the Cabin Restriction Engine matrix
 * (cabin-compliance `CabinRestrictionEngine`). The site uses it only so the
 * component workbench gates the way the library does. Keep in step with
 * docs/compliance/restriction-states.md.
 */

export type DriveState = "parked" | "idling" | "moving" | "unknown";

export type Interaction =
  | "Glance"
  | "NavigateSimple"
  | "MediaTransport"
  | "MediaComplex"
  | "HvacPeek"
  | "HvacQuick"
  | "HvacAdjust"
  | "VehicleQuick"
  | "VehicleAdjust"
  | "OpenComplexApp"
  | "OpenKeyboard"
  | "FilterOrSort"
  | "StatusDeepLinkInformational"
  | "StatusDeepLinkSettings"
  | "ParkedOnly";

export type Disposition = "allow" | "substitute" | "block";

export const DRIVE_STATES: readonly { value: DriveState; label: string }[] = [
  { value: "parked", label: "Parked" },
  { value: "idling", label: "Idling" },
  { value: "moving", label: "Moving" },
  { value: "unknown", label: "Unknown" },
];

/** Unknown is treated as restricted: the engine fails closed. */
export function gate(interaction: Interaction, drive: DriveState): Disposition {
  const parked = drive === "parked";
  const idling = drive === "idling";
  switch (interaction) {
    case "Glance":
    case "NavigateSimple":
    case "MediaTransport":
    case "HvacPeek":
    case "HvacQuick":
    case "VehicleQuick":
      return "allow";
    case "HvacAdjust":
    case "VehicleAdjust":
      return parked || idling ? "allow" : "block";
    case "MediaComplex":
    case "OpenComplexApp":
    case "StatusDeepLinkSettings":
      return parked ? "allow" : idling ? "substitute" : "block";
    case "StatusDeepLinkInformational":
      return parked || idling ? "allow" : "substitute";
    case "OpenKeyboard":
    case "FilterOrSort":
    case "ParkedOnly":
      return parked ? "allow" : "block";
  }
}
