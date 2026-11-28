"use client";

import { useSyncExternalStore } from "react";
import { activeBugInBrowser, BUG_COOKIE, type BugId } from "@/lib/bugs";

// The active seeded bug lives in a cookie, which is outside React.
// useSyncExternalStore is React's tool for reading such an outside value:
//   - subscribe:         how React hears that the value changed
//   - getSnapshot:       how to read the value in the browser
//   - getServerSnapshot: the value while the page is first rendered on the server
//                        (no cookies there, so "no bug"); React then re-reads in the browser.
// A "hook" is a reusable function for components; its name starts with "use".

const listeners = new Set<() => void>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener); // React calls this when the page closes
}

export function useActiveBug(): BugId | null {
  return useSyncExternalStore(subscribe, activeBugInBrowser, () => null);
}

const ONE_DAY_SECONDS = 24 * 60 * 60;

// Switches a bug on (or all bugs off with null) in this browser, then tells
// every component using useActiveBug to re-read the cookie.
export function setActiveBug(id: BugId | null) {
  document.cookie = id
    ? `${BUG_COOKIE}=${id}; path=/; max-age=${ONE_DAY_SECONDS}; SameSite=Lax`
    : `${BUG_COOKIE}=; path=/; max-age=0; SameSite=Lax`; // max-age=0 deletes the cookie
  listeners.forEach((listener) => listener());
}
