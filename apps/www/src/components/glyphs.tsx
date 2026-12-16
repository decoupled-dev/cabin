import type { ReactNode } from "react";

/**
 * Cabin glyph set for the marketing site. 24-unit grid, 1.75 stroke, round
 * joins. Web stand-ins for the Compose `CabinIcons`; not a shipped asset.
 */

type GlyphProps = { className?: string; title?: string };

function Svg({ className, title, children }: GlyphProps & { children: ReactNode }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.75}
      strokeLinecap="round"
      strokeLinejoin="round"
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

const g = (children: ReactNode) =>
  function Glyph(props: GlyphProps) {
    return <Svg {...props}>{children}</Svg>;
  };

export const GlyphHome = g(
  <path d="M4 11.2 12 4.5l8 6.7V19a1 1 0 0 1-1 1h-4.6v-5.4H9.6V20H5a1 1 0 0 1-1-1v-7.8Z" />,
);

export const GlyphNavigate = g(<path d="M4.5 11.2 19.5 4.5l-6.7 15-1.9-6.3-6.4-2Z" />);

export const GlyphMusic = g(
  <>
    <path d="M9 17.5V6.2l10-2.2v11.3" />
    <circle cx="6.6" cy="17.6" r="2.4" />
    <circle cx="16.6" cy="15.4" r="2.4" />
  </>,
);

export const GlyphPhone = g(
  <path d="M7 4h2.6l1.4 3.9-1.8 1.3a10.6 10.6 0 0 0 5.6 5.6l1.3-1.8L20 14.4V17a2 2 0 0 1-2.2 2A15 15 0 0 1 5 6.2 2 2 0 0 1 7 4Z" />,
);

export const GlyphFan = g(
  <>
    <circle cx="12" cy="12" r="1.6" />
    <path d="M12 10.4c-.2-3 .5-6.2 3-6.2 2.6 0 3 3 1 4.5-1.1.9-2.5 1.4-4 1.7Z" />
    <path
      d="M12 10.4c-.2-3 .5-6.2 3-6.2 2.6 0 3 3 1 4.5-1.1.9-2.5 1.4-4 1.7Z"
      transform="rotate(120 12 12)"
    />
    <path
      d="M12 10.4c-.2-3 .5-6.2 3-6.2 2.6 0 3 3 1 4.5-1.1.9-2.5 1.4-4 1.7Z"
      transform="rotate(240 12 12)"
    />
  </>,
);

export const GlyphBluetooth = g(<path d="m7 7.5 10 9L12 21V3l5 4.5-10 9" />);

export function GlyphSignal({ className }: GlyphProps) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden fill="currentColor">
      <rect x="3.5" y="15" width="3" height="5" rx="1" />
      <rect x="8.5" y="11.5" width="3" height="8.5" rx="1" />
      <rect x="13.5" y="8" width="3" height="12" rx="1" />
      <rect x="18.5" y="4.5" width="3" height="15.5" rx="1" opacity="0.35" />
    </svg>
  );
}

export const GlyphSeatHeat = g(
  <>
    <path d="M10.5 4.5c-1 3-1 6.5.2 9.5h6.3c.9 0 1.6.6 1.8 1.5l.7 3.5" />
    <path d="M9 19h10.5" />
    <path d="M4.6 18c.9-1.1.9-2.2 0-3.3s-.9-2.2 0-3.3" />
    <path d="M7.4 16.5c.9-1.1.9-2.2 0-3.3s-.9-2.2 0-3.3" />
  </>,
);

export const GlyphMinus = g(<path d="M6 12h12" />);
export const GlyphPlus = g(<path d="M12 6v12M6 12h12" />);
export const GlyphChevronUp = g(<path d="m7 14.5 5-5 5 5" />);
export const GlyphChevronDown = g(<path d="m7 9.5 5 5 5-5" />);
export const GlyphChevronRight = g(<path d="m9.5 7 5 5-5 5" />);

