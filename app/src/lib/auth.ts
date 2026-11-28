import type { User } from "@prisma/client";
import type { NextRequest } from "next/server";
import { db } from "@/lib/db";
import { readSessionToken, SESSION_COOKIE } from "@/lib/session";

// Spec section 4: a session can arrive two ways.
//   Browser:    the httpOnly "session" cookie set by /api/auth/login
//   API client: header "Authorization: Bearer <token>" (used by REST Assured tests)
function tokenFrom(request: NextRequest): string | null {
  const header = request.headers.get("authorization");
  if (header?.startsWith("Bearer ")) {
    return header.slice("Bearer ".length).trim();
  }
  return request.cookies.get(SESSION_COOKIE)?.value ?? null;
}

// Returns the logged-in user, or null (R19: the caller then answers 401).
// We also load the user from the database, so a token for a deleted user
// (for example after /api/test/reset) is treated as logged out.
export async function getSessionUser(request: NextRequest): Promise<User | null> {
  const token = tokenFrom(request);
  if (!token) {
    return null;
  }
  const userId = await readSessionToken(token);
  if (!userId) {
    return null;
  }
  return db.user.findUnique({ where: { id: userId } });
}
