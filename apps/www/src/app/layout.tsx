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
import { SchemeProvider } from "@/components/scheme-provider";
import { SiteFooter } from "@/components/site-footer";
import { SiteRail } from "@/components/site-rail";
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

export const metadata: Metadata = {
  title: {
    default: "Cabin: the design language for Android Automotive",
    template: "%s · Cabin",
  },
  description:
    "Cabin is an open-source design language and UI kit for Android Automotive OS. Carmakers theme it with tokens instead of redesigning it, and driving restrictions are built into every control.",
  metadataBase: new URL("https://cabin.decoupled.dev"),
  openGraph: {
    title: "Cabin: the design language for Android Automotive",
    description:
      "Open-source design language and UI kit for AAOS. Six looks over one token schema, Compose and Views, compliance built in.",
    type: "website",
  },
};

/* Applies the stored scheme before first paint, so day visitors don't see a night flash. */
const schemeScript = `try{var s=localStorage.getItem("cabin-www-scheme");if(s==="day"||s==="night"){var d=document.documentElement;d.setAttribute("data-scheme",s);d.setAttribute("data-cabin-scheme",s)}}catch(e){}`;

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html
      lang="en"
      data-scheme="night"
      data-cabin-look="quiet"
      data-cabin-scheme="night"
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
      </body>
    </html>
  );
}
