"use client";

import { useState } from "react";
import {
  GlyphArrowUp,
  GlyphCallEnd,
  GlyphClose,
  GlyphLock,
  GlyphPhone,
  GlyphTurnRight,
} from "@/components/glyphs";

/*
 * Web renderings of kit components outside the reference screens. Each one
 * mirrors its Compose source (named in the comment) and uses look and safety
 * variables only, like the rest of the HMI renderer.
 */

// cabin-gauges CabinGaugeKit.kt: StartAngle 150°, SweepAngle 240°, round value cap.
const START = 150;
const SWEEP = 240;

function arc(cx: number, cy: number, r: number, from: number, sweep: number) {
  const rad = (d: number) => (d * Math.PI) / 180;
  const a = rad(from);
  const b = rad(from + sweep);
  const large = Math.abs(sweep) > 180 ? 1 : 0;
  const dir = sweep >= 0 ? 1 : 0;
  return `M ${cx + r * Math.cos(a)} ${cy + r * Math.sin(a)} A ${r} ${r} 0 ${large} ${dir} ${cx + r * Math.cos(b)} ${cy + r * Math.sin(b)}`;
}

/** CabinArcGauge / CabinPowerMeter: track, optional bands, value arc, numeral in the middle. */
function ArcGauge({
  min,
  max,
  value,
  text,
  label,
  warningFrom,
  fromZero,
}: {
  min: number;
  max: number;
  value: number;
  text: string;
  label: string;
  warningFrom?: number;
  fromZero?: boolean;
}) {
  const size = 260;
  const stroke = 16;
  const r = (size - stroke) / 2;
  const c = size / 2;
  const f = (v: number) => (v - min) / (max - min);
  const zero = fromZero ? f(0) : 0;
  const at = f(value);
  const regen = fromZero && value < 0;
  return (
    <div className="d-gauge" style={{ width: size, height: size }} role="img" aria-label={`${label}: ${text}`}>
      <svg viewBox={`0 0 ${size} ${size}`} width={size} height={size} aria-hidden>
        <path d={arc(c, c, r, START, SWEEP)} className="d-gauge-track" strokeWidth={stroke} fill="none" />
        {warningFrom !== undefined ? (
          <path
            d={arc(c, c, r, START + SWEEP * f(warningFrom), SWEEP * (1 - f(warningFrom)))}
            className="d-gauge-band"
            strokeWidth={stroke}
            fill="none"
          />
        ) : null}
        <path
          d={arc(c, c, r, START + SWEEP * Math.min(zero, at), SWEEP * Math.abs(at - zero))}
          className={regen ? "d-gauge-regen" : "d-gauge-value"}
          strokeWidth={stroke}
          strokeLinecap={fromZero ? "butt" : "round"}
          fill="none"
        />
      </svg>
      <div className="d-gauge-center">
        <span className="h-num-md">{text}</span>
        <span className="h-label h-variant">{label}</span>
      </div>
    </div>
  );
}

/** Cluster: CabinArcGauge, CabinPowerMeter, CabinGearIndicator. */
export function ClusterSpecimen() {
  const gears = ["P", "R", "N", "D"];
  return (
    <div className="flex flex-col items-center gap-6">
      <div className="flex flex-wrap items-center justify-center gap-10">
        <ArcGauge min={0} max={200} value={88} text="88" label="km/h" warningFrom={160} />
        <ArcGauge min={-60} max={150} value={-24} text="−24 kW" label="Regen" fromZero />
      </div>
      <div className="flex items-center gap-6" role="img" aria-label="Gear: Drive">
        {gears.map((g) => (
          <span key={g} className={g === "D" ? "h-num-md" : "h-title-sm h-muted"}>
            {g}
          </span>
        ))}
      </div>
    </div>
  );
}

