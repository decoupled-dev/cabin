"use client";

/**
 * Workbench registry: one entry per kit component, with a live demo that
 * holds its own state. Order follows docs/plan/components.md.
 */

import { useState, type ComponentType } from "react";
import {
  Dock,
  EnergyCard,
  NextTurnCard,
  NowPlayingCard,
  QuickTile,
  SeatButton,
  StatusRow,
  ZoneTemp,
  useSpecimenMedia,
} from "@/components/hmi/hmi";
import type { Interaction } from "@/lib/gate";
import * as K from "./kit";

export type Entry = {
  id: string;
  name: string;
  group: string;
  /** Interaction class the demo declares to the Restriction Engine. */
  gate: Interaction | "per use";
  /** Where the Compose implementation stands. */
  compose: "kit" | "new";
  summary: string;
  /** What changes when the car is not parked. */
  driving: string;
  Demo: ComponentType;
  /** Demo needs the wide stage. */
  wide?: boolean;
};

const lbl = { padding: "0 32px", fontWeight: 600 } as const;

/* ---------------------------------------------------------------- demos */

function ButtonDemo() {
  return (
    <div className="k-row">
      <K.CabinButton kind="filled" icon="nav" interaction="NavigateSimple">Start route</K.CabinButton>
      <K.CabinButton icon="music" interaction="MediaComplex" name="CabinButton (Browse)">Browse</K.CabinButton>
      <K.CabinButton kind="plain" interaction="NavigateSimple">Cancel</K.CabinButton>
    </div>
  );
}

function IconButtonDemo() {
  return (
    <div className="k-row">
      <K.CabinButton name="CabinIconButton" kind="filled" icon="mic" label="Speak" interaction="NavigateSimple" />
      <K.CabinButton name="CabinIconButton" icon="settings" label="Settings" interaction="StatusDeepLinkSettings" />
      <K.CabinButton name="CabinIconButton" kind="plain" icon="close" label="Close" interaction="NavigateSimple" />
    </div>
  );
}

function ToggleDemo() {
  const [ac, setAc] = useState(true);
  const [eco, setEco] = useState(false);
  return (
    <div className="k-row">
      <K.CabinToggleButton checked={ac} onChange={setAc} interaction="HvacQuick" icon="fan">A/C</K.CabinToggleButton>
      <K.CabinToggleButton checked={eco} onChange={setEco} interaction="VehicleAdjust" icon="bolt">Eco</K.CabinToggleButton>
    </div>
  );
}

function SegmentedDemo() {
  const modes = ["Comfort", "Sport", "Range"] as const;
  const [m, setM] = useState<(typeof modes)[number]>("Comfort");
  return <K.CabinSegmentedControl options={modes} value={m} onChange={setM} interaction="VehicleQuick" />;
}

function HoldDemo() {
  const [open, setOpen] = useState(false);
  return (
    <div className="k-row">
      <K.CabinHoldToConfirmButton interaction="VehicleAdjust" onConfirm={() => setOpen((o) => !o)}>
        {open ? "Hold to close trunk" : "Hold to open trunk"}
      </K.CabinHoldToConfirmButton>
      <K.CabinStatusPill severity={open ? "warning" : "info"} icon="trunk">{open ? "Trunk open" : "Trunk closed"}</K.CabinStatusPill>
    </div>
  );
}

function ChipDemo() {
  const all = ["Charging", "Coffee", "Parking", "Food"] as const;
  const [sel, setSel] = useState<string[]>(["Charging"]);
  return (
    <div className="k-row" style={{ gap: 10 }}>
      {all.map((c) => (
        <K.CabinChip
          key={c}
          selected={sel.includes(c)}
          interaction="FilterOrSort"
          onClick={() => setSel((s) => (s.includes(c) ? s.filter((x) => x !== c) : [...s, c]))}
        >
          {c}
        </K.CabinChip>
      ))}
    </div>
  );
}

function SlotDemo() {
  const [editing, setEditing] = useState(false);
  return (
    <div className="k-col" style={{ gap: 20 }}>
      <div className="k-row">
        <K.CabinActionSlot action={{ icon: "home", label: "Go home" }} editing={editing} interaction="NavigateSimple" />
        <K.CabinActionSlot action={{ icon: "trunk", label: "Trunk" }} editing={editing} interaction="VehicleAdjust" />
        <K.CabinActionSlot action={{ icon: "phone", label: "Call Mira" }} editing={editing} interaction="NavigateSimple" />
        <K.CabinActionSlot action={null} interaction="NavigateSimple" />
      </div>
      <K.CabinToggleButton name="Edit shortcuts" checked={editing} onChange={setEditing} interaction="ParkedOnly" icon="edit">Edit shortcuts</K.CabinToggleButton>
    </div>
  );
}

