"use client";

import { useState, type ReactNode } from "react";
import {
  GlyphBolt,
  GlyphCheck,
  GlyphChevronRight,
  GlyphDefrost,
  GlyphFault,
  GlyphInfo,
  GlyphLock,
  GlyphSettings,
  GlyphWarning,
} from "@/components/cabin-glyphs";
import { DemoRail, DemoStage } from "@/components/demo-stage";
import { SegmentedControl } from "@/components/segmented-control";
import {
  dispositionFor,
  quietOpacity,
  type DriveState,
  type GateDisposition,
} from "@/lib/demo-signal";

/**
 * Web analog of the compose.kit primitives: CabinBanner, CabinSectionHeader,
 * CabinSwitchRow, CabinListItem, CabinBadge, CabinChipGroup and CabinSlider,
 * assembled into one settings panel. Every control declares an interaction
 * and asks the demo Restriction Engine. Presentation only.
 */

type Tone = "info" | "warning" | "error" | "charging";
type ChargeMode = "now" | "scheduled" | "offPeak";

const TONES: Record<
  Tone,
  {
    label: string;
    title: string;
    detail: string;
    accent: string;
    glyph: (p: { className?: string }) => ReactNode;
    live?: "polite" | "assertive";
  }
> = {
  info: {
    label: "Info",
    title: "Software update ready",
    detail: "Installs when parked, about 20 minutes.",
    accent: "var(--primary)",
    glyph: GlyphInfo,
  },
  warning: {
    label: "Warning",
    title: "Tire pressure low",
    detail: "Rear left 1.9 bar. Check at the next stop.",
    accent: "var(--warning)",
    glyph: GlyphWarning,
    live: "polite",
  },
  error: {
    label: "Fault",
    title: "Rear camera unavailable",
    detail: "Use mirrors when reversing.",
    accent: "var(--error)",
    glyph: GlyphFault,
    live: "assertive",
  },
  charging: {
    label: "Charging",
    title: "Charging to 80%",
    detail: "Full in 1 h 10 min.",
    accent: "var(--charging)",
    glyph: GlyphBolt,
  },
};

const CHARGE_MODES: readonly { id: ChargeMode; label: string }[] = [
  { id: "now", label: "Now" },
  { id: "scheduled", label: "Scheduled" },
  { id: "offPeak", label: "Off-peak" },
];

const ROW_MIN = "calc(var(--cabin-size-touch-minimum) + var(--cabin-space-md))";

export function KitPrimitivesDemo() {
  const [drive, setDrive] = useState<DriveState>("parked");
  const [tone, setTone] = useState<Tone>("warning");
  const [autoLock, setAutoLock] = useState(true);
  const [rearDefrost, setRearDefrost] = useState(false);
  const [mode, setMode] = useState<ChargeMode>("scheduled");
  const [limit, setLimit] = useState(80);

  const adjust = dispositionFor(drive, "vehicleAdjust");
  const quick = dispositionFor(drive, "hvacQuick");

  return (
    <div>
      <DemoStage>
        <div
          className="flex flex-col gap-[var(--cabin-space-md)] bg-[var(--surface)] p-4 sm:p-5"
          data-testid="cabin-kit-primitives"
        >
          <Banner tone={tone} disposition={adjust} />

          <div className="grid gap-[var(--cabin-space-md)] lg:grid-cols-2">
            <div className="flex flex-col">
              <SectionHeader title="Vehicle" />
              <SwitchRow
                headline="Lock on walk-away"
                supporting="VehicleAdjust"
                checked={autoLock}
                onChange={setAutoLock}
                disposition={adjust}
                glyph={GlyphLock}
              />
              <SwitchRow
                headline="Rear defrost"
                supporting="HvacQuick · allowed in every mode"
                checked={rearDefrost}
                onChange={setRearDefrost}
                disposition={quick}
                glyph={GlyphDefrost}
              />
              <ListItem
                headline="Software"
                supporting="Version 4.2 ready"
                disposition={adjust}
                glyph={GlyphSettings}
                badge
              />
            </div>

            <div className="flex flex-col">
              <SectionHeader title="Charging" />
              <div
                className="flex flex-col justify-center gap-3 px-[var(--cabin-space-md)] py-[var(--cabin-space-sm)]"
                style={{ minHeight: ROW_MIN }}
              >
                <p className="text-status text-on-surface-variant">
                  Start charging
                </p>
                <ChipGroup
                  value={mode}
                  onChange={setMode}
                  disposition={adjust}
                />
              </div>
              <div
                className="flex flex-col justify-center gap-3 px-[var(--cabin-space-md)] py-[var(--cabin-space-sm)]"
                style={{ minHeight: ROW_MIN }}
              >
                <p className="text-status text-on-surface-variant">
                  Charge limit
                </p>
                <Slider
                  value={limit}
                  onChange={setLimit}
                  disposition={adjust}
                />
              </div>
            </div>
          </div>
        </div>
      </DemoStage>

      <div className="mt-4 grid gap-4 sm:grid-cols-2">
        <DemoRail label="Drive state">
          <SegmentedControl
            ariaLabel="Drive state"
            value={drive}
            onChange={setDrive}
            options={[
              { id: "parked", label: "Parked" },
              { id: "moving", label: "Moving" },
            ]}
          />
        </DemoRail>
        <DemoRail label="Banner tone">
          <SegmentedControl
            ariaLabel="Banner tone"
            value={tone}
            onChange={setTone}
            fill="quiet"
            options={(Object.keys(TONES) as Tone[]).map((id) => ({
              id,
              label: TONES[id].label,
            }))}
          />
        </DemoRail>
      </div>
      <p className="mt-3 text-status text-on-surface-variant">
        Moving: rows that declare VehicleAdjust dim and show a lock; Rear
        defrost stays live. Values stay readable either way. Warning, fault,
        and charging use the locked safety colors in every look.
      </p>
    </div>
  );
}

