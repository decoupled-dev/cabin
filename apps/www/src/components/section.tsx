export function Section({ id, children, className = "" }: { id?: string; children: React.ReactNode; className?: string }) {
  return (
    <section id={id} className={`container-site mt-36 md:mt-48 ${className}`}>
      {children}
    </section>
  );
}

export function SectionHead({ eyebrow, title, body }: { eyebrow: string; title: string; body?: string }) {
  return (
    <div className="grid gap-8 lg:grid-cols-12 lg:items-end">
      <div className="lg:col-span-7">
        <p className="eyebrow">{eyebrow}</p>
        <h2 className="mt-5 text-display">{title}</h2>
      </div>
      {body ? <p className="text-lead text-ink-2 lg:col-span-5 lg:pb-2">{body}</p> : null}
    </div>
  );
}

/** Page title block for the inner routes. */
export function PageHead({ eyebrow, title, body }: { eyebrow: string; title: string; body: string }) {
  return (
    <section className="container-site pt-14 md:pt-20">
      <p className="eyebrow animate-rise">{eyebrow}</p>
      <div className="mt-6 grid gap-8 lg:grid-cols-12 lg:items-end">
        <h1 className="text-hero animate-rise [animation-delay:60ms] lg:col-span-8">{title}</h1>
        <p className="text-lead text-ink-2 animate-rise [animation-delay:140ms] lg:col-span-4 lg:pb-3">{body}</p>
      </div>
    </section>
  );
}