/** Navigation chrome: CabinLaneGuidance, CabinSpeedLimitBadge (ring, normal and exceeded). */
export function NavChromeSpecimen() {
  const lanes = [
    { dirs: ["up"], on: false },
    { dirs: ["up"], on: false },
    { dirs: ["up", "right"], on: true },
    { dirs: ["right"], on: true },
  ];
  return (
    <div className="flex flex-wrap items-center justify-center gap-10">
      <div className="d-lanes" role="img" aria-label="Use lanes 3, 4 of 4">
        {lanes.map((lane, i) => (
          <span key={i} className={`d-lane ${lane.on ? "d-lane-on" : ""}`}>
            {lane.dirs.map((d) =>
              d === "up" ? <GlyphArrowUp key={d} className="d-lane-ico" /> : <GlyphTurnRight key={d} className="d-lane-ico" />,
            )}
          </span>
        ))}
      </div>
      <span className="d-limit" role="img" aria-label="Speed limit 60 km/h">
        <span className="h-title-sm">60</span>
      </span>
      <span className="d-limit d-limit-over" role="img" aria-label="Speed limit 60 km/h, exceeded">
        <span className="h-title-sm">60</span>
      </span>
    </div>
  );
}

/** Communications: CabinIncomingCallAlert. */
export function CallSpecimen() {
  return (
    <div className="h-panel d-card d-fit flex items-center gap-6" style={{ width: "100%", maxWidth: 640 }}>
      <span className="d-badge">
        <GlyphPhone className="h-ico" />
      </span>
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <span className="h-title-sm k-ellipsis">Alex Rivera</span>
        <span className="h-body h-variant">Incoming call</span>
      </div>
      <button type="button" className="h-btn d-decline" aria-label="Decline">
        <GlyphCallEnd className="h-ico" />
      </button>
      <button type="button" className="h-btn h-btn-primary" aria-label="Answer">
        <GlyphPhone className="h-ico" />
      </button>
    </div>
  );
}

