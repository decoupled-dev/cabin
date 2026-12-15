import type { Metadata } from "next";
import { GlyphArrowRight } from "@/components/glyphs";
import { PageHead, Section, SectionHead } from "@/components/section";
import { CATALOG_URL, DOCS_URL, SKILLS_URL, SOURCE_URL } from "@/lib/site";

export const metadata: Metadata = {
  title: "Develop with Gradle or Soong",
  alternates: { canonical: "/develop" },
  description:
    "Adopt Cabin one module at a time: Gradle for apps, Soong for SystemUI and the build tree. Module status, dependencies and quality gates.",
};

const MODULES = [
  { gradle: "cabin-tokens", soong: "CabinTokens", status: "Alpha", deps: "None", use: "Apps and platform" },
  { gradle: "cabin-compliance", soong: "CabinCompliance", status: "Alpha", deps: "tokens", use: "Apps and platform" },
  { gradle: "cabin-views", soong: "CabinViews", status: "Alpha", deps: "tokens, compliance, foundation", use: "SystemUI, platform apps" },
  { gradle: "cabin-foundation", soong: "CabinFoundation", status: "Experimental", deps: "tokens, compliance", use: "Pulled in by Views and Compose" },
  { gradle: "cabin-compose", soong: "CabinCompose", status: "Experimental", deps: "tokens, compliance, foundation, Material 3", use: "Apps" },
  { gradle: "cabin-screens", soong: "CabinScreens", status: "Experimental", deps: "compose", use: "Apps only" },
  { gradle: "cabin-gauges", soong: "CabinGauges", status: "Experimental", deps: "tokens, compliance, foundation, compose", use: "Cluster apps only" },
  { gradle: "cabin-car", soong: "CabinCar", status: "Experimental", deps: "compliance, foundation; android.car at compile time", use: "Apps that read vehicle properties" },
] as const;

