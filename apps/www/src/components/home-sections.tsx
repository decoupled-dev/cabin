"use client";

import Link from "next/link";
import { useEffect, useRef, useState, type ReactNode } from "react";
import { GlyphBrake, GlyphChevronRight, GlyphMinus, GlyphPlug, GlyphPlus, GlyphWarning } from "@/components/glyphs";
import { EnergyCard, Hmi, HmiSurface, NextTurnCard, type DriveState } from "@/components/hmi/hmi";
import { useScheme } from "@/components/scheme-provider";
import { LOOKS, lookById, type LookId } from "@/lib/looks";
import { DOCS_URL } from "@/lib/site";

/** A product tile: small radius, filled, no outline. Used for every screen render. */
export function Stage({ children, className = "" }: { children: ReactNode; className?: string }) {
  return <div className={`overflow-hidden rounded-xl bg-stage ${className}`}>{children}</div>;
}

/* ------------------------------------------------------------------ */
/* Hero: a composition, not a headline. The live screen cycles looks.  */
/* ------------------------------------------------------------------ */

export function HeroBento() {
  const [i, setI] = useState(0);
  const [paused, setPaused] = useState(false);
  const look = LOOKS[i];

  useEffect(() => {
    if (paused) return;
    const id = window.setTimeout(() => setI((n) => (n + 1) % LOOKS.length), 6000);
    return () => window.clearTimeout(id);
  }, [i, paused]);

  const go = (n: number) => {
    setPaused(true);
    setI((n + LOOKS.length) % LOOKS.length);
  };

  return (
    <section className="p-2">
      <div className="grid gap-2 xl:grid-cols-12">
        <Stage className="xl:col-span-12">
          <div onPointerDown={() => setPaused(true)}>
            <Hmi look={look.id} className="!rounded-none" />
          </div>
          <div className="flex h-14 items-center gap-4 px-5">
            <p className="min-w-0 flex-1 truncate text-caption text-ink-3" aria-live="polite">
              <span className="font-semibold text-ink">{look.name}</span>
              <span className="mx-2">·</span>
              {look.fits}
            </p>
            <div className="hidden items-center gap-2 sm:flex" role="tablist" aria-label="Looks">
              {LOOKS.map((l, n) => (
                <button
                  key={l.id}
                  type="button"
                  role="tab"
                  aria-selected={n === i}
                  aria-label={l.name}
                  onClick={() => go(n)}
                  className="grid h-6 place-items-center"
                >
                  <span
                    className={`block h-1.5 rounded-full transition-all duration-500 ease-cabin ${
                      n === i ? "w-7 bg-ink" : "w-1.5 bg-ink-3"
                    }`}
                  />
                </button>
              ))}
            </div>
            <div className="flex flex-1 justify-end gap-2">
              <RoundButton label="Previous look" onClick={() => go(i - 1)} flip />
              <RoundButton label="Next look" onClick={() => go(i + 1)} />
            </div>
          </div>
        </Stage>

        <div className="flex flex-col justify-start px-4 pb-6 pt-14 sm:px-6 xl:col-span-5 xl:pt-8">
          <h1 className="max-w-[15ch] text-[clamp(2.75rem,4.4vw,4.5rem)] font-medium leading-[0.98] tracking-[-0.04em]">The design language for Android Automotive</h1>
          <p className="mt-6 max-w-[40ch] text-lead text-ink-2">
            Open source. Six looks over one set of tokens, driving rules built into every control, Compose and
            Views from the same source.
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <Link href="/looks" className="btn-primary">
              Explore the looks
            </Link>
            <a href={DOCS_URL} className="btn-secondary">
              Read the docs
            </a>
          </div>
        </div>

        <div className="grid gap-2 sm:grid-cols-3 xl:col-span-7">
          <DetailTile look="mono" caption="Climate zone">
            <MonoTemp />
          </DetailTile>
          <DetailTile look="glass" caption="Next turn">
            <div style={{ zoom: 0.66 }}>
              <NextTurnCard />
            </div>
          </DetailTile>
          <DetailTile look="warm" caption="Energy, charging">
            <div style={{ zoom: 0.58, width: 560 }}>
              <EnergyCard charging />
            </div>
          </DetailTile>
        </div>
      </div>
    </section>
  );
}