function MenuDemo() {
  return (
    <div style={{ minHeight: 360 }}>
      <K.CabinMenu
        interaction="NavigateSimple"
        items={[
          { icon: "nav", label: "Navigate here" },
          { icon: "phone", label: "Call" },
          { icon: "edit", label: "Rename" },
        ]}
      />
    </div>
  );
}

function SwitchDemo() {
  const [a, setA] = useState(true);
  const [b, setB] = useState(false);
  return (
    <div className="k-row">
      <K.CabinSwitch checked={a} onChange={setA} interaction="VehicleQuick" label="Auto lights" />
      <K.CabinSwitch checked={b} onChange={setB} interaction="StatusDeepLinkSettings" label="Wi-Fi" />
    </div>
  );
}

function CheckboxDemo() {
  const [a, setA] = useState(true);
  const [b, setB] = useState(false);
  return (
    <div className="k-col">
      <K.CabinCheckbox checked={a} onChange={setA} interaction="StatusDeepLinkSettings" label="Avoid tolls" />
      <K.CabinCheckbox checked={b} onChange={setB} interaction="StatusDeepLinkSettings" label="Avoid ferries" />
    </div>
  );
}

function RadioDemo() {
  const opts = ["Kilometers", "Miles"] as const;
  const [v, setV] = useState<(typeof opts)[number]>("Kilometers");
  return <K.CabinRadioGroup options={opts} value={v} onChange={setV} interaction="StatusDeepLinkSettings" />;
}

function MultiPositionDemo() {
  const [l, setL] = useState(2);
  return <K.CabinMultiPositionSelector level={l} max={3} onChange={setL} interaction="HvacQuick" labels={(x) => (x === 0 ? "Off" : ["Low", "Mid", "High"][x - 1])} />;
}

function StepperDemo() {
  const [t, setT] = useState(21.5);
  return <K.CabinStepper value={`${t.toFixed(1)}°`} interaction="HvacQuick" onStep={(d) => setT((x) => Math.min(28, Math.max(16, x + d * 0.5)))} />;
}

function SliderDemo() {
  const [v, setV] = useState(80);
  return (
    <div className="k-col" style={{ width: 520, gap: 12 }}>
      <div className="k-kv">
        <span className="h-body h-variant">Charge limit</span>
        <span className="h-num-md">{v}%</span>
      </div>
      <K.CabinSlider value={v} onChange={setV} min={50} max={100} step={5} interaction="VehicleAdjust" substituteInteraction="VehicleQuick" format={(x) => `${x}%`} />
    </div>
  );
}

function TextFieldDemo() {
  const [v, setV] = useState("");
  return (
    <div style={{ width: 560 }}>
      <K.CabinTextField value={v} onChange={setV} placeholder="Profile name" maxLength={24} />
    </div>
  );
}

function SearchFieldDemo() {
  const [v, setV] = useState("");
  return (
    <div style={{ width: 560 }}>
      <K.CabinTextField search value={v} onChange={setV} placeholder="Search destinations" />
    </div>
  );
}

function PinDemo() {
  const [pin, setPin] = useState("");
  return (
    <div className="k-col" style={{ gap: 28, alignItems: "center" }}>
      <K.CabinPinField length={4} filled={pin.length} />
      <K.CabinNumericKeypad
        interaction="ParkedOnly"
        onDigit={(d) => setPin((p) => (p.length < 4 ? p + d : p))}
        onDelete={() => setPin((p) => p.slice(0, -1))}
        onDone={() => setPin("")}
      />
    </div>
  );
}

function DialPadDemo() {
  const [n, setN] = useState("");
  return (
    <div className="k-col" style={{ gap: 20, alignItems: "center" }}>
      <span className="h-num-md" style={{ minHeight: 40 }}>{n || " "}</span>
      <K.CabinNumericKeypad dial interaction="OpenKeyboard" onDigit={(d) => setN((p) => (p + d).slice(0, 14))} />
    </div>
  );
}

const HOURS = Array.from({ length: 24 }, (_, i) => String(i).padStart(2, "0"));
const MINUTES = ["00", "15", "30", "45"];
function TimePickerDemo() {
  const [h, setH] = useState(22);
  const [m, setM] = useState(0);
  return (
    <div className="k-row" style={{ gap: 12 }}>
      <K.CabinPicker name="CabinTimePicker (hour)" items={HOURS} index={h} onChange={setH} interaction="ParkedOnly" />
      <span className="h-num-lg h-muted">:</span>
      <K.CabinPicker name="CabinTimePicker (minute)" items={MINUTES} index={m} onChange={setM} interaction="ParkedOnly" />
    </div>
  );
}

