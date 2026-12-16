"use client";

import { useState, type ReactNode } from "react";
import { LookPicker } from "@/components/controls";
import { GlyphDefrost, GlyphList, GlyphNavigate, GlyphSnow } from "@/components/glyphs";
import {
  Dock,
  EnergyCard,
  Hmi,
  HmiSurface,
  LevelDots,
  NextTurnCard,
  NowPlayingCard,
  QuickTile,
  RestrictedHint,
  SeatButton,
  StatusRow,
  ZoneTemp,
  useSpecimenMedia,
  type EnergySignal,
  type HmiScreen,
} from "@/components/hmi/hmi";
import {
  AdasSpecimen,
  CallSpecimen,
  ClusterSpecimen,
  EnergySpecimen,
  HeadsUpSpecimen,
  NavChromeSpecimen,
  TireSpecimen,
  VehicleSpecimen,
  VoiceSpecimen,
} from "@/components/domain-specimens";
import { DEFAULT_LOOK, lookById, type LookId } from "@/lib/looks";

export function KitGallery() {
  const [look, setLook] = useState<LookId>(DEFAULT_LOOK);

  return (
    <>
      <div className="sticky top-16 z-40 mt-12 border-y border-line bg-[var(--site-header)] backdrop-blur-md">
        <div className="container-site flex flex-col gap-3 py-3 md:flex-row md:items-center md:justify-between">
          <LookPicker value={look} onChange={setLook} size="sm" />
          <span className="hidden text-small text-ink-3 md:block">
            Every specimen below in <span className="font-semibold text-ink">{lookById(look).name}</span>
          </span>
        </div>
      </div>

      <Tier
        id="primitives"
        n="Tier 1"
        title="Primitives"
        body="Buttons, steppers, toggles and bars. Every one declares an interaction for the Restriction Engine and keeps a 76 dp touch target."
      >
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          <Specimen look={look} name="CabinButton · CabinIconButton" note="Primary, tonal and icon styles.">
            <div className="flex items-center gap-4">
              <button type="button" className="h-btn h-btn-primary" style={{ padding: "0 32px", fontWeight: 600 }}>
                <GlyphNavigate className="h-ico" />
                Go home
              </button>
              <button type="button" className="h-btn h-btn-tonal" style={{ padding: "0 28px", fontWeight: 600 }}>
                <GlyphList className="h-ico" />
                Browse
              </button>
            </div>
          </Specimen>
          <Specimen look={look} name="CabinZoneTemperature" note="Half-degree steps, clamped to the car's range.">
            <TempSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinSeatHeatButton · CabinLevelDots" note="Cycles off, 1, 2, 3 in one tap.">
            <SeatSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinClimateModeToggle" note="On state follows the look: tonal, underline, solid or inverted.">
            <ToggleSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinFanSelector" note="Auto plus five levels, single tap each.">
            <FanSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinProgressBar" note="Neutral, charging and low use the locked safety roles.">
            <div className="flex w-full max-w-[420px] flex-col gap-5">
              <div className="h-bar h-bar-thick"><div className="h-bar-fill h-fill-neutral" style={{ width: "64%" }} /></div>
              <div className="h-bar h-bar-thick"><div className="h-bar-fill h-fill-charging" style={{ width: "78%" }} /></div>
              <div className="h-bar h-bar-thick"><div className="h-bar-fill h-fill-warning" style={{ width: "12%" }} /></div>
            </div>
          </Specimen>
        </div>
      </Tier>

      <Tier
        id="cards"
        n="Tier 2"
        title="Cards"
        body="Composed from primitives, fed by honest signals. A stale reading says so, a missing one shows a dash, a fault is never dressed up as a number."
      >
        <div className="grid gap-4 lg:grid-cols-2">
          <Specimen look={look} name="CabinNowPlayingCard" note="Artwork, track, progress and transport. Transport stays allowed while driving." tall>
            <NowPlayingSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinEnergyCard × Signal" note="Live, stale, unavailable and fault, as cabinSignalText formats them." tall>
            <div className="grid w-full grid-cols-2 gap-5">
              {(["value", "stale", "unavailable", "fault"] as EnergySignal[]).map((s) => (
                <div key={s} className="flex flex-col gap-3">
                  <span className="h-label h-muted">{SIGNAL_LABEL[s]}</span>
                  <EnergyCard signal={s} charging={s === "value"} />
                </div>
              ))}
            </div>
          </Specimen>
          <Specimen look={look} name="CabinNextTurnCard · CabinEtaChip" note="One maneuver, one distance, one instruction.">
            <div className="flex flex-col items-start gap-4" style={{ zoom: 0.8 }}>
              <NextTurnCard />
              <div className="h-eta" style={{ position: "static" }}>
                <span className="h-title-sm">18 min</span>
                <span className="h-body h-variant">14.2 km · 10:58</span>
              </div>
            </div>
          </Specimen>
          <Specimen look={look} name="CabinQuickControlTile" note="Lock, defrost, lights, drive mode. VehicleQuick and HvacQuick: allowed in every state.">
            <QuickSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinStatusRow" note="Time, outside temperature, connectivity, profile." >
            <div className="w-full overflow-hidden" style={{ zoom: 0.7 }}>
              <StatusRow />
            </div>
          </Specimen>
          <Specimen look={look} name="CabinDock · CabinRestrictedHint" note="Five destinations; the hint replaces what driving blocks." >
            <div className="flex flex-col items-center gap-6" style={{ zoom: 0.7 }}>
              <Dock />
              <div style={{ width: 640 }}>
                <RestrictedHint />
              </div>
            </div>
          </Specimen>
        </div>
      </Tier>

      <Tier
        id="domains"
        n="By domain"
        title="Beyond the home screen."
        body="Cluster, navigation, calls, voice, vehicle, energy, driver assistance and system chrome. Each is drawn from its Compose source with the same sample states; the index below lists the rest."
      >
        <div className="grid gap-4 lg:grid-cols-2">
          <Specimen look={look} name="CabinArcGauge · CabinPowerMeter · CabinGearIndicator" note="cabin-gauges. Warning band past 160; regen draws in the charging role." tall>
            <ClusterSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinHeadsUpNotification" note="System chrome. Two buttons at most; message text hides while driving.">
            <HeadsUpSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinIncomingCallAlert" note="Decline in the error role, answer in primary. NavigateSimple.">
            <CallSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinAssistantSurface · CabinSuggestionChips" note="Transcript, then the answer. Chip count follows the Restriction Engine's item limit.">
            <VoiceSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinLaneGuidance · CabinSpeedLimitBadge" note="Recommended lanes in primary. The ring doubles when the limit is exceeded.">
            <NavChromeSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinAdasStatusChip" note="Active, ready, off and driver override. Glance only.">
            <AdasSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinDoorLockControl · CabinDriveModeSelector" note="VehicleQuick: one tap, allowed while driving.">
            <VehicleSpecimen />
          </Specimen>
          <Specimen look={look} name="CabinRangeDisplay · CabinChargeLimitControl" note="Range turns to the warning role at the low threshold. Charge limit is VehicleAdjust.">
            <EnergySpecimen />
          </Specimen>
          <Specimen look={look} name="CabinTirePressureCard" note="A low tire uses the warning role and says Low; color is never the only cue.">
            <TireSpecimen />
          </Specimen>
        </div>
      </Tier>

      <Tier
        id="screens"
        n="Tier 3"
        title="Reference screens"
        body="Home, Media and Climate in the opt-in cabin-screens module. For apps only; never a SystemUI dependency."
      >
        <div className="grid gap-x-4 gap-y-10 lg:grid-cols-3">
          {SCREENS.map((s) => (
            <figure key={s.id}>
              <div className="rounded-[18px] bg-stage p-1.5 ring-1 ring-inset ring-line">
                <Hmi look={look} screen={s.id} interactive={false} className="!rounded-[13px]" />
              </div>
              <figcaption className="mt-4">
                <span className="font-mono text-[0.8125rem] text-ink">{s.name}</span>
                <span className="mt-1 block text-small text-ink-3">{s.note}</span>
              </figcaption>
            </figure>
          ))}
        </div>
      </Tier>
    </>
  );
}

