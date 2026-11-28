"use client";

// "use client" = this component runs in the browser (it needs clicks, typing and fetch).
// Without it, Next.js renders components on the server only.

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";

type Mode = "signup" | "login";

const TEXT = {
  signup: {
    title: "Create your account",
    button: "Sign up",
    endpoint: "/api/auth/signup",
    switchText: "Already have an account?",
    switchLink: "/login",
    switchLabel: "Log in",
  },
  login: {
    title: "Log in",
    button: "Log in",
    endpoint: "/api/auth/login",
    switchText: "New to NoteMind?",
    switchLink: "/signup",
    switchLabel: "Sign up",
  },
};

export default function AuthForm({ mode }: { mode: Mode }) {
  const text = TEXT[mode];
  const router = useRouter();

  // useState = a value React remembers between re-renders, plus a setter.
  // Calling the setter re-draws the component with the new value.
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // stop the browser's default full-page form post
    setError(null);
    setSubmitting(true);
    try {
      const response = await fetch(text.endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, password }),
      });
      if (!response.ok) {
        const body = await response.json().catch(() => null);
        setError(body?.error?.message ?? "Something went wrong. Please try again.");
        return;
      }
      // After sign up go to log in; after log in the cookie is set, go to the assistant.
      router.push(mode === "signup" ? "/login" : "/assistant");
    } catch {
      setError("Could not reach the server. Please try again.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="flex flex-1 items-center justify-center bg-zinc-50 p-6">
      <form
        onSubmit={handleSubmit}
        noValidate // let the server rules (R18) decide, so tests see the API's messages
        data-testid={`${mode}-form`}
        className="w-full max-w-sm space-y-4 rounded-lg border border-zinc-200 bg-white p-6 shadow-sm"
      >
        <h1 className="text-2xl font-semibold text-zinc-900">{text.title}</h1>

        {/* R20: every field has a <label> linked by htmlFor/id, so screen readers announce it. */}
        <div className="space-y-1">
          <label htmlFor="email" className="block text-sm font-medium text-zinc-700">
            Email
          </label>
          <input
            id="email"
            name="email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-testid="email-input"
            className="w-full rounded border border-zinc-300 px-3 py-2 text-zinc-900"
          />
        </div>

        <div className="space-y-1">
          <label htmlFor="password" className="block text-sm font-medium text-zinc-700">
            Password
          </label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete={mode === "signup" ? "new-password" : "current-password"}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            aria-describedby={mode === "signup" ? "password-hint" : undefined}
            data-testid="password-input"
            className="w-full rounded border border-zinc-300 px-3 py-2 text-zinc-900"
          />
          {mode === "signup" && (
            <p id="password-hint" className="text-xs text-zinc-500">
              At least 8 characters.
            </p>
          )}
        </div>

        {/* role="alert" makes screen readers read the error out as soon as it appears. */}
        {error && (
          <p role="alert" data-testid="form-error" className="text-sm text-red-700">
            {error}
          </p>
        )}

        <button
          type="submit"
          disabled={submitting}
          data-testid={`${mode}-button`}
          className="w-full rounded bg-zinc-900 px-4 py-2 font-medium text-white disabled:opacity-50"
        >
          {submitting ? "Please wait..." : text.button}
        </button>

        <p className="text-sm text-zinc-600">
          {text.switchText}{" "}
          <Link href={text.switchLink} className="font-medium underline" data-testid={`go-to-${text.switchLink.slice(1)}`}>
            {text.switchLabel}
          </Link>
        </p>
      </form>
    </main>
  );
}
