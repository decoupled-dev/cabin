"use client";

/**
 * Web renderings of the Cabin kit primitives for the component workbench.
 * They mirror the Compose components in `cabin-compose` (`compose.kit`):
 * same anatomy, sizes in dp, look roles and gating. Stand-ins for review,
 * not a shipped web library.
 */

import {
  createContext,
  useContext,
  useEffect,
  useRef,
  useState,
  type CSSProperties,
  type ReactNode,
} from "react";
import { gate, type Disposition, type DriveState, type Interaction } from "@/lib/gate";

/* ------------------------------------------------------------------ */
/* Workbench context: drive state in, event log out                     */
/* ------------------------------------------------------------------ */

type Bench = { drive: DriveState; log: (line: string) => void };
export const BenchContext = createContext<Bench>({ drive: "parked", log: () => {} });

export function useGate(interaction: Interaction): Disposition {
  return gate(interaction, useContext(BenchContext).drive);
}

/** Gate plus a logger: `run("label", fn)` fires only when the engine allows. */
function useControl(interaction: Interaction, name: string) {
  const { drive, log } = useContext(BenchContext);
  const d = gate(interaction, drive);
  const run = (what: string, fn?: () => void) => () => {
    if (d !== "allow") {
      log(`${name}: blocked, ${interaction} while ${drive}`);
      return;
    }
    fn?.();
    log(`${name}: ${what}`);
  };
  return { d, allowed: d === "allow", run };
}

function cx(...names: (string | false | null | undefined)[]) {
  return names.filter(Boolean).join(" ");
}

/* ------------------------------------------------------------------ */
/* Icons (24 grid, round 2 px strokes, like CabinIcons)                 */
/* ------------------------------------------------------------------ */

const PATHS = {
  check: "M5 12.5l4.5 4.5L19 7.5",
  plus: "M12 5v14M5 12h14",
  minus: "M5 12h14",
  close: "M6 6l12 12M18 6L6 18",
  search: "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4",
  mic: "M12 3a3 3 0 0 0-3 3v6a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5 11a7 7 0 0 0 14 0M12 18v3",
  lock: "M5 11h14v10H5zM8 11V8a4 4 0 0 1 8 0v3",
  up: "M6 15l6-6 6 6",
  down: "M6 9l6 6 6-6",
  back: "M15 5l-7 7 7 7",
  forward: "M9 5l7 7-7 7",
  backspace: "M9 5h11v14H9l-6-7zM13 10l4 4M17 10l-4 4",
  more: "M5 12h.01M12 12h.01M19 12h.01",
  info: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v6M12 7.5h.01",
  warning: "M12 4l9 16H3zM12 10v4M12 17h.01",
  error: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM9 9l6 6M15 9l-6 6",
  offline: "M3 9a14 14 0 0 1 18 0M6.5 12.5a9 9 0 0 1 11 0M10 16a4 4 0 0 1 4 0M4 4l16 16",
  user: "M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4 21a8 8 0 0 1 16 0",
  inbox: "M4 13l3-8h10l3 8v6H4zM4 13h5l1 3h4l1-3h5",
  home: "M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z",
  music: "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0 3 3 0 0 1 6 0zM20 16a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
  phone: "M5 3h4l2 5-3 2a12 12 0 0 0 6 6l2-3 5 2v4a2 2 0 0 1-2 2A17 17 0 0 1 3 5a2 2 0 0 1 2-2z",
  nav: "M12 2l7 19-7-4-7 4z",
  fan: "M3 8h11a3 3 0 1 0-3-3M3 12h16a3 3 0 1 1-3 3M3 16h8",
  settings: "M4 7h10M18 7h2M4 17h2M10 17h10M16 4.5v5M8 14.5v5",
  trunk: "M3 17h18M5 17l2-8h10l2 8M9 9l1-3h4l1 3",
  bolt: "M13 3L5 13h6l-1 8 8-10h-6z",
  edit: "M4 20l4-1 11-11-3-3L5 16zM14 7l3 3",
  wifi: "M3 9a14 14 0 0 1 18 0M6.5 12.5a9 9 0 0 1 11 0M10 16a4 4 0 0 1 4 0",
} as const;
export type IconName = keyof typeof PATHS;

export function Ico({ name, size = 32, className }: { name: IconName; size?: number; className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={size}
      height={size}
      fill="none"
      stroke="currentColor"
      strokeWidth={2}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden
      className={className}
      style={{ flex: "none" }}
    >
      <path d={PATHS[name]} />
    </svg>
  );
}

/* ------------------------------------------------------------------ */
/* Actions                                                              */
/* ------------------------------------------------------------------ */

export function CabinButton({
  children,
  icon,
  kind = "tonal",
  interaction,
  onClick,
  name = "CabinButton",
  style,
  label,
}: {
  children?: ReactNode;
  icon?: IconName;
  kind?: "filled" | "tonal" | "plain";
  interaction: Interaction;
  onClick?: () => void;
  name?: string;
  style?: CSSProperties;
  label?: string;
}) {
  const c = useControl(interaction, name);
  return (
    <button
      type="button"
      aria-label={label}
      aria-disabled={!c.allowed}
      className={cx(
        "h-btn k-btn",
        kind === "filled" ? "h-btn-primary" : kind === "tonal" ? "h-btn-tonal" : "h-btn-ghost",
        !children && "k-btn-icon",
        !c.allowed && "h-gated",
      )}
      style={style}
      onClick={c.run("onClick", onClick)}
    >
      {icon ? <Ico name={icon} size={children ? 28 : 34} /> : null}
      {children}
    </button>
  );
}