const SIGNAL_LABEL: Record<EnergySignal, string> = {
  value: "Live · charging",
  stale: "Stale",
  unavailable: "Unavailable",
  fault: "Fault",
};

const SCREENS: { id: HmiScreen; name: string; note: string }[] = [
  { id: "home", name: "CabinHomeSplitScreen", note: "Map, now playing, battery and quick controls." },
  { id: "media", name: "CabinMediaScreen", note: "Art-led player with a queue that steps back while driving." },
  { id: "climate", name: "CabinClimateScreen", note: "Two zones, fan, modes and seats on one panel." },
];

function Tier({ id, n, title, body, children }: { id: string; n: string; title: string; body: string; children: ReactNode }) {
  return (
    <section id={id} className="container-site mt-24 scroll-mt-36 md:mt-32">
      <div className="mb-10 grid gap-6 lg:grid-cols-12 lg:items-end">
        <div className="lg:col-span-6">
          <p className="eyebrow">{n}</p>
          <h2 className="mt-4 text-display">{title}</h2>
        </div>
        <p className="text-lead text-ink-2 lg:col-span-6 lg:pb-2">{body}</p>
      </div>
      {children}
    </section>
  );
}

function Specimen({
  look,
  name,
  note,
  children,
  tall,
}: {
  look: LookId;
  name: string;
  note: string;
  children: ReactNode;
  tall?: boolean;
}) {
  return (
    <figure className="flex flex-col overflow-hidden rounded-3xl border border-line-strong">
      <HmiSurface
        look={look}
        className={`flex flex-1 items-center justify-center p-8 ${tall ? "min-h-[460px]" : "min-h-[240px]"}`}
        style={{ borderRadius: 0 }}
      >
        <div style={{ zoom: 0.72 }} className="flex w-full items-center justify-center">
          {children}
        </div>
      </HmiSurface>
      <figcaption className="border-t border-line-strong bg-bg px-6 py-4">
        <span className="font-mono text-[0.8125rem] text-ink">{name}</span>
        <span className="mt-1 block text-small text-ink-3">{note}</span>
      </figcaption>
    </figure>
  );
}

