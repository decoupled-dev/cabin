import { useId } from "react";

/**
 * Original cover art for the fictional sample tracks. Drawn in SVG so the
 * site ships no photography. Cover art is content, not chrome, so it keeps
 * its own palette in every look (as album art does in a real car).
 */

export type ArtworkId = "northern-lights" | "harbor-road" | "slow-coast" | "paper-moons" | "long-light";

export function Artwork({ id, className }: { id: ArtworkId; className?: string }) {
  const uid = useId().replace(/:/g, "");
  const p = (name: string) => `${name}-${uid}`;
  return (
    <svg viewBox="0 0 400 400" className={className} preserveAspectRatio="xMidYMid slice" aria-hidden>
      {id === "northern-lights" && (
        <>
          <defs>
            <linearGradient id={p("sky")} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="oklch(0.16 0.04 255)" />
              <stop offset="1" stopColor="oklch(0.26 0.05 230)" />
            </linearGradient>
            <filter id={p("blur")} x="-20%" y="-50%" width="140%" height="200%">
              <feGaussianBlur stdDeviation="14" />
            </filter>
          </defs>
          <rect width="400" height="400" fill={`url(#${p("sky")})`} />
          <g filter={`url(#${p("blur")})`} opacity="0.95">
            <path d="M-40 170 C 60 90, 140 210, 230 130 S 380 60, 450 120" stroke="oklch(0.82 0.17 160)" strokeWidth="34" fill="none" />
            <path d="M-40 215 C 80 150, 170 250, 260 180 S 380 140, 450 190" stroke="oklch(0.72 0.13 190)" strokeWidth="22" fill="none" opacity="0.8" />
            <path d="M40 120 C 120 70, 200 150, 300 90" stroke="oklch(0.9 0.12 140)" strokeWidth="10" fill="none" opacity="0.7" />
          </g>
          {[
            [40, 40], [90, 70], [160, 30], [230, 55], [300, 28], [355, 64], [70, 110], [330, 150], [200, 90],
          ].map(([x, y]) => (
            <circle key={`${x}-${y}`} cx={x} cy={y} r="1.6" fill="oklch(0.95 0.02 240)" opacity="0.8" />
          ))}
          <path d="M0 330 L70 270 L120 300 L190 240 L260 300 L320 262 L400 318 V400 H0Z" fill="oklch(0.12 0.03 250)" />
          <path d="M0 360 L90 320 L170 350 L260 318 L400 356 V400 H0Z" fill="oklch(0.09 0.02 250)" />
          <text x="28" y="378" fill="oklch(0.92 0.03 170)" fontSize="15" letterSpacing="4" fontFamily="system-ui, sans-serif" fontWeight="600">
            THE QUIET HOURS
          </text>
        </>
      )}
      {id === "harbor-road" && (
        <>
          <rect width="400" height="400" fill="oklch(0.8 0.09 55)" />
          {[0, 1, 2, 3, 4, 5].map((i) => (
            <rect key={i} y={220 + i * 30} width="400" height="18" fill="oklch(0.45 0.12 30)" opacity={0.25 + i * 0.12} />
          ))}
          <circle cx="250" cy="200" r="78" fill="oklch(0.92 0.1 85)" />
          <rect y="200" width="400" height="200" fill="oklch(0.5 0.12 35)" opacity="0.55" />
        </>
      )}
      {id === "slow-coast" && (
        <>
          <rect width="400" height="400" fill="oklch(0.88 0.03 230)" />
          <circle cx="130" cy="170" r="54" fill="oklch(0.97 0.02 90)" />
          <rect y="230" width="400" height="170" fill="oklch(0.45 0.08 240)" />
          <path d="M0 260 Q100 248 200 260 T400 260" stroke="oklch(0.7 0.05 230)" strokeWidth="3" fill="none" />
          <path d="M0 300 Q100 288 200 300 T400 300" stroke="oklch(0.6 0.06 235)" strokeWidth="3" fill="none" />
        </>
      )}
      {id === "paper-moons" && (
        <>
          <rect width="400" height="400" fill="oklch(0.94 0.02 85)" />
          <circle cx="160" cy="180" r="110" fill="oklch(0.3 0.03 60)" />
          <circle cx="240" cy="220" r="110" fill="oklch(0.78 0.09 70)" style={{ mixBlendMode: "multiply" }} />
        </>
      )}
      {id === "long-light" && (
        <>
          <defs>
            <linearGradient id={p("ll")} x1="0" y1="0" x2="1" y2="1">
              <stop offset="0" stopColor="oklch(0.32 0.06 30)" />
              <stop offset="1" stopColor="oklch(0.82 0.12 75)" />
            </linearGradient>
          </defs>
          <rect width="400" height="400" fill={`url(#${p("ll")})`} />
          {[0, 1, 2, 3, 4, 5, 6, 7].map((i) => (
            <rect key={i} x={40 + i * 42} y="60" width="6" height="280" rx="3" fill="oklch(0.96 0.03 85)" opacity={0.15 + i * 0.1} />
          ))}
        </>
      )}
    </svg>
  );
}