function PickerDemo() {
  const items = ["Off", "30 min", "1 h", "2 h", "4 h"];
  const [i, setI] = useState(1);
  return <K.CabinPicker items={items} index={i} onChange={setI} interaction="ParkedOnly" />;
}

function PanelDemo() {
  return (
    <K.CabinPanel style={{ width: 480 }}>
      <div className="h-label h-variant">Trip</div>
      <div className="h-num-lg" style={{ margin: "8px 0" }}>42.6 km</div>
      <div className="h-body h-variant">Since 08:14 · 17.2 kWh/100 km</div>
    </K.CabinPanel>
  );
}

function CardDemo() {
  const [sel, setSel] = useState(0);
  const routes = [
    { t: "Fastest", s: "18 min · 14.2 km" },
    { t: "Least energy", s: "22 min · 12.8 km" },
  ];
  return (
    <div className="k-row" style={{ alignItems: "stretch" }}>
      {routes.map((r, i) => (
        <K.CabinCard key={r.t} selected={sel === i} onClick={() => setSel(i)} interaction="NavigateSimple" style={{ width: 300 }}>
          <span className="h-title-sm">{r.t}</span>
          <span className="h-body">{r.s}</span>
        </K.CabinCard>
      ))}
    </div>
  );
}

function RowsDemo() {
  return (
    <K.CabinPanel style={{ width: 520 }}>
      <K.CabinSectionHeader>Tires</K.CabinSectionHeader>
      <K.CabinKeyValueRow label="Front left" value="2.4 bar" />
      <K.CabinDivider />
      <K.CabinKeyValueRow label="Front right" value="1.9 bar" tone="warning" />
      <K.CabinDivider />
      <K.CabinKeyValueRow label="Rear left" value="2.4 bar" />
    </K.CabinPanel>
  );
}

function ListItemDemo() {
  const [wifi, setWifi] = useState(true);
  const [tolls, setTolls] = useState(false);
  const [unit, setUnit] = useState("km");
  return (
    <K.CabinPanel style={{ width: 640, padding: 12 }}>
      <K.CabinListItem icon="wifi" headline="Wi-Fi" supporting="Home network" trailing={{ kind: "switch", checked: wifi }} onClick={() => setWifi((w) => !w)} interaction="StatusDeepLinkSettings" />
      <K.CabinListItem icon="nav" headline="Avoid tolls" trailing={{ kind: "checkbox", checked: tolls }} onClick={() => setTolls((t) => !t)} interaction="StatusDeepLinkSettings" />
      <K.CabinListItem headline="Kilometers" trailing={{ kind: "radio", selected: unit === "km" }} onClick={() => setUnit("km")} interaction="StatusDeepLinkSettings" />
      <K.CabinListItem headline="Miles" trailing={{ kind: "radio", selected: unit === "mi" }} onClick={() => setUnit("mi")} interaction="StatusDeepLinkSettings" />
      <K.CabinListItem icon="settings" headline="Display" supporting="Brightness, night mode" trailing={{ kind: "chevron" }} interaction="NavigateSimple" />
      <K.CabinListItem icon="bolt" headline="Software" trailing={{ kind: "text", value: "2026.48" }} interaction="NavigateSimple" />
    </K.CabinPanel>
  );
}

const CONTACTS = ["Ada Okafor", "Bruno Reyes", "Chen Wei", "Dara Singh", "Elif Kaya", "Farid Nasser", "Greta Lund", "Hugo Marin", "Ines Costa", "Jonas Berg"];
function PagedListDemo() {
  const moving = K.useGate("OpenComplexApp") !== "allow";
  return (
    <K.CabinPanel style={{ width: 640, padding: 16 }}>
      <K.CabinPagedList
        items={CONTACTS}
        pageSize={3}
        contentLimit={moving ? 6 : undefined}
        renderItem={(name) => <K.CabinListItem icon="user" headline={name} trailing={{ kind: "chevron" }} interaction="NavigateSimple" />}
      />
    </K.CabinPanel>
  );
}

function GridDemo() {
  return (
    <div style={{ width: 640 }}>
      <K.CabinGrid
        columns={4}
        interaction="NavigateSimple"
        cells={[
          { icon: "nav", label: "Maps" },
          { icon: "music", label: "Media" },
          { icon: "phone", label: "Phone" },
          { icon: "fan", label: "Climate" },
          { icon: "bolt", label: "Energy" },
          { icon: "settings", label: "Settings" },
          { icon: "user", label: "Profiles" },
          { icon: "trunk", label: "Vehicle" },
        ]}
      />
    </div>
  );
}

