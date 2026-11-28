"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import AppNav from "@/components/AppNav";
import { useActiveBug } from "@/components/useActiveBug";

// /history (spec section 3): table of runs, 10 per page, Export CSV (Pro).

type HistoryItem = {
  id: string;
  createdAt: string;
  notes: string;
  status: "SUCCESS" | "FAILED";
  chargedAs: "FREE" | "CREDITS" | "NONE";
  creditsUsed: number;
};
type HistoryPage = { items: HistoryItem[]; page: number; pageSize: number; total: number };

export default function HistoryPage() {
  const router = useRouter();
  const bug = useActiveBug();
  const [page, setPage] = useState(1);
  const [data, setData] = useState<HistoryPage | null>(null);
  const [plan, setPlan] = useState<"FREE" | "PRO" | null>(null);

  // Runs again whenever "page" changes (it is listed in the [] at the end).
  useEffect(() => {
    fetch(`/api/runs?page=${page}`).then(async (response) => {
      if (response.status === 401) {
        router.replace("/login");
        return;
      }
      setData(await response.json());
    });
  }, [page, router]);

  useEffect(() => {
    fetch("/api/me").then(async (response) => {
      if (response.ok) setPlan((await response.json()).plan);
    });
  }, []);

  const totalPages = data ? Math.max(1, Math.ceil(data.total / data.pageSize)) : 1;

  return (
    <>
      <AppNav />
      <main className="mx-auto w-full max-w-4xl flex-1 space-y-4 p-6">
        <div className="flex items-center justify-between">
          <h1 className="text-2xl font-semibold text-zinc-900">Usage history</h1>
          {plan === "PRO" ? (
            // A normal link: the browser downloads the CSV (the session cookie is sent with it).
            <a
              href="/api/runs/export"
              data-testid="export-csv-button"
              className="rounded bg-zinc-900 px-4 py-2 text-sm font-medium text-white"
            >
              Export CSV
            </a>
          ) : (
            plan === "FREE" && (
              <p data-testid="export-pro-only" className="text-sm text-zinc-600">
                Export CSV is available on the Pro plan.
              </p>
            )
          )}
        </div>

        {data && data.total === 0 && (
          <p data-testid="history-empty" className="text-zinc-600">
            No runs yet.
          </p>
        )}

        {data && data.total > 0 && (
          <table data-testid="history-table" className="w-full border-collapse bg-white text-left text-sm">
            <thead>
              <tr className="border-b border-zinc-200 text-zinc-600">
                <th scope="col" className="p-2">Date</th>
                <th scope="col" className="p-2">Notes</th>
                <th scope="col" className="p-2">Status</th>
                <th scope="col" className="p-2">Charged as</th>
                <th scope="col" className="p-2">Credits</th>
              </tr>
            </thead>
            <tbody>
              {data.items.map((item) => (
                <tr key={item.id} data-testid="history-row" className="border-b border-zinc-100 text-zinc-900">
                  <td className="p-2 whitespace-nowrap">{new Date(item.createdAt).toLocaleString("en-IN")}</td>
                  {bug === "HISTORY_XSS" ? (
                    // Seeded bug HISTORY_XSS: notes are inserted as HTML, so <img onerror=...>
                    // or other markup in notes runs in the page (breaks R16).
                    <td data-testid="history-notes" className="p-2" dangerouslySetInnerHTML={{ __html: item.notes }} />
                  ) : (
                    // Correct: {item.notes} is always shown as plain text. React escapes it,
                    // so "<script>" appears as the characters < s c r i p t >, never as code.
                    <td data-testid="history-notes" className="p-2 break-all">{item.notes}</td>
                  )}
                  <td data-testid="history-status" className="p-2">{item.status}</td>
                  <td data-testid="history-charged-as" className="p-2">{item.chargedAs}</td>
                  <td data-testid="history-credits" className="p-2">{item.creditsUsed}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}

        {data && data.total > 0 && (
          <nav aria-label="History pages" className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setPage(page - 1)}
              disabled={page <= 1}
              data-testid="prev-page"
              className="rounded border border-zinc-300 px-3 py-1 text-zinc-900 disabled:opacity-40"
            >
              Previous
            </button>
            <span data-testid="page-indicator" className="text-sm text-zinc-600">
              Page {page} of {totalPages}
            </span>
            <button
              type="button"
              onClick={() => setPage(page + 1)}
              disabled={page >= totalPages}
              data-testid="next-page"
              className="rounded border border-zinc-300 px-3 py-1 text-zinc-900 disabled:opacity-40"
            >
              Next
            </button>
          </nav>
        )}
      </main>
    </>
  );
}
