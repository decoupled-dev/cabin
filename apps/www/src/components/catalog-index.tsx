import { catalogIndex, CATALOG, type Stage } from "@/lib/catalog";

/** Server-rendered list of every catalog component, counted from the manifest. */
export function CatalogIndex() {
  const sections = catalogIndex();
  return (
    <section id="index" className="container-site mt-24 scroll-mt-36 md:mt-32">
      <div className="mb-12 grid gap-6 lg:grid-cols-12 lg:items-end">
        <div className="lg:col-span-6">
          <p className="eyebrow">Index</p>
          <h2 className="mt-4 text-display">Every component.</h2>
        </div>
        <p className="text-lead text-ink-2 lg:col-span-6 lg:pb-2">
          {`All ${CATALOG.total} components in the catalog, by domain. The specimens above draw a few of them; this list comes from the Kotlin code, so it is never ahead of what is built. The gate is the interaction each one declares to the Restriction Engine.`}
        </p>
      </div>

      <nav aria-label="Domains" className="mb-14 flex flex-wrap gap-x-6 gap-y-2 text-small text-ink-3">
        {sections.map((s) => (
          <a key={s.title} href={`#${slug(s.title)}`} className="hover:text-ink">
            {s.title} <span className="font-mono">{s.rows.length}</span>
          </a>
        ))}
      </nav>

      <div className="grid gap-x-16 gap-y-16 lg:grid-cols-2">
        {sections.map((s) => (
          <div key={s.title} id={slug(s.title)} className="scroll-mt-36">
            <div className="flex items-baseline justify-between border-b border-line-strong pb-3">
              <h3 className="text-title">{s.title}</h3>
              <span className="font-mono text-small text-ink-3">
                {s.built === s.rows.length ? `${s.rows.length} built` : `${s.built} of ${s.rows.length} built`}
              </span>
            </div>
            <table className="w-full table-fixed text-small">
              <colgroup>
                <col />
                <col className="w-20 sm:w-24" />
                <col className="w-14 sm:w-20" />
                <col className="hidden w-36 sm:table-column" />
              </colgroup>
              <thead className="sr-only">
                <tr>
                  <th>Component</th>
                  <th>Compose</th>
                  <th>Views</th>
                  <th>Gate</th>
                </tr>
              </thead>
              <tbody>
                {s.rows.map((r) => (
                  <tr key={r.name} className="border-b border-line align-top">
                    <td className="py-2.5 pr-4">
                      <span className="font-mono text-[0.8125rem] text-ink"><Camel name={r.name} /></span>
                      {r.parts.length > 0 ? (
                        <span className="mt-0.5 block font-mono text-[0.75rem] text-ink-3">{r.parts.join(" · ")}</span>
                      ) : null}
                    </td>
                    <td className="py-2.5 pr-3"><StackMark label="Compose" stage={r.compose} /></td>
                    <td className="py-2.5 pr-3"><StackMark label="Views" stage={r.views} /></td>
                    <td className="hidden py-2.5 text-right font-mono text-[0.75rem] text-ink-3 sm:table-cell">{r.gate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ))}
      </div>
    </section>
  );
}

function StackMark({ label, stage }: { label: string; stage: Stage | null }) {
  if (stage === null) {
    return <span className="text-ink-3" aria-label={`No ${label} version`}>–</span>;
  }
  const built = stage === "Kit" || stage === "Spec";
  return (
    <span className={built ? "text-ink" : "text-ink-3"} title={built ? `${label}: built` : `${label}: planned`}>
      {built ? label : `${label} planned`}
    </span>
  );
}

function slug(title: string) {
  return title.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, "");
}

/** Lets long symbol names wrap between words (CabinCharge·Session·Card), never mid-word. */
function Camel({ name }: { name: string }) {
  const words = name.split(/(?=[A-Z])/);
  return (
    <>
      {words.map((w, i) => (
        <span key={i}>
          {i > 0 ? <wbr /> : null}
          {w}
        </span>
      ))}
    </>
  );
}