export const GlyphSnow = g(
  <>
    <path d="M12 3.5v17M4.6 7.75l14.8 8.5M4.6 16.25l14.8-8.5" />
    <path d="m9.6 5 2.4 1.8L14.4 5M9.6 19l2.4-1.8 2.4 1.8" />
  </>,
);

export const GlyphRecirculate = g(
  <>
    <path d="M4 15.5h13.2a2.8 2.8 0 0 0 0-5.6H8" />
    <path d="m10.5 7-2.8 2.9 2.8 2.9" />
    <path d="M4 19.5h16" />
  </>,
);

export const GlyphDefrost = g(
  <>
    <path d="M3.5 8.8Q12 4.3 20.5 8.8L18.6 18H5.4Z" />
    <path d="M9 15.4c-.7-.9.7-1.8 0-2.7s.7-1.8 0-2.7M12 15.4c-.7-.9.7-1.8 0-2.7s.7-1.8 0-2.7M15 15.4c-.7-.9.7-1.8 0-2.7s.7-1.8 0-2.7" />
  </>,
);

export const GlyphRearDefrost = g(
  <>
    <rect x="3.5" y="6" width="17" height="12" rx="2.5" />
    <path d="M9 15c-.7-.9.7-1.8 0-2.7s.7-1.8 0-2.7M12 15c-.7-.9.7-1.8 0-2.7s.7-1.8 0-2.7M15 15c-.7-.9.7-1.8 0-2.7s.7-1.8 0-2.7" />
  </>,
);

export const GlyphLock = g(
  <>
    <rect x="5" y="10.5" width="14" height="9.5" rx="2.2" />
    <path d="M8.2 10.5V8a3.8 3.8 0 0 1 7.6 0v2.5" />
  </>,
);

export const GlyphLights = g(
  <>
    <path d="M10.2 6.5C6.8 6.5 4.5 8.9 4.5 12s2.3 5.5 5.7 5.5c.8 0 1.4-.7 1.4-1.6V8.1c0-.9-.6-1.6-1.4-1.6Z" />
    <path d="M14.5 8.5h5M14.5 12h5M14.5 15.5h5" />
  </>,
);

export const GlyphDriveMode = g(
  <>
    <path d="M4.2 16.5a8.2 8.2 0 1 1 15.6 0" />
    <path d="m12 13.2 3.6-4.2" />
    <circle cx="12" cy="13.5" r="1.3" />
  </>,
);

export const GlyphTurnRight = g(
  <>
    <path d="M8 20.5v-7a4 4 0 0 1 4-4h7" />
    <path d="m15.5 5.8 3.7 3.7-3.7 3.7" />
  </>,
);

export const GlyphList = g(
  <>
    <path d="M9 7h11M9 12h11M9 17h7" />
    <circle cx="4.8" cy="7" r=".6" fill="currentColor" />
    <circle cx="4.8" cy="12" r=".6" fill="currentColor" />
    <circle cx="4.8" cy="17" r=".6" fill="currentColor" />
  </>,
);

export const GlyphLink = g(
  <>
    <path d="M10 14a4 4 0 0 0 5.7 0l3-3A4 4 0 0 0 13 5.3l-1 1" />
    <path d="M14 10a4 4 0 0 0-5.7 0l-3 3A4 4 0 0 0 11 18.7l1-1" />
  </>,
);

export const GlyphWarning = g(
  <>
    <path d="M10.3 4.6a2 2 0 0 1 3.4 0l7 12.2a2 2 0 0 1-1.7 3H5a2 2 0 0 1-1.7-3Z" />
    <path d="M12 9.5v4" />
    <circle cx="12" cy="16.6" r=".5" fill="currentColor" />
  </>,
);

export const GlyphPlug = g(
  <>
    <path d="M9 3.5V8M15 3.5V8M6.5 8h11v3a5.5 5.5 0 0 1-11 0Z" />
    <path d="M12 16.5v4" />
  </>,
);

export const GlyphBrake = g(
  <>
    <circle cx="12" cy="12" r="5.5" />
    <path d="M12 9.5v3" />
    <circle cx="12" cy="14.6" r=".5" fill="currentColor" />
    <path d="M5.2 6.5a9 9 0 0 0 0 11M18.8 6.5a9 9 0 0 1 0 11" />
  </>,
);

