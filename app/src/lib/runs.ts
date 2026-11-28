import type { Run } from "@prisma/client";
import type { ActionItem } from "@/lib/ai";

export const MAX_NOTES_LENGTH = 5000; // R5
export const CHARACTERS_PER_CREDIT = 1000; // R4
export const HISTORY_PAGE_SIZE = 10; // R15
export const IDEMPOTENCY_WINDOW_HOURS = 24; // R10

// R5: notes are required, 1 to 5,000 characters after trimming.
// Returns an error message, or null when the notes are fine.
export function notesError(notes: string): string | null {
  if (notes.length === 0) {
    return "Notes are required.";
  }
  if (notes.length > MAX_NOTES_LENGTH) {
    return `Notes can be at most ${MAX_NOTES_LENGTH} characters.`;
  }
  return null;
}

// R4: 1 credit per started 1,000 characters.
//   1..1000 -> 1,  1001..2000 -> 2,  ...  5000 -> 5
// Math.ceil rounds up: 1001 / 1000 = 1.001 -> 2.
export function creditCost(notes: string): number {
  return Math.ceil(notes.length / CHARACTERS_PER_CREDIT);
}

// The run fields shown in the history (GET /api/runs).
export function toHistoryItem(run: Run) {
  return {
    id: run.id,
    createdAt: run.createdAt.toISOString(),
    notes: run.notes,
    status: run.status,
    chargedAs: run.chargedAs,
    creditsUsed: run.creditsUsed,
    actionItems: (run.result as ActionItem[] | null) ?? [],
  };
}
