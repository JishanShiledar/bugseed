import type { NextRequest } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { isBugOn } from "@/lib/bugs";
import { getNow } from "@/lib/clock";
import { errorResponse } from "@/lib/errors";
import { freeRunsLeft, toPublicUser } from "@/lib/users";

// GET /api/me
// 200 { id, email, plan, credits, freeRunsLeft } | 401 without a valid session (R19)
// freeRunsLeft is a number for Free users and null for Pro users (no daily limit, R6).
export async function GET(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  const now = getNow(request);
  if (!now) {
    return errorResponse(400, "VALIDATION_ERROR", "X-Test-Now must be a valid ISO date-time.");
  }
  return Response.json({
    ...toPublicUser(user),
    freeRunsLeft: await freeRunsLeft(user, now, undefined, isBugOn(request, "UTC_DAY_RESET")),
  });
}
