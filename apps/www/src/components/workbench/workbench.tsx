"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { LookPicker, Segmented } from "@/components/controls";
import { HmiSurface } from "@/components/hmi/hmi";
import { DRIVE_STATES, gate, type DriveState } from "@/lib/gate";
import type { Built, Stage } from "@/lib/catalog";
import { DEFAULT_LOOK, type LookId } from "@/lib/looks";
import { BenchContext } from "./kit";
import { ENTRIES, GROUPS, type Entry } from "./registry";

const ZOOMS = [
  { value: "0.6", label: "60%" },
  { value: "0.8", label: "80%" },
  { value: "1", label: "100%" },
] as const;

const DISPOSITION_COPY = { allow: "Allowed", substitute: "Substituted", block: "Blocked" } as const;

/**
 * Component workbench: pick a component, a look and a drive state, then use
 * it. A plain review tool, not a marketing page.
 */
export function Workbench({ statuses }: { statuses: Record<string, Built> }) {
  const [id, setId] = useState(ENTRIES[0].id);
  const [look, setLook] = useState<LookId>(DEFAULT_LOOK);
  const [drive, setDrive] = useState<DriveState>("parked");
  const [zoom, setZoom] = useState<(typeof ZOOMS)[number]["value"]>("0.8");
  const [query, setQuery] = useState("");
  const [events, setEvents] = useState<string[]>([]);

  const select = useCallback((next: string) => {
    setId(next);
    setEvents([]);
    window.history.replaceState(null, "", `#${next}`);
  }, []);

  useEffect(() => {
    const fromHash = () => {
      const h = window.location.hash.slice(1);
      if (ENTRIES.some((e) => e.id === h)) setId(h);
    };
    fromHash();
    window.addEventListener("hashchange", fromHash);
    return () => window.removeEventListener("hashchange", fromHash);
  }, []);

  const index = ENTRIES.findIndex((e) => e.id === id);
  const entry = ENTRIES[index] ?? ENTRIES[0];
  const step = useCallback(
    (d: number) => select(ENTRIES[(index + d + ENTRIES.length) % ENTRIES.length].id),
    [index, select],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const t = e.target as HTMLElement;
      if (t.closest("input, textarea, .hmi")) return;
      if (e.key === "ArrowDown" || e.key === "j") step(1);
      if (e.key === "ArrowUp" || e.key === "k") step(-1);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [step]);

  const bench = useMemo(
    () => ({
      drive,
      log: (line: string) => setEvents((ev) => (ev[0] === line ? ev : [line, ...ev].slice(0, 8))),
    }),
    [drive],
  );

  const q = query.trim().toLowerCase();
  const visible = q ? ENTRIES.filter((e) => e.name.toLowerCase().includes(q)) : ENTRIES;
  const statusOf = (e: Entry): Built => statuses[e.name.split(" · ")[0]] ?? { compose: null, views: null };
  const twins = ENTRIES.filter((e) => isBuilt(statusOf(e).views)).length;

  return (
    <div className="flex min-h-screen flex-col">
      <header className="sticky top-0 z-30 border-b border-line bg-bg px-6 py-3">
        <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
          <h1 className="text-title">Components</h1>
          <LookPicker value={look} onChange={setLook} size="sm" />
          <Segmented value={drive} onChange={setDrive} options={DRIVE_STATES} label="Drive state" />
          <Segmented value={zoom} onChange={setZoom} options={ZOOMS} label="Zoom" className="ml-auto" />
        </div>
      </header>

      <div className="flex min-h-0 flex-1">
        <nav aria-label="Components" className="hidden w-[280px] shrink-0 border-r border-line md:block">
          <div className="sticky top-[68px] max-h-[calc(100vh-68px)] overflow-y-auto px-3 py-4">
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Filter"
              aria-label="Filter components"
              className="mb-3 h-10 w-full rounded-lg bg-surface px-3 text-small text-ink outline-none placeholder:text-ink-3 focus:ring-1 focus:ring-line-strong"
            />
            {GROUPS.map((g) => {
              const items = visible.filter((e) => e.group === g);
              if (!items.length) return null;
              return (
                <div key={g} className="mb-4">
                  <p className="px-3 pb-1 text-caption font-semibold text-ink-3">{g}</p>
                  {items.map((e) => (
                    <button
                      key={e.id}
                      type="button"
                      aria-current={e.id === entry.id}
                      onClick={() => select(e.id)}
                      className={`flex w-full items-center justify-between gap-2 rounded-lg px-3 py-1.5 text-left text-small ${
                        e.id === entry.id ? "bg-surface font-semibold text-ink" : "text-ink-2 hover:text-ink"
                      }`}
                    >
                      <span className="truncate">{e.name.split(" · ")[0].replace(/^Cabin/, "")}</span>
                      {isBuilt(statusOf(e).views) ? <span className="text-caption text-ink-3">Views</span> : null}
                    </button>
                  ))}
                </div>
              );
            })}
            <p className="px-3 pt-2 text-caption text-ink-3">
              {ENTRIES.length} entries, all in the Compose kit. {twins} also have a Views twin, marked Views.
            </p>
          </div>
        </nav>

        <main className="min-w-0 flex-1 px-6 py-6">
          <div className="flex flex-wrap items-start justify-between gap-4">
            <div className="min-w-0">
              <p className="text-caption text-ink-3">{entry.group}</p>
              <h2 className="mt-1 text-headline">{entry.name}</h2>
              <p className="mt-2 max-w-[70ch] text-body text-ink-2">{entry.summary}</p>
            </div>
            <div className="flex gap-2">
              <button type="button" onClick={() => step(-1)} className="h-10 rounded-full px-4 text-small font-semibold text-ink-2 ring-1 ring-inset ring-line hover:text-ink">
                Previous
              </button>
              <button type="button" onClick={() => step(1)} className="h-10 rounded-full px-4 text-small font-semibold text-ink-2 ring-1 ring-inset ring-line hover:text-ink">
                Next
              </button>
            </div>
          </div>

          <Facts entry={entry} drive={drive} built={statusOf(entry)} />

          <div className="mt-5 overflow-x-auto rounded-2xl ring-1 ring-inset ring-line">
            <BenchContext.Provider value={bench}>
              <HmiSurface
                look={look}
                style={{
                  zoom: Number(zoom),
                  minHeight: 360,
                  minWidth: entry.wide ? 1100 : undefined,
                  padding: 48,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  borderRadius: 0,
                }}
              >
                <entry.Demo key={`${entry.id}-${look}`} />
              </HmiSurface>
            </BenchContext.Provider>
          </div>

          <div className="mt-5 grid gap-5 lg:grid-cols-2">
            <div>
              <p className="text-caption font-semibold text-ink-3">When the car is not parked</p>
              <p className="mt-1 text-body text-ink-2">{entry.driving}</p>
            </div>
            <div>
              <p className="text-caption font-semibold text-ink-3">Events</p>
              <ol aria-live="polite" className="mt-1 min-h-[6.5rem] font-mono text-caption text-ink-2">
                {events.length ? events.map((e, i) => <li key={`${i}-${e}`} className={i ? "text-ink-3" : "text-ink"}>{e}</li>) : <li className="text-ink-3">Use the component to see what it reports.</li>}
              </ol>
            </div>
          </div>
        </main>
      </div>
    </div>
  );
}

const isBuilt = (s: Stage | null) => s === "Kit" || s === "Spec";

const STAGE_COPY: Record<Stage, string> = {
  Kit: "In the kit",
  Spec: "In the kit",
  Scaffold: "Scaffold only",
  New: "Not built yet",
};

function Facts({ entry, drive, built }: { entry: Entry; drive: DriveState; built: Built }) {
  const now = entry.gate === "per use" ? null : gate(entry.gate, drive);
  const facts: [string, string][] = [
    ["Gate", entry.gate === "per use" ? "Set by the caller" : entry.gate],
    ["Right now", now ? DISPOSITION_COPY[now] : "Depends on each control"],
    ["Compose", built.compose ? STAGE_COPY[built.compose] : "Views only"],
    ["Views", built.views ? STAGE_COPY[built.views] : "Compose only"],
  ];
  return (
    <dl className="mt-5 flex flex-wrap gap-x-10 gap-y-2">
      {facts.map(([k, v]) => (
        <div key={k}>
          <dt className="text-caption text-ink-3">{k}</dt>
          <dd className="text-small font-semibold text-ink">{v}</dd>
        </div>
      ))}
    </dl>
  );
}
