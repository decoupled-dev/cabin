"use client";

import {
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { Artwork, type ArtworkId } from "@/components/hmi/artwork";
import { MapArt } from "@/components/hmi/map-art";
import {
  GlyphBluetooth,
  GlyphDefrost,
  GlyphDriveMode,
  GlyphFan,
  GlyphHome,
  GlyphLights,
  GlyphLink,
  GlyphList,
  GlyphLock,
  GlyphMinus,
  GlyphMusic,
  GlyphNavigate,
  GlyphNext,
  GlyphPause,
  GlyphPhone,
  GlyphPlay,
  GlyphPlus,
  GlyphPrev,
  GlyphRearDefrost,
  GlyphRecirculate,
  GlyphSeatHeat,
  GlyphSignal,
  GlyphSnow,
  GlyphTurnRight,
} from "@/components/glyphs";
import { useScheme, type Scheme } from "@/components/scheme-provider";
import { lookById, type LookId } from "@/lib/looks";

/**
 * Browser render of the Cabin reference screens at their design size
 * (1920 × 720 dp), scaled to fit. Layout, sample data and gating mirror
 * `cabin-screens` (CabinScreenFrame, CabinHomeSplitScreen, CabinMediaScreen,
 * CabinClimateScreen) and the Restriction Engine matrix. Presentation only:
 * this is not the Compose kit running in the browser.
 */

export const HMI_WIDTH = 1920;
export const HMI_HEIGHT = 720;

export type HmiScreen = "home" | "media" | "climate";
export type DriveState = "parked" | "moving";

type Climate = {
  driver: number;
  passenger: number;
  seatDriver: number;
  seatPassenger: number;
  fan: number;
  fanAuto: boolean;
  ac: boolean;
  recirc: boolean;
  front: boolean;
  rear: boolean;
  sync: boolean;
};

const TRACK = {
  title: "Northern Lights",
  artist: "The Quiet Hours",
  source: "Phone · Bluetooth",
  duration: 245,
  art: "northern-lights" as ArtworkId,
};

const QUEUE: { title: string; artist: string; art: ArtworkId }[] = [
  { title: "Harbor Road", artist: "The Quiet Hours", art: "harbor-road" },
  { title: "Slow Coast", artist: "Mira Vale", art: "slow-coast" },
  { title: "Paper Moons", artist: "The Quiet Hours", art: "paper-moons" },
  { title: "Long Light", artist: "North Of Here", art: "long-light" },
];

const INITIAL_CLIMATE: Climate = {
  driver: 21.5,
  passenger: 22,
  seatDriver: 2,
  seatPassenger: 0,
  fan: 3,
  fanAuto: false,
  ac: true,
  recirc: false,
  front: false,
  rear: true,
  sync: false,
};

const QUICK = [
  { key: "lock", label: "Locked", icon: GlyphLock },
  { key: "defrost", label: "Defrost", icon: GlyphDefrost },
  { key: "lights", label: "Lights auto", icon: GlyphLights },
  { key: "mode", label: "Comfort", icon: GlyphDriveMode },
] as const;

type QuickKey = (typeof QUICK)[number]["key"];

const fmtTemp = (t: number) => `${t.toFixed(1)}°`;
const fmtTime = (s: number) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, "0")}`;
const clampTemp = (t: number) => Math.min(28, Math.max(16, t));

function cx(...names: (string | false | null | undefined)[]) {
  return names.filter(Boolean).join(" ");
}

/* ------------------------------------------------------------------ */
/* Frame: scales the 1920 × 720 canvas to the container width          */
/* ------------------------------------------------------------------ */

export type HmiProps = {
  look: LookId;
  /** Defaults to the site scheme (one scheme toggle, in the site header). */
  scheme?: Scheme;
  screen?: HmiScreen;
  onScreenChange?: (screen: HmiScreen) => void;
  drive?: DriveState;
  /** Thumbnails are inert: no focus, no pointer, no clock. */
  interactive?: boolean;
  className?: string;
  label?: string;
};

export function Hmi({
  look,
  scheme,
  screen: screenProp,
  onScreenChange,
  drive = "parked",
  interactive = true,
  className,
  label,
}: HmiProps) {
  const site = useScheme();
  const activeScheme = scheme ?? site.scheme;
  const ref = useRef<HTMLDivElement>(null);
  const [scale, setScale] = useState(0);
  const [ownScreen, setOwnScreen] = useState<HmiScreen>("home");
  const screen = screenProp ?? ownScreen;
  const setScreen = (s: HmiScreen) => {
    if (!screenProp) setOwnScreen(s);
    onScreenChange?.(s);
  };

  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const ro = new ResizeObserver(([entry]) => {
      setScale(entry.contentRect.width / HMI_WIDTH);
    });
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const meta = lookById(look);

  return (
    <div
      ref={ref}
      className={cx("hmi-frame", className)}
      style={{ aspectRatio: `${HMI_WIDTH} / ${HMI_HEIGHT}` }}
      role="img"
      aria-label={label ?? `Cabin ${screen} screen in the ${meta.name} look, ${activeScheme} scheme`}
    >
      <div
        className="hmi"
        data-cabin-look={look}
        data-cabin-scheme={activeScheme}
        data-active={meta.activeStyle}
        data-edge={meta.edge}
        inert={!interactive}
        style={{
          width: HMI_WIDTH,
          height: HMI_HEIGHT,
          transform: `scale(${scale})`,
          opacity: scale ? 1 : 0,
        }}
      >
        <HmiBody screen={screen} setScreen={setScreen} drive={drive} live={interactive} />
      </div>
    </div>
  );
}

function HmiBody({
  screen,
  setScreen,
  drive,
  live,
}: {
  screen: HmiScreen;
  setScreen: (s: HmiScreen) => void;
  drive: DriveState;
  live: boolean;
}) {
  const [climate, setClimate] = useState<Climate>(INITIAL_CLIMATE);
  const [playing, setPlaying] = useState(true);
  const [pos, setPos] = useState(92);
  const [quick, setQuick] = useState<Record<QuickKey, boolean>>({
    lock: true,
    defrost: false,
    lights: false,
    mode: false,
  });

  useEffect(() => {
    if (!live || !playing) return;
    const id = window.setInterval(() => setPos((p) => (p + 1) % TRACK.duration), 1000);
    return () => window.clearInterval(id);
  }, [live, playing]);

  const media: Media = { playing, pos, toggle: () => setPlaying((p) => !p), skip: () => setPos(0) };

  const step = (zone: "driver" | "passenger", d: number) =>
    setClimate((c) => {
      if (c.sync) {
        const t = clampTemp(c[zone] + d);
        return { ...c, driver: t, passenger: t };
      }
      return { ...c, [zone]: clampTemp(c[zone] + d) };
    });
  const cycleSeat = (zone: "seatDriver" | "seatPassenger") =>
    setClimate((c) => ({ ...c, [zone]: (c[zone] + 1) % 4 }));

  return (
    <>
      <StatusRow />
      <div className="h-content">
        {screen === "home" && (
          <HomeSplit media={media} quick={quick} onQuick={(k) => setQuick((q) => ({ ...q, [k]: !q[k] }))} />
        )}
        {screen === "media" && <MediaScreen media={media} drive={drive} />}
        {screen === "climate" && <ClimateScreen climate={climate} setClimate={setClimate} step={step} cycleSeat={cycleSeat} />}
      </div>
      <SystemBar climate={climate} step={step} cycleSeat={cycleSeat} screen={screen} setScreen={setScreen} />
    </>
  );
}

type Media = { playing: boolean; pos: number; toggle: () => void; skip: (d: number) => void };

/* ------------------------------------------------------------------ */
/* Chrome                                                               */
/* ------------------------------------------------------------------ */

function StatusRow() {
  return (
    <div className="h-status">
      <div className="h-status-left">
        <span className="h-time">10:42</span>
        <span className="h-muted">18°</span>
      </div>
      <div className="h-status-right">
        <GlyphBluetooth className="h-ico-sm" />
        <GlyphSignal className="h-ico-sm" />
        <span className="h-avatar" aria-label="Profile Alex">A</span>
      </div>
    </div>
  );
}

const DOCK: { id: HmiScreen | "maps" | "phone"; label: string; icon: (p: { className?: string }) => ReactNode }[] = [
  { id: "home", label: "Home", icon: GlyphHome },
  { id: "maps", label: "Maps", icon: GlyphNavigate },
  { id: "media", label: "Media", icon: GlyphMusic },
  { id: "phone", label: "Phone", icon: GlyphPhone },
  { id: "climate", label: "Climate", icon: GlyphFan },
];

function SystemBar({
  climate,
  step,
  cycleSeat,
  screen,
  setScreen,
}: {
  climate: Climate;
  step: (zone: "driver" | "passenger", d: number) => void;
  cycleSeat: (zone: "seatDriver" | "seatPassenger") => void;
  screen: HmiScreen;
  setScreen: (s: HmiScreen) => void;
}) {
  return (
    <div className="h-system">
      <div className="h-system-side">
        <ZoneTemp value={climate.driver} onStep={(d) => step("driver", d)} label="Driver" />
        <SeatButton level={climate.seatDriver} onClick={() => cycleSeat("seatDriver")} label="Driver seat heat" />
      </div>
      <nav className="h-dock" aria-label="Destinations">
        {DOCK.map((item) => {
          const target: HmiScreen | null =
            item.id === "maps" ? "home" : item.id === "phone" ? null : item.id;
          const selected = item.id === screen;
          const Icon = item.icon;
          return (
            <button
              key={item.id}
              type="button"
              className={cx("h-dock-item", selected && "h-on")}
              aria-current={selected ? "page" : undefined}
              aria-disabled={target === null || undefined}
              onClick={() => target && setScreen(target)}
            >
              <Icon className="h-ico" />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>
      <div className="h-system-side">
        <button type="button" className="h-btn h-fan-btn" aria-label={`Fan level ${climate.fan}`}>
          <GlyphFan className="h-ico" />
          <span className="h-num-sm">{climate.fanAuto ? "A" : climate.fan}</span>
        </button>
        <ZoneTemp value={climate.passenger} onStep={(d) => step("passenger", d)} label="Passenger" />
      </div>
    </div>
  );
}

function ZoneTemp({ value, onStep, label }: { value: number; onStep: (d: number) => void; label: string }) {
  return (
    <div className="h-zone-temp" role="group" aria-label={`${label} temperature`}>
      <button type="button" className="h-btn h-btn-ghost" aria-label="Cooler" onClick={() => onStep(-0.5)}>
        <GlyphMinus className="h-ico" />
      </button>
      <span className="h-zone-value">{fmtTemp(value)}</span>
      <button type="button" className="h-btn h-btn-ghost" aria-label="Warmer" onClick={() => onStep(0.5)}>
        <GlyphPlus className="h-ico" />
      </button>
    </div>
  );
}

function SeatButton({ level, onClick, label, wide }: { level: number; onClick: () => void; label: string; wide?: boolean }) {
  return (
    <button
      type="button"
      className={cx("h-btn", "h-seat", wide && "h-seat-wide", level > 0 && "h-on")}
      onClick={onClick}
      aria-label={`${label}, level ${level}`}
    >
      <GlyphSeatHeat className="h-ico" />
      <LevelDots level={level} max={3} />
    </button>
  );
}

function LevelDots({ level, max }: { level: number; max: number }) {
  return (
    <span className="h-dots" aria-hidden>
      {Array.from({ length: max }, (_, i) => (
        <span key={i} className={cx("h-dot", i < level && "h-dot-on")} />
      ))}
    </span>
  );
}

/* ------------------------------------------------------------------ */
/* Home: H1 Split                                                       */
/* ------------------------------------------------------------------ */

function HomeSplit({
  media,
  quick,
  onQuick,
}: {
  media: Media;
  quick: Record<QuickKey, boolean>;
  onQuick: (k: QuickKey) => void;
}) {
  return (
    <div className="h-row">
      <div className="h-panel h-map-panel" style={{ flex: 980 }}>
        <MapArt />
        <div className="h-next-turn">
          <span className="h-maneuver">
            <GlyphTurnRight className="h-ico-lg" />
          </span>
          <div>
            <div className="h-num-md">400 m</div>
            <div className="h-body">Turn right onto Harbor Road</div>
          </div>
        </div>
        <div className="h-eta">
          <span className="h-title-sm">18 min</span>
          <span className="h-body h-variant">14.2 km · 10:58</span>
        </div>
        <button type="button" className="h-btn h-recenter" aria-label="Recenter">
          <GlyphNavigate className="h-ico" />
        </button>
      </div>
      <NowPlayingCard media={media} style={{ flex: 520 }} />
      <div className="h-col" style={{ flex: 388 }}>
        <EnergyCard />
        <div className="h-quick-grid">
          {QUICK.map(({ key, label, icon: Icon }) => (
            <button
              key={key}
              type="button"
              className={cx("h-quick", quick[key] && "h-on")}
              aria-pressed={quick[key]}
              onClick={() => onQuick(key)}
            >
              <Icon className="h-ico" />
              <span className="h-quick-label">{label}</span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

export function NowPlayingCard({ media, style }: { media: Media; style?: React.CSSProperties }) {
  return (
    <div className="h-panel h-now" style={style}>
      <div className="h-now-art">
        <Artwork id={TRACK.art} className="h-art" />
      </div>
      <div className="h-now-meta">
        <div className="h-title">{TRACK.title}</div>
        <div className="h-body h-variant">{TRACK.artist}</div>
      </div>
      <Progress pos={media.pos} />
      <Transport media={media} />
    </div>
  );
}

function Progress({ pos, large }: { pos: number; large?: boolean }) {
  return (
    <div className={cx("h-progress", large && "h-progress-lg")}>
      <div className="h-bar">
        <div className="h-bar-fill" style={{ width: `${(pos / TRACK.duration) * 100}%` }} />
      </div>
      <div className="h-progress-times">
        <span>{fmtTime(pos)}</span>
        <span>{fmtTime(TRACK.duration)}</span>
      </div>
    </div>
  );
}

function Transport({ media, large }: { media: Media; large?: boolean }) {
  return (
    <div className={cx("h-transport", large && "h-transport-lg")}>
      <button type="button" className="h-btn h-btn-tonal" aria-label="Previous" onClick={() => media.skip(-1)}>
        <GlyphPrev className="h-ico" />
      </button>
      <button type="button" className="h-btn h-btn-primary h-play" aria-label={media.playing ? "Pause" : "Play"} onClick={media.toggle}>
        {media.playing ? <GlyphPause className="h-ico-lg" /> : <GlyphPlay className="h-ico-lg" />}
      </button>
      <button type="button" className="h-btn h-btn-tonal" aria-label="Next" onClick={() => media.skip(1)}>
        <GlyphNext className="h-ico" />
      </button>
    </div>
  );
}

export type EnergySignal = "value" | "stale" | "unavailable" | "fault";

/** Mirrors `CabinEnergyCard` + `cabinSignalText`: honest stale / empty / fault, never invented values. */
export function EnergyCard({
  signal = "value",
  percent = 78,
  charging = false,
  style,
}: {
  signal?: EnergySignal;
  percent?: number;
  charging?: boolean;
  style?: React.CSSProperties;
}) {
  const low = signal !== "unavailable" && percent <= 15;
  const text =
    signal === "value" ? `${percent}%` : signal === "stale" ? `${percent}% ·` : signal === "fault" ? `!${percent}%` : "—";
  const range = signal === "unavailable" ? "—" : signal === "stale" ? "312 km ·" : "312 km";
  const label = charging ? "Charging" : low ? "Low battery" : "Battery";
  const tone = charging ? "h-charging" : low ? "h-warning" : "h-muted";
  return (
    <div className={cx("h-panel", "h-energy", signal !== "value" && `h-signal-${signal}`)} style={style}>
      <div className="h-energy-top">
        <span className="h-num-lg">{text}</span>
        <span className={cx("h-label", tone)}>{label}</span>
      </div>
      <div className="h-bar h-bar-thick">
        <div
          className={cx("h-bar-fill", charging ? "h-fill-charging" : low ? "h-fill-warning" : "h-fill-neutral")}
          style={{ width: `${signal === "unavailable" ? 0 : percent}%` }}
        />
      </div>
      <div className="h-body h-variant">
        {range}
        {signal === "value" ? (charging ? " · full at 23:40" : " · charges at 22:00") : null}
      </div>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Media: M2 Art hero                                                    */
/* ------------------------------------------------------------------ */

function MediaScreen({ media, drive }: { media: Media; drive: DriveState }) {
  // Restriction Engine: MediaTransport is Allow in every state; browsing the
  // queue (OpenComplexApp / FilterOrSort) is blocked while moving.
  const browsable = drive === "parked";
  return (
    <div className="h-row">
      <div className="h-panel h-media-hero" style={{ flex: 1 }}>
        <div className="h-media-art">
          <Artwork id={TRACK.art} className="h-art" />
        </div>
        <div className="h-media-info">
          <div>
            <div className="h-label h-muted">{TRACK.source}</div>
            <div className="h-display">{TRACK.title}</div>
            <div className="h-title-sm h-variant">{TRACK.artist}</div>
          </div>
          <div className="h-media-controls">
            <Progress pos={media.pos} large />
            <div className="h-media-transport-row">
              <Transport media={media} large />
              <button
                type="button"
                className={cx("h-btn", "h-btn-tonal", "h-browse", !browsable && "h-gated")}
                aria-disabled={!browsable || undefined}
              >
                <GlyphList className="h-ico" />
                <span>Browse</span>
              </button>
            </div>
          </div>
        </div>
      </div>
      <div className="h-panel h-upnext" style={{ flex: "0 0 560px" }}>
        <div className="h-label h-muted">Up next</div>
        <div className={cx("h-queue", !browsable && "h-gated")}>
          {QUEUE.map((q) => (
            <button key={q.title} type="button" className="h-queue-row" aria-disabled={!browsable || undefined}>
              <span className="h-queue-art">
                <Artwork id={q.art} className="h-art" />
              </span>
              <span className="h-queue-text">
                <span className="h-title-sm">{q.title}</span>
                <span className="h-body h-variant">{q.artist}</span>
              </span>
            </button>
          ))}
        </div>
        <div className={cx("h-restricted", browsable && "h-restricted-hidden")} aria-hidden={browsable}>
          <GlyphLock className="h-ico" />
          <span>Browse when parked. Playback stays available.</span>
        </div>
      </div>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Climate: C4 Panel                                                    */
/* ------------------------------------------------------------------ */

function ClimateScreen({
  climate,
  setClimate,
  step,
  cycleSeat,
}: {
  climate: Climate;
  setClimate: React.Dispatch<React.SetStateAction<Climate>>;
  step: (zone: "driver" | "passenger", d: number) => void;
  cycleSeat: (zone: "seatDriver" | "seatPassenger") => void;
}) {
  const toggle = (k: "ac" | "recirc" | "front" | "rear" | "sync") => setClimate((c) => ({ ...c, [k]: !c[k] }));
  const modes = [
    { k: "ac" as const, label: "A/C", icon: GlyphSnow },
    { k: "recirc" as const, label: "Recirculate", icon: GlyphRecirculate },
    { k: "front" as const, label: "Front defrost", icon: GlyphDefrost },
    { k: "rear" as const, label: "Rear defrost", icon: GlyphRearDefrost },
  ];
  return (
    <div className="h-row">
      <ZoneColumn label="Driver" value={climate.driver} onStep={(d) => step("driver", d)} />
      <div className="h-panel h-climate-panel" style={{ flex: 1.35 }}>
        <div className="h-climate-group">
          <div className="h-label h-muted">Fan</div>
          <div className="h-fan-selector" role="radiogroup" aria-label="Fan level">
            <button
              type="button"
              role="radio"
              aria-checked={climate.fanAuto}
              className={cx("h-fan-seg", climate.fanAuto && "h-on")}
              onClick={() => setClimate((c) => ({ ...c, fanAuto: true }))}
            >
              Auto
            </button>
            {[1, 2, 3, 4, 5].map((n) => (
              <button
                key={n}
                type="button"
                role="radio"
                aria-checked={!climate.fanAuto && climate.fan === n}
                className={cx("h-fan-seg", !climate.fanAuto && climate.fan >= n && "h-on")}
                onClick={() => setClimate((c) => ({ ...c, fanAuto: false, fan: n }))}
              >
                {n}
              </button>
            ))}
          </div>
        </div>
        <div className="h-climate-group">
          <div className="h-label h-muted">Modes</div>
          <div className="h-mode-row">
            {modes.map(({ k, label, icon: Icon }) => (
              <button key={k} type="button" className={cx("h-mode", climate[k] && "h-on")} aria-pressed={climate[k]} onClick={() => toggle(k)}>
                <Icon className="h-ico" />
                <span>{label}</span>
              </button>
            ))}
          </div>
        </div>
        <div className="h-climate-group">
          <div className="h-label h-muted">Seats</div>
          <div className="h-mode-row">
            <SeatButton wide level={climate.seatDriver} onClick={() => cycleSeat("seatDriver")} label="Driver seat heat" />
            <SeatButton wide level={climate.seatPassenger} onClick={() => cycleSeat("seatPassenger")} label="Passenger seat heat" />
            <button type="button" className={cx("h-mode", "h-sync", climate.sync && "h-on")} aria-pressed={climate.sync} onClick={() => toggle("sync")}>
              <GlyphLink className="h-ico" />
              <span>Sync</span>
            </button>
          </div>
        </div>
      </div>
      <ZoneColumn label="Passenger" value={climate.passenger} onStep={(d) => step("passenger", d)} />
    </div>
  );
}

function ZoneColumn({ label, value, onStep }: { label: string; value: number; onStep: (d: number) => void }) {
  return (
    <div className="h-panel h-zone" style={{ flex: 1 }}>
      <div className="h-label h-muted">{label}</div>
      <div className="h-zone-hero">
        <span className="h-num-hero">{value.toFixed(1)}</span>
        <span className="h-num-unit">°C</span>
      </div>
      <div className="h-zone-steps">
        <button type="button" className="h-btn h-btn-tonal" aria-label={`${label} cooler`} onClick={() => onStep(-0.5)}>
          <GlyphMinus className="h-ico-lg" />
        </button>
        <button type="button" className="h-btn h-btn-tonal" aria-label={`${label} warmer`} onClick={() => onStep(0.5)}>
          <GlyphPlus className="h-ico-lg" />
        </button>
      </div>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Specimen surface for the kit page (no scaling, look-scoped)          */
/* ------------------------------------------------------------------ */

export function HmiSurface({
  look,
  children,
  className,
  style,
}: {
  look: LookId;
  children: ReactNode;
  className?: string;
  style?: React.CSSProperties;
}) {
  const { scheme } = useScheme();
  const meta = lookById(look);
  return (
    <div
      className={cx("hmi hmi-surface", className)}
      data-cabin-look={look}
      data-cabin-scheme={scheme}
      data-active={meta.activeStyle}
      data-edge={meta.edge}
      style={style}
    >
      {children}
    </div>
  );
}

/** Static media state for specimens. */
export function useSpecimenMedia(): Media {
  const [playing, setPlaying] = useState(true);
  return { playing, pos: 92, toggle: () => setPlaying((p) => !p), skip: () => {} };
}

export { Transport, Progress, ZoneTemp, SeatButton, LevelDots, StatusRow };
export const SAMPLE_QUEUE = QUEUE;
export const SAMPLE_TRACK = TRACK;
export type { Media };
export function QuickTile({ on, onClick, kind }: { on: boolean; onClick: () => void; kind: QuickKey }) {
  const q = QUICK.find((x) => x.key === kind)!;
  const Icon = q.icon;
  return (
    <button type="button" className={cx("h-quick", on && "h-on")} aria-pressed={on} onClick={onClick}>
      <Icon className="h-ico" />
      <span className="h-quick-label">{q.label}</span>
    </button>
  );
}
export function NextTurnCard() {
  return (
    <div className="h-next-turn h-next-turn-static">
      <span className="h-maneuver">
        <GlyphTurnRight className="h-ico-lg" />
      </span>
      <div>
        <div className="h-num-md">400 m</div>
        <div className="h-body">Turn right onto Harbor Road</div>
      </div>
    </div>
  );
}
export function Dock({ selected = "media" }: { selected?: string }) {
  return (
    <nav className="h-dock" aria-label="Destinations">
      {DOCK.map((item) => {
        const Icon = item.icon;
        return (
          <span key={item.id} className={cx("h-dock-item", item.id === selected && "h-on")}>
            <Icon className="h-ico" />
            <span>{item.label}</span>
          </span>
        );
      })}
    </nav>
  );
}
export function RestrictedHint() {
  return (
    <div className="h-restricted">
      <GlyphLock className="h-ico" />
      <span>Browse when parked. Playback stays available.</span>
    </div>
  );
}
