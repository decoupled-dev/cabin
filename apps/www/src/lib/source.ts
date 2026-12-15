import "server-only";

/*
 * Where /source sends a signed-in visitor. Kept server-side so the repository
 * address is not in the client bundle; site links point at /source instead.
 */
const REPO = "https://github.com/decoupled-dev/cabin";

export const SOURCE_TARGETS = {
  repo: { label: "Repository", url: REPO },
  catalog: { label: "Catalog sample", url: `${REPO}/tree/main/catalog` },
  skills: { label: "Agent skills", url: `${REPO}/tree/main/skills` },
  docs: { label: "Documentation source", url: `${REPO}/tree/main/docs` },
} as const;

export type SourceTarget = keyof typeof SOURCE_TARGETS;

export function sourceTarget(value: string | string[] | undefined): SourceTarget | null {
  return typeof value === "string" && value in SOURCE_TARGETS ? (value as SourceTarget) : null;
}

export const CLONE_COMMAND = `git clone ${REPO}.git`;
