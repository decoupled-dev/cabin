import Link from "next/link";
import { Wordmark } from "@/components/mark";
import { CATALOG_URL, DOCS_URL, NAV, SOURCE_URL } from "@/lib/site";

export function SiteFooter() {
  return (
    <footer className="container-site mt-24 flex flex-col gap-8 border-t border-line py-10 text-caption text-ink-3 md:flex-row md:items-center md:justify-between">
      <div className="flex flex-col gap-2 md:flex-row md:items-center md:gap-6">
        <Wordmark className="text-[1rem] text-ink" />
        <span>Open source, Apache-2.0. Not affiliated with Google or any carmaker.</span>
      </div>
      <nav aria-label="Footer" className="flex flex-wrap gap-x-6 gap-y-2">
        {NAV.map((n) => (
          <Link key={n.href} href={n.href} className="transition-colors hover:text-ink">
            {n.label}
          </Link>
        ))}
        <a href={DOCS_URL} className="transition-colors hover:text-ink">
          Documentation
        </a>
        <a href={SOURCE_URL} className="transition-colors hover:text-ink">
          GitHub
        </a>
        <a href={CATALOG_URL} className="transition-colors hover:text-ink">
          Catalog sample
        </a>
        <Link href="/privacy" className="transition-colors hover:text-ink">
          Privacy
        </Link>
      </nav>
    </footer>
  );
}