export function CabinToggleButton({
  checked,
  onChange,
  interaction,
  icon,
  children,
  name = "CabinToggleButton",
}: {
  checked: boolean;
  onChange: (v: boolean) => void;
  interaction: Interaction;
  icon?: IconName;
  children: ReactNode;
  name?: string;
}) {
  const c = useControl(interaction, name);
  return (
    <button
      type="button"
      aria-pressed={checked}
      aria-disabled={!c.allowed}
      className={cx("h-btn h-btn-tonal k-btn", checked && "h-on", !c.allowed && "h-gated")}
      onClick={c.run(`onCheckedChange(${!checked})`, () => onChange(!checked))}
    >
      {icon ? <Ico name={icon} size={28} /> : null}
      {children}
    </button>
  );
}

export function CabinSegmentedControl<T extends string>({
  options,
  value,
  onChange,
  interaction,
  name = "CabinSegmentedControl",
}: {
  options: readonly T[];
  value: T;
  onChange: (v: T) => void;
  interaction: Interaction;
  name?: string;
}) {
  const c = useControl(interaction, name);
  return (
    <div role="radiogroup" className={cx("k-track", !c.allowed && "h-gated")}>
      {options.map((o) => (
        <button
          key={o}
          type="button"
          role="radio"
          aria-checked={o === value}
          aria-disabled={!c.allowed}
          className={cx("k-seg h-label", o === value && "h-on")}
          onClick={c.run(`onSelect(${o})`, () => onChange(o))}
        >
          {o}
        </button>
      ))}
    </div>
  );
}

export function CabinHoldToConfirmButton({
  children,
  onConfirm,
  interaction,
  holdMs = 1200,
}: {
  children: ReactNode;
  onConfirm: () => void;
  interaction: Interaction;
  holdMs?: number;
}) {
  const c = useControl(interaction, "CabinHoldToConfirmButton");
  const [holding, setHolding] = useState(false);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const stop = () => {
    if (timer.current) clearTimeout(timer.current);
    timer.current = null;
    setHolding(false);
  };
  useEffect(() => stop, []);
  const start = () => {
    if (!c.allowed) {
      c.run("")();
      return;
    }
    setHolding(true);
    timer.current = setTimeout(() => {
      stop();
      c.run("onConfirm", onConfirm)();
    }, holdMs);
  };
  return (
    <button
      type="button"
      aria-disabled={!c.allowed}
      className={cx("h-btn h-btn-tonal k-btn k-hold", !c.allowed && "h-gated")}
      onPointerDown={start}
      onPointerUp={stop}
      onPointerLeave={stop}
      onKeyDown={(e) => (e.key === "Enter" || e.key === " ") && !e.repeat && start()}
      onKeyUp={stop}
    >
      <span className="k-hold-fill" style={{ transitionDuration: holding ? `${holdMs}ms` : "160ms", width: holding ? "100%" : "0%" }} />
      <span className="k-hold-label">{children}</span>
    </button>
  );
}

export function CabinChip({
  children,
  selected,
  onClick,
  interaction,
  icon,
}: {
  children: ReactNode;
  selected?: boolean;
  onClick?: () => void;
  interaction: Interaction;
  icon?: IconName;
}) {
  const c = useControl(interaction, "CabinChip");
  return (
    <button
      type="button"
      aria-pressed={selected}
      aria-disabled={!c.allowed}
      className={cx("k-chip-hit", !c.allowed && "h-gated")}
      onClick={c.run("onClick", onClick)}
    >
      <span className={cx("k-chip h-label", selected && "h-on")}>
        {icon ? <Ico name={icon} size={24} /> : null}
        {children}
      </span>
    </button>
  );
}

export function CabinActionSlot({
  action,
  editing,
  onClick,
  onEdit,
  interaction,
}: {
  action: { icon: IconName; label: string } | null;
  editing?: boolean;
  onClick?: () => void;
  onEdit?: () => void;
  interaction: Interaction;
}) {
  const use = useControl(interaction, "CabinActionSlot");
  const edit = useControl("ParkedOnly", "CabinActionSlot");
  const c = editing || !action ? edit : use;
  return (
    <button
      type="button"
      aria-disabled={!c.allowed}
      className={cx("k-slot", !action && "k-slot-empty", !c.allowed && "h-gated")}
      onClick={editing || !action ? edit.run("onEdit", onEdit) : use.run("onClick", onClick)}
    >
      <Ico name={action ? action.icon : "plus"} size={32} />
      <span className="k-slot-label">{action ? action.label : "Add shortcut"}</span>
      {editing && action ? (
        <span className="k-slot-badge">
          <Ico name="edit" size={16} />
        </span>
      ) : null}
    </button>
  );
}