function TempSpecimen() {
  const [t, setT] = useState(21.5);
  return <ZoneTemp value={t} onStep={(d) => setT((v) => Math.min(28, Math.max(16, v + d)))} label="Driver" />;
}

function SeatSpecimen() {
  const [a, setA] = useState(2);
  const [b, setB] = useState(0);
  return (
    <div className="flex items-center gap-4">
      <SeatButton level={a} onClick={() => setA((v) => (v + 1) % 4)} label="Driver seat heat" />
      <SeatButton level={b} onClick={() => setB((v) => (v + 1) % 4)} label="Passenger seat heat" />
      <span style={{ color: "var(--on-muted)" }}>
        <LevelDots level={a} max={3} />
      </span>
    </div>
  );
}

function ToggleSpecimen() {
  const [ac, setAc] = useState(true);
  const [def, setDef] = useState(false);
  return (
    <div className="h-mode-row" style={{ width: 460 }}>
      <button type="button" className={`h-mode ${ac ? "h-on" : ""}`} aria-pressed={ac} onClick={() => setAc(!ac)}>
        <GlyphSnow className="h-ico" />
        <span>A/C</span>
      </button>
      <button type="button" className={`h-mode ${def ? "h-on" : ""}`} aria-pressed={def} onClick={() => setDef(!def)}>
        <GlyphDefrost className="h-ico" />
        <span>Defrost</span>
      </button>
    </div>
  );
}

function FanSpecimen() {
  const [fan, setFan] = useState<number | "auto">(3);
  return (
    <div className="h-fan-selector" role="radiogroup" aria-label="Fan level" style={{ width: 560 }}>
      <button type="button" role="radio" aria-checked={fan === "auto"} className={`h-fan-seg ${fan === "auto" ? "h-on" : ""}`} onClick={() => setFan("auto")}>
        Auto
      </button>
      {[1, 2, 3, 4, 5].map((n) => (
        <button
          key={n}
          type="button"
          role="radio"
          aria-checked={fan === n}
          className={`h-fan-seg ${fan !== "auto" && fan >= n ? "h-on" : ""}`}
          onClick={() => setFan(n)}
        >
          {n}
        </button>
      ))}
    </div>
  );
}

function NowPlayingSpecimen() {
  const media = useSpecimenMedia();
  return (
    <NowPlayingCard media={media} style={{ width: 440, height: 560 }} />
  );
}

function QuickSpecimen() {
  const [s, setS] = useState({ lock: true, defrost: false, lights: true, mode: false });
  const flip = (k: keyof typeof s) => setS((v) => ({ ...v, [k]: !v[k] }));
  return (
    <div className="grid grid-cols-2 gap-4" style={{ width: 400 }}>
      {(Object.keys(s) as (keyof typeof s)[]).map((k) => (
        <div key={k} style={{ height: 150, display: "grid" }}>
          <QuickTile kind={k} on={s[k]} onClick={() => flip(k)} />
        </div>
      ))}
    </div>
  );
}
