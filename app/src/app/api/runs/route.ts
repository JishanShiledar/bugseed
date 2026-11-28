import type { Prisma, Run, User } from "@prisma/client";
import type { NextRequest } from "next/server";
import { extractActionItems, type ActionItem } from "@/lib/ai";
import { getSessionUser } from "@/lib/auth";
import { getNow } from "@/lib/clock";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import {
  creditCost,
  HISTORY_PAGE_SIZE,
  IDEMPOTENCY_WINDOW_HOURS,
  notesError,
  toHistoryItem,
} from "@/lib/runs";
import { countFreeRunsToday, FREE_RUNS_PER_DAY, freeRunsLeft } from "@/lib/users";

const IDEMPOTENCY_WINDOW_MS = IDEMPOTENCY_WINDOW_HOURS * 60 * 60 * 1000;

// The success body (spec section 4). Used for new runs and for repeated keys.
async function runResponse(tx: Prisma.TransactionClient, run: Run, user: User, now: Date) {
  return {
    runId: run.id,
    actionItems: run.result as ActionItem[],
    chargedAs: run.chargedAs,
    creditsUsed: run.creditsUsed,
    creditsLeft: user.credits,
    freeRunsLeft: await freeRunsLeft(user, now, tx),
  };
}

// POST /api/runs   body: { notes }   header: Idempotency-Key (optional)
// 201 new run | 400 bad notes (R5) | 401 | 402 no credits (R9) | 429 daily limit (R8)
// 502 AI failed, nothing charged (R7)
export async function POST(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  const now = getNow(request);
  if (!now) {
    return errorResponse(400, "VALIDATION_ERROR", "X-Test-Now must be a valid ISO date-time.");
  }

  const body = await request.json().catch(() => null);
  if (typeof body?.notes !== "string") {
    return errorResponse(400, "VALIDATION_ERROR", "Notes are required.");
  }
  const notes = body.notes.trim(); // R5: length is checked after trimming
  const problem = notesError(notes);
  if (problem) {
    return errorResponse(400, "VALIDATION_ERROR", problem);
  }
  const idempotencyKey = request.headers.get("idempotency-key")?.trim() || null;

  // Everything below runs in ONE transaction. The first statement locks this
  // user's row (SELECT ... FOR UPDATE), so two requests from the same user run
  // one after the other, never at the same time. That is what stops a double
  // click from charging twice or slipping past the daily limit.
  // timeout: allow up to 30 s, because the real AI (Part 6) can take a few seconds.
  return db.$transaction(
    async (tx) => {
      await tx.$queryRaw`SELECT id FROM users WHERE id = ${user.id} FOR UPDATE`;
      const current = await tx.user.findUniqueOrThrow({ where: { id: user.id } });

      // R10: same key, same user, within 24 hours -> return the original run, charge nothing.
      if (idempotencyKey) {
        const previous = await tx.run.findUnique({
          where: { userId_idempotencyKey: { userId: user.id, idempotencyKey } },
        });
        if (previous) {
          const ageMs = now.getTime() - previous.createdAt.getTime();
          if (ageMs < IDEMPOTENCY_WINDOW_MS) {
            const replay = await runResponse(tx, previous, current, now);
            return Response.json(replay, { status: 201, headers: { "Idempotent-Replay": "true" } });
          }
          // Older than 24 hours: the key may be used again, so free it from the old run.
          await tx.run.update({ where: { id: previous.id }, data: { idempotencyKey: null } });
        }
      }

      // R1 + R8: Free plan, 5 successful runs per IST day.
      // R4 + R6 + R9: Pro plan, no daily limit, pays credits.
      let cost = 0;
      if (current.plan === "FREE") {
        const usedToday = await countFreeRunsToday(tx, current.id, now);
        if (usedToday >= FREE_RUNS_PER_DAY) {
          return errorResponse(
            429,
            "DAILY_LIMIT_REACHED",
            `You have used all ${FREE_RUNS_PER_DAY} free runs for today.`,
          );
        }
      } else {
        cost = creditCost(notes);
        if (current.credits < cost) {
          return errorResponse(
            402,
            "INSUFFICIENT_CREDITS",
            `This run needs ${cost} credits and you have ${current.credits}.`,
          );
        }
      }

      // Ask the AI. If it fails, save a FAILED run that is never charged (R7)
      // and does not count toward the free limit (only SUCCESS runs are counted).
      let actionItems: ActionItem[];
      try {
        actionItems = await extractActionItems(notes, request);
      } catch {
        await tx.run.create({
          data: { userId: user.id, notes, status: "FAILED", chargedAs: "NONE", createdAt: now },
        });
        return errorResponse(
          502,
          "AI_FAILED",
          "The AI could not process your notes. You were not charged. Please try again.",
        );
      }

      const run = await tx.run.create({
        data: {
          userId: user.id,
          notes,
          result: actionItems,
          status: "SUCCESS",
          chargedAs: current.plan === "FREE" ? "FREE" : "CREDITS",
          creditsUsed: cost,
          idempotencyKey, // saved only on successful runs, so a failed run can be retried with the same key
          createdAt: now,
        },
      });
      const updatedUser =
        cost > 0
          ? await tx.user.update({ where: { id: user.id }, data: { credits: { decrement: cost } } })
          : current;

      return Response.json(await runResponse(tx, run, updatedUser, now), { status: 201 });
    },
    { timeout: 30_000 },
  );
}

// GET /api/runs?page=1
// R15: 10 runs per page, newest first, no run skipped or repeated between pages.
// 200 { items[], page, pageSize, total } | 400 bad page | 401
export async function GET(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  const page = Number(request.nextUrl.searchParams.get("page") ?? "1");
  if (!Number.isInteger(page) || page < 1) {
    return errorResponse(400, "VALIDATION_ERROR", "page must be a whole number, 1 or more.");
  }

  const where = { userId: user.id };
  // Promise.all runs both queries at the same time and waits for both.
  const [runs, total] = await Promise.all([
    db.run.findMany({
      where,
      // Newest first. Two runs can have the same createdAt, so id is a tie-breaker:
      // without it the database may order equal rows differently on each page,
      // and a run could be skipped or repeated (exactly what R15 forbids).
      orderBy: [{ createdAt: "desc" }, { id: "desc" }],
      skip: (page - 1) * HISTORY_PAGE_SIZE,
      take: HISTORY_PAGE_SIZE,
    }),
    db.run.count({ where }),
  ]);

  return Response.json({
    items: runs.map(toHistoryItem),
    page,
    pageSize: HISTORY_PAGE_SIZE,
    total,
  });
}
