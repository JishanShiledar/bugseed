// Spec section 4: every error has the same shape:
//   { "error": { "code": "SOME_CODE", "message": "Readable text." } }
// Tests can then always check `error.code`, whatever went wrong.

// The list of codes the app can return. A "union type": a value of type
// ErrorCode must be exactly one of these strings, so a typo fails to compile.
export type ErrorCode =
  | "VALIDATION_ERROR" // 400: bad or missing input (R5, R18)
  | "INVALID_CREDENTIALS" // 401: wrong email or password (R19)
  | "UNAUTHORIZED" // 401: no valid session (R19)
  | "NOT_FOUND" // 404
  | "EMAIL_TAKEN" // 409: duplicate email on sign up (R18)
  | "INTERNAL_ERROR"; // 500

export function errorResponse(status: number, code: ErrorCode, message: string): Response {
  return Response.json({ error: { code, message } }, { status });
}
