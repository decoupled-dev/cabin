/**
 * The six Cabin look presets, as the marketing site presents them.
 *
 * Colors, radii and font names come from generated `cabin.looks.css`
 * (tokens/cabin.tokens.json). This file only carries what CSS can't: display
 * copy and the two style switches (`activeStyle`, `edge`) mirrored from the
 * same token file. Keep the copy in step with `cabin.look.<id>.meta`.
 */

export type LookId = "quiet" | "precision" | "warm" | "glass" | "graphic" | "mono";

export type ActiveStyle = "tonal" | "underline" | "solid" | "invert";
export type EdgeStyle = "none" | "line" | "glass";

export type Look = {
  id: LookId;
  name: string;
  /** One-line character, from the token meta description. */
  summary: string;
  /** What an OEM would recognize it as. */
  fits: string;
  typeface: string;
  activeStyle: ActiveStyle;
  edge: EdgeStyle;
};

export const LOOKS: readonly Look[] = [
  {
    id: "quiet",
    name: "Quiet",
    summary: "Warm graphite, one champagne accent, soft shapes and light numerals.",
    fits: "Calm luxury. The default.",
    typeface: "Manrope",
    activeStyle: "tonal",
    edge: "none",
  },
  {
    id: "precision",
    name: "Precision",
    summary: "True black, hairline rules, mono caps labels, tabular numbers.",
    fits: "Instrument-grade performance.",
    typeface: "IBM Plex Sans + Mono",
    activeStyle: "underline",
    edge: "line",
  },
  {
    id: "warm",
    name: "Warm",
    summary: "Ink blue instead of black, chunky tonal tiles, pill controls.",
    fits: "Friendly family cars.",
    typeface: "Plus Jakarta Sans",
    activeStyle: "tonal",
    edge: "none",
  },
  {
    id: "glass",
    name: "Glass",
    summary: "Frosted panels float over the map. Depth instead of borders.",
    fits: "Layered and spatial.",
    typeface: "Figtree",
    activeStyle: "tonal",
    edge: "glass",
  },
  {
    id: "graphic",
    name: "Graphic",
    summary: "Flat color blocks, heavy grotesk type, a solid active state.",
    fits: "Bold and editorial.",
    typeface: "Space Grotesk",
    activeStyle: "solid",
    edge: "none",
  },
  {
    id: "mono",
    name: "Mono",
    summary: "Grayscale only, so warning, error and charging are the only color.",
    fits: "Monochrome minimalism.",
    typeface: "Instrument Sans + Serif",
    activeStyle: "invert",
    edge: "none",
  },
];

export const DEFAULT_LOOK: LookId = "quiet";

export function lookById(id: LookId): Look {
  return LOOKS.find((l) => l.id === id) ?? LOOKS[0];
}

export function isLookId(value: string | null | undefined): value is LookId {
  return LOOKS.some((l) => l.id === value);
}
