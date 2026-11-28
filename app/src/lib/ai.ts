import { isTestMode } from "@/lib/test-mode";

// One action item returned by the AI (spec section 4).
export type ActionItem = {
  task: string;
  owner: string | null; // null when the notes do not say who
  dueDate: string | null; // "YYYY-MM-DD", or null when there is no date
};

// Mock AI (spec section 6, AI_MODE=mock): always returns the same answer,
// instantly and for free. BugSeed tests the product around the AI (limits,
// credits, billing), so a fixed answer is exactly what we want.
const MOCK_ACTION_ITEMS: ActionItem[] = [
  { task: "Send the revised design to the client", owner: "Riya", dueDate: "2026-12-04" },
  { task: "Fix the login bug before the release", owner: "Aman", dueDate: "2026-11-30" },
  { task: "Book a room for the next review", owner: null, dueDate: null },
];

// Turns meeting notes into action items.
// Throws an error when the AI fails. In test mode the header "X-Mock-AI: fail"
// forces a failure, so tests can check that failed runs are never charged (R7).
export async function extractActionItems(notes: string, request: Request): Promise<ActionItem[]> {
  if (isTestMode() && request.headers.get("x-mock-ai") === "fail") {
    throw new Error("Mock AI failure requested by X-Mock-AI header");
  }
  // The real Gemini call is added in Part 6 (AI_MODE=gemini).
  return MOCK_ACTION_ITEMS;
}
