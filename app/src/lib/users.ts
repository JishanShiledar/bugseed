import type { User } from "@prisma/client";
import { db } from "@/lib/db";

export const FREE_RUNS_PER_DAY = 5; // R1

// IST is UTC+05:30 all year (no daylight saving), so a fixed offset is safe.
const IST_OFFSET_MS = (5 * 60 + 30) * 60 * 1000;
const DAY_MS = 24 * 60 * 60 * 1000;

// R2: the free-run day starts at 00:00 IST. Returns that moment as a UTC Date.
// Example: now = 27 Nov 20:00 UTC = 28 Nov 01:30 IST -> day started 27 Nov 18:30 UTC.
export function startOfIstDay(now: Date): Date {
  const istMs = now.getTime() + IST_OFFSET_MS; // shift so IST midnight falls on a day boundary
  const istMidnightMs = Math.floor(istMs / DAY_MS) * DAY_MS;
  return new Date(istMidnightMs - IST_OFFSET_MS); // shift back to real UTC
}

// R1 + R7: only successful free runs count toward the daily limit.
// Pro users have no daily limit (R6), so they get null.
export async function freeRunsLeft(user: User, now: Date = new Date()): Promise<number | null> {
  if (user.plan !== "FREE") {
    return null;
  }
  const usedToday = await db.run.count({
    where: {
      userId: user.id,
      status: "SUCCESS",
      chargedAs: "FREE",
      createdAt: { gte: startOfIstDay(now) },
    },
  });
  return Math.max(FREE_RUNS_PER_DAY - usedToday, 0);
}

// What the API is allowed to show about a user. Never includes passwordHash.
export type PublicUser = Pick<User, "id" | "email" | "plan" | "credits">;

export function toPublicUser(user: User): PublicUser {
  return { id: user.id, email: user.email, plan: user.plan, credits: user.credits };
}
