import Link from "next/link";
import { Configurator, HeroBento, HomeShowcase, LockedSafety, SafetyGear } from "@/components/home-sections";
import { DOCS_URL, GITHUB_URL, SITE_URL } from "@/lib/site";

const SPECS: [string, string][] = [
  ["Toolkits", "Jetpack Compose on Material 3 · Android Views"],
  ["Build", "Soong against AOSP prebuilts · Gradle"],
  ["Modules", "Eight, no umbrella. Adopt one at a time"],
  ["Looks", "Quiet (default), Precision, Warm, Glass, Graphic, Mono"],
  ["Touch target", "76 dp minimum, every look"],
  ["Safety tier", "Warning, error, charging. Locked across looks"],
  ["Driving rules", "Restriction Engine over CarUxRestrictions, fails closed"],
  ["Dependencies", "No Google Mobile Services, no network, no bundled fonts"],
  ["License", "Apache-2.0"],
  ["Status", "Tokens, compliance, Views: Alpha. Compose, screens, gauges, car adapters: Experimental"],
];

/* Structured data so search engines read "Cabin" as software for Android Automotive, not a building. */
const JSON_LD = {
  "@context": "https://schema.org",
  "@graph": [
    {
      "@type": "WebSite",
      "@id": `${SITE_URL}/#website`,
      url: SITE_URL,
      name: "Cabin",
      alternateName: ["Cabin design system", "Cabin for Android Automotive"],
    },
    {
      "@type": "SoftwareSourceCode",
      "@id": `${SITE_URL}/#software`,
      name: "Cabin",
      description:
        "Open-source design language and UI kit for Android Automotive OS (AAOS), with Jetpack Compose and Views implementations and driving restrictions built in.",
      url: SITE_URL,
      codeRepository: GITHUB_URL,
      license: "https://www.apache.org/licenses/LICENSE-2.0",
      programmingLanguage: "Kotlin",
      runtimePlatform: "Android Automotive OS",
      keywords: "Android Automotive, AAOS, design system, UI kit, Jetpack Compose, design tokens",
      sameAs: [GITHUB_URL, DOCS_URL],
    },
  ],
};

export default function HomePage() {
  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(JSON_LD).replace(/</g, "\\u003c") }}
      />
      <HeroBento />
      <Configurator />
      <SafetyGear />
      <LockedSafety />

      <section className="container-site mt-36">
        <h2 className="max-w-[20ch] text-display">Compose for apps, Views for the platform</h2>
        <p className="mt-5 max-w-[60ch] text-lead text-ink-2">
          Both read the same tokens and ask the same Restriction Engine. SystemUI and build-tree code stay on Views
          and Soong.
        </p>
        <div className="mt-12 grid gap-2 lg:grid-cols-2">
          <CodeTile
            label="Apps · Jetpack Compose"
            status="Experimental"
            code={`CabinTheme(look = CabinLook.Warm) {
    CabinScreenFrame(status, climate, onClimateAction,
        dockItems, selectedDestination, onDestinationSelect) {
        CabinHomeSplitScreen(
            media, onMediaAction,
            energy, quickControls, onQuickControlChange,
            nextTurn = nextTurn,
        )
    }
}`}
          />
          <CodeTile
            label="SystemUI · Views + Soong"
            status="Alpha"
            code={`// Android.bp
android_app {
    name: "MyCarSystemUI",
    static_libs: [
        "CabinTokens",
        "CabinCompliance",
        "CabinViews",
    ],
}

<!-- themes.xml -->
<style name="Theme.MyCar" parent="Theme.Cabin" />`}
          />
        </div>
      </section>

      <section className="container-site mt-36">
        <div className="grid gap-10 xl:grid-cols-12">
          <div className="xl:col-span-4">
            <h2 className="text-display">Specifications</h2>
            <p className="mt-5 max-w-[34ch] text-caption text-ink-3">
              Built to the bar AOSP sets for code that ships inside the platform, and checked in CI.
            </p>
          </div>
          <dl className="xl:col-span-8">
            {SPECS.map(([k, v]) => (
              <div key={k} className="grid gap-1 border-t border-line py-5 sm:grid-cols-[220px_1fr] sm:gap-8">
                <dt className="text-caption text-ink-3">{k}</dt>
                <dd className="text-[1.0625rem] font-medium">{v}</dd>
              </div>
            ))}
          </dl>
        </div>
      </section>

      <section className="mx-2 mt-36 overflow-hidden rounded-xl bg-surface">
        <div className="flex flex-col gap-10 px-6 py-20 sm:px-10 lg:flex-row lg:items-end lg:justify-between">
          <h2 className="max-w-[14ch] text-hero">Start with the tokens</h2>
          <div className="flex flex-col gap-6 lg:items-end">
            <p className="max-w-[40ch] text-caption text-ink-3 lg:text-right">
              Not on Maven Central yet. Build from source, or sync the repo into your AOSP tree.
            </p>
            <div className="flex flex-wrap gap-3">
              <Link
                href="/develop"
                className="inline-flex h-12 items-center rounded-full bg-accent px-7 text-[0.9375rem] font-semibold text-on-accent transition-opacity hover:opacity-90"
              >
                Get started
              </Link>
              <a href={GITHUB_URL} className="btn-secondary">
                View on GitHub
              </a>
            </div>
          </div>
        </div>
      </section>

      <HomeShowcase />
    </>
  );
}

function CodeTile({ label, status, code }: { label: string; status: string; code: string }) {
  return (
    <div className="flex flex-col overflow-hidden rounded-xl bg-surface">
      <div className="flex items-center justify-between px-6 pt-5">
        <span className="text-caption font-semibold">{label}</span>
        <span className="text-caption text-ink-3">{status}</span>
      </div>
      <pre className="overflow-x-auto px-6 pb-7 pt-5 font-mono text-[0.8125rem] leading-[1.75] text-ink-2">
        <code>{code}</code>
      </pre>
    </div>
  );
}
