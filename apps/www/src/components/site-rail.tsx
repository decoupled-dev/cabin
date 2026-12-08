"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";
import { Wordmark } from "@/components/mark";
import { useScheme, type Scheme } from "@/components/scheme-provider";
import { DOCS_URL, GITHUB_URL, NAV } from "@/lib/site";

/**
 * Site navigation as a fixed side rail (desktop) and a slim top bar (mobile).
 * Plain text, carmaker style: active is ink plus a short rule, nothing else.
 */
export function SiteRail() {
  const pathname = usePathname();
  const isActive = (href: string) => (href === "/" ? pathname === "/" : pathname.startsWith(href));

  return (
    <>
      <aside className="fixed inset-y-0 left-0 z-40 hidden w-[248px] flex-col border-r border-line bg-bg px-8 py-8 lg:flex">
        <Link href="/" className="text-[1.25rem] leading-none" aria-label="Cabin overview">
          <Wordmark />
        </Link>
        <p className="mt-2.5 text-[0.8125rem] leading-snug text-ink-3">for Android Automotive</p>

        <nav aria-label="Primary" className="mt-12 flex flex-col gap-1">
          {NAV.map((item) => {
            const active = isActive(item.href);
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={active ? "page" : undefined}
                className={`group flex h-10 items-center gap-3 text-[1rem] font-medium transition-colors duration-200 ${
                  active ? "text-ink" : "text-ink-3 hover:text-ink"
                }`}
              >
                <span
                  className={`h-px bg-ink transition-all duration-300 ease-cabin ${active ? "w-4" : "w-0 group-hover:w-2"}`}
                />
                {item.label}
              </Link>
            );
          })}
        </nav>

        <div className="mt-8 flex flex-col gap-1 border-t border-line pt-8 text-[0.9375rem]">
          <a href={DOCS_URL} className="flex h-9 items-center text-ink-3 transition-colors hover:text-ink">
            Documentation
          </a>
          <a href={GITHUB_URL} className="flex h-9 items-center text-ink-3 transition-colors hover:text-ink">
            GitHub
          </a>
        </div>

        <div className="mt-auto flex flex-col gap-4">
          <SchemeSwitch />
          <Link
            href="/develop"
            className="flex h-12 items-center justify-center rounded-full bg-accent text-[0.9375rem] font-semibold text-on-accent transition-opacity hover:opacity-90"
          >
            Get started
          </Link>
        </div>
      </aside>

      <MobileBar isActive={isActive} />
    </>
  );
}

/** Night / Day as a two-position switch, labeled like a car's display setting. */
function SchemeSwitch() {
  const { scheme, setScheme } = useScheme();
  const opts: { v: Scheme; label: string }[] = [
    { v: "night", label: "Night" },
    { v: "day", label: "Day" },
  ];
  return (
    <div role="radiogroup" aria-label="Display scheme" className="grid grid-cols-2 rounded-full bg-surface p-1">
      {opts.map((o) => (
        <button
          key={o.v}
          type="button"
          role="radio"
          aria-checked={scheme === o.v}
          onClick={() => setScheme(o.v)}
          className={`h-9 rounded-full text-[0.875rem] font-semibold transition-colors duration-200 ${
            scheme === o.v ? "bg-ink text-bg" : "text-ink-3 hover:text-ink"
          }`}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}

function MobileBar({ isActive }: { isActive: (href: string) => boolean }) {
  const [open, setOpen] = useState(false);
  const { scheme, toggle } = useScheme();

  return (
    <header className="sticky top-0 z-40 border-b border-line bg-[var(--site-header)] backdrop-blur-md lg:hidden">
      <div className="flex h-14 items-center px-5">
        <Link href="/" className="text-[1.0625rem] leading-none" aria-label="Cabin overview">
          <Wordmark />
        </Link>
        <button
          type="button"
          onClick={toggle}
          className="ml-auto h-9 px-3 text-[0.875rem] font-semibold text-ink-3"
          aria-label="Switch display scheme"
        >
          {scheme === "night" ? "Day" : "Night"}
        </button>
        <button
          type="button"
          onClick={() => setOpen((o) => !o)}
          aria-expanded={open}
          className="h-9 px-3 text-[0.875rem] font-semibold"
        >
          {open ? "Close" : "Menu"}
        </button>
      </div>
      {open ? (
        <nav aria-label="Primary" className="flex flex-col border-t border-line px-5 py-4">
          {NAV.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              onClick={() => setOpen(false)}
              className={`flex h-12 items-center text-[1.125rem] font-medium ${isActive(item.href) ? "text-ink" : "text-ink-3"}`}
            >
              {item.label}
            </Link>
          ))}
          <a href={DOCS_URL} className="flex h-12 items-center text-[1.125rem] font-medium text-ink-3">
            Documentation
          </a>
        </nav>
      ) : null}
    </header>
  );
}
