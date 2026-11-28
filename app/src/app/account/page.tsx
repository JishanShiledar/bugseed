"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";

// /account (spec section 3): email, plan, credits.
// The page asks GET /api/me who is logged in; a 401 sends the visitor to /login.

// The shape of the /api/me response. A "type" in TypeScript is like a Java
// record/DTO declaration, but it only exists at compile time.
type Me = {
  id: string;
  email: string;
  plan: "FREE" | "PRO";
  credits: number;
  freeRunsLeft: number | null;
};

export default function AccountPage() {
  const router = useRouter();
  const [me, setMe] = useState<Me | null>(null);
  const [error, setError] = useState<string | null>(null);

  // useEffect runs after the page first appears in the browser: the place for loading data.
  // The empty [] at the end means "run once", not on every re-render.
  useEffect(() => {
    fetch("/api/me")
      .then(async (response) => {
        if (response.status === 401) {
          router.replace("/login");
          return;
        }
        if (!response.ok) {
          setError("Could not load your account.");
          return;
        }
        setMe(await response.json());
      })
      .catch(() => setError("Could not reach the server."));
  }, [router]);

  async function logout() {
    await fetch("/api/auth/logout", { method: "POST" });
    router.replace("/login");
  }

  return (
    <main className="flex flex-1 items-center justify-center bg-zinc-50 p-6">
      <section className="w-full max-w-sm space-y-4 rounded-lg border border-zinc-200 bg-white p-6 shadow-sm">
        <h1 className="text-2xl font-semibold text-zinc-900">Account</h1>

        {error && (
          <p role="alert" data-testid="account-error" className="text-sm text-red-700">
            {error}
          </p>
        )}

        {!me && !error && <p className="text-zinc-500">Loading...</p>}

        {me && (
          <dl className="space-y-2 text-zinc-800">
            <div className="flex justify-between">
              <dt className="text-zinc-500">Email</dt>
              <dd data-testid="account-email">{me.email}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-zinc-500">Plan</dt>
              <dd data-testid="account-plan">{me.plan}</dd>
            </div>
            <div className="flex justify-between">
              <dt className="text-zinc-500">Credits</dt>
              <dd data-testid="account-credits">{me.credits}</dd>
            </div>
            {me.freeRunsLeft !== null && (
              <div className="flex justify-between">
                <dt className="text-zinc-500">Free runs left today</dt>
                <dd data-testid="account-free-runs-left">{me.freeRunsLeft}</dd>
              </div>
            )}
          </dl>
        )}

        <button
          type="button"
          onClick={logout}
          data-testid="logout-button"
          className="w-full rounded border border-zinc-300 px-4 py-2 font-medium text-zinc-900"
        >
          Log out
        </button>
      </section>
    </main>
  );
}
