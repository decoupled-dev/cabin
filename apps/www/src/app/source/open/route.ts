import { type NextRequest, NextResponse } from "next/server";
import { recordActivity } from "@/lib/activity";
import { currentVisitor } from "@/lib/auth";
import { SOURCE_TARGETS, sourceTarget } from "@/lib/source";

/** Records that a signed-in visitor opened a source link, then sends them to GitHub. */
export async function GET(request: NextRequest) {
  const target = sourceTarget(request.nextUrl.searchParams.get("to") ?? undefined) ?? "repo";
  const visitor = await currentVisitor();
  if (!visitor) {
    return NextResponse.redirect(new URL(`/source?to=${target}`, request.url));
  }
  await recordActivity(visitor.id, "source", target);
  return NextResponse.redirect(SOURCE_TARGETS[target].url);
}
