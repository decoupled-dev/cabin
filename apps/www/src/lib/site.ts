/** Canonical origin of the marketing site. */
export const SITE_URL = "https://cabindesign.dev";
export const DOCS_URL = "https://decoupled-dev.github.io/cabin/";
export const GITHUB_URL = "https://github.com/decoupled-dev/cabin";
/** Catalog sample with the Showcase (look × day/night × drive state). Sample only. */
export const CATALOG_URL = `${GITHUB_URL}/tree/main/catalog`;
export const SKILLS_URL = `${GITHUB_URL}/tree/main/skills`;

export const NAV = [
  { href: "/", label: "Overview" },
  { href: "/looks", label: "Looks" },
  { href: "/kit", label: "Kit" },
  { href: "/workbench", label: "Components" },
  { href: "/develop", label: "Develop" },
] as const;
