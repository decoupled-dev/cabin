"use client";

import { useEffect, useRef, useState } from "react";
import { LookPicker, Segmented } from "@/components/controls";
import { Hmi, type HmiScreen } from "@/components/hmi/hmi";
import { Stage } from "@/components/home-sections";
import { useScheme } from "@/components/scheme-provider";
import { lookById, type LookId } from "@/lib/looks";

const ROLES = [
  "background",
  "surface",
  "surface-container-high",
  "outline",
  "on-surface",
  "on-surface-variant",
  "on-surface-muted",
  "primary",
  "on-primary",
  "primary-container",
  "on-primary-container",
] as const;

const SAFETY = ["warning", "warning-container", "error", "error-container", "charging", "charging-container"] as const;

const SHAPES = ["radius-large", "radius-medium", "radius-control"] as const;

const ACTIVE_COPY = {
  tonal: "Tonal fill",
  underline: "Underline",
  solid: "Solid primary",
  invert: "Inverted",
} as const;

const EDGE_COPY = { none: "Flat surfaces", line: "Hairline outlines", glass: "Frosted over the backdrop" } as const;

/** Reads the generated token values for a look, so the sheet never drifts from cabin.looks.css. */
function useLookValues(look: LookId, scheme: string) {
  const ref = useRef<HTMLSpanElement>(null);
  const [values, setValues] = useState<Record<string, string>>({});
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const cs = getComputedStyle(el);
    const next: Record<string, string> = {};
    for (const r of ROLES) next[r] = cs.getPropertyValue(`--cabin-look-${r}`).trim();
    for (const r of SAFETY) next[r] = cs.getPropertyValue(`--cabin-safety-${r}`).trim();
    for (const r of SHAPES) next[r] = cs.getPropertyValue(`--cabin-look-${r}`).trim();
    next.weight = cs.getPropertyValue("--cabin-look-display-weight").trim();
    setValues(next);
  }, [look, scheme]);
  return { ref, values };
}

export function LooksExplorer({ initialLook }: { initialLook: LookId }) {
  const [look, setLook] = useState<LookId>(initialLook);
  const [screen, setScreen] = useState<HmiScreen>("home");
  const { scheme } = useScheme();
  const meta = lookById(look);
  const { ref, values } = useLookValues(look, scheme);

  const choose = (id: LookId) => {
    setLook(id);
    window.history.replaceState(null, "", `?look=${id}`);
  };

  return (
    <section className="container-site mt-14 md:mt-20">
      <div className="mb-5 flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <LookPicker value={look} onChange={choose} />
        <Segmented
          label="Screen"
          value={screen}
          onChange={setScreen}
          options={[
            { value: "home", label: "Home" },
            { value: "media", label: "Media" },
            { value: "climate", label: "Climate" },
          ]}
        />
      </div>
      <Stage>
        <Hmi look={look} screen={screen} onScreenChange={setScreen} />
      </Stage>

      <span ref={ref} data-cabin-look={look} data-cabin-scheme={scheme} hidden />

      <div className="mt-16 grid gap-12 lg:grid-cols-12">
        <div className="lg:col-span-4">
          <p className="eyebrow">{scheme === "night" ? "Night scheme" : "Day scheme"}</p>
          <h2 className="mt-4 text-display">{meta.name}</h2>
          <p className="mt-5 text-lead text-ink-2">{meta.summary}</p>
          <dl className="mt-10 grid grid-cols-2 gap-x-6 gap-y-6 text-small">
            <Spec term="Typeface">{meta.typeface}</Spec>
            <Spec term="Display weight">{values.weight}</Spec>
            <Spec term="On state">{ACTIVE_COPY[meta.activeStyle]}</Spec>
            <Spec term="Edges">{EDGE_COPY[meta.edge]}</Spec>
            <Spec term="Corners">
              {SHAPES.map((s) => (values[s] === "999px" ? "pill" : values[s])).join(" · ")}
            </Spec>
            <Spec term="Touch minimum">76 dp, every look</Spec>
          </dl>
        </div>

        <div className="lg:col-span-8">
          <h3 className="eyebrow">Color roles</h3>
          <ul className="mt-4 grid gap-x-8 sm:grid-cols-2">
            {ROLES.map((r) => (
              <RoleRow key={r} look={look} scheme={scheme} cssVar={`--cabin-look-${r}`} name={r} value={values[r]} />
            ))}
          </ul>
          <h3 className="eyebrow mt-12">Safety roles · locked across looks</h3>
          <ul className="mt-4 grid gap-x-8 sm:grid-cols-2">
            {SAFETY.map((r) => (
              <RoleRow key={r} look={look} scheme={scheme} cssVar={`--cabin-safety-${r}`} name={r} value={values[r]} />
            ))}
          </ul>
        </div>
      </div>
    </section>
  );
}

function Spec({ term, children }: { term: string; children: React.ReactNode }) {
  return (
    <div>
      <dt className="text-ink-3">{term}</dt>
      <dd className="mt-1 font-semibold">{children}</dd>
    </div>
  );
}

function RoleRow({
  look,
  scheme,
  cssVar,
  name,
  value,
}: {
  look: LookId;
  scheme: string;
  cssVar: string;
  name: string;
  value?: string;
}) {
  return (
    <li className="flex items-center gap-4 border-b border-line py-3">
      <span
        data-cabin-look={look}
        data-cabin-scheme={scheme}
        className="relative size-9 shrink-0 overflow-hidden rounded-xl ring-1 ring-inset ring-line-strong"
        style={{ background: "var(--cabin-look-background)" }}
      >
        <span className="absolute inset-0" style={{ background: `var(${cssVar})` }} />
      </span>
      <span className="min-w-0 flex-1 font-mono text-[0.8125rem] text-ink-2">{name}</span>
      <span className="font-mono text-[0.75rem] uppercase text-ink-3">{value}</span>
    </li>
  );
}
