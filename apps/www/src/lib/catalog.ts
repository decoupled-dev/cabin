import manifest from "./cabin.catalog.json";

/**
 * Component status from the catalog manifest, which
 * tools/generate_cabin_catalog.py computes from the Kotlin code (the
 * catalog drift gate keeps this copy current). Server-side only: pass the
 * small results to client components, not the manifest.
 */
export type Stage = "Kit" | "Spec" | "Scaffold" | "New";
export type Built = { compose: Stage | null; views: Stage | null };

type Row = { label: string; symbols: string[]; parts: string[]; compose: Stage | null; views: Stage | null; stacks: string[] };
const ROWS = manifest.entries as Row[];

/** Status per public symbol (the row's own names and its parts). */
export function catalogStatuses(): Record<string, Built> {
  const map: Record<string, Built> = {};
  for (const row of ROWS) {
    for (const symbol of [...row.symbols, ...row.parts]) {
      map[symbol] ??= { compose: row.compose, views: row.views };
    }
  }
  return map;
}

const done = (s: Stage | null) => s === "Kit" || s === "Spec";

/** Catalog totals for copy: every number is counted, none typed. */
export const CATALOG = {
  total: ROWS.length,
  built: ROWS.filter((r) => done(r.compose) || (r.compose === null && done(r.views))).length,
  bothStacks: ROWS.filter((r) => done(r.compose) && done(r.views)).length,
  open: ROWS.filter((r) => !(done(r.compose) || (r.compose === null && done(r.views)))).map((r) => r.symbols[0] ?? r.label),
};

export type IndexRow = { name: string; parts: string[]; compose: Stage | null; views: Stage | null; gate: string };
export type IndexSection = { title: string; rows: IndexRow[]; built: number };

/** Every catalog row, grouped by section in catalog order, for the /kit index. */
export function catalogIndex(): IndexSection[] {
  const sections = new Map<string, IndexSection>();
  for (const row of ROWS as (Row & { section: string; gate: string })[]) {
    const section = sections.get(row.section) ?? { title: row.section, rows: [], built: 0 };
    sections.set(row.section, section);
    section.rows.push({
      name: row.symbols[0] ?? row.label,
      parts: [...row.symbols.slice(1), ...row.parts],
      compose: row.compose,
      views: row.views,
      gate: row.gate,
    });
    if (done(row.compose) || (row.compose === null && done(row.views))) section.built += 1;
  }
  return [...sections.values()];
}
