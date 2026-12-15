import { getSessionCookie } from "better-auth/cookies";
import type { NextRequest } from "next/server";
import { recordActivity } from "@/lib/activity";
import { currentVisitor } from "@/lib/auth";

/*
 * Page views of signed-in visitors. Anonymous visitors return early on the
 * cookie check, without a database read; they are counted only by Vercel Web
 * Analytics.
 */
export async function POST(request: NextRequest) {
  if (!getSessionCookie(request)) return new Response(null, { status: 204 });
  const visitor = await currentVisitor();
  if (!visitor) return new Response(null, { status: 204 });
  const path = (await request.text()).trim();
  if (!path.startsWith("/") || path.startsWith("//")) return new Response(null, { status: 400 });
  await recordActivity(visitor.id, "page", path);
  return new Response(null, { status: 204 });
}
