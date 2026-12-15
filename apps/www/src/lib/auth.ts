import "server-only";
import { betterAuth } from "better-auth";
import { nextCookies } from "better-auth/next-js";
import { headers } from "next/headers";
import { connection } from "next/server";
import { db } from "@/lib/db";

/*
 * Sign-in for the source gate (/source) and the owner's /insights page.
 * Providers turn on only when their credentials are set, so a missing OAuth
 * app hides its button instead of breaking the page.
 */

export type ProviderId = "github" | "google" | "microsoft";

export const PROVIDER_LABELS: Record<ProviderId, string> = {
  github: "GitHub",
  google: "Google",
  microsoft: "Microsoft",
};

function configured(id: string | undefined, secret: string | undefined) {
  return id && secret ? { clientId: id, clientSecret: secret } : undefined;
}

const github = configured(process.env.GITHUB_CLIENT_ID, process.env.GITHUB_CLIENT_SECRET);
const google = configured(process.env.GOOGLE_CLIENT_ID, process.env.GOOGLE_CLIENT_SECRET);
const microsoft = configured(process.env.MICROSOFT_CLIENT_ID, process.env.MICROSOFT_CLIENT_SECRET);

export function enabledProviders(): ProviderId[] {
  if (!authReady()) return [];
  return (
    [
      ["github", github],
      ["google", google],
      ["microsoft", microsoft],
    ] as const
  )
    .filter(([, creds]) => creds)
    .map(([id]) => id);
}

/** True when the database and the signing secret are both set. */
export function authReady(): boolean {
  return Boolean(process.env.BETTER_AUTH_SECRET && db());
}

type Auth = ReturnType<typeof createAuth>;

function createAuth() {
  return betterAuth({
    database: db()!,
    socialProviders: {
      ...(github ? { github } : {}),
      ...(google ? { google } : {}),
      // "common" accepts both personal Microsoft accounts and work or school (Entra) accounts.
      ...(microsoft ? { microsoft: { ...microsoft, tenantId: "common" } } : {}),
    },
    session: { cookieCache: { enabled: true, maxAge: 5 * 60 } },
    plugins: [nextCookies()],
  });
}

const globalForAuth = globalThis as unknown as { cabinAuth?: Auth };

export function auth(): Auth | null {
  if (!authReady()) return null;
  globalForAuth.cabinAuth ??= createAuth();
  return globalForAuth.cabinAuth;
}

export type Visitor = { id: string; name: string; email: string };

/** The signed-in visitor for this request, or null. */
export async function currentVisitor(): Promise<Visitor | null> {
  // Always per request, also before sign-in is configured, so these pages never prerender.
  await connection();
  const a = auth();
  if (!a) return null;
  const session = await a.api.getSession({ headers: await headers() });
  if (!session) return null;
  return { id: session.user.id, name: session.user.name, email: session.user.email };
}

/** Owner emails allowed to open /insights, from INSIGHTS_EMAILS (comma separated). */
export function isOwner(visitor: Visitor | null): boolean {
  if (!visitor) return false;
  const owners = (process.env.INSIGHTS_EMAILS ?? "")
    .split(",")
    .map((e) => e.trim().toLowerCase())
    .filter(Boolean);
  return owners.includes(visitor.email.toLowerCase());
}