export const GlyphSun = g(
  <>
    <circle cx="12" cy="12" r="4" />
    <path d="M12 2.8v2M12 19.2v2M2.8 12h2M19.2 12h2M5.5 5.5l1.4 1.4M17.1 17.1l1.4 1.4M5.5 18.5l1.4-1.4M17.1 6.9l1.4-1.4" />
  </>,
);

export const GlyphMoon = g(<path d="M19.5 14.5A7.5 7.5 0 0 1 9.5 4.5a7.5 7.5 0 1 0 10 10Z" />);

export const GlyphClose = g(<path d="m6 6 12 12M18 6 6 18" />);

export const GlyphArrowUp = g(<path d="M12 20V5m-6 6 6-6 6 6" />);

export const GlyphCallEnd = g(
  <path d="M3.2 14.6c-.6-.6-.6-1.6.1-2.2C5.8 10.2 8.8 9 12 9s6.2 1.2 8.7 3.4c.7.6.7 1.6.1 2.2l-1.3 1.3c-.5.5-1.4.6-2 .1l-1.6-1.2a1.5 1.5 0 0 1-.6-1.3v-1.3a12 12 0 0 0-6.6 0v1.3c0 .5-.2 1-.6 1.3l-1.6 1.2c-.6.5-1.5.4-2-.1Z" />,
);

export const GlyphArrowRight = g(<path d="M5 12h14M13.5 6.5 19 12l-5.5 5.5" />);

export function GlyphPlay({ className }: GlyphProps) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden fill="currentColor">
      <path d="M8 5.6v12.8a1 1 0 0 0 1.5.86l10.3-6.4a1 1 0 0 0 0-1.72L9.5 4.74A1 1 0 0 0 8 5.6Z" />
    </svg>
  );
}

export function GlyphPause({ className }: GlyphProps) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden fill="currentColor">
      <rect x="6.5" y="5" width="4" height="14" rx="1.2" />
      <rect x="13.5" y="5" width="4" height="14" rx="1.2" />
    </svg>
  );
}

export function GlyphPrev({ className }: GlyphProps) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden fill="currentColor">
      <rect x="5" y="5.5" width="2.4" height="13" rx="1" />
      <path d="M19 6.5v11a1 1 0 0 1-1.55.83l-8.1-5.5a1 1 0 0 1 0-1.66l8.1-5.5A1 1 0 0 1 19 6.5Z" />
    </svg>
  );
}

export function GlyphNext({ className }: GlyphProps) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden fill="currentColor">
      <rect x="16.6" y="5.5" width="2.4" height="13" rx="1" />
      <path d="M5 6.5v11a1 1 0 0 0 1.55.83l8.1-5.5a1 1 0 0 0 0-1.66l-8.1-5.5A1 1 0 0 0 5 6.5Z" />
    </svg>
  );
}

export function GlyphGitHub({ className }: GlyphProps) {
  return (
    <svg viewBox="0 0 24 24" className={className} aria-hidden fill="currentColor">
      <path d="M12 2.5a9.5 9.5 0 0 0-3 18.52c.48.09.65-.2.65-.46v-1.6c-2.64.57-3.2-1.27-3.2-1.27-.43-1.1-1.06-1.39-1.06-1.39-.86-.59.07-.58.07-.58.95.07 1.45.98 1.45.98.85 1.45 2.22 1.03 2.76.79.09-.61.33-1.03.6-1.27-2.11-.24-4.33-1.05-4.33-4.7 0-1.04.37-1.89.98-2.55-.1-.24-.42-1.2.09-2.51 0 0 .8-.26 2.61.97a9 9 0 0 1 4.76 0c1.81-1.23 2.61-.97 2.61-.97.51 1.31.19 2.27.09 2.51.61.66.98 1.51.98 2.55 0 3.66-2.23 4.46-4.35 4.7.34.29.65.87.65 1.76v2.6c0 .26.17.56.66.46A9.5 9.5 0 0 0 12 2.5Z" />
    </svg>
  );
}
