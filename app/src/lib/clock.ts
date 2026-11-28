import { isTestMode } from "@/lib/test-mode";

// The app's "current time".
// Normally it is the real time. In test mode a test can send the header
//   X-Test-Now: 2026-11-28T01:00:00+05:30
// to pretend it is that moment (spec section 7). This is how tests check the
// midnight-IST reset (R2) without waiting for midnight.
//
// Returns null when the header is present but not a valid date, so the route
// can answer 400 instead of silently using the wrong time.
export function getNow(request: Request): Date | null {
  const header = request.headers.get("x-test-now");
  if (!isTestMode() || !header) {
    return new Date();
  }
  const date = new Date(header);
  return Number.isNaN(date.getTime()) ? null : date;
}
