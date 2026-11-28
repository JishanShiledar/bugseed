// Spec section 4: every error has the same shape:
//   { "error": { "code": "SOME_CODE", "message": "Readable text." } }
// Tests can then always check `error.code`, whatever went wrong.

// The list of codes the app can return. A "union type": a value of type
// ErrorCode must be exactly one of these strings, so a typo fails to compile.
export type ErrorCode =
  | "VALIDATION_ERROR" // 400: bad or missing input (R5, R18)
  | "INVALID_CREDENTIALS" // 401: wrong email or password (R19)
  | "UNAUTHORIZED" // 401: no valid session (R19)
  | "INVALID_CARD" // 400: not one of the test cards (R13)
  | "INSUFFICIENT_CREDITS" // 402: Pro user without enough credits (R9)
  | "CARD_DECLINED" // 402: the declined test card (R13)
  | "PRO_REQUIRED" // 403: Pro-only feature used on the Free plan (R11, R17)
  | "NOT_FOUND" // 404
  | "EMAIL_TAKEN" // 409: duplicate email on sign up (R18)
  | "ALREADY_PRO" // 409: subscribing when already on Pro
  | "DAILY_LIMIT_REACHED" // 429: Free user used all 5 runs today (R8)
  | "INTERNAL_ERROR" // 500
  | "AI_FAILED"; // 502: the AI did not answer; nothing was charged (R7)

export function errorResponse(status: number, code: ErrorCode, message: string): Response {
  return Response.json({ error: { code, message } }, { status });
}
