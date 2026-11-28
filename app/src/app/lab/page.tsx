"use client";

import AppNav from "@/components/AppNav";
import { setActiveBug, useActiveBug } from "@/components/useActiveBug";
import { BUGS } from "@/lib/bugs";

// /lab (spec section 3 and 8): shows the active seeded bug and lets you switch bugs.
// The bug is a normal cookie in THIS browser only, so turning a bug on here never
// affects anyone else using the live site.

export default function LabPage() {
  const active = useActiveBug();

  return (
    <>
      <AppNav />
      <main className="mx-auto w-full max-w-3xl flex-1 space-y-4 p-6">
        <h1 className="text-2xl font-semibold text-zinc-900">Bug lab</h1>
        <p className="text-zinc-700">
          NoteMind has 10 seeded bugs. Switch one on to see what the test suite has to catch. Only this
          browser is affected.
        </p>
        <p className="text-zinc-900">
          Active bug:{" "}
          <strong data-testid="active-bug">{active ?? "None (the app is correct)"}</strong>
        </p>
        <button
          type="button"
          onClick={() => setActiveBug(null)}
          disabled={active === null}
          data-testid="bugs-off-button"
          className="rounded border border-zinc-300 px-4 py-2 text-zinc-900 disabled:opacity-40"
        >
          Turn all bugs off
        </button>

        <table className="w-full border-collapse bg-white text-left text-sm">
          <thead>
            <tr className="border-b border-zinc-200 text-zinc-600">
              <th scope="col" className="p-2">#</th>
              <th scope="col" className="p-2">Bug</th>
              <th scope="col" className="p-2">Breaks</th>
              <th scope="col" className="p-2">What goes wrong</th>
              <th scope="col" className="p-2"><span className="sr-only">Action</span></th>
            </tr>
          </thead>
          <tbody>
            {BUGS.map((bug, index) => (
              <tr key={bug.id} data-testid={`bug-row-${bug.id}`} className="border-b border-zinc-100 text-zinc-900">
                <td className="p-2">{index + 1}</td>
                <td className="p-2 font-mono text-xs">{bug.id}</td>
                <td className="p-2">{bug.rule}</td>
                <td className="p-2">{bug.title}</td>
                <td className="p-2">
                  {active === bug.id ? (
                    <span className="font-medium text-red-700">On</span>
                  ) : (
                    <button
                      type="button"
                      onClick={() => setActiveBug(bug.id)}
                      data-testid={`activate-${bug.id}`}
                      className="whitespace-nowrap rounded border border-zinc-300 px-3 py-1 text-zinc-900"
                    >
                      Switch on
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </main>
    </>
  );
}
