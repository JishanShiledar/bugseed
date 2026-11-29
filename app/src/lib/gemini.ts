import type { Prompt } from "@/lib/prompts";

// Calls Google Gemini (spec section 6, AI_MODE=gemini) and returns the text of its answer.
// Throws on any problem (no key, timeout, HTTP error, blocked answer); the caller turns
// every failure into 502 AI_FAILED, and failed runs are never charged (R7).
//
// Settings (environment variables, never in the code):
//   GEMINI_API_KEY   the key from Google AI Studio (required)
//   GEMINI_MODEL     model id, default below
//   GEMINI_API_URL   base URL, default Google's; tests point it at a fake server

export const DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite";
const DEFAULT_API_URL = "https://generativelanguage.googleapis.com/v1beta";
const TIMEOUT_MS = 20_000; // the run transaction allows 30 s in total

// The parts of Gemini's response we read. Everything is optional ("?"), because
// a blocked or broken answer can leave any of them out.
type GeminiResponse = {
  candidates?: { content?: { parts?: { text?: string }[] }; finishReason?: string }[];
  promptFeedback?: { blockReason?: string };
};

export function geminiModel(): string {
  return process.env.GEMINI_MODEL || DEFAULT_GEMINI_MODEL;
}

export async function askGemini(prompt: Prompt): Promise<string> {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error("GEMINI_API_KEY is not set");
  }
  const baseUrl = (process.env.GEMINI_API_URL || DEFAULT_API_URL).replace(/\/+$/, "");
  const url = `${baseUrl}/models/${encodeURIComponent(geminiModel())}:generateContent`;

  const response = await fetch(url, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-goog-api-key": apiKey, // a header, not ?key= in the URL, so the key never shows up in logged URLs
    },
    body: JSON.stringify({
      systemInstruction: { parts: [{ text: prompt.system }] },
      contents: [{ role: "user", parts: [{ text: prompt.user }] }],
      generationConfig: { responseMimeType: "application/json" },
    }),
    // AbortSignal.timeout cancels the request if Gemini takes too long.
    signal: AbortSignal.timeout(TIMEOUT_MS),
  });

  if (!response.ok) {
    // Only the status goes into the error: the body could echo the notes.
    throw new Error(`Gemini answered HTTP ${response.status}`);
  }
  const body = (await response.json()) as GeminiResponse;
  if (body.promptFeedback?.blockReason) {
    throw new Error(`Gemini blocked the prompt: ${body.promptFeedback.blockReason}`);
  }
  const candidate = body.candidates?.[0];
  if (!candidate || candidate.finishReason !== "STOP") {
    throw new Error(`Gemini did not finish normally: ${candidate?.finishReason ?? "no answer"}`);
  }
  const text = (candidate.content?.parts ?? []).map((part) => part.text ?? "").join("");
  if (!text.trim()) {
    throw new Error("Gemini returned an empty answer");
  }
  return text;
}