export function CabinMenu({
  items,
  interaction,
  maxItems = 5,
}: {
  items: { icon?: IconName; label: string }[];
  interaction: Interaction;
  maxItems?: number;
}) {
  const [open, setOpen] = useState(false);
  const c = useControl(interaction, "CabinMenu");
  return (
    <div className="k-menu-anchor">
      <CabinButton icon="more" label="More actions" interaction={interaction} name="CabinMenu" onClick={() => setOpen((o) => !o)} />
      {open ? (
        <div role="menu" className="k-menu">
          {items.slice(0, maxItems).map((it) => (
            <button
              key={it.label}
              type="button"
              role="menuitem"
              className="k-menu-item"
              onClick={c.run(`onClick(${it.label})`, () => setOpen(false))}
            >
              {it.icon ? <Ico name={it.icon} size={28} /> : null}
              {it.label}
            </button>
          ))}
        </div>
      ) : null}
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Selection                                                            */
/* ------------------------------------------------------------------ */

export function CabinSwitch({
  checked,
  onChange,
  interaction,
  label,
}: {
  checked: boolean;
  onChange: (v: boolean) => void;
  interaction: Interaction;
  label?: string;
}) {
  const c = useControl(interaction, "CabinSwitch");
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={label}
      aria-disabled={!c.allowed}
      className={cx("k-switch-hit", !c.allowed && "h-gated")}
      onClick={c.run(`onCheckedChange(${!checked})`, () => onChange(!checked))}
    >
      <span className={cx("k-switch", checked && "k-switch-on")}>
        <span className="k-switch-thumb" />
      </span>
    </button>
  );
}

export function CabinCheckbox({
  checked,
  onChange,
  interaction,
  label,
}: {
  checked: boolean;
  onChange: (v: boolean) => void;
  interaction: Interaction;
  label: string;
}) {
  const c = useControl(interaction, "CabinCheckbox");
  return (
    <button
      type="button"
      role="checkbox"
      aria-checked={checked}
      aria-disabled={!c.allowed}
      className={cx("k-check-row", !c.allowed && "h-gated")}
      onClick={c.run(`onCheckedChange(${!checked})`, () => onChange(!checked))}
    >
      <span className={cx("k-check", checked && "k-check-on")}>{checked ? <Ico name="check" size={28} /> : null}</span>
      <span className="h-body">{label}</span>
    </button>
  );
}

export function CabinRadioGroup<T extends string>({
  options,
  value,
  onChange,
  interaction,
}: {
  options: readonly T[];
  value: T;
  onChange: (v: T) => void;
  interaction: Interaction;
}) {
  const c = useControl(interaction, "CabinRadioGroup");
  return (
    <div role="radiogroup" className={cx("k-col", !c.allowed && "h-gated")}>
      {options.map((o) => (
        <button
          key={o}
          type="button"
          role="radio"
          aria-checked={o === value}
          aria-disabled={!c.allowed}
          className="k-check-row"
          onClick={c.run(`onSelect(${o})`, () => onChange(o))}
        >
          <span className={cx("k-radio", o === value && "k-radio-on")} />
          <span className="h-body">{o}</span>
        </button>
      ))}
    </div>
  );
}

export function CabinMultiPositionSelector({
  level,
  max,
  onChange,
  interaction,
  labels,
}: {
  level: number;
  max: number;
  onChange: (l: number) => void;
  interaction: Interaction;
  labels: (l: number) => string;
}) {
  const c = useControl(interaction, "CabinMultiPositionSelector");
  return (
    <div role="radiogroup" className={cx("k-track", !c.allowed && "h-gated")}>
      {Array.from({ length: max + 1 }, (_, l) => (
        <button
          key={l}
          type="button"
          role="radio"
          aria-checked={l === level}
          aria-disabled={!c.allowed}
          className={cx("k-seg h-label", l === level && "h-on")}
          onClick={c.run(`onLevelChange(${l})`, () => onChange(l))}
        >
          {labels(l)}
        </button>
      ))}
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Input                                                                */
/* ------------------------------------------------------------------ */

export function CabinStepper({
  value,
  onStep,
  interaction,
  name = "CabinStepper",
}: {
  value: string;
  onStep: (d: number) => void;
  interaction: Interaction;
  name?: string;
}) {
  const c = useControl(interaction, name);
  return (
    <div className={cx("k-stepper", !c.allowed && "h-gated")}>
      <button type="button" aria-label="Decrease" aria-disabled={!c.allowed} className="h-btn h-btn-ghost k-step-btn" onClick={c.run("onDecrement", () => onStep(-1))}>
        <Ico name="minus" size={28} />
      </button>
      <span className="k-step-value">{value}</span>
      <button type="button" aria-label="Increase" aria-disabled={!c.allowed} className="h-btn h-btn-ghost k-step-btn" onClick={c.run("onIncrement", () => onStep(1))}>
        <Ico name="plus" size={28} />
      </button>
    </div>
  );
}

/**
 * Slider with tap-to-set and stepped drag. When its interaction is not
 * allowed but the substitute is, it becomes a stepper: precision drag is
 * unsafe in motion.
 */
export function CabinSlider({
  value,
  onChange,
  min,
  max,
  step,
  interaction,
  substituteInteraction,
  format,
}: {
  value: number;
  onChange: (v: number) => void;
  min: number;
  max: number;
  step: number;
  interaction: Interaction;
  substituteInteraction?: Interaction;
  format: (v: number) => string;
}) {
  const c = useControl(interaction, "CabinSlider");
  const sub = useGate(substituteInteraction ?? interaction);
  const ref = useRef<HTMLDivElement>(null);
  const clamp = (v: number) => Math.min(max, Math.max(min, Math.round(v / step) * step));
  if (!c.allowed && substituteInteraction && sub === "allow") {
    return (
      <div className="k-col">
        <CabinStepper
          name="CabinSlider (stepper substitute)"
          value={format(value)}
          interaction={substituteInteraction}
          onStep={(d) => onChange(clamp(value + d * step))}
        />
      </div>
    );
  }
  const setFrom = (clientX: number) => {
    const r = ref.current!.getBoundingClientRect();
    const f = Math.min(1, Math.max(0, (clientX - r.left) / r.width));
    const next = clamp(min + f * (max - min));
    if (next !== value) c.run(`onValueChange(${format(next)})`, () => onChange(next))();
  };
  const frac = (value - min) / (max - min);
  return (
    <div
      ref={ref}
      role="slider"
      tabIndex={0}
      aria-valuemin={min}
      aria-valuemax={max}
      aria-valuenow={value}
      aria-valuetext={format(value)}
      aria-disabled={!c.allowed}
      className={cx("k-slider", !c.allowed && "h-gated")}
      onPointerDown={(e) => {
        if (!c.allowed) return c.run("")();
        e.currentTarget.setPointerCapture(e.pointerId);
        setFrom(e.clientX);
      }}
      onPointerMove={(e) => e.buttons === 1 && c.allowed && setFrom(e.clientX)}
      onKeyDown={(e) => {
        const d = e.key === "ArrowRight" || e.key === "ArrowUp" ? 1 : e.key === "ArrowLeft" || e.key === "ArrowDown" ? -1 : 0;
        if (d) c.run(`onValueChange(${format(clamp(value + d * step))})`, () => onChange(clamp(value + d * step)))();
      }}
    >
      <div className="k-slider-track">
        <div className="k-slider-fill" style={{ width: `${frac * 100}%` }} />
      </div>
      <div className="k-slider-thumb" style={{ left: `calc(${frac} * (100% - 44px))` }} />
    </div>
  );
}

export function CabinTextField({
  value,
  onChange,
  placeholder,
  interaction = "OpenKeyboard",
  search,
  voice = true,
  maxLength,
}: {
  value: string;
  onChange: (v: string) => void;
  placeholder: string;
  interaction?: Interaction;
  search?: boolean;
  voice?: boolean;
  maxLength?: number;
}) {
  const name = search ? "CabinSearchField" : "CabinTextField";
  const c = useControl(interaction, name);
  const mic = useControl("NavigateSimple", name);
  return (
    <div className="k-field">
      {search ? <Ico name="search" size={28} className="h-variant" /> : null}
      {c.allowed ? (
        <input
          className="k-field-input"
          value={value}
          maxLength={maxLength}
          placeholder={placeholder}
          onChange={(e) => {
            onChange(e.target.value);
            c.run(`onValueChange("${e.target.value}")`)();
          }}
        />
      ) : (
        <span className="k-field-hint">
          <Ico name="lock" size={24} />
          {search ? "Search by voice while driving" : "Typing opens when parked"}
        </span>
      )}
      {c.allowed && search && value ? (
        <button type="button" aria-label="Clear" className="h-btn h-btn-ghost k-field-btn" onClick={c.run("onClear", () => onChange(""))}>
          <Ico name="close" size={26} />
        </button>
      ) : null}
      {voice ? (
        <button type="button" aria-label="Speak" className={cx("h-btn k-field-btn", c.allowed ? "h-btn-ghost" : "h-btn-primary")} onClick={mic.run("onVoiceRequest")}>
          <Ico name="mic" size={26} />
        </button>
      ) : null}
    </div>
  );
}

export function CabinPinField({ length, filled, error }: { length: number; filled: number; error?: boolean }) {
  return (
    <div className={cx("k-pin", error && "k-pin-error")} role="img" aria-label={`${filled} of ${length} digits entered`}>
      {Array.from({ length }, (_, i) => (
        <span key={i} className={cx("k-pin-dot", i < filled && "k-pin-dot-on")} />
      ))}
    </div>
  );
}

export function CabinNumericKeypad({
  onDigit,
  onDelete,
  onDone,
  interaction,
  dial,
}: {
  onDigit: (d: string) => void;
  onDelete?: () => void;
  onDone?: () => void;
  interaction: Interaction;
  dial?: boolean;
}) {
  const name = dial ? "CabinDialPad" : "CabinNumericKeypad";
  const c = useControl(interaction, name);
  const letters: Record<string, string> = { "2": "ABC", "3": "DEF", "4": "GHI", "5": "JKL", "6": "MNO", "7": "PQRS", "8": "TUV", "9": "WXYZ", "0": "+" };
  const keys = dial ? ["1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"] : ["1", "2", "3", "4", "5", "6", "7", "8", "9", "del", "0", "ok"];
  return (
    <div className={cx("k-keypad", !c.allowed && "h-gated")}>
      {keys.map((k) => (
        <button
          key={k}
          type="button"
          aria-disabled={!c.allowed}
          aria-label={k === "del" ? "Delete" : k === "ok" ? "Done" : k}
          className={cx("h-btn k-key", k === "ok" ? "h-btn-primary" : "h-btn-tonal")}
          onClick={
            k === "del" ? c.run("onDelete", onDelete) : k === "ok" ? c.run("onDone", onDone) : c.run(`onKey(${k})`, () => onDigit(k))
          }
        >
          {k === "del" ? <Ico name="backspace" size={30} /> : k === "ok" ? <Ico name="check" size={30} /> : <span className="k-key-digit">{k}</span>}
          {dial && letters[k] ? <span className="k-key-sub">{letters[k]}</span> : null}
        </button>
      ))}
    </div>
  );
}

export function CabinPicker({
  items,
  index,
  onChange,
  interaction,
  name = "CabinPicker",
}: {
  items: readonly string[];
  index: number;
  onChange: (i: number) => void;
  interaction: Interaction;
  name?: string;
}) {
  const c = useControl(interaction, name);
  const at = (i: number) => items[(i + items.length) % items.length];
  const go = (d: number) => c.run(`onSelect(${at(index + d)})`, () => onChange((index + d + items.length) % items.length));
  return (
    <div className={cx("k-picker", !c.allowed && "h-gated")}>
      <button type="button" aria-label="Previous" aria-disabled={!c.allowed} className="h-btn h-btn-ghost k-picker-btn" onClick={go(-1)}>
        <Ico name="up" size={30} />
      </button>
      <span className="k-picker-side">{at(index - 1)}</span>
      <span className="k-picker-current">{at(index)}</span>
      <span className="k-picker-side">{at(index + 1)}</span>
      <button type="button" aria-label="Next" aria-disabled={!c.allowed} className="h-btn h-btn-ghost k-picker-btn" onClick={go(1)}>
        <Ico name="down" size={30} />
      </button>
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Surfaces, lists, navigation                                          */
/* ------------------------------------------------------------------ */

export function CabinPanel({ children, style }: { children: ReactNode; style?: CSSProperties }) {
  return (
    <div className="h-panel" style={style}>
      {children}
    </div>
  );
}

export function CabinCard({
  children,
  selected,
  onClick,
  interaction,
  style,
}: {
  children: ReactNode;
  selected?: boolean;
  onClick?: () => void;
  interaction: Interaction;
  style?: CSSProperties;
}) {
  const c = useControl(interaction, "CabinCard");
  return (
    <button
      type="button"
      aria-pressed={selected}
      aria-disabled={!c.allowed}
      className={cx("h-panel k-card", selected && "h-on", !c.allowed && "h-gated")}
      style={style}
      onClick={c.run("onClick", onClick)}
    >
      {children}
    </button>
  );
}

export const CabinDivider = () => <div className="k-divider" role="separator" />;

export function CabinSectionHeader({ children, trailing }: { children: ReactNode; trailing?: ReactNode }) {
  return (
    <div className="k-section-header">
      <span className="h-label h-variant" role="heading" aria-level={3}>
        {children}
      </span>
      {trailing}
    </div>
  );
}

export function CabinKeyValueRow({ label, value, tone }: { label: string; value: string; tone?: "warning" | "charging" }) {
  return (
    <div className="k-kv">
      <span className="h-body h-variant">{label}</span>
      <span className={cx("h-body k-kv-value", tone === "warning" && "h-warning", tone === "charging" && "h-charging")}>{value}</span>
    </div>
  );
}

export type Trailing =
  | { kind: "none" }
  | { kind: "chevron" }
  | { kind: "text"; value: string }
  | { kind: "switch"; checked: boolean }
  | { kind: "checkbox"; checked: boolean }
  | { kind: "radio"; selected: boolean };

export function CabinListItem({
  headline,
  supporting,
  icon,
  trailing = { kind: "none" },
  onClick,
  interaction,
  selected,
}: {
  headline: string;
  supporting?: string;
  icon?: IconName;
  trailing?: Trailing;
  onClick?: () => void;
  interaction: Interaction;
  selected?: boolean;
}) {
  const c = useControl(interaction, "CabinListItem");
  return (
    <button
      type="button"
      aria-disabled={!c.allowed}
      className={cx("k-item", selected && "h-on", !c.allowed && "h-gated")}
      onClick={c.run(`onClick(${headline})`, onClick)}
    >
      {icon ? <Ico name={icon} size={32} className="h-variant" /> : null}
      <span className="k-item-text">
        <span className="h-title-sm k-ellipsis">{headline}</span>
        {supporting ? <span className="h-body h-variant k-ellipsis">{supporting}</span> : null}
      </span>
      {trailing.kind === "chevron" ? <Ico name="forward" size={28} className="h-muted" /> : null}
      {trailing.kind === "text" ? <span className="h-body h-variant">{trailing.value}</span> : null}
      {trailing.kind === "switch" ? (
        <span className={cx("k-switch", trailing.checked && "k-switch-on")}>
          <span className="k-switch-thumb" />
        </span>
      ) : null}
      {trailing.kind === "checkbox" ? (
        <span className={cx("k-check", trailing.checked && "k-check-on")}>{trailing.checked ? <Ico name="check" size={28} /> : null}</span>
      ) : null}
      {trailing.kind === "radio" ? <span className={cx("k-radio", trailing.selected && "k-radio-on")} /> : null}
    </button>
  );
}

/** Paged list: page buttons instead of free scrolling, and an optional content limit. */
export function CabinPagedList({
  items,
  pageSize,
  contentLimit,
  renderItem,
}: {
  items: readonly string[];
  pageSize: number;
  contentLimit?: number;
  renderItem: (item: string) => ReactNode;
}) {
  const c = useControl("NavigateSimple", "CabinPagedList");
  const limited = contentLimit !== undefined && items.length > contentLimit;
  const shown = limited ? items.slice(0, contentLimit) : items;
  const pages = Math.max(1, Math.ceil(shown.length / pageSize));
  const [page, setPage] = useState(0);
  const p = Math.min(page, pages - 1);
  const slice = shown.slice(p * pageSize, p * pageSize + pageSize);
  return (
    <div className="k-paged">
      <div className="k-paged-rail">
        <button type="button" aria-label="Page up" aria-disabled={p === 0} className={cx("h-btn h-btn-tonal k-btn-icon", p === 0 && "h-gated")} onClick={p === 0 ? undefined : c.run("page up", () => setPage(p - 1))}>
          <Ico name="up" size={32} />
        </button>
        <div className="k-paged-pos">
          <div className="k-paged-thumb" style={{ height: `${100 / pages}%`, top: `${(p / pages) * 100}%` }} />
        </div>
        <button type="button" aria-label="Page down" aria-disabled={p >= pages - 1} className={cx("h-btn h-btn-tonal k-btn-icon", p >= pages - 1 && "h-gated")} onClick={p >= pages - 1 ? undefined : c.run("page down", () => setPage(p + 1))}>
          <Ico name="down" size={32} />
        </button>
      </div>
      <div className="k-paged-items">
        {slice.map((it) => (
          <div key={it}>{renderItem(it)}</div>
        ))}
        {limited && p === pages - 1 ? (
          <div className="h-restricted" style={{ marginTop: 8 }}>
            <Ico name="lock" size={28} />
            <span>More when parked</span>
          </div>
        ) : null}
      </div>
    </div>
  );
}

export function CabinGrid({ cells, columns, interaction }: { cells: { icon: IconName; label: string }[]; columns: number; interaction: Interaction }) {
  const c = useControl(interaction, "CabinGrid");
  return (
    <div className="k-grid" style={{ gridTemplateColumns: `repeat(${columns}, 1fr)` }}>
      {cells.map((cell) => (
        <button key={cell.label} type="button" aria-disabled={!c.allowed} className={cx("k-cell", !c.allowed && "h-gated")} onClick={c.run(`onClick(${cell.label})`)}>
          <Ico name={cell.icon} size={40} />
          <span className="h-label">{cell.label}</span>
        </button>
      ))}
    </div>
  );
}

export function CabinTabs({
  tabs,
  index,
  onChange,
  interaction,
}: {
  tabs: readonly string[];
  index: number;
  onChange: (i: number) => void;
  interaction: Interaction;
}) {
  const c = useControl(interaction, "CabinTabs");
  return (
    <div role="tablist" className="k-tabs">
      {tabs.map((t, i) => (
        <button key={t} type="button" role="tab" aria-selected={i === index} className={cx("k-tab h-label", i === index && "h-on")} onClick={c.run(`onSelect(${t})`, () => onChange(i))}>
          {t}
        </button>
      ))}
    </div>
  );
}

export function CabinAppBar({
  title,
  nav = "back",
  actions = [],
  tabs,
  progress,
}: {
  title: string;
  nav?: "none" | "back" | "close";
  actions?: { icon: IconName; label: string; interaction: Interaction }[];
  tabs?: ReactNode;
  progress?: number;
}) {
  return (
    <div className="k-appbar">
      <div className="k-appbar-row">
        {nav !== "none" ? <CabinButton name="CabinAppBar" kind="plain" icon={nav === "back" ? "back" : "close"} label={nav === "back" ? "Back" : "Close"} interaction="NavigateSimple" /> : null}
        <span className="h-title k-ellipsis" style={{ flex: tabs ? "none" : 1 }}>
          {title}
        </span>
        {tabs ? <div style={{ flex: 1, display: "flex", justifyContent: "center" }}>{tabs}</div> : null}
        {actions.slice(0, 3).map((a) => (
          <CabinButton key={a.label} name={`CabinAppBar action ${a.label}`} kind="plain" icon={a.icon} label={a.label} interaction={a.interaction} />
        ))}
      </div>
      {progress !== undefined ? (
        <div className="h-bar" style={{ borderRadius: 0 }}>
          <div className="h-bar-fill" style={{ width: `${progress * 100}%`, transition: "none" }} />
        </div>
      ) : null}
    </div>
  );
}

export function CabinPageIndicator({ count, current }: { count: number; current: number }) {
  return (
    <div className="k-pages" role="img" aria-label={`Page ${current + 1} of ${count}`}>
      {Array.from({ length: count }, (_, i) => (
        <span key={i} className={cx("k-page-dot", i === current && "k-page-dot-on")} />
      ))}
    </div>
  );
}

export function CabinNavigationRail({
  items,
  index,
  onChange,
  interaction,
}: {
  items: { icon: IconName; label: string }[];
  index: number;
  onChange: (i: number) => void;
  interaction: Interaction;
}) {
  const c = useControl(interaction, "CabinNavigationRail");
  return (
    <nav className="k-rail">
      {items.map((it, i) => (
        <button key={it.label} type="button" aria-current={i === index} className={cx("k-rail-item", i === index && "h-on")} onClick={c.run(`onSelect(${it.label})`, () => onChange(i))}>
          <Ico name={it.icon} size={32} />
          <span>{it.label}</span>
        </button>
      ))}
    </nav>
  );
}

export function CabinExpandableSection({
  title,
  expanded,
  onChange,
  interaction,
  children,
}: {
  title: string;
  expanded: boolean;
  onChange: (v: boolean) => void;
  interaction: Interaction;
  children: ReactNode;
}) {
  const c = useControl(interaction, "CabinExpandableSection");
  return (
    <div className="k-expand">
      <button type="button" aria-expanded={expanded} className="k-expand-head" onClick={c.run(`onExpandedChange(${!expanded})`, () => onChange(!expanded))}>
        <span className="h-title-sm">{title}</span>
        <Ico name={expanded ? "up" : "down"} size={28} className="h-variant" />
      </button>
      {expanded ? <div className="k-expand-body">{children}</div> : null}
    </div>
  );
}

/** Sheet over a scrim, drawn inside its stage so it never covers the bars. */
export function CabinSheet({
  open,
  onClose,
  side = "end",
  children,
}: {
  open: boolean;
  onClose: () => void;
  side?: "end" | "bottom";
  children: ReactNode;
}) {
  const c = useControl("NavigateSimple", "CabinSheet");
  return (
    <>
      <button type="button" aria-label="Dismiss" tabIndex={open ? 0 : -1} className={cx("k-scrim", open && "k-scrim-on")} onClick={c.run("onDismissRequest", onClose)} />
      <div className={cx("k-sheet", side === "bottom" ? "k-sheet-bottom" : "k-sheet-end", open && "k-sheet-on")} aria-hidden={!open}>
        {children}
      </div>
    </>
  );
}

/* ------------------------------------------------------------------ */
/* Feedback and status                                                  */
/* ------------------------------------------------------------------ */

export type Severity = "info" | "success" | "warning" | "error";
const SEV_ICON: Record<Severity, IconName> = { info: "info", success: "check", warning: "warning", error: "error" };

export function CabinBanner({
  severity = "info",
  title,
  children,
  action,
  onDismiss,
}: {
  severity?: Severity;
  title?: string;
  children: ReactNode;
  action?: string;
  onDismiss?: () => void;
}) {
  return (
    <div className={cx("k-banner", `k-sev-${severity}`)} role={severity === "error" ? "alert" : "status"}>
      <Ico name={SEV_ICON[severity]} size={32} />
      <div className="k-banner-text">
        {title ? <span className="h-title-sm">{title}</span> : null}
        <span className="h-body">{children}</span>
      </div>
      {action ? (
        <CabinButton name="CabinBanner action" kind="plain" interaction="NavigateSimple" style={{ padding: "0 24px", fontWeight: 600 }}>
          {action}
        </CabinButton>
      ) : null}
      {onDismiss ? <CabinButton name="CabinBanner dismiss" kind="plain" icon="close" label="Dismiss" interaction="NavigateSimple" onClick={onDismiss} /> : null}
    </div>
  );
}

export function CabinToast({ severity = "info", children, action }: { severity?: Severity; children: ReactNode; action?: string }) {
  return (
    <div className="k-toast" role="status">
      {severity !== "info" ? <Ico name={SEV_ICON[severity]} size={28} className={`k-sevtext-${severity}`} /> : null}
      <span className="h-body k-ellipsis">{children}</span>
      {action ? (
        <CabinButton name="CabinToast action" kind="plain" interaction="NavigateSimple" style={{ padding: "0 20px", fontWeight: 600, height: 60 }}>
          {action}
        </CabinButton>
      ) : null}
    </div>
  );
}

export function CabinDialog({
  title,
  text,
  confirm,
  dismiss,
  confirmInteraction,
  onClose,
}: {
  title: string;
  text?: string;
  confirm: string;
  dismiss?: string;
  confirmInteraction: Interaction;
  onClose: () => void;
}) {
  return (
    <div className="k-dialog" role="dialog" aria-label={title}>
      <span className="h-title" role="heading" aria-level={2}>
        {title}
      </span>
      {text ? <span className="h-body h-variant">{text}</span> : null}
      <div className="k-dialog-actions">
        {dismiss ? (
          <CabinButton name="CabinDialog dismiss" interaction="NavigateSimple" onClick={onClose} style={{ minWidth: 160, padding: "0 32px", fontWeight: 600 }}>
            {dismiss}
          </CabinButton>
        ) : null}
        <CabinButton name="CabinDialog confirm" kind="filled" interaction={confirmInteraction} onClick={onClose} style={{ minWidth: 160, padding: "0 32px", fontWeight: 600 }}>
          {confirm}
        </CabinButton>
      </div>
    </div>
  );
}

export function CabinProgressBar({ fraction, tone = "primary", thick }: { fraction: number; tone?: "primary" | "neutral" | "charging" | "warning"; thick?: boolean }) {
  return (
    <div className={cx("h-bar", thick && "h-bar-thick")} role="progressbar" aria-valuenow={Math.round(fraction * 100)} style={{ width: "100%" }}>
      <div className={cx("h-bar-fill", tone !== "primary" && `h-fill-${tone}`)} style={{ width: `${fraction * 100}%`, transition: "width 200ms" }} />
    </div>
  );
}

export function CabinProgressRing({ fraction, size = 64 }: { fraction?: number; size?: number }) {
  const r = (size - 8) / 2;
  const len = 2 * Math.PI * r;
  const f = fraction ?? 0.28;
  return (
    <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} role="progressbar" className={fraction === undefined ? "k-ring-spin" : undefined}>
      <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--surface-high)" strokeWidth={8} />
      <circle
        cx={size / 2}
        cy={size / 2}
        r={r}
        fill="none"
        stroke="var(--primary)"
        strokeWidth={8}
        strokeLinecap="round"
        strokeDasharray={`${len * f} ${len}`}
        transform={`rotate(-90 ${size / 2} ${size / 2})`}
      />
    </svg>
  );
}

export function CabinSkeleton({ width, height, radius }: { width: number | string; height: number; radius?: number }) {
  return <div className="k-skeleton" style={{ width, height, borderRadius: radius ?? "var(--r-md)" }} aria-hidden />;
}

export type StateKind = "empty" | "error" | "offline" | "signedOut" | "planExpired" | "noPermission" | "restricted";
const STATE_ICON: Record<StateKind, IconName> = { empty: "inbox", error: "error", offline: "offline", signedOut: "user", planExpired: "wifi", noPermission: "lock", restricted: "lock" };

export function CabinStateMessage({ kind, title, message, action }: { kind: StateKind; title: string; message?: string; action?: string }) {
  return (
    <div className="k-state">
      <Ico name={STATE_ICON[kind]} size={64} className={kind === "error" ? "k-sevtext-error" : "h-variant"} />
      <span className="h-title">{title}</span>
      {message ? <span className="h-body h-variant">{message}</span> : null}
      {action ? (
        <CabinButton name="CabinStateMessage action" interaction="NavigateSimple" style={{ padding: "0 32px", fontWeight: 600, marginTop: 8 }}>
          {action}
        </CabinButton>
      ) : null}
    </div>
  );
}

export function CabinRestrictedHint({ children }: { children: ReactNode }) {
  return (
    <div className="h-restricted" style={{ marginTop: 0 }}>
      <Ico name="lock" size={28} />
      <span>{children}</span>
    </div>
  );
}

export function CabinBadge({ count, max = 99 }: { count?: number; max?: number }) {
  if (count === undefined) return <span className="k-badge-dot" role="img" aria-label="New" />;
  return (
    <span className="k-badge" role="img" aria-label={`${count} new`}>
      {count > max ? `${max}+` : count}
    </span>
  );
}

export function CabinStatusPill({ children, severity = "info", icon }: { children: ReactNode; severity?: Severity; icon?: IconName }) {
  return (
    <span className={cx("k-pill h-label", `k-sev-${severity}`)}>
      {icon ? <Ico name={icon} size={22} /> : null}
      {children}
    </span>
  );
}

export function CabinStepProgress({ count, current }: { count: number; current: number }) {
  return (
    <div className="k-steps" role="img" aria-label={`Step ${current + 1} of ${count}`}>
      {Array.from({ length: count }, (_, i) => (
        <span key={i} className="k-steps-item">
          <span className={cx("k-step-node", i < current && "k-step-done", i === current && "k-step-current")}>{i < current ? <Ico name="check" size={24} /> : i + 1}</span>
          {i < count - 1 ? <span className={cx("k-step-line", i < current && "k-step-line-done")} /> : null}
        </span>
      ))}
    </div>
  );
}

export function CabinLevelDots({ level, max }: { level: number; max: number }) {
  return (
    <span className="h-dots" aria-hidden>
      {Array.from({ length: max }, (_, i) => (
        <span key={i} className={cx("h-dot", i < level && "h-dot-on")} style={{ width: 10, height: 10 }} />
      ))}
    </span>
  );
}

export type SignalState = "value" | "stale" | "unavailable" | "fault";
export function CabinSignalText({ state, value }: { state: SignalState; value: string }) {
  return (
    <span className={cx("h-num-lg", state === "stale" && "h-muted", state === "unavailable" && "h-muted", state === "fault" && "k-sevtext-error")}>
      {state === "unavailable" || state === "fault" ? "—" : value}
    </span>
  );
}
