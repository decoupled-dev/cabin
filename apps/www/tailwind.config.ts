import type { Config } from "tailwindcss";

export default {
  content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"],
  darkMode: ["class", '[data-scheme="night"]'],
  theme: {
    extend: {
      colors: {
        bg: "var(--site-bg)",
        surface: "var(--site-surface)",
        "surface-high": "var(--site-surface-high)",
        stage: "var(--site-stage)",
        line: "var(--site-line)",
        "line-strong": "var(--site-line-strong)",
        ink: "var(--site-ink)",
        "ink-2": "var(--site-ink-2)",
        "ink-3": "var(--site-ink-3)",
        accent: "var(--site-accent)",
        "on-accent": "var(--site-on-accent)",
        "accent-container": "var(--site-accent-container)",
        "on-accent-container": "var(--site-on-accent-container)",
        warning: "var(--cabin-safety-warning)",
        error: "var(--cabin-safety-error)",
        charging: "var(--cabin-safety-charging)",
      },
      fontFamily: {
        sans: ["var(--font-hanken)", "system-ui", "sans-serif"],
        mono: ["var(--font-plex-mono)", "ui-monospace", "monospace"],
      },
      fontSize: {
        hero: ["clamp(2.75rem, 5.4vw, 5.5rem)", { lineHeight: "0.98", letterSpacing: "-0.04em", fontWeight: "500" }],
        display: ["clamp(2.25rem, 4vw, 4rem)", { lineHeight: "1", letterSpacing: "-0.035em", fontWeight: "500" }],
        headline: ["clamp(1.5rem, 2.2vw, 2.125rem)", { lineHeight: "1.12", letterSpacing: "-0.025em", fontWeight: "500" }],
        title: ["1.25rem", { lineHeight: "1.35", letterSpacing: "-0.01em", fontWeight: "600" }],
        lead: ["clamp(1.125rem, 1.5vw, 1.375rem)", { lineHeight: "1.5", letterSpacing: "-0.01em" }],
        body: ["1.0625rem", { lineHeight: "1.65" }],
        small: ["0.9375rem", { lineHeight: "1.55" }],
        caption: ["0.875rem", { lineHeight: "1.45" }],
      },
      boxShadow: {
        stage: "var(--site-shadow)",
      },
      transitionTimingFunction: {
        cabin: "cubic-bezier(0.2, 0, 0, 1)",
      },
      keyframes: {
        rise: {
          from: { opacity: "0", transform: "translateY(16px)" },
          to: { opacity: "1", transform: "translateY(0)" },
        },
      },
      animation: {
        rise: "rise 700ms cubic-bezier(0.2, 0, 0, 1) both",
      },
    },
  },
  plugins: [],
} satisfies Config;