function AppBarDemo() {
  const [tab, setTab] = useState(0);
  return (
    <div className="k-col" style={{ width: "100%", gap: 16 }}>
      <K.CabinAppBar title="Bluetooth" actions={[{ icon: "search", label: "Search", interaction: "OpenKeyboard" }, { icon: "more", label: "More", interaction: "NavigateSimple" }]} />
      <K.CabinAppBar title="Phone" nav="none" tabs={<K.CabinTabs tabs={["Recents", "Contacts", "Keypad"]} index={tab} onChange={setTab} interaction="NavigateSimple" />} progress={0.4} />
    </div>
  );
}

function TabsDemo() {
  const [tab, setTab] = useState(0);
  return <K.CabinTabs tabs={["Now playing", "Queue", "Library"]} index={tab} onChange={setTab} interaction="NavigateSimple" />;
}

function PagerDemo() {
  const [p, setP] = useState(0);
  const pages = ["Trip", "Energy", "Tires"];
  return (
    <div className="k-col" style={{ gap: 16, alignItems: "center" }}>
      <div className="k-row">
        <K.CabinButton name="CabinPager" icon="back" label="Previous page" interaction="NavigateSimple" onClick={() => setP((x) => Math.max(0, x - 1))} />
        <K.CabinPanel style={{ width: 360, textAlign: "center" }}>
          <span className="h-title">{pages[p]}</span>
        </K.CabinPanel>
        <K.CabinButton name="CabinPager" icon="forward" label="Next page" interaction="NavigateSimple" onClick={() => setP((x) => Math.min(pages.length - 1, x + 1))} />
      </div>
      <K.CabinPageIndicator count={pages.length} current={p} />
    </div>
  );
}

function RailDemo() {
  const [i, setI] = useState(0);
  return (
    <K.CabinNavigationRail
      index={i}
      onChange={setI}
      interaction="NavigateSimple"
      items={[
        { icon: "trunk", label: "Controls" },
        { icon: "bolt", label: "Energy" },
        { icon: "settings", label: "Settings" },
      ]}
    />
  );
}

function ExpandDemo() {
  const [open, setOpen] = useState(true);
  return (
    <div style={{ width: 560 }}>
      <K.CabinExpandableSection title="Advanced" expanded={open} onChange={setOpen} interaction="NavigateSimple">
        <K.CabinKeyValueRow label="Regeneration" value="Standard" />
        <K.CabinKeyValueRow label="Creep" value="Off" />
      </K.CabinExpandableSection>
    </div>
  );
}

function SheetDemo() {
  const [side, setSide] = useState<"end" | "bottom" | null>(null);
  return (
    <div style={{ position: "relative", width: "100%", height: 420, overflow: "hidden", borderRadius: 16 }}>
      <div className="k-row" style={{ padding: 16 }}>
        <K.CabinButton name="Open sheet" interaction="NavigateSimple" onClick={() => setSide("end")}>Side sheet</K.CabinButton>
        <K.CabinButton name="Open sheet" interaction="NavigateSimple" onClick={() => setSide("bottom")}>Bottom sheet</K.CabinButton>
      </div>
      {(["end", "bottom"] as const).map((s) => (
        <K.CabinSheet key={s} open={side === s} side={s} onClose={() => setSide(null)}>
          <span className="h-title">Sound</span>
          <K.CabinKeyValueRow label="Balance" value="Center" />
          <K.CabinKeyValueRow label="Fade" value="Front 2" />
        </K.CabinSheet>
      ))}
    </div>
  );
}

function DialogDemo() {
  const [open, setOpen] = useState(true);
  return open ? (
    <K.CabinDialog title="Forget this phone?" text="Mira's Pixel will need to be paired again." confirm="Forget" dismiss="Cancel" confirmInteraction="StatusDeepLinkSettings" onClose={() => setOpen(false)} />
  ) : (
    <K.CabinButton name="Show dialog" interaction="NavigateSimple" onClick={() => setOpen(true)}>Show dialog</K.CabinButton>
  );
}

function ToastDemo() {
  return (
    <div className="k-col" style={{ gap: 16, alignItems: "flex-start" }}>
      <K.CabinToast>Destination sent to the car</K.CabinToast>
      <K.CabinToast severity="warning" action="Details">Washer fluid low</K.CabinToast>
    </div>
  );
}

