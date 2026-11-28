import { NextResponse } from "next/server";
import { SESSION_COOKIE, sessionCookieOptions } from "@/lib/session";

// POST /api/auth/logout
// Spec section 4: 204, and the session cookie is removed (maxAge 0 tells the browser to drop it).
// Logging out when already logged out is also 204: the end state is the same.
export async function POST() {
  const response = new NextResponse(null, { status: 204 });
  response.cookies.set(SESSION_COOKIE, "", { ...sessionCookieOptions, maxAge: 0 });
  return response;
}
