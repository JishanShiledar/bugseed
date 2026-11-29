"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import AppNav from "@/components/AppNav";
import { useActiveBug } from "@/components/useActiveBug";

// /assistant (spec section 3): notes box, character counter, Run button,
// action-items result, and credits or free runs left.

const MAX_NOTES_LENGTH = 5000; // R5
const CHARACTERS_PER_CREDIT = 1000; // R4

type ActionItem = { task: string; owner: string | null; dueDate: string | null };
type Me = { plan: "FREE" | "PRO"; credits: number; freeRunsLeft: number | null };

export default function AssistantPage() {
  const router = useRouter();
  const [me, setMe] = useState<Me | null>(null);
  const [notes, setNotes] = useState("");
  const [running, setRunning] = useState(false);
  const [items, setItems] = useState<ActionItem[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const noLabelBug = useActiveBug() === "NOTES_INPUT_NO_LABEL";

  // Load the plan and balance once when the page opens.
  useEffect(() => {
    fetch("/api/me").then(async (response) => {
      if (response.status === 401) {
        router.replace("/login");
        return;
      }
      setMe(await response.json());
    });
  }, [router]);

  const length = notes.trim().length; // the rules count characters after trimming (R5)
  const tooLong = length > MAX_NOTES_LENGTH;
  const cost = Math.ceil(length / CHARACTERS_PER_CREDIT); // only shown to Pro users

  async function handleRun(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (running) return; // R10: ignore extra clicks while a run is in progress
    setRunning(true);
    setError(null);
    try {
      const response = await fetch("/api/runs", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          // R10: a new random key for each run. If the same request is sent
          // twice (double click, network retry), the server charges once.
          "Idempotency-Key": crypto.randomUUID(),
        },
        body: JSON.stringify({ notes }),
      });
      const body = await response.json();
      if (!response.ok) {
        setError(body?.error?.message ?? "Something went wrong.");
        return;
      }
      setItems(body.actionItems);
      // Update the balance shown on the page with the numbers from the server.
      setMe((old) => old && { ...old, credits: body.creditsLeft, freeRunsLeft: body.freeRunsLeft });
    } catch {
      setError("Could not reach the server. Please try again.");
    } finally {
      setRunning(false);
    }
  }

  return (
    <>
      <AppNav />
      <main className="mx-auto w-full max-w-2xl flex-1 space-y-6 p-6">
        <div className="flex items-baseline justify-between">
          <h1 className="text-2xl font-semibold text-zinc-900">Assistant</h1>
          {me?.plan === "FREE" && (
            <p className="text-zinc-600">
              Free runs left today: <span data-testid="free-runs-left">{me.freeRunsLeft}</span>
            </p>
          )}
          {me?.plan === "PRO" && (
            <p className="text-zinc-600">
              Credits: <span data-testid="credits-left">{me.credits}</span>
            </p>
          )}
        </div>

        <form onSubmit={handleRun} className="space-y-2" data-testid="run-form">
          {/* R20: the notes box has a visible label linked by htmlFor/id.
              Seeded bug NOTES_INPUT_NO_LABEL removes it (and the placeholder, because
              screen readers and axe would otherwise use the placeholder as the name). */}
          {!noLabelBug && (
            <label htmlFor="notes" className="block text-sm font-medium text-zinc-700">
              Meeting notes
            </label>
          )}
          <textarea
            id="notes"
            name="notes"
            rows={10}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder={noLabelBug ? undefined : "Riya will send the revised design to the client by next Friday..."}
            data-testid="notes-input"
            aria-describedby="char-counter"
            className="w-full rounded border border-zinc-300 p-3 text-zinc-900"
          />
          <p data-testid="notes-privacy" className="text-xs text-zinc-600">
            Demo app: please do not paste confidential notes. Notes may be sent to an AI provider.
          </p>
          <div className="flex items-center justify-between text-sm">
            <span
              id="char-counter"
              data-testid="char-counter"
              className={tooLong ? "text-red-700" : "text-zinc-500"}
            >
              {length} / {MAX_NOTES_LENGTH} characters
            </span>
            {me?.plan === "PRO" && length > 0 && (
              <span data-testid="run-cost" className="text-zinc-500">
                This run costs {cost} {cost === 1 ? "credit" : "credits"}
              </span>
            )}
          </div>

          {error && (
            <p role="alert" data-testid="run-error" className="text-sm text-red-700">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={running || length === 0 || tooLong}
            data-testid="run-button"
            className="rounded bg-zinc-900 px-5 py-2 font-medium text-white disabled:opacity-50"
          >
            {running ? "Running..." : "Run"}
          </button>
        </form>

        {items && (
          <section aria-labelledby="result-heading" data-testid="result">
            <h2 id="result-heading" className="mb-2 text-lg font-semibold text-zinc-900">
              Action items
            </h2>
            {items.length === 0 ? (
              <p data-testid="no-action-items" className="text-zinc-600">
                No action items found.
              </p>
            ) : (
              <ul className="space-y-2">
                {items.map((item, index) => (
                  <li
                    key={index}
                    data-testid="action-item"
                    className="rounded border border-zinc-200 bg-white p-3"
                  >
                    <p data-testid="action-item-task" className="font-medium text-zinc-900">
                      {item.task}
                    </p>
                    <p className="text-sm text-zinc-600">
                      Owner: <span data-testid="action-item-owner">{item.owner ?? "Not assigned"}</span>
                      {" | "}
                      Due: <span data-testid="action-item-due">{item.dueDate ?? "No date"}</span>
                    </p>
                  </li>
                ))}
              </ul>
            )}
          </section>
        )}
      </main>
    </>
  );
}