function Banner({
  tone,
  disposition,
}: {
  tone: Tone;
  disposition: GateDisposition;
}) {
  const t = TONES[tone];
  const Glyph = t.glyph;
  const allowed = disposition === "allow";
  return (
    <div
      className="flex flex-wrap items-center gap-[var(--cabin-space-md)] px-[var(--cabin-space-md)] py-3"
      style={{
        minHeight: ROW_MIN,
        borderRadius: "var(--cabin-shape-corner-lg)",
        background: `color-mix(in srgb, ${t.accent} 14%, var(--surface-high))`,
        border: `1px solid color-mix(in srgb, ${t.accent} 40%, transparent)`,
      }}
      data-testid="cabin-banner"
    >
      <div
        className="flex min-w-0 flex-1 items-center gap-[var(--cabin-space-md)]"
        role={t.live ? "status" : undefined}
        aria-live={t.live}
      >
        <span style={{ color: t.accent }} className="shrink-0">
          <Glyph className="h-6 w-6" />
        </span>
        <div className="min-w-0">
          <p className="text-label text-on-surface">
            <span className="sr-only">{t.label}: </span>
            {t.title}
          </p>
          <p className="text-status text-on-surface-variant">{t.detail}</p>
        </div>
      </div>
      <button
        type="button"
        disabled={!allowed}
        className="inline-flex min-h-[var(--cabin-size-touch-minimum)] items-center px-[var(--cabin-space-md)] text-label text-on-surface disabled:cursor-not-allowed"
        style={{
          borderRadius: "var(--cabin-shape-corner-md)",
          background: "var(--control-fill)",
          border: "1px solid var(--outline-subtle)",
          opacity: quietOpacity(disposition),
        }}
      >
        {allowed ? "Details" : "Details when parked"}
      </button>
    </div>
  );
}

function SectionHeader({ title }: { title: string }) {
  return (
    <h3 className="kicker flex min-h-[3rem] items-center px-[var(--cabin-space-md)] text-on-surface-variant">
      {title}
    </h3>
  );
}

function IconWell({
  glyph: Glyph,
  dim,
}: {
  glyph: (p: { className?: string }) => ReactNode;
  dim: boolean;
}) {
  return (
    <span
      className="inline-flex shrink-0 items-center justify-center text-on-surface"
      style={{
        width: "calc(var(--cabin-size-touch-minimum) - var(--cabin-space-lg))",
        height: "calc(var(--cabin-size-touch-minimum) - var(--cabin-space-lg))",
        borderRadius: "var(--cabin-shape-corner-md)",
        background: "var(--surface-high)",
        opacity: dim ? 0.6 : 1,
      }}
      aria-hidden
    >
      <Glyph className="h-6 w-6" />
    </span>
  );
}

function RowText({
  headline,
  supporting,
}: {
  headline: string;
  supporting: string;
}) {
  return (
    <span className="flex min-w-0 flex-1 flex-col text-left">
      <span className="truncate text-label text-on-surface">{headline}</span>
      <span className="truncate text-status text-on-surface-variant">
        {supporting}
      </span>
    </span>
  );
}

const ROW_CLASS =
  "flex w-full items-center gap-[var(--cabin-space-md)] px-[var(--cabin-space-md)] py-[var(--cabin-space-sm)] transition-colors duration-200 ease-cabin enabled:hover:bg-[var(--control-fill)] disabled:cursor-not-allowed";

