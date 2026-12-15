"use client";

import { useState } from "react";
import { authClient } from "@/lib/auth-client";

type Provider = { id: "github" | "google" | "microsoft"; label: string };

export function SignInButtons({ providers, callbackURL }: { providers: Provider[]; callbackURL: string }) {
  const [pending, setPending] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);

  async function signIn(id: Provider["id"]) {
    setPending(id);
    setFailed(false);
    const { error } = await authClient.signIn.social({ provider: id, callbackURL });
    if (error) {
      setPending(null);
      setFailed(true);
    }
  }

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap gap-3">
        {providers.map((p) => (
          <button
            key={p.id}
            type="button"
            onClick={() => signIn(p.id)}
            disabled={pending !== null}
            className="btn-secondary disabled:opacity-60"
          >
            {pending === p.id ? "Opening…" : `Continue with ${p.label}`}
          </button>
        ))}
      </div>
      {failed ? (
        <p role="alert" className="text-small text-ink-3">
          Sign-in didn&rsquo;t start. Try again, or use another account.
        </p>
      ) : null}
    </div>
  );
}

export function SignOutButton() {
  const [pending, setPending] = useState(false);
  return (
    <button
      type="button"
      disabled={pending}
      onClick={async () => {
        setPending(true);
        await authClient.signOut();
        window.location.reload();
      }}
      className="text-small text-ink-3 underline-offset-4 transition-colors hover:text-ink hover:underline"
    >
      Sign out
    </button>
  );
}
