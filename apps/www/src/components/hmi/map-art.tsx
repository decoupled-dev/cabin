/**
 * Stylized city map for the Home screen, web analog of `CabinSampleMap`.
 * Every fill is derived from the active look's roles with color-mix, so the
 * map re-tints with the look and the scheme. The route follows the sample
 * next turn: straight ahead, then right onto Harbor Road.
 */

const COLS = [60, 240, 430, 620, 800, 980];
const ROWS = [-40, 70, 170, 250, 360, 470, 580];

const PARK = { x: 240, y: 70, w: 190, h: 100 };

function inPark(x: number, y: number) {
  return x === PARK.x && y === PARK.y;
}

function inWater(x: number, y: number) {
  return x >= 800 && y >= 360;
}

export function MapArt() {
  const blocks: { x: number; y: number; w: number; h: number }[] = [];
  for (let c = 0; c < COLS.length - 1; c++) {
    for (let r = 0; r < ROWS.length - 1; r++) {
      const x = COLS[c];
      const y = ROWS[r];
      if (inPark(x, y) || inWater(x, y)) continue;
      const w = COLS[c + 1] - x;
      const h = ROWS[r + 1] - y;
      // Split wide blocks once so the grid doesn't read as a spreadsheet.
      if (w > 170 && (c + r) % 2 === 0) {
        const half = Math.round(w * (0.42 + ((c * 7 + r * 3) % 5) * 0.03));
        blocks.push({ x: x + 11, y: y + 11, w: half - 16, h: h - 22 });
        blocks.push({ x: x + half + 5, y: y + 11, w: w - half - 16, h: h - 22 });
      } else {
        blocks.push({ x: x + 11, y: y + 11, w: w - 22, h: h - 22 });
      }
    }
  }

  return (
    <svg viewBox="0 0 980 540" preserveAspectRatio="xMidYMid slice" className="h-map" aria-hidden>
      <rect width="980" height="540" className="h-map-ground" />
      <g transform="rotate(-9 490 270) translate(-20 -10)">
        {blocks.map((b) => (
          <rect key={`${b.x}-${b.y}`} x={b.x} y={b.y} width={b.w} height={b.h} rx="6" className="h-map-block" />
        ))}
        <rect x={PARK.x + 11} y={PARK.y + 11} width={PARK.w - 22} height={PARK.h - 22} rx="14" className="h-map-park" />
        <path d="M760 340 C 820 360, 860 330, 940 340 L 1120 330 L 1120 700 L 700 700 C 720 600, 700 420, 760 340 Z" className="h-map-water" />

        {COLS.map((x) => (
          <line key={`c${x}`} x1={x} y1={-120} x2={x} y2={700} className="h-map-road" />
        ))}
        {ROWS.map((y) => (
          <line key={`r${y}`} x1={-120} y1={y} x2={1120} y2={y} className="h-map-road" />
        ))}
        <path d="M-120 610 C 120 520, 260 420, 430 360 S 760 230, 1120 140" className="h-map-artery" />
        <line x1={-120} y1={250} x2={1120} y2={250} className="h-map-artery" />

        <text x="660" y="240" className="h-map-label">Harbor Road</text>

        {/* route: north on 430, right onto Harbor Road (y 250), on to the coast */}
        <path d="M430 520 V 266 Q 430 250 446 250 H 800 V 120" className="h-map-route-casing" />
        <path d="M430 520 V 266 Q 430 250 446 250 H 800 V 120" className="h-map-route" />
        <circle cx="800" cy="120" r="11" className="h-map-dest" />

        <g transform="translate(430 448)">
          <circle r="26" className="h-map-puck-halo" />
          <circle r="15" className="h-map-puck" />
          <path d="M0 -8 L6 6 L0 3 L-6 6 Z" className="h-map-puck-arrow" />
        </g>
      </g>
    </svg>
  );
}