function SwitchRow({
  headline,
  supporting,
  checked,
  onChange,
  disposition,
  glyph,
}: {
  headline: string;
  supporting: string;
  checked: boolean;
  onChange: (v: boolean) => void;
  disposition: GateDisposition;
  glyph: (p: { className?: string }) => ReactNode;
}) {
  const allowed = disposition === "allow";
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      disabled={!allowed}
      onClick={() => onChange(!checked)}
      className={ROW_CLASS}
      style={{
        minHeight: ROW_MIN,
        borderRadius: "var(--cabin-shape-corner-md)",
        opacity: quietOpacity(disposition),
      }}
    >
      <IconWell glyph={glyph} dim={!allowed} />
      <RowText headline={headline} supporting={supporting} />
      <span
        className="relative inline-flex h-8 w-[3.25rem] shrink-0 items-center transition-colors duration-200 ease-cabin"
        style={{
          borderRadius: "9999px",
          background: checked ? "var(--primary)" : "var(--surface-high)",
          border: checked ? "1px solid var(--primary)" : "1px solid var(--outline)",
        }}
        aria-hidden
      >
        <span
          className="absolute h-6 w-6 transition-transform duration-200 ease-cabin"
          style={{
            left: "3px",
            borderRadius: "9999px",
            background: checked ? "var(--on-primary)" : "var(--on-surface-variant)",
            transform: checked ? "translateX(1.25rem)" : "none",
          }}
        />
      </span>
    </button>
  );
}

function ListItem({
  headline,
  supporting,
  disposition,
  glyph,
  badge,
}: {
  headline: string;
  supporting: string;
  disposition: GateDisposition;
  glyph: (p: { className?: string }) => ReactNode;
  badge?: boolean;
}) {
  const allowed = disposition === "allow";
  return (
    <button
      type="button"
      disabled={!allowed}
      className={ROW_CLASS}
      style={{
        minHeight: ROW_MIN,
        borderRadius: "var(--cabin-shape-corner-md)",
        opacity: quietOpacity(disposition),
      }}
      aria-description={allowed ? undefined : "Available when parked"}
    >
      <span className="relative">
        <IconWell glyph={glyph} dim={!allowed} />
        {badge ? (
          <span
            className="absolute right-1 top-1 h-2.5 w-2.5 bg-primary"
            style={{ borderRadius: "9999px" }}
            aria-label="New"
            role="img"
          />
        ) : null}
      </span>
      <RowText headline={headline} supporting={supporting} />
      <span className="shrink-0 text-on-surface-variant" aria-hidden>
        {allowed ? (
          <GlyphChevronRight className="h-6 w-6" />
        ) : (
          <GlyphLock className="h-6 w-6" />
        )}
      </span>
    </button>
  );
}

function ChipGroup({
  value,
  onChange,
  disposition,
}: {
  value: ChargeMode;
  onChange: (v: ChargeMode) => void;
  disposition: GateDisposition;
}) {
  const allowed = disposition === "allow";
  return (
    <div
      className="flex flex-wrap gap-[var(--cabin-space-sm)]"
      role="radiogroup"
      aria-label="Start charging"
      style={{ opacity: quietOpacity(disposition) }}
    >
      {CHARGE_MODES.map((m) => {
        const selected = m.id === value;
        return (
          <button
            key={m.id}
            type="button"
            role="radio"
            aria-checked={selected}
            disabled={!allowed}
            onClick={() => onChange(m.id)}
            className="inline-flex min-h-[3.25rem] items-center gap-2 px-[var(--cabin-space-md)] text-label transition-colors duration-200 ease-cabin disabled:cursor-not-allowed"
            style={{
              borderRadius: "var(--cabin-shape-corner-md)",
              background: selected
                ? "color-mix(in srgb, var(--primary) 22%, var(--surface-high))"
                : "var(--control-fill)",
              border: selected
                ? "1px solid color-mix(in srgb, var(--primary) 55%, transparent)"
                : "1px solid var(--outline-subtle)",
              color: "var(--on-surface)",
            }}
          >
            {selected ? <GlyphCheck className="h-4 w-4" /> : null}
            {m.label}
          </button>
        );
      })}
    </div>
  );
}

function Slider({
  value,
  onChange,
  disposition,
}: {
  value: number;
  onChange: (v: number) => void;
  disposition: GateDisposition;
}) {
  const allowed = disposition === "allow";
  const fraction = (value - 50) / 50;
  return (
    <div
      className="flex items-center gap-[var(--cabin-space-md)]"
      style={{ opacity: quietOpacity(disposition) }}
    >
      <div className="relative flex h-12 flex-1 items-center">
        <span
          className="absolute inset-x-0 h-2.5 overflow-hidden"
          style={{
            borderRadius: "9999px",
            background: "var(--surface-high)",
          }}
          aria-hidden
        >
          <span
            className="block h-full"
            style={{
              width: `${fraction * 100}%`,
              background: allowed ? "var(--primary)" : "var(--on-surface-variant)",
            }}
          />
        </span>
        <input
          type="range"
          min={50}
          max={100}
          step={10}
          value={value}
          disabled={!allowed}
          onChange={(e) => onChange(Number(e.target.value))}
          aria-label="Charge limit"
          aria-valuetext={`${value}%`}
          className="cabin-range relative w-full disabled:cursor-not-allowed"
        />
      </div>
      <span className="w-14 text-right font-display text-title tabular-nums text-on-surface">
        {value}%
      </span>
    </div>
  );
}