function BannerDemo() {
  const [show, setShow] = useState(true);
  return (
    <div className="k-col" style={{ gap: 12, width: "100%" }}>
      {show ? <K.CabinBanner onDismiss={() => setShow(false)}>Update ready. It installs the next time you park.</K.CabinBanner> : null}
      <K.CabinBanner severity="success" title="Charging">80% at 23:40</K.CabinBanner>
      <K.CabinBanner severity="warning" title="Tire pressure low" action="View">Front right is at 1.9 bar.</K.CabinBanner>
      <K.CabinBanner severity="error" title="Charging stopped">The charger reported a fault.</K.CabinBanner>
    </div>
  );
}

function ProgressDemo() {
  return (
    <div className="k-col" style={{ gap: 22, width: 480 }}>
      <K.CabinProgressBar fraction={0.64} thick />
      <K.CabinProgressBar fraction={0.78} tone="charging" thick />
      <K.CabinProgressBar fraction={0.12} tone="warning" thick />
    </div>
  );
}

function RingDemo() {
  return (
    <div className="k-row" style={{ gap: 32 }}>
      <K.CabinProgressRing />
      <K.CabinProgressRing fraction={0.66} />
      <K.CabinProgressRing fraction={1} size={96} />
    </div>
  );
}

function SkeletonDemo() {
  return (
    <div className="k-row" style={{ width: 520, flexWrap: "nowrap" }}>
      <K.CabinSkeleton width={96} height={96} />
      <div className="k-col" style={{ gap: 12, flex: 1 }}>
        <K.CabinSkeleton width="70%" height={28} radius={8} />
        <K.CabinSkeleton width="45%" height={22} radius={8} />
      </div>
    </div>
  );
}

function StateDemo() {
  const kinds = ["empty", "offline", "signedOut", "planExpired", "error"] as const;
  const copy: Record<(typeof kinds)[number], [string, string, string | undefined]> = {
    empty: ["No recent destinations", "Places you navigate to show up here.", undefined],
    offline: ["No connection", "Maps and voice need data. Radio and Bluetooth still work.", "Retry"],
    signedOut: ["Sign in to see your library", "You can sign in when parked.", "Sign in"],
    planExpired: ["Connected services ended", "Navigation keeps working with saved maps.", "See options"],
    error: ["Couldn't load stations", "Try again in a moment.", "Retry"],
  };
  const [k, setK] = useState<(typeof kinds)[number]>("offline");
  return (
    <div className="k-col" style={{ gap: 20, alignItems: "center" }}>
      <K.CabinSegmentedControl name="State kind" options={kinds} value={k} onChange={setK} interaction="Glance" />
      <K.CabinStateMessage kind={k} title={copy[k][0]} message={copy[k][1]} action={copy[k][2]} />
    </div>
  );
}

function BadgePillDemo() {
  return (
    <div className="k-row" style={{ gap: 24 }}>
      <K.CabinBadge />
      <K.CabinBadge count={3} />
      <K.CabinBadge count={128} />
      <K.CabinStatusPill>Parked</K.CabinStatusPill>
      <K.CabinStatusPill severity="success" icon="bolt">Charging</K.CabinStatusPill>
      <K.CabinStatusPill severity="warning" icon="warning">Service due</K.CabinStatusPill>
      <K.CabinStatusPill severity="error" icon="error">Fault</K.CabinStatusPill>
    </div>
  );
}

function StepsDemo() {
  const [s, setS] = useState(1);
  return (
    <div className="k-col" style={{ gap: 24, alignItems: "center" }}>
      <K.CabinStepProgress count={4} current={s} />
      <K.CabinStepper name="Step" value={`${s + 1} of 4`} interaction="Glance" onStep={(d) => setS((x) => Math.min(3, Math.max(0, x + d)))} />
    </div>
  );
}

function SignalDemo() {
  const states = ["value", "stale", "unavailable", "fault"] as const;
  return (
    <div className="k-row" style={{ gap: 40 }}>
      {states.map((st) => (
        <div key={st} className="k-col">
          <K.CabinSignalText state={st} value="78%" />
          <span className="h-label h-variant">{st}</span>
        </div>
      ))}
    </div>
  );
}

function RestrictedDemo() {
  return <K.CabinRestrictedHint>Browse when parked. Playback stays available.</K.CabinRestrictedHint>;
}

function ZoneTempDemo() {
  const [t, setT] = useState(21.5);
  return <ZoneTemp value={t} onStep={(d) => setT((x) => Math.min(28, Math.max(16, x + d * 0.5)))} label="Driver" />;
}

