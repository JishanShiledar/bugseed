// The bug switchboard (spec section 8).
// Each seeded bug is turned on with the cookie  bug=<BUG_ID>  (one bug at a time).
// With no cookie the app is correct. Tests turn a bug on, run, and if at least
// one test fails the bug is "killed" (caught).
//
// This file has no server-only imports, so pages running in the browser can use it too.
// ("import type" is removed when the code is compiled, so it adds nothing to the browser.)

import type { NextRequest } from "next/server";

export const BUGS = [
  { id: "DOUBLE_CHARGE", rule: "R10", title: "The idempotency key is ignored, so a double click charges twice" },
  { id: "FREE_LIMIT_OFF_BY_ONE", rule: "R1", title: "A 6th free run is allowed" },
  { id: "UTC_DAY_RESET", rule: "R2", title: "The free-run count resets at 00:00 UTC (05:30 IST)" },
  { id: "CHARGE_ON_FAILURE", rule: "R7", title: "A failed AI run still charges credits" },
  { id: "DOWNGRADE_KEEPS_PRO", rule: "R14, R17", title: "After downgrade, CSV export still works" },
  { id: "GST_ROUNDING", rule: "R12", title: "GST is rounded down to whole rupees" },
  { id: "HISTORY_PAGE_SKIP", rule: "R15", title: "Page 2 starts at the 12th run, so the 11th is never shown" },
  { id: "HISTORY_XSS", rule: "R16", title: "Notes are rendered as HTML on the history page" },
  { id: "LIMIT_STATUS_200", rule: "R8", title: "Over the limit returns 200 instead of 429" },
  { id: "NOTES_INPUT_NO_LABEL", rule: "R20", title: "The notes box has no accessible label" },
] as const; // "as const" keeps the exact strings, so BugId below is a union of the 10 ids

export type BugId = (typeof BUGS)[number]["id"];

export const BUG_COOKIE = "bug";

function isBugId(value: string | undefined): value is BugId {
  return BUGS.some((bug) => bug.id === value);
}

// Server side: is this bug switched on for this request?
export function isBugOn(request: NextRequest, id: BugId): boolean {
  return request.cookies.get(BUG_COOKIE)?.value === id;
}

// Browser side: reads the active bug from document.cookie ("a=1; bug=GST_ROUNDING").
export function activeBugInBrowser(): BugId | null {
  const match = document.cookie.match(/(?:^|;\s*)bug=([^;]+)/);
  const value = match?.[1];
  return isBugId(value) ? value : null;
}
