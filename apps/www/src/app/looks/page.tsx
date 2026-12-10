import type { Metadata } from "next";
import { LooksExplorer } from "@/components/looks-explorer";
import { PageHead, Section, SectionHead } from "@/components/section";
import { DEFAULT_LOOK, isLookId } from "@/lib/looks";

export const metadata: Metadata = {
  title: "Looks: six theme presets for car screens",
  alternates: { canonical: "/looks" },
  description:
    "Six Cabin look presets over one token schema: Quiet, Precision, Warm, Glass, Graphic and Mono. Safety colors are locked across all of them.",
};

export default async function LooksPage({
  searchParams,
}: {
  searchParams: Promise<{ look?: string | string[] }>;
}) {
  const { look } = await searchParams;
  const initial = typeof look === "string" && isLookId(look) ? look : DEFAULT_LOOK;

  return (
    <>
      <PageHead
        eyebrow="Looks"
        title="Six looks. One schema."
        body="Pick a look and every screen follows: color roles, type, corners and on states. The structure, the touch targets and the safety colors stay the same."
      />
      <LooksExplorer initialLook={initial} />

      <Section>
        <SectionHead
          eyebrow="Make it yours"
          title="Three steps from preset to brand."
          body="Carmakers start from a look, adjust the brand roles, and ship. The core stays untouched, so updates keep coming."
        />
        <ol className="mt-14 grid gap-4 lg:grid-cols-3">
          <Step n="01" title="Pick a preset" code={`CabinTheme(look = CabinLook.Precision) {\n    // every Cabin screen and control\n}`}>
            Quiet is the default. The other five cover performance, family, spatial, editorial and monochrome
            brands.
          </Step>
          <Step
            n="02"
            title="Set the brand roles"
            code={`CabinTheme(\n    look = CabinLook.Quiet,\n    brand = CabinBrandOverrides(\n        primary = BrandAccent,\n        onPrimary = OnBrandAccent,\n    ),\n) { … }`}
          >
            Override primary in Compose, or ship a runtime resource overlay for Views and SystemUI. No fork.
          </Step>
          <Step n="03" title="Safety stays locked" code={`// tokens/cabin.tokens.json\n"safety": {\n  "night": { "warning", "error", "charging" },\n  "day":   { "warning", "error", "charging" }\n}\n// one tier, shared by every look`}>
            Brand overrides can&apos;t reach warning, error or charging. Text roles are checked for 4.5:1 contrast
            at generation.
          </Step>
        </ol>
      </Section>
    </>
  );
}

function Step({ n, title, code, children }: { n: string; title: string; code: string; children: React.ReactNode }) {
  return (
    <li className="flex flex-col rounded-3xl bg-surface p-7 ring-1 ring-inset ring-line">
      <span className="font-mono text-[0.75rem] text-ink-3">{n}</span>
      <h3 className="mt-6 text-title">{title}</h3>
      <p className="mt-2 text-small text-ink-2">{children}</p>
      <pre className="mt-8 overflow-x-auto rounded-2xl bg-bg p-5 font-mono text-[0.75rem] leading-[1.7] text-ink-2 ring-1 ring-inset ring-line">
        <code>{code}</code>
      </pre>
    </li>
  );
}