/** Voice: CabinAssistantSurface with CabinListeningIndicator, then CabinSuggestionChips. */
export function VoiceSpecimen() {
  const bars = [0.35, 0.6, 0.95, 0.7, 0.45, 0.8, 0.5];
  return (
    <div className="d-fit flex flex-col gap-6" style={{ width: "100%", maxWidth: 680 }}>
      <div className="h-panel d-card flex flex-col gap-4">
        <div className="flex items-center">
          <span className="d-listen" role="img" aria-label="Listening">
            {bars.map((h, i) => (
              <span key={i} style={{ height: `${h * 100}%` }} />
            ))}
          </span>
          <span className="flex-1" />
          <button type="button" className="h-btn" aria-label="Close assistant">
            <GlyphClose className="h-ico" />
          </button>
        </div>
        <span className="h-body h-variant">Find a fast charger on my route</span>
        <span className="h-title-sm">Two chargers ahead. The nearest is 9 km away.</span>
      </div>
      <div className="flex flex-col gap-2">
        <span className="h-label h-variant">You can say</span>
        <div className="flex flex-wrap gap-3">
          {["Navigate there", "Call Alex", "Play my mix"].map((p) => (
            <button key={p} type="button" className="h-btn h-btn-tonal k-btn">
              {p}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

/** Vehicle controls: CabinDoorLockControl (toggle) and CabinDriveModeSelector (segmented). */
export function VehicleSpecimen() {
  const [locked, setLocked] = useState(true);
  const [mode, setMode] = useState("comfort");
  const modes = [
    { id: "eco", label: "Eco" },
    { id: "comfort", label: "Comfort" },
    { id: "sport", label: "Sport" },
  ];
  return (
    <div className="flex flex-col items-start gap-6">
      <button
        type="button"
        className={`h-btn h-btn-tonal k-btn ${locked ? "h-on" : ""}`}
        aria-pressed={locked}
        aria-label="Door locks"
        onClick={() => setLocked((v) => !v)}
      >
        <GlyphLock className="h-ico" />
        {locked ? "Locked" : "Unlocked"}
      </button>
      <div className="k-track" role="radiogroup" aria-label="Drive mode">
        {modes.map((m) => (
          <button
            key={m.id}
            type="button"
            role="radio"
            aria-checked={mode === m.id}
            className={`h-btn k-seg ${mode === m.id ? "h-on" : ""}`}
            onClick={() => setMode(m.id)}
          >
            {m.label}
          </button>
        ))}
      </div>
    </div>
  );
}

/** Vehicle status: CabinTirePressureCard, one tire low (warning role, "Low" label). */
export function TireSpecimen() {
  const tires = [
    { name: "Front left", value: "240" },
    { name: "Front right", value: "238" },
    { name: "Rear left", value: "251" },
    { name: "Rear right", value: "196", low: true },
  ];
  return (
    <div className="h-panel d-card flex flex-col gap-5" style={{ width: "100%", maxWidth: 560 }}>
      <span className="h-title-sm">Tire pressure</span>
      <div className="grid grid-cols-2 gap-x-8 gap-y-5">
        {tires.map((t) => (
          <div key={t.name} className="flex flex-col">
            <span className="h-label h-variant">{t.name}</span>
            <span className="flex items-baseline gap-2">
              <span className={`h-num-md ${t.low ? "h-warning" : ""}`}>{t.value}</span>
              <span className="h-body h-variant">kPa</span>
            </span>
            {t.low ? <span className="h-label h-warning">Low</span> : null}
          </div>
        ))}
      </div>
    </div>
  );
}

/** Energy: CabinRangeDisplay (normal and low) and CabinChargeLimitControl. */
export function EnergySpecimen() {
  const [limit, setLimit] = useState(80);
  return (
    <div className="flex flex-col items-start gap-6">
      <div className="flex flex-col gap-2">
        <span className="h-title-sm">78% · 412 km</span>
        <span className="h-title-sm h-warning">14% · 62 km</span>
      </div>
      <div className="flex flex-col gap-3">
        <span className="h-label h-variant">Charge limit</span>
        <div className="k-track" role="radiogroup" aria-label="Charge limit">
          {[70, 80, 90, 100].map((p) => (
            <button
              key={p}
              type="button"
              role="radio"
              aria-checked={limit === p}
              className={`h-btn k-seg ${limit === p ? "h-on" : ""}`}
              onClick={() => setLimit(p)}
            >
              {p}%
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

/** Driver assistance: CabinAdasStatusChip in each state (adasColors in CabinAdasKit.kt). */
export function AdasSpecimen() {
  const chips: { label: string; state: string; kind: string }[] = [
    { label: "Lane keeping", state: "Active", kind: "active" },
    { label: "Adaptive cruise", state: "Ready", kind: "enabled" },
    { label: "Blind spot", state: "Off", kind: "off" },
    { label: "Lane keeping", state: "Override", kind: "override" },
  ];
  return (
    <div className="grid grid-cols-2 gap-4">
      {chips.map((c) => (
        <span key={c.label + c.kind} className={`d-adas d-adas-${c.kind}`}>
          <span className="h-label">{c.label}</span>
          <span className="h-body">{c.state}</span>
        </span>
      ))}
    </div>
  );
}

/** System chrome: CabinHeadsUpNotification (a CabinNotificationCard capped at two buttons). */
export function HeadsUpSpecimen() {
  return (
    <div className="h-panel d-card d-fit flex flex-col gap-4" style={{ width: "100%", maxWidth: 640 }}>
      <div className="flex items-start">
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <span className="h-label h-muted">Calendar</span>
          <span className="h-title-sm k-ellipsis">Design review in 15 minutes</span>
          <span className="h-body h-variant">Studio 2 · 14:00</span>
        </div>
        <button type="button" className="h-btn" aria-label="Dismiss notification">
          <GlyphClose className="h-ico" />
        </button>
      </div>
      <div className="flex gap-4">
        <button type="button" className="h-btn h-btn-tonal k-btn flex-1">Navigate</button>
        <button type="button" className="h-btn h-btn-tonal k-btn flex-1">Snooze</button>
      </div>
    </div>
  );
}