export default function DevelopPage() {
  return (
    <>
      <PageHead
        eyebrow="Develop"
        title="Adopt one module at a time."
        body="Gradle for apps, Soong for SystemUI and the build tree. Take the tokens alone, or the whole kit. Nothing pulls in what you didn't ask for."
      />

      <section className="container-site mt-14">
        <div className="flex flex-col gap-3 rounded-3xl bg-surface p-6 ring-1 ring-inset ring-line md:flex-row md:items-center md:gap-8 md:p-8">
          <span className="shrink-0 rounded-full bg-accent-container px-3 py-1 font-mono text-[0.75rem] uppercase tracking-[0.06em] text-on-accent-container">
            Status
          </span>
          <p className="text-small text-ink-2">
            Tokens, compliance and Views are <strong className="font-semibold text-ink">Alpha</strong>. Foundation,
            Compose, screens, gauges and the car adapters are <strong className="font-semibold text-ink">Experimental</strong>. Nothing
            is on Maven Central yet: build from source, or sync the repo into your tree.
          </p>
        </div>
      </section>

      <Section className="!mt-24">
        <div className="grid gap-4 lg:grid-cols-2">
          <Path
            label="Apps"
            title="Jetpack Compose, with Gradle"
            body="Material 3 kit, look presets and reference screens. Try everything in the catalog Showcase first."
            code={`# clone command on /source (sign-in)
cd cabin
./gradlew :catalog:installDebug

// build.gradle.kts (coordinates planned)
implementation("dev.decoupled.cabin:cabin-compose")`}
          />
          <Path
            label="Platform"
            title="Views and Soong, for SystemUI"
            body="Platform chrome stays on Views. Sync Cabin as a repo project and depend on the thin Soong modules."
            code={`# repo manifest (illustrative path)
<project path="external/cabin" … />

// Android.bp
static_libs: ["CabinTokens", "CabinCompliance", "CabinViews"]

# compile against your tree, no writes to it
python3 tools/aosp_compile_check.py --aosp <tree>`}
          />
        </div>
      </Section>

      <Section>
        <SectionHead
          eyebrow="Modules"
          title="Eight modules, no umbrella."
          body="Tokens, compliance, foundation and the car adapters carry no UI framework. Compose and Views never depend on each other. Screens, gauges and car adapters are opt-in; screens and gauges never ship into SystemUI."
        />
        <div className="mt-14 overflow-x-auto rounded-3xl ring-1 ring-inset ring-line">
          <table className="w-full min-w-[760px] text-left text-small">
            <thead className="text-ink-3">
              <tr className="border-b border-line">
                <th className="px-6 py-4 font-medium">Gradle</th>
                <th className="px-6 py-4 font-medium">Soong</th>
                <th className="px-6 py-4 font-medium">Status</th>
                <th className="px-6 py-4 font-medium">Depends on</th>
                <th className="px-6 py-4 font-medium">Use in</th>
              </tr>
            </thead>
            <tbody>
              {MODULES.map((m) => (
                <tr key={m.gradle} className="border-b border-line last:border-0">
                  <td className="px-6 py-4 font-mono text-[0.8125rem] text-ink">{m.gradle}</td>
                  <td className="px-6 py-4 font-mono text-[0.8125rem] text-ink-2">{m.soong}</td>
                  <td className="px-6 py-4">
                    <span
                      className={`rounded-full px-2.5 py-1 font-mono text-[0.6875rem] uppercase tracking-[0.06em] ${
                        m.status === "Alpha" ? "bg-accent-container text-on-accent-container" : "text-ink-3 ring-1 ring-inset ring-line"
                      }`}
                    >
                      {m.status}
                    </span>
                  </td>
                  <td className="px-6 py-4 text-ink-2">{m.deps}</td>
                  <td className="px-6 py-4 text-ink-2">{m.use}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Section>

      <Section>
        <div className="grid gap-12 lg:grid-cols-2">
          <div>
            <p className="eyebrow">Quality</p>
            <h2 className="mt-5 text-headline">The rules are checked, not just written.</h2>
            <p className="mt-4 max-w-[52ch] text-small text-ink-2">
              One script runs the same gates locally and in CI: token and component drift, license headers, thin
              Soong dependencies, no color literals, detekt, Android Lint, public API dumps and unit tests.
            </p>
            <pre className="code-block mt-6 ring-1 ring-inset ring-line">
              <code>{`tools/quality.sh fast     # Cabin rules, under a second
tools/quality.sh static   # + detekt, Lint, API check
tools/quality.sh          # everything, incl. unit tests`}</code>
            </pre>
          </div>
          <div>
            <p className="eyebrow">For coding agents</p>
            <h2 className="mt-5 text-headline">Written to be read by agents too.</h2>
            <p className="mt-4 max-w-[52ch] text-small text-ink-2">
              Cabin ships agent skills for tokens, compliance, Compose, Views, Soong and component specs, plus an{" "}
              <code className="font-mono text-[0.8125rem]">llms.txt</code> map. An agent building a car UI gets the
              same rules a person does.
            </p>
            <pre className="code-block mt-6 ring-1 ring-inset ring-line">
              <code>{`skills/
  cabin-overview/     cabin-compose/
  cabin-tokens/       cabin-views/
  cabin-compliance/   cabin-soong/
  cabin-component-spec/`}</code>
            </pre>
          </div>
        </div>
      </Section>

      <section className="container-site mt-36">
        <div className="grid gap-px overflow-hidden rounded-3xl bg-line ring-1 ring-inset ring-line md:grid-cols-4">
          <LinkTile href={DOCS_URL} title="Documentation" body="Specs, ADRs, adoption guides." />
          <LinkTile href={SOURCE_URL} title="Source" body="Apache-2.0 on GitHub. Sign in to open." />
          <LinkTile href={CATALOG_URL} title="Catalog sample" body="Every look, day and night, parked to driving." />
          <LinkTile href={SKILLS_URL} title="Agent skills" body="Load them in your coding agent." />
        </div>
      </section>
    </>
  );
}

function Path({ label, title, body, code }: { label: string; title: string; body: string; code: string }) {
  return (
    <div className="flex flex-col rounded-3xl bg-surface p-7 ring-1 ring-inset ring-line md:p-9">
      <p className="eyebrow">{label}</p>
      <h2 className="mt-4 text-headline">{title}</h2>
      <p className="mt-3 text-small text-ink-2">{body}</p>
      <pre className="mt-8 overflow-x-auto rounded-2xl bg-bg p-5 font-mono text-[0.8125rem] leading-[1.75] text-ink-2 ring-1 ring-inset ring-line">
        <code>{code}</code>
      </pre>
    </div>
  );
}

function LinkTile({ href, title, body }: { href: string; title: string; body: string }) {
  return (
    <a href={href} className="group flex flex-col justify-between gap-10 bg-bg p-7 transition-colors duration-200 hover:bg-surface">
      <GlyphArrowRight className="size-5 -rotate-45 text-ink-3 transition-colors group-hover:text-ink" />
      <div>
        <h3 className="text-title">{title}</h3>
        <p className="mt-1 text-small text-ink-3">{body}</p>
      </div>
    </a>
  );
}
