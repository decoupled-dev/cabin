/**
 * Cabin mark: a wide car display (8:3, the 1920 x 720 reference screen) split
 * the way the Home screen is. Drawn in currentColor.
 */
export function Mark({ className = "" }: { className?: string }) {
  return (
    <svg viewBox="0 0 32 12" aria-hidden className={`h-[0.75em] w-auto ${className}`}>
      <rect x="0.75" y="0.75" width="30.5" height="10.5" rx="2.5" fill="none" stroke="currentColor" strokeWidth="1.5" />
      <rect x="3.5" y="3.5" width="13" height="5" rx="1" fill="currentColor" />
      <rect x="19" y="3.5" width="9.5" height="5" rx="1" fill="currentColor" opacity="0.45" />
    </svg>
  );
}

/** Mark plus the name, set tight in the site face. */
export function Wordmark({ className = "" }: { className?: string }) {
  return (
    <span className={`inline-flex items-center gap-2.5 font-semibold tracking-[-0.02em] ${className}`}>
      <Mark />
      Cabin
    </span>
  );
}