function SeatDemo() {
  const [l, setL] = useState(2);
  return <SeatButton level={l} onClick={() => setL((x) => (x + 1) % 4)} label="Driver seat heat" />;
}

function NowPlayingDemo() {
  const media = useSpecimenMedia();
  return <NowPlayingCard media={media} style={{ width: 520, height: 560 }} />;
}

function EnergyDemo() {
  return (
    <div className="k-row" style={{ alignItems: "stretch" }}>
      <div style={{ width: 388 }}><EnergyCard /></div>
      <div style={{ width: 388 }}><EnergyCard signal="stale" /></div>
    </div>
  );
}

function QuickTileDemo() {
  const [a, setA] = useState(true);
  const [b, setB] = useState(false);
  return (
    <div className="k-row" style={{ alignItems: "stretch" }}>
      <div style={{ width: 186, height: 150, display: "flex" }}><QuickTile kind="lock" on={a} onClick={() => setA((x) => !x)} /></div>
      <div style={{ width: 186, height: 150, display: "flex" }}><QuickTile kind="defrost" on={b} onClick={() => setB((x) => !x)} /></div>
    </div>
  );
}

/* ---------------------------------------------------------------- registry */

export const GROUPS = [
  "Actions",
  "Selection",
  "Input",
  "Surfaces and layout",
  "Lists and navigation",
  "Feedback and status",
  "Climate",
  "Media, home and chrome",
] as const;