function RoundButton({ label, onClick, flip }: { label: string; onClick: () => void; flip?: boolean }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={label}
      className="grid size-9 place-items-center rounded-full text-ink-2 ring-1 ring-inset ring-line-strong transition-colors hover:text-ink"
    >
      <GlyphChevronRight className={`size-4 ${flip ? "rotate-180" : ""}`} />
    </button>
  );
}

function DetailTile({ look, caption, children }: { look: LookId; caption: string; children: ReactNode }) {
  return (
    <figure className="flex flex-col">
      <HmiSurface
        look={look}
        className="flex h-[240px] items-center justify-center overflow-hidden !rounded-xl xl:h-[300px]"
      >
        {children}
      </HmiSurface>
      <figcaption className="px-1 pt-3 text-caption text-ink-3">
        <span className="font-semibold text-ink">{lookById(look).name}</span> · {caption}
      </figcaption>
    </figure>
  );
}

function MonoTemp() {
  const [t, setT] = useState(21.5);
  return (
    <div className="flex flex-col items-center gap-3" style={{ zoom: 0.56 }}>
      <span className="h-num-hero">{t.toFixed(1)}°</span>
      <div className="flex gap-3">
        <button type="button" className="h-btn h-btn-tonal" style={{ width: 120 }} onClick={() => setT((v) => Math.max(16, v - 0.5))} aria-label="Cooler">
          <GlyphMinus className="h-ico" />
        </button>
        <button type="button" className="h-btn h-btn-tonal" style={{ width: 120 }} onClick={() => setT((v) => Math.min(28, v + 0.5))} aria-label="Warmer">
          <GlyphPlus className="h-ico" />
        </button>
      </div>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Configurator: looks as paint and trim, on an inverted band          */
/* ------------------------------------------------------------------ */

export function Configurator() {
  const { scheme } = useScheme();
  const band = scheme === "night" ? "day" : "night";
  const [id, setId] = useState<LookId>("warm");
  const look = lookById(id);
  const probe = useRef<HTMLSpanElement>(null);
  const [spec, setSpec] = useState({ radius: "", weight: "" });

  useEffect(() => {
    if (!probe.current) return;
    const cs = getComputedStyle(probe.current);
    setSpec({
      radius: cs.getPropertyValue("--cabin-look-radius-large").trim(),
      weight: cs.getPropertyValue("--cabin-look-display-weight").trim(),
    });
  }, [id, band]);

  const ink = "var(--cabin-look-on-surface)";
  const muted = "var(--cabin-look-on-surface-muted)";

  return (
    <section
      id="looks"
      data-cabin-look="quiet"
      data-cabin-scheme={band}
      className="mx-2 mt-32 overflow-hidden rounded-xl pb-24 pt-16"
      style={{ background: "var(--cabin-look-background)", color: ink }}
    >
      <span ref={probe} data-cabin-look={id} data-cabin-scheme={band} hidden />
      <div className="flex flex-col gap-3 px-6 sm:px-10 md:flex-row md:items-baseline md:justify-between">
        <h2 className="text-headline">Six looks, one set of tokens</h2>
        <p className="max-w-[44ch] text-caption" style={{ color: muted }}>
          Pick a look the way you&apos;d pick a trim. Every screen follows; the structure, the touch targets and
          the safety colors don&apos;t move.
        </p>
      </div>

      <div
        aria-hidden
        className="pointer-events-none mt-6 select-none whitespace-nowrap text-center text-[21vw] font-semibold leading-[0.8] tracking-[-0.06em] lg:text-[17vw]"
        style={{ color: `color-mix(in oklab, ${ink} 7%, transparent)` }}
      >
        {look.name}
      </div>
      <div className="relative mx-auto -mt-[9vw] w-[86%] max-w-[1400px] lg:-mt-[7.5vw]">
        <Hmi look={id} scheme={band} screen="media" />
      </div>

      <div className="mt-12 flex flex-wrap justify-center gap-x-7 gap-y-5 px-4" role="radiogroup" aria-label="Look">
        {LOOKS.map((l) => {
          const on = l.id === id;
          return (
            <button key={l.id} type="button" role="radio" aria-checked={on} onClick={() => setId(l.id)} className="flex flex-col items-center gap-2.5">
              <span className="rounded-full p-[3px] transition-shadow duration-300" style={{ boxShadow: on ? `0 0 0 2px ${ink}` : "none" }}>
                <span
                  data-cabin-look={l.id}
                  data-cabin-scheme="night"
                  className="grid size-12 place-items-center rounded-full"
                  style={{ background: "var(--cabin-look-background)", boxShadow: "inset 0 0 0 1px var(--cabin-look-outline)" }}
                >
                  <span className="size-4 rounded-full" style={{ background: "var(--cabin-look-primary)" }} />
                </span>
              </span>
              <span className="text-[0.8125rem] font-semibold" style={{ color: on ? ink : muted }}>
                {l.name}
              </span>
            </button>
          );
        })}
      </div>

      <dl className="mx-auto mt-14 grid max-w-[1000px] grid-cols-2 gap-y-10 px-6 text-center md:grid-cols-4">
        <Spec value={look.typeface.split(" + ")[0]} label="Typeface" muted={muted} />
        <Spec value={spec.radius} label="Corner radius" muted={muted} />
        <Spec value={spec.weight} label="Display weight" muted={muted} />
        <Spec value="76 dp" label="Touch target, every look" muted={muted} />
      </dl>

      <div className="mt-12 flex flex-wrap justify-center gap-3">
        <Link
          href={`/looks?look=${id}`}
          className="inline-flex h-12 items-center rounded-full px-7 text-[0.9375rem] font-semibold"
          style={{ background: ink, color: "var(--cabin-look-background)" }}
        >
          See {look.name} up close
        </Link>
      </div>
    </section>
  );
}

function Spec({ value, label, muted }: { value: string; label: string; muted: string }) {
  return (
    <div className="flex flex-col-reverse gap-1">
      <dt className="text-caption" style={{ color: muted }}>
        {label}
      </dt>
      <dd className="whitespace-nowrap text-[clamp(1.375rem,2vw,2rem)] font-medium tracking-[-0.03em]">{value}</dd>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Safety: a P / D selector drives the Restriction Engine demo         */
/* ------------------------------------------------------------------ */

export function SafetyGear() {
  const [drive, setDrive] = useState<DriveState>("moving");
  return (
    <section id="safety" className="container-site mt-36">
      <div className="flex flex-col gap-6 md:flex-row md:items-end md:justify-between">
        <h2 className="max-w-[16ch] text-display">The rules come from the car</h2>
        <p className="max-w-[46ch] text-lead text-ink-2">
          Controls don&apos;t decide what&apos;s allowed. They declare an interaction and ask the Restriction
          Engine, which reads the car&apos;s UX restrictions. Shift into drive and watch the queue step back.
        </p>
      </div>
      <div className="mt-12 grid gap-2 md:grid-cols-[132px_1fr]">
        <div className="flex flex-row items-center gap-5 rounded-xl bg-surface p-3 md:flex-col md:justify-center md:gap-6">
          <div role="radiogroup" aria-label="Gear" className="flex gap-1.5 md:flex-col">
            {(
              [
                { v: "parked", k: "P", label: "Park" },
                { v: "moving", k: "D", label: "Drive" },
              ] as const
            ).map((g) => (
              <button
                key={g.v}
                type="button"
                role="radio"
                aria-checked={drive === g.v}
                aria-label={g.label}
                onClick={() => setDrive(g.v)}
                className={`grid size-[76px] place-items-center rounded-xl text-[2rem] font-semibold transition-colors duration-300 ease-cabin ${
                  drive === g.v ? "bg-ink text-bg" : "text-ink-3 hover:text-ink"
                }`}
              >
                {g.k}
              </button>
            ))}
          </div>
          <p className="text-caption text-ink-3 md:text-center" aria-live="polite">
            {drive === "moving" ? "Drive" : "Park"}
          </p>
        </div>
        <Stage>
          <Hmi look="quiet" screen="media" drive={drive} label={`Media screen in ${drive === "moving" ? "drive" : "park"}`} />
        </Stage>
      </div>

      <dl className="mt-16 grid gap-px overflow-hidden rounded-xl bg-line md:grid-cols-3">
        <Rule term="Allowed while driving" names="Glance · MediaTransport · HvacQuick · VehicleQuick">
          Playback, single-tap climate and vehicle controls. Defrost is never blocked.
        </Rule>
        <Rule term="Blocked while driving" names="OpenKeyboard · FilterOrSort · OpenComplexApp">
          Keyboards, browsing and sorting long lists, opening complex apps.
        </Rule>
        <Rule term="When the state is unknown" names="treatUnknownAs = Restricted">
          No speed and no gear means restricted, never parked. The engine fails closed.
        </Rule>
      </dl>
    </section>
  );
}

function Rule({ term, names, children }: { term: string; names: string; children: ReactNode }) {
  return (
    <div className="bg-bg p-7">
      <dt className="text-title">{term}</dt>
      <dd className="mt-2 text-small text-ink-2">{children}</dd>
      <dd className="mt-5 font-mono text-[0.75rem] text-ink-3">{names}</dd>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Locked safety tier                                                    */
/* ------------------------------------------------------------------ */

const SAFETY_SAMPLES = [
  { tone: "warning", label: "Tire pressure low", Icon: GlyphWarning },
  { tone: "error", label: "Brake system fault", Icon: GlyphBrake },
  { tone: "charging", label: "Charging · 78%", Icon: GlyphPlug },
] as const;

export function LockedSafety() {
  const { scheme } = useScheme();
  return (
    <section className="container-site mt-36">
      <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
        <h2 className="max-w-[18ch] text-display">Warnings never take the brand color</h2>
        <p className="max-w-[40ch] text-caption text-ink-3">
          Warning, error and charging are one shared tier, contrast-checked at generation. A look that tries to
          redefine them fails the build.
        </p>
      </div>
      <div className="mt-12 grid gap-2 sm:grid-cols-2 lg:grid-cols-3 2xl:grid-cols-6">
        {LOOKS.map((l) => (
          <div
            key={l.id}
            data-cabin-look={l.id}
            data-cabin-scheme={scheme}
            className="flex flex-col gap-2.5 rounded-xl p-4"
            style={{
              background: "var(--cabin-look-background)",
              color: "var(--cabin-look-on-surface)",
              fontFamily: "var(--f-ui), system-ui, sans-serif",
              boxShadow: "inset 0 0 0 1px var(--site-line)",
            }}
          >
            <span className="mb-1 text-[0.8125rem] font-semibold" style={{ color: "var(--cabin-look-on-surface-muted)" }}>
              {l.name}
            </span>
            {SAFETY_SAMPLES.map(({ tone, label, Icon }) => (
              <span
                key={tone}
                className="flex items-center gap-2.5 px-3 py-2.5 text-[0.8125rem] font-semibold"
                style={{
                  background: `var(--cabin-safety-${tone}-container)`,
                  color: `var(--cabin-safety-${tone})`,
                  borderRadius: "var(--cabin-look-radius-medium)",
                }}
              >
                <Icon className="size-[18px] shrink-0" />
                {label}
              </span>
            ))}
          </div>
        ))}
      </div>
    </section>
  );
}
