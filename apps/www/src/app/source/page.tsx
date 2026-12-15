import type { Metadata } from "next";
import Link from "next/link";
import { redirect } from "next/navigation";
import { PageHead, Section } from "@/components/section";
import { SignInButtons, SignOutButton } from "@/components/sign-in-buttons";
import { PROVIDER_LABELS, currentVisitor, enabledProviders } from "@/lib/auth";
import { CLONE_COMMAND, SOURCE_TARGETS, sourceTarget } from "@/lib/source";

export const metadata: Metadata = {
  title: "Source",
  alternates: { canonical: "/source" },
  description: "Sign in to open Cabin's source on GitHub.",
  robots: { index: false, follow: false },
};

type Props = { searchParams: Promise<Record<string, string | string[] | undefined>> };

export default async function SourcePage({ searchParams }: Props) {
  const target = sourceTarget((await searchParams).to);
  const visitor = await currentVisitor();

  if (visitor && target) redirect(`/source/open?to=${target}`);

  if (!visitor) {
    const providers = enabledProviders().map((id) => ({ id, label: PROVIDER_LABELS[id] }));
    return (
      <>
        <PageHead
          eyebrow="Source"
          title="Sign in to open the source."
          body="Cabin is Apache-2.0. We ask for a sign-in before the GitHub link so we know who is evaluating it and can follow up on what you need. Personal and work accounts both work."
        />
        <Section className="!mt-16">
          <div className="flex max-w-[60ch] flex-col gap-6">
            {providers.length > 0 ? (
              <SignInButtons providers={providers} callbackURL={`/source${target ? `?to=${target}` : ""}`} />
            ) : (
              <p className="text-body text-ink-2">
                Sign-in is being set up. Check back shortly.
              </p>
            )}
            <p className="text-small text-ink-3">
              We keep your name, email and which pages and source links you open while signed in. Nothing else, and
              no third-party ad tracking. See{" "}
              <Link href="/privacy" className="link-quiet">
                privacy
              </Link>
              .
            </p>
          </div>
        </Section>
      </>
    );
  }

  return (
    <>
      <PageHead
        eyebrow="Source"
        title="Cabin on GitHub."
        body={`Signed in as ${visitor.name || visitor.email}. Apache-2.0, built with Gradle or synced into an AOSP tree.`}
      />
      <Section className="!mt-16">
        <div className="flex max-w-[72ch] flex-col gap-8">
          <pre className="code-block">
            <code>{`${CLONE_COMMAND}
cd cabin
./gradlew :catalog:installDebug`}</code>
          </pre>
          <ul className="grid gap-px overflow-hidden rounded-3xl bg-line ring-1 ring-inset ring-line sm:grid-cols-2">
            {Object.entries(SOURCE_TARGETS).map(([id, t]) => (
              <li key={id} className="bg-bg">
                <a
                  href={`/source/open?to=${id}`}
                  className="flex h-full items-center justify-between p-6 text-title text-ink transition-colors hover:bg-surface"
                >
                  {t.label}
                </a>
              </li>
            ))}
          </ul>
          <div>
            <SignOutButton />
          </div>
        </div>
      </Section>
    </>
  );
}
