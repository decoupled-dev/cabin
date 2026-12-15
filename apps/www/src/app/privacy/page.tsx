import type { Metadata } from "next";
import { PageHead, Section } from "@/components/section";

export const metadata: Metadata = {
  title: "Privacy",
  alternates: { canonical: "/privacy" },
  description: "What cabindesign.dev records about visitors, and why.",
};

const ITEMS = [
  {
    title: "Everyone",
    body: "Vercel Web Analytics counts visits, the pages viewed, the referring site, country and device type. It sets no cookies and does not identify you.",
  },
  {
    title: "If you sign in",
    body: "To open the source on GitHub we ask you to sign in with GitHub, Google or Microsoft. We keep your name, email address and the sign-in provider, plus the pages on this site you view and the source links you open while signed in. We use it to understand who is evaluating Cabin and to follow up. We don't sell it or share it for advertising.",
  },
  {
    title: "Cookies",
    body: "Signing in sets a session cookie so you stay signed in. The day or night choice is stored in your browser. There are no advertising cookies.",
  },
  {
    title: "Removal",
    body: "Ask us to delete your account and activity, and we will. Signing out stops the recording of page views.",
  },
] as const;

export default function PrivacyPage() {
  return (
    <>
      <PageHead
        eyebrow="Privacy"
        title="What this site records."
        body="Short version: anonymous counts for everyone, and names only for people who sign in to open the source."
      />
      <Section className="!mt-16">
        <dl className="grid max-w-[72ch] gap-10">
          {ITEMS.map((i) => (
            <div key={i.title}>
              <dt className="text-title">{i.title}</dt>
              <dd className="mt-2 text-body text-ink-2">{i.body}</dd>
            </div>
          ))}
        </dl>
      </Section>
    </>
  );
}
