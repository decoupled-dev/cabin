"use client";

import { useScheme } from "@/components/scheme-provider";
import { LOOKS, type LookId } from "@/lib/looks";

/** A look's two signature colors (background + primary), read from generated CSS. */
export function LookSwatch({ look, className = "size-7" }: { look: LookId; className?: string }) {
  const { scheme } = useScheme();
  return (
    <span
      data-cabin-look={look}
      data-cabin-scheme={scheme}
      aria-hidden
      className={`relative inline-grid shrink-0 place-items-center rounded-full ring-1 ring-inset ring-line-strong ${className}`}
      style={{ background: "var(--cabin-look-background)" }}
    >
      <span className="size-[42%] rounded-full" style={{ background: "var(--cabin-look-primary)" }} />
    </span>
  );
}

export function LookPicker({
  value,
  onChange,
  className = "",
  size = "md",
}: {
  value: LookId;
  onChange: (look: LookId) => void;
  className?: string;
  size?: "md" | "sm";
}) {
  return (
    <div role="radiogroup" aria-label="Look preset" className={`flex flex-wrap gap-2 ${className}`}>
      {LOOKS.map((l) => {
        const on = l.id === value;
        return (
          <button
            key={l.id}
            type="button"
            role="radio"
            aria-checked={on}
            onClick={() => onChange(l.id)}
            className={`inline-flex items-center gap-2.5 rounded-full font-semibold transition-[background-color,color,box-shadow] duration-200 ease-cabin ${
              size === "md" ? "h-11 pl-1.5 pr-4 text-small" : "h-9 pl-1 pr-3 text-[0.8125rem]"
            } ${on ? "bg-ink text-bg" : "text-ink-2 ring-1 ring-inset ring-line hover:text-ink hover:ring-line-strong"}`}
          >
            <LookSwatch look={l.id} className={size === "md" ? "size-8" : "size-7"} />
            {l.name}
          </button>
        );
      })}
    </div>
  );
}

export function Segmented<T extends string>({
  value,
  onChange,
  options,
  label,
  className = "",
}: {
  value: T;
  onChange: (v: T) => void;
  options: readonly { value: T; label: string }[];
  label: string;
  className?: string;
}) {
  return (
    <div role="radiogroup" aria-label={label} className={`inline-flex rounded-full bg-surface p-1 ${className}`}>
      {options.map((o) => {
        const on = o.value === value;
        return (
          <button
            key={o.value}
            type="button"
            role="radio"
            aria-checked={on}
            onClick={() => onChange(o.value)}
            className={`h-9 rounded-full px-4 text-small font-semibold transition-[background-color,color] duration-200 ease-cabin ${
              on ? "bg-ink text-bg" : "text-ink-2 hover:text-ink"
            }`}
          >
            {o.label}
          </button>
        );
      })}
    </div>
  );
}
