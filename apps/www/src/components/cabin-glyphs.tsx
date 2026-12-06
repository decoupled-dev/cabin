/**
 * Cabin HMI glyphs for gallery demos — SVG only, currentColor.
 * No emoji transport, no dash placeholders as iconography.
 */

import type { ReactNode } from "react";

type GlyphProps = {
  className?: string;
  title?: string;
};

function Svg({
  children,
  className,
  title,
}: GlyphProps & { children: ReactNode }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden={title ? undefined : true}
      role={title ? "img" : undefined}
    >
      {title ? <title>{title}</title> : null}
      {children}
    </svg>
  );
}

export function GlyphHome({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path
        d="M4 11.5 12 4l8 7.5V20a1 1 0 0 1-1 1h-5.2v-5.5h-3.6V21H5a1 1 0 0 1-1-1v-8.5Z"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinejoin="round"
      />
    </Svg>
  );
}

export function GlyphMaps({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path
        d="M12 21s6-5.2 6-10.2A6 6 0 0 0 6 10.8C6 15.8 12 21 12 21Z"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinejoin="round"
      />
      <circle cx="12" cy="10.5" r="2.1" fill="currentColor" />
    </Svg>
  );
}

export function GlyphMedia({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <circle cx="12" cy="12" r="8.25" stroke="currentColor" strokeWidth="1.75" />
      <circle cx="12" cy="12" r="2.25" fill="currentColor" />
      <path
        d="M14.2 12V7.6l4 1.1"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </Svg>
  );
}

export function GlyphHvac({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path
        d="M12 3.5v17M8.2 6.2l7.6 11.6M15.8 6.2 8.2 17.8"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
      />
      <circle cx="12" cy="12" r="2" fill="currentColor" />
    </Svg>
  );
}

export function GlyphApps({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      {[5, 11, 17].flatMap((x) =>
        [5, 11, 17].map((y) => (
          <rect
            key={`${x}-${y}`}
            x={x - 1.6}
            y={y - 1.6}
            width="3.2"
            height="3.2"
            rx="0.7"
            fill="currentColor"
          />
        )),
      )}
    </Svg>
  );
}

export function GlyphPrev({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M18 6.5v11L9.5 12 18 6.5Z" fill="currentColor" />
      <path d="M6.5 6.5v11" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphNext({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M6 6.5v11L14.5 12 6 6.5Z" fill="currentColor" />
      <path d="M17.5 6.5v11" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphPlay({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M8.5 5.8v12.4L18.2 12 8.5 5.8Z" fill="currentColor" />
    </Svg>
  );
}

export function GlyphPause({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <rect x="7" y="6" width="3.5" height="12" rx="1" fill="currentColor" />
      <rect x="13.5" y="6" width="3.5" height="12" rx="1" fill="currentColor" />
    </Svg>
  );
}

export function GlyphMinus({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M6 12h12" stroke="currentColor" strokeWidth="2.25" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphPlus({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path
        d="M12 6v12M6 12h12"
        stroke="currentColor"
        strokeWidth="2.25"
        strokeLinecap="round"
      />
    </Svg>
  );
}

export function GlyphLock({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <rect x="5.5" y="10.5" width="13" height="9.5" rx="2" stroke="currentColor" strokeWidth="1.75" />
      <path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphDefrost({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M4 18c2.5-7 13.5-7 16 0" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
      <path
        d="M9 13.5c-.8-1 .8-2-.1-3.2M12 12.8c-.8-1 .8-2-.1-3.2M15 13.5c-.8-1 .8-2-.1-3.2"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
      />
    </Svg>
  );
}

export function GlyphLights({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M11 6.5c-3.5 0-5.5 2.5-5.5 5.5s2 5.5 5.5 5.5V6.5Z" stroke="currentColor" strokeWidth="1.75" strokeLinejoin="round" />
      <path d="M14 8h5M14 12h5M14 16h5" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphDriveMode({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M5 16a7 7 0 1 1 14 0" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
      <path d="m12 16 3.5-4.5" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphTurnRight({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M7 20v-7a3 3 0 0 1 3-3h8" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
      <path d="m14.5 6.5 3.5 3.5-3.5 3.5" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
    </Svg>
  );
}

export function GlyphSignal({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      {[4, 8, 12, 16].map((x, i) => (
        <rect
          key={x}
          x={x}
          y={16 - i * 3.2}
          width="2.4"
          height={4 + i * 3.2}
          rx="0.6"
          fill="currentColor"
        />
      ))}
    </Svg>
  );
}

export function GlyphInfo({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <circle cx="12" cy="12" r="8.5" stroke="currentColor" strokeWidth="1.75" />
      <path d="M12 11v5M12 7.8v.4" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphWarning({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M12 4 21 19.5H3L12 4Z" stroke="currentColor" strokeWidth="1.75" strokeLinejoin="round" />
      <path d="M12 10v4M12 16.8v.4" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphFault({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M8.5 3.5h7l5 5v7l-5 5h-7l-5-5v-7l5-5Z" stroke="currentColor" strokeWidth="1.75" strokeLinejoin="round" />
      <path d="M12 8v5M12 15.8v.4" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
    </Svg>
  );
}

export function GlyphBolt({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="M13 3 5 13.5h6l-1 7.5 8-10.5h-6l1-7.5Z" stroke="currentColor" strokeWidth="1.75" strokeLinejoin="round" />
    </Svg>
  );
}

export function GlyphChevronRight({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="m9.5 6 6 6-6 6" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
    </Svg>
  );
}

export function GlyphCheck({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <path d="m5.5 12.5 4 4 9-9" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
    </Svg>
  );
}

export function GlyphSettings({ className }: GlyphProps) {
  return (
    <Svg className={className}>
      <circle cx="12" cy="12" r="3" stroke="currentColor" strokeWidth="1.75" />
      <path
        d="M12 3v2.5M12 18.5V21M3 12h2.5M18.5 12H21M5.6 5.6l1.8 1.8M16.6 16.6l1.8 1.8M5.6 18.4l1.8-1.8M16.6 7.4l1.8-1.8"
        stroke="currentColor"
        strokeWidth="1.75"
        strokeLinecap="round"
      />
    </Svg>
  );
}

/** Artwork well placeholder — solid cabin glyph, never a hyphen. */
export function ArtworkWellMark({ className }: GlyphProps) {
  return (
    <Svg className={className} title="Artwork unavailable">
      <rect
        x="3.5"
        y="5"
        width="17"
        height="14"
        rx="2"
        stroke="currentColor"
        strokeWidth="1.5"
        opacity="0.55"
      />
      <circle cx="9" cy="10.5" r="1.6" fill="currentColor" opacity="0.7" />
      <path
        d="M12.5 15.5 9.8 12.2 7 15.5h10.5L14.2 11.8l-1.7 3.7Z"
        fill="currentColor"
        opacity="0.55"
      />
    </Svg>
  );
}

const SYSTEM_GLYPHS = {
  home: GlyphHome,
  maps: GlyphMaps,
  media: GlyphMedia,
  hvac: GlyphHvac,
  apps: GlyphApps,
} as const;

export type SystemGlyphId = keyof typeof SYSTEM_GLYPHS;

export function SystemGlyph({
  id,
  className,
}: {
  id: SystemGlyphId;
  className?: string;
}) {
  const G = SYSTEM_GLYPHS[id];
  return <G className={className} />;
}
