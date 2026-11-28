// Input checks shared by sign up and log in.

export const MIN_PASSWORD_LENGTH = 8; // R18

// Simple, predictable email check: something@something.something, no spaces.
// (A "perfect" email regex does not exist; tests need a rule they can reason about.)
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export type Credentials = { email: string; password: string };

// Reads { email, password } from a request body.
// Returns null when the body is not JSON or the fields are not strings.
// "unknown" is TypeScript's safe "could be anything" type (like Object in Java,
// but you must check what it is before using it).
export async function readCredentials(request: Request): Promise<Credentials | null> {
  let body: unknown;
  try {
    body = await request.json();
  } catch {
    return null;
  }
  if (typeof body !== "object" || body === null) {
    return null;
  }
  const { email, password } = body as Record<string, unknown>;
  if (typeof email !== "string" || typeof password !== "string") {
    return null;
  }
  // Emails are compared case-insensitively: "Free@Test.dev" is the same account.
  return { email: email.trim().toLowerCase(), password };
}

export function isValidEmail(email: string): boolean {
  return EMAIL_PATTERN.test(email);
}
