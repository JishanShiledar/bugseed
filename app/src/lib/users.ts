import type { Prisma, User } from "@prisma/client";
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

// ONLY for seeded bug UTC_DAY_RESET: the day starts at 00:00 UTC (= 05:30 IST), which breaks R2.
export function startOfUtcDay(now: Date): Date {
  return new Date(Math.floor(now.getTime() / DAY_MS) * DAY_MS);
}

// R1 + R7: only successful free runs count toward the daily limit.
// "client" is the normal db, or a transaction (tx) when called inside one.
// utcDayBug is true only when seeded bug UTC_DAY_RESET is switched on.
export function countFreeRunsToday(
  client: Prisma.TransactionClient,
  userId: string,
  now: Date,
  utcDayBug = false,
): Promise<number> {
  const dayStart = utcDayBug ? startOfUtcDay(now) : startOfIstDay(now);
  return client.run.count({
    where: {
      userId,
      status: "SUCCESS",
      chargedAs: "FREE",
      createdAt: { gte: dayStart },
    },
  });
}

// Free users: how many free runs are left today. Pro users: null (no daily limit, R6).
export async function freeRunsLeft(
  user: User,
  now: Date,
  client: Prisma.TransactionClient = db,
  utcDayBug = false,
): Promise<number | null> {
  if (user.plan !== "FREE") {
    return null;
  }
  const usedToday = await countFreeRunsToday(client, user.id, now, utcDayBug);
  return Math.max(FREE_RUNS_PER_DAY - usedToday, 0);
}

// What the API is allowed to show about a user. Never includes passwordHash.
export type PublicUser = Pick<User, "id" | "email" | "plan" | "credits">;

export function toPublicUser(user: User): PublicUser {
  return { id: user.id, email: user.email, plan: user.plan, credits: user.credits };
}
