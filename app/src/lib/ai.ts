import { askGemini } from "@/lib/gemini";
import { buildPrompt, type PromptVersion } from "@/lib/prompts";
import { isTestMode } from "@/lib/test-mode";

// One action item returned by the AI (spec section 4).
export type ActionItem = {
  task: string;
  owner: string | null; // null when the notes do not say who
  dueDate: string | null; // "YYYY-MM-DD", or null when there is no date
};

export type AiMode = "mock" | "gemini";

// AI_MODE=gemini uses the real AI; anything else (or nothing) is the mock.
export function aiMode(): AiMode {
  return process.env.AI_MODE === "gemini" ? "gemini" : "mock";
}

// Mock AI (spec section 6, AI_MODE=mock): always returns the same answer,
// instantly and for free. BugSeed tests the product around the AI (limits,
// credits, billing), so a fixed answer is exactly what we want.
const MOCK_ACTION_ITEMS: ActionItem[] = [
  { task: "Send the revised design to the client", owner: "Riya", dueDate: "2026-12-04" },
  { task: "Fix the login bug before the release", owner: "Aman", dueDate: "2026-11-30" },
  { task: "Book a room for the next review", owner: null, dueDate: null },
];

// Turns meeting notes into action items. Throws when the AI fails; the route then
// answers 502 AI_FAILED and charges nothing (R7).
// In test mode the header "X-Mock-AI: fail" forces a failure (spec section 7), in both modes.
export async function extractActionItems(
  notes: string,
  request: Request,
  promptVersion: PromptVersion,
  now: Date,
): Promise<ActionItem[]> {
  if (isTestMode() && request.headers.get("x-mock-ai") === "fail") {
    throw new Error("Mock AI failure requested by X-Mock-AI header");
  }
  if (aiMode() === "mock") {
    return MOCK_ACTION_ITEMS; // the prompt version does not change the mock's answer
  }
  const answer = await askGemini(buildPrompt(promptVersion, notes, istDate(now)));
  return parseActionItems(answer);
}

const MAX_ITEMS = 50;
const MAX_TEXT = 500;
const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

// Checks the AI's answer before the app trusts it. The AI is outside our control,
// so anything that does not match the documented shape is treated as a failed run.
// Accepted: {"actionItems":[...]} or a bare [...], optionally inside ```json fences.
export function parseActionItems(answer: string): ActionItem[] {
  const json = answer.trim().replace(/^```(?:json)?\s*/i, "").replace(/\s*```$/, "");
  let data: unknown;
  try {
    data = JSON.parse(json);
  } catch {
    throw new Error("AI answer is not JSON");
  }
  const list = Array.isArray(data) ? data : (data as { actionItems?: unknown } | null)?.actionItems;
  if (!Array.isArray(list) || list.length > MAX_ITEMS) {
    throw new Error("AI answer has no valid actionItems list");
  }
  return list.map(toActionItem);
}

function toActionItem(value: unknown): ActionItem {
  const item = (value ?? {}) as Record<string, unknown>;
  const task = typeof item.task === "string" ? item.task.trim() : "";
  if (!task || task.length > MAX_TEXT) {
    throw new Error("AI action item has no valid task");
  }
  return { task, owner: owner(item.owner), dueDate: dueDate(item.dueDate) };
}

function owner(value: unknown): string | null {
  if (value === null || value === undefined) return null;
  if (typeof value !== "string" || value.length > MAX_TEXT) {
    throw new Error("AI action item has an invalid owner");
  }
  return value.trim() || null; // "" means nobody was named
}

function dueDate(value: unknown): string | null {
  if (value === null || value === undefined) return null;
  // The format must match AND be a real day ("2026-02-30" is rejected).
  if (typeof value !== "string" || !DATE_PATTERN.test(value)) {
    throw new Error("AI action item has an invalid dueDate");
  }
  const date = new Date(`${value}T00:00:00Z`);
  if (Number.isNaN(date.getTime()) || date.toISOString().slice(0, 10) !== value) {
    throw new Error("AI action item has an invalid dueDate");
  }
  return value;
}

// The calendar date in IST (UTC+05:30) of a moment, as "YYYY-MM-DD".
// The prompt needs the meeting day to turn "Friday" into a real date.
const IST_OFFSET_MS = (5 * 60 + 30) * 60 * 1000;
export function istDate(now: Date): string {
  return new Date(now.getTime() + IST_OFFSET_MS).toISOString().slice(0, 10);
}
