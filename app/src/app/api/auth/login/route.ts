import { NextResponse } from "next/server";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import { verifyPassword } from "@/lib/password";
import { createSessionToken, SESSION_COOKIE, sessionCookieOptions } from "@/lib/session";
import { toPublicUser } from "@/lib/users";
import { readCredentials } from "@/lib/validation";

// POST /api/auth/login   body: { email, password }
// R19: 200 { token, user } + httpOnly "session" cookie | 401 wrong email or password
export async function POST(request: Request) {
  const credentials = await readCredentials(request);
  if (!credentials) {
    return errorResponse(400, "VALIDATION_ERROR", "Send a JSON body with email and password.");
  }

  const user = await db.user.findUnique({ where: { email: credentials.email } });
  const passwordOk = user !== null && (await verifyPassword(credentials.password, user.passwordHash));

  // Same answer for "no such email" and "wrong password", so the API does not
  // reveal which emails have accounts.
  if (!user || !passwordOk) {
    return errorResponse(401, "INVALID_CREDENTIALS", "Wrong email or password.");
  }

  const token = await createSessionToken(user.id);
  const response = NextResponse.json({ token, user: toPublicUser(user) });
  response.cookies.set(SESSION_COOKIE, token, sessionCookieOptions);
  return response;
}
