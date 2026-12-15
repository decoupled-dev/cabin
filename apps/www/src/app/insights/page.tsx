import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { PageHead, Section } from "@/components/section";
import { SignInButtons, SignOutButton } from "@/components/sign-in-buttons";
import { recentActivity, visitorSummaries } from "@/lib/activity";
import { PROVIDER_LABELS, currentVisitor, enabledProviders, isOwner } from "@/lib/auth";

export const metadata: Metadata = {
  title: "Insights",
  robots: { index: false, follow: false },
};

/** Anonymous traffic (visits, pages, referrers, countries) lives in Vercel Web Analytics. */
const ANALYTICS_URL = "https://vercel.com/decoupled/cabin-www/analytics";

const when = new Intl.DateTimeFormat("en-US", { dateStyle: "medium", timeStyle: "short", timeZone: "UTC" });

function fmt(d: Date | null) {
  return d ? `${when.format(new Date(d))} UTC` : "–";
}

export default async function InsightsPage() {
  const visitor = await currentVisitor();

  if (!visitor) {
    const providers = enabledProviders().map((id) => ({ id, label: PROVIDER_LABELS[id] }));
    return (
      <>
        <PageHead eyebrow="Insights" title="Sign in." body="Owners only." />
        <Section className="!mt-16">
          {providers.length > 0 ? <SignInButtons providers={providers} callbackURL="/insights" /> : null}
        </Section>
      </>
    );
  }
  if (!isOwner(visitor)) notFound();

  const [visitors, activity] = await Promise.all([visitorSummaries(), recentActivity(150)]);
  const activeWeek = visitors.filter((v) => v.activeThisWeek).length;
  const sourceOpens = visitors.reduce((n, v) => n + v.sourceOpens, 0);

  return (
    <>
      <PageHead
        eyebrow="Insights"
        title="Who signed in, and what they read."
        body="Signed-in visitors only. Anonymous traffic is in Vercel Web Analytics."
      />
      <Section className="!mt-14">
        <div className="flex flex-col gap-12">
          <dl className="grid gap-px overflow-hidden rounded-3xl bg-line ring-1 ring-inset ring-line sm:grid-cols-3">
            {[
              ["Signed-in visitors", visitors.length],
              ["Active in the last 7 days", activeWeek],
              ["Source links opened", sourceOpens],
            ].map(([label, value]) => (
              <div key={label} className="bg-bg p-6">
                <dt className="eyebrow">{label}</dt>
                <dd className="mt-3 text-headline">{value}</dd>
              </div>
            ))}
          </dl>

          <p className="text-small text-ink-3">
            Visits, pages, referrers and countries for everyone:{" "}
            <a href={ANALYTICS_URL} className="link-quiet">
              Web Analytics
            </a>
            .
          </p>

          <div className="overflow-x-auto">
            <table className="w-full min-w-[880px] text-left text-small">
              <thead className="eyebrow">
                <tr className="border-b border-line">
                  <th className="py-3 pr-4 font-normal">Visitor</th>
                  <th className="py-3 pr-4 font-normal">Signed in with</th>
                  <th className="py-3 pr-4 font-normal">First seen</th>
                  <th className="py-3 pr-4 font-normal">Last seen</th>
                  <th className="py-3 pr-4 font-normal">Pages</th>
                  <th className="py-3 pr-4 font-normal">Source</th>
                  <th className="py-3 font-normal">Most viewed</th>
                </tr>
              </thead>
              <tbody className="text-ink-2">
                {visitors.map((v) => (
                  <tr key={v.id} className="border-b border-line align-top">
                    <td className="py-3 pr-4">
                      <span className="text-ink">{v.name}</span>
                      <br />
                      {v.email}
                    </td>
                    <td className="py-3 pr-4">{v.providers}</td>
                    <td className="py-3 pr-4">{fmt(v.firstSeen)}</td>
                    <td className="py-3 pr-4">{fmt(v.lastSeen)}</td>
                    <td className="py-3 pr-4">{v.pageViews}</td>
                    <td className="py-3 pr-4">{v.sourceOpens}</td>
                    <td className="py-3 font-mono text-caption">{v.topPages}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div>
            <h2 className="text-title">Recent activity</h2>
            <ol className="mt-4 flex flex-col text-small text-ink-2">
              {activity.map((a, i) => (
                <li key={i} className="flex gap-4 border-b border-line py-2">
                  <span className="w-48 shrink-0 text-ink-3">{fmt(a.at)}</span>
                  <span className="w-56 shrink-0 truncate">{a.name || a.email}</span>
                  <span className="font-mono text-caption">
                    {a.kind === "source" ? `opened source: ${a.path}` : a.path}
                  </span>
                </li>
              ))}
            </ol>
          </div>

          <SignOutButton />
        </div>
      </Section>
    </>
  );
}
