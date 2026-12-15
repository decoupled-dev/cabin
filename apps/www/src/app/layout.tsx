import type { Metadata } from "next";
import {
  Figtree,
  Hanken_Grotesk,
  IBM_Plex_Mono,
  IBM_Plex_Sans,
  Instrument_Sans,
  Instrument_Serif,
  Manrope,
  Plus_Jakarta_Sans,
  Space_Grotesk,
} from "next/font/google";
import { Analytics } from "@vercel/analytics/next";
import { ActivityBeacon } from "@/components/activity-beacon";
import { SchemeProvider } from "@/components/scheme-provider";
import { SiteFooter } from "@/components/site-footer";
import { SiteRail } from "@/components/site-rail";
import { SITE_URL } from "@/lib/site";
import "./globals.css";

/*
 * Hanken Grotesk is the site face. The other families are the look presets'
 * typefaces (tokens/cabin.tokens.json), loaded only so the
 * HMI renders can show each look honestly; they are not preloaded.
 */
const manrope = Manrope({ subsets: ["latin"], variable: "--font-manrope", display: "swap", preload: false });
const plexMono = IBM_Plex_Mono({
  subsets: ["latin"],
  weight: ["400", "500"],
  variable: "--font-plex-mono",
  display: "swap",
});
const plex = IBM_Plex_Sans({
  subsets: ["latin"],
  weight: ["300", "400", "500", "600"],
  variable: "--font-plex",
  display: "swap",
  preload: false,
});
const jakarta = Plus_Jakarta_Sans({ subsets: ["latin"], variable: "--font-jakarta", display: "swap", preload: false });
const figtree = Figtree({ subsets: ["latin"], variable: "--font-figtree", display: "swap", preload: false });
const grotesk = Space_Grotesk({ subsets: ["latin"], variable: "--font-grotesk", display: "swap", preload: false });
const instrument = Instrument_Sans({ subsets: ["latin"], variable: "--font-instrument", display: "swap", preload: false });
const instrumentSerif = Instrument_Serif({
  subsets: ["latin"],
  weight: "400",
  variable: "--font-instrument-serif",
  display: "swap",
  preload: false,
});

const hanken = Hanken_Grotesk({ subsets: ["latin"], variable: "--font-hanken", display: "swap" });

const fontVars = [hanken, manrope, plexMono, plex, jakarta, figtree, grotesk, instrument, instrumentSerif]
  .map((f) => f.variable)
  .join(" ");

const TITLE = "Cabin: an open-source design system for Android Automotive";
const DESCRIPTION =
  "Cabin is an open-source design language and UI kit for Android Automotive OS (AAOS). Carmakers theme it with tokens instead of redesigning it, and driving restrictions are built into every control. Jetpack Compose and Views.";

export const metadata: Metadata = {
  title: {
    default: TITLE,
    template: "%s · Cabin for Android Automotive",
  },
  description: DESCRIPTION,
  applicationName: "Cabin",
  keywords: [
    "Cabin",
    "Android Automotive",
    "AAOS",
    "automotive design system",
    "car UI kit",
    "in-vehicle infotainment",
    "Jetpack Compose",
    "design tokens",
    "driver distraction",
    "car-ui-lib",
  ],
  metadataBase: new URL(SITE_URL),
  alternates: { canonical: "/" },
  openGraph: {
    title: TITLE,
    description:
      "Open-source design language and UI kit for Android Automotive OS. Six looks over one token schema, Compose and Views, driving restrictions built in.",
    url: SITE_URL,
    siteName: "Cabin",
    type: "website",
    locale: "en_US",
  },
  twitter: { card: "summary", title: TITLE },
  verification: { other: { "msvalidate.01": "716A66458028747222512A52C4B34D75" } },
};

/* Applies the stored scheme before first paint, so night visitors don't see a day flash. */
const schemeScript = `try{var s=localStorage.getItem("cabin-www-scheme");if(s==="day"||s==="night"){var d=document.documentElement;d.setAttribute("data-scheme",s);d.setAttribute("data-cabin-scheme",s)}}catch(e){}`;

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html
      lang="en"
      data-scheme="day"
      data-cabin-look="quiet"
      data-cabin-scheme="day"
      className={fontVars}
      suppressHydrationWarning
    >
      <head>
        <script dangerouslySetInnerHTML={{ __html: schemeScript }} />
      </head>
      <body className="min-h-screen bg-bg font-sans text-ink antialiased">
        <SchemeProvider>
          <a
            href="#content"
            className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[60] focus:rounded-full focus:bg-ink focus:px-4 focus:py-2 focus:text-bg"
          >
            Skip to content
          </a>
          <SiteRail />
          <div className="lg:pl-[248px]">
            <main id="content">{children}</main>
            <SiteFooter />
          </div>
        </SchemeProvider>
        <ActivityBeacon />
        <Analytics />
      </body>
    </html>
  );
}