export const ENTRIES: Entry[] = [
  { id: "button", name: "CabinButton", group: "Actions", gate: "per use", compose: "kit", summary: "Filled, tonal and plain. One filled button per region.", driving: "Stays in place and dims when its interaction is blocked. Browse is MediaComplex here, so it dims once you leave Park.", Demo: ButtonDemo },
  { id: "icon-button", name: "CabinIconButton", group: "Actions", gate: "per use", compose: "kit", summary: "Icon-only button with a required spoken label.", driving: "Settings dims while moving.", Demo: IconButtonDemo },
  { id: "toggle-button", name: "CabinToggleButton", group: "Actions", gate: "per use", compose: "kit", summary: "On and off, drawn in the look's active style.", driving: "A/C is HvacQuick and always works. Eco is VehicleAdjust and locks while moving.", Demo: ToggleDemo },
  { id: "segmented", name: "CabinSegmentedControl", group: "Actions", gate: "VehicleQuick", compose: "kit", summary: "One of up to five options on a recessed track.", driving: "Single-tap vehicle choices stay available.", Demo: SegmentedDemo },
  { id: "hold", name: "CabinHoldToConfirmButton", group: "Actions", gate: "VehicleAdjust", compose: "new", summary: "Press and hold to confirm trunk, charge port or reset. Releasing early cancels.", driving: "Blocked while moving.", Demo: HoldDemo },
  { id: "chip", name: "CabinChip · CabinChipGroup", group: "Actions", gate: "FilterOrSort", compose: "new", summary: "Filter, assist and suggestion chips. A 56 dp pill inside a 76 dp target.", driving: "Filtering is parked only.", Demo: ChipDemo },
  { id: "action-slot", name: "CabinActionSlot", group: "Actions", gate: "per use", compose: "new", summary: "A user-pinned shortcut. A few fixed slots, not a free canvas.", driving: "Each shortcut keeps its own gate. Editing is parked only.", Demo: SlotDemo },
  { id: "menu", name: "CabinMenu", group: "Actions", gate: "NavigateSimple", compose: "new", summary: "Short action menu, five items at most.", driving: "Opens while driving; items keep their own gates.", Demo: MenuDemo },

  { id: "switch", name: "CabinSwitch", group: "Selection", gate: "per use", compose: "new", summary: "96 x 52 dp track inside a 76 dp target.", driving: "The first is a quick vehicle toggle. The second is a setting and locks while moving.", Demo: SwitchDemo },
  { id: "checkbox", name: "CabinCheckbox", group: "Selection", gate: "StatusDeepLinkSettings", compose: "new", summary: "The whole row is the target.", driving: "Settings lock while moving.", Demo: CheckboxDemo },
  { id: "radio", name: "CabinRadio · CabinRadioGroup", group: "Selection", gate: "StatusDeepLinkSettings", compose: "new", summary: "One of a short list.", driving: "Settings lock while moving.", Demo: RadioDemo },
  { id: "multi-position", name: "CabinMultiPositionSelector", group: "Selection", gate: "HvacQuick", compose: "new", summary: "Off plus discrete levels: seat heat, fan, regen.", driving: "Single-tap climate stays available.", Demo: MultiPositionDemo },

  { id: "stepper", name: "CabinStepper", group: "Input", gate: "HvacQuick", compose: "kit", summary: "Minus, value, plus. The value slot is fixed so the buttons never move.", driving: "Stays available for quick climate.", Demo: StepperDemo },
  { id: "slider", name: "CabinSlider", group: "Input", gate: "VehicleAdjust", compose: "new", summary: "Tap to set or drag, snapping to steps.", driving: "Becomes a stepper while moving: precision drag is unsafe in motion.", Demo: SliderDemo },
  { id: "text-field", name: "CabinTextField", group: "Input", gate: "OpenKeyboard", compose: "new", summary: "Text entry with a voice handoff.", driving: "Typing is parked only. The mic becomes the main action.", Demo: TextFieldDemo },
  { id: "search-field", name: "CabinSearchField", group: "Input", gate: "OpenKeyboard", compose: "new", summary: "Search with voice first.", driving: "Keyboard is parked only; voice stays.", Demo: SearchFieldDemo },
  { id: "pin", name: "CabinPinField · CabinNumericKeypad", group: "Input", gate: "ParkedOnly", compose: "new", summary: "PIN entry for lock screen and valet.", driving: "Parked only.", Demo: PinDemo },
  { id: "dial-pad", name: "CabinDialPad", group: "Input", gate: "OpenKeyboard", compose: "new", summary: "Phone keypad with letters.", driving: "Blocked when the car reports no dial pad.", Demo: DialPadDemo },
  { id: "picker", name: "CabinPicker", group: "Input", gate: "ParkedOnly", compose: "new", summary: "Previous, current, next with up and down buttons. No drag needed.", driving: "Parked only.", Demo: PickerDemo },
  { id: "time-picker", name: "CabinTimePicker", group: "Input", gate: "ParkedOnly", compose: "new", summary: "Two pickers for charging and preconditioning schedules.", driving: "Parked only.", Demo: TimePickerDemo },

  { id: "panel", name: "CabinPanel", group: "Surfaces and layout", gate: "Glance", compose: "kit", summary: "The look's surface, large shape and edge.", driving: "No change.", Demo: PanelDemo },
  { id: "card", name: "CabinCard", group: "Surfaces and layout", gate: "NavigateSimple", compose: "new", summary: "A tappable, selectable panel.", driving: "Simple choices stay available.", Demo: CardDemo },
  { id: "rows", name: "CabinSectionHeader · CabinKeyValueRow · CabinDivider", group: "Surfaces and layout", gate: "Glance", compose: "new", summary: "Read-only rows. Warning values use the locked safety color.", driving: "No change.", Demo: RowsDemo },
  { id: "expandable", name: "CabinExpandableSection", group: "Surfaces and layout", gate: "NavigateSimple", compose: "new", summary: "A header that reveals more rows.", driving: "Stays available.", Demo: ExpandDemo },
  { id: "sheet", name: "CabinSheet · CabinScrim", group: "Surfaces and layout", gate: "NavigateSimple", compose: "new", summary: "Side or bottom sheet over a scrim. It never covers the dock or climate bar.", driving: "Stays available; contents keep their own gates.", Demo: SheetDemo, wide: true },

  { id: "list-item", name: "CabinListItem", group: "Lists and navigation", gate: "per use", compose: "new", summary: "Switch, checkbox, radio, chevron and text variants. The whole row toggles.", driving: "Setting rows lock while moving; navigation rows stay.", Demo: ListItemDemo },
  { id: "paged-list", name: "CabinPagedList", group: "Lists and navigation", gate: "NavigateSimple", compose: "new", summary: "Page buttons and a position bar instead of free scrolling.", driving: "The list is cut to a content limit with a \"More when parked\" row.", Demo: PagedListDemo },
  { id: "grid", name: "CabinGrid", group: "Lists and navigation", gate: "NavigateSimple", compose: "new", summary: "Equal cells for apps and media.", driving: "Stays available.", Demo: GridDemo },
  { id: "app-bar", name: "CabinAppBar", group: "Lists and navigation", gate: "NavigateSimple", compose: "new", summary: "Back or close, title, tabs, up to three actions, progress.", driving: "Search dims while moving.", Demo: AppBarDemo, wide: true },
  { id: "tabs", name: "CabinTabs", group: "Lists and navigation", gate: "NavigateSimple", compose: "new", summary: "Up to five tabs.", driving: "Stays available.", Demo: TabsDemo },
  { id: "pager", name: "CabinPager · CabinPageIndicator", group: "Lists and navigation", gate: "NavigateSimple", compose: "new", summary: "Paged content with a dot indicator.", driving: "Stays available.", Demo: PagerDemo },
  { id: "rail", name: "CabinNavigationRail", group: "Lists and navigation", gate: "NavigateSimple", compose: "new", summary: "In-app sections on the driver side.", driving: "Stays available.", Demo: RailDemo },

  { id: "dialog", name: "CabinDialog", group: "Feedback and status", gate: "per use", compose: "new", summary: "A title, one line and two actions at most.", driving: "Cancel always works. The confirm action keeps its own gate.", Demo: DialogDemo },
  { id: "toast", name: "CabinToast", group: "Feedback and status", gate: "Glance", compose: "new", summary: "One line and one optional action.", driving: "No change.", Demo: ToastDemo },
  { id: "banner", name: "CabinBanner", group: "Feedback and status", gate: "Glance", compose: "new", summary: "Inline message. Severity uses only the locked safety colors.", driving: "No change.", Demo: BannerDemo, wide: true },
  { id: "progress-bar", name: "CabinProgressBar", group: "Feedback and status", gate: "Glance", compose: "kit", summary: "Neutral, charging and low.", driving: "No change.", Demo: ProgressDemo },
  { id: "progress-ring", name: "CabinProgressRing", group: "Feedback and status", gate: "Glance", compose: "new", summary: "Indeterminate and determinate.", driving: "No change.", Demo: RingDemo },
  { id: "skeleton", name: "CabinSkeleton", group: "Feedback and status", gate: "Glance", compose: "new", summary: "Loading placeholder. Static when reduced motion is on.", driving: "No change.", Demo: SkeletonDemo },
  { id: "state-message", name: "CabinStateMessage", group: "Feedback and status", gate: "NavigateSimple", compose: "new", summary: "Empty, offline, signed out, plan ended and error, each with one way forward.", driving: "No change.", Demo: StateDemo },
  { id: "badge-pill", name: "CabinBadge · CabinStatusPill", group: "Feedback and status", gate: "Glance", compose: "new", summary: "Counts and compact status.", driving: "No change.", Demo: BadgePillDemo, wide: true },
  { id: "step-progress", name: "CabinStepProgress", group: "Feedback and status", gate: "Glance", compose: "new", summary: "Where you are in a setup or pairing flow.", driving: "No change.", Demo: StepsDemo },
  { id: "signal-text", name: "CabinSignalText", group: "Feedback and status", gate: "Glance", compose: "kit", summary: "Value, stale, unavailable and fault. Never an invented number.", driving: "No change.", Demo: SignalDemo },
  { id: "restricted-hint", name: "CabinRestrictedHint", group: "Feedback and status", gate: "Glance", compose: "kit", summary: "The single way to say \"not while driving\".", driving: "Shown in place of blocked content.", Demo: RestrictedDemo },

  { id: "zone-temp", name: "CabinZoneTemperature", group: "Climate", gate: "HvacQuick", compose: "kit", summary: "Half-degree steps, clamped to the car's range.", driving: "Always available.", Demo: ZoneTempDemo },
  { id: "seat-heat", name: "CabinSeatHeatButton", group: "Climate", gate: "HvacQuick", compose: "kit", summary: "Cycles off, 1, 2, 3 in one tap.", driving: "Always available.", Demo: SeatDemo },

  { id: "now-playing", name: "CabinNowPlayingCard", group: "Media, home and chrome", gate: "MediaTransport", compose: "kit", summary: "Artwork, title, progress and transport.", driving: "Transport stays available.", Demo: NowPlayingDemo },
  { id: "energy", name: "CabinEnergyCard", group: "Media, home and chrome", gate: "Glance", compose: "kit", summary: "Battery and range, live and stale.", driving: "No change.", Demo: EnergyDemo, wide: true },
  { id: "next-turn", name: "CabinNextTurnCard", group: "Media, home and chrome", gate: "Glance", compose: "kit", summary: "Maneuver, distance and road.", driving: "No change.", Demo: NextTurnCard },
  { id: "quick-tile", name: "CabinQuickControlTile", group: "Media, home and chrome", gate: "VehicleQuick", compose: "kit", summary: "Single-tap vehicle toggles.", driving: "Always available.", Demo: QuickTileDemo },
  { id: "dock", name: "CabinDock", group: "Media, home and chrome", gate: "NavigateSimple", compose: "kit", summary: "Destinations. Positions never move.", driving: "Always available.", Demo: Dock, wide: true },
  { id: "status-row", name: "CabinStatusRow", group: "Media, home and chrome", gate: "Glance", compose: "kit", summary: "Time, outside temperature, connectivity, profile.", driving: "No change.", Demo: StatusRow, wide: true },
];
