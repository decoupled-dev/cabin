/** Canonical origin of the marketing site. */
export const SITE_URL = "https://cabindesign.dev";
export const DOCS_URL = "https://decoupled-dev.github.io/cabin/";
/**
 * Source links go through /source, which asks the visitor to sign in before
 * sending them to GitHub. The repository address lives in lib/source.ts
 * (server only).
 */
export const SOURCE_URL = "/source";
/** Catalog sample with the Showcase (look × day/night × drive state). Sample only. */
export const CATALOG_URL = "/source?to=catalog";
export const SKILLS_URL = "/source?to=skills";

export const NAV = [
  { href: "/", label: "Overview" },
  { href: "/looks", label: "Looks" },
  { href: "/kit", label: "Kit" },
  { href: "/workbench", label: "Components" },
  { href: "/develop", label: "Develop" },
] as const;
