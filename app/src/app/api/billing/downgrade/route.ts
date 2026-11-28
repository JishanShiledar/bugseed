import type { NextRequest } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import { toPublicUser } from "@/lib/users";

// POST /api/billing/downgrade
// R14: takes effect immediately. Credits are NOT removed; they stay on the
// account and can be used again after upgrading to Pro.
// 200 { user } | 401. Downgrading a Free user is also 200 (already in that state).
export async function POST(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  const updatedUser = await db.user.update({ where: { id: user.id }, data: { plan: "FREE" } });
  return Response.json({ user: toPublicUser(updatedUser) });
}
