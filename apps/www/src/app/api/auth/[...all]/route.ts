import { toNextJsHandler } from "better-auth/next-js";
import { auth } from "@/lib/auth";

const unavailable = () => Response.json({ error: "Sign-in is not set up yet." }, { status: 503 });

export async function GET(request: Request) {
  const a = auth();
  return a ? toNextJsHandler(a).GET(request) : unavailable();
}

export async function POST(request: Request) {
  const a = auth();
  return a ? toNextJsHandler(a).POST(request) : unavailable();
}
