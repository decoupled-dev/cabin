/** Spaced wordmark, the way carmakers set theirs. */
export function Wordmark({ className = "" }: { className?: string }) {
  return <span className={`font-semibold uppercase tracking-[0.34em] ${className}`}>Cabin</span>;
}
